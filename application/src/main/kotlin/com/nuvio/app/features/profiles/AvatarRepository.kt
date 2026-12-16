package com.nuvio.app.features.profiles

import co.touchlab.kermit.Logger
import com.nuvio.app.core.network.ServerConfigurationRepositoryWorkflow
import com.nuvio.app.core.sync.AccountSync
import com.nuvio.app.core.sync.accountSync
import com.nuvio.app.features.membership.CosmeticEntitlement
import com.nuvio.app.features.membership.MemberAccessRepositoryWorkflow
import com.nuvio.app.features.membership.MemberAssetStore
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val MemberAvatarBucket = "membership-profile-avatars"
private val AvatarCatalogRefreshInterval = 15.minutes

@Serializable
private data class StoredAvatarCatalogPayload(
    val items: List<AvatarCatalogItem> = emptyList(),
    val memberItems: List<MemberAvatarCatalogItem> = emptyList(),
)

@Serializable
data class MemberAvatarCatalogItem(
    val id: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("storage_path") val storagePath: String,
    val category: String,
    @SerialName("sort_order") val sortOrder: Int = 0,
    @SerialName("bg_color") val bgColor: String? = null,
    @SerialName("asset_version") val assetVersion: Int,
)

fun availableAvatarCatalog(
    standardCatalog: List<AvatarCatalogItem>,
    memberCatalog: List<AvatarCatalogItem>,
    hasMemberAccess: Boolean,
): List<AvatarCatalogItem> = standardCatalog + if (hasMemberAccess) memberCatalog else emptyList()

class AvatarRepositoryWorkflow(
    private val avatarStorage: AvatarStore,
    memberAccessRepositoryRef: Lazy<MemberAccessRepositoryWorkflow>,
    private val memberAssetStorage: MemberAssetStore,
    serverConfigurationRepositoryRef: Lazy<ServerConfigurationRepositoryWorkflow>,
    private val accountSync: AccountSync,
) {
    private val memberAccessRepository by memberAccessRepositoryRef
    private val serverConfigurationRepository by serverConfigurationRepositoryRef

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val log = Logger.withTag("AvatarRepository")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val _avatars = MutableStateFlow<List<AvatarCatalogItem>>(emptyList())
    val avatars: StateFlow<List<AvatarCatalogItem>> = _avatars.asStateFlow()

    private var standardCatalog = emptyList<AvatarCatalogItem>()
    private var memberCatalog = emptyList<AvatarCatalogItem>()
    private var memberCatalogMetadata = emptyList<MemberAvatarCatalogItem>()
    private var standardLoaded = false
    private var cacheHydrated = false
    private var accessObserverStarted = false
    private var standardFetchInFlight = false
    private var memberFetchInFlight = false
    private var hasMemberAccess = false
    private var lastStandardRefresh: TimeMark? = null
    private var lastMemberRefresh: TimeMark? = null

    suspend fun shareableImageUrl(profile: NuvioProfile): String? {
        val storage = "${serverConfigurationRepository.active.value.backendUrl}/storage/v1/object/"
        normalizedAvatarUrl(profile.avatarUrl)?.let { url -> return url.takeIf { it.startsWith(storage) } }
        val avatar = profile.avatarId?.let { id -> avatars.value.firstOrNull { it.id == id } } ?: return null
        if (!avatar.memberOnly) return avatar.storagePath.takeIf { it.isNotBlank() }?.let(::avatarStorageUrl)
        return try {
            accountSync.avatarUrl(MemberAvatarBucket, avatar.storagePath)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            log.w(error) { "Unable to share supporter avatar ${avatar.id}" }
            null
        }
    }

    suspend fun fetchAvatars() {
        hydrateFromCacheIfNeeded()
        ensureMemberAccessObserver()
        if (standardLoaded && standardCatalog.isNotEmpty()) {
            publishCatalog()
            return
        }
        fetchStandardCatalog()
    }

    suspend fun refreshAvatars(force: Boolean = false) {
        hydrateFromCacheIfNeeded()
        ensureMemberAccessObserver()
        if (force || isRefreshDue(lastStandardRefresh)) {
            fetchStandardCatalog()
        }
        if (hasMemberAccess && (force || isRefreshDue(lastMemberRefresh))) {
            fetchMemberCatalog()
        }
    }

    private fun isRefreshDue(lastRefresh: TimeMark?): Boolean =
        lastRefresh == null || lastRefresh.elapsedNow() >= AvatarCatalogRefreshInterval

    private fun hydrateFromCacheIfNeeded() {
        if (cacheHydrated) return
        cacheHydrated = true

        val payload = avatarStorage.loadPayload().orEmpty().trim()
        if (payload.isEmpty()) return

        val stored = runCatching {
            json.decodeFromString<StoredAvatarCatalogPayload>(payload)
        }.getOrNull() ?: return

        standardCatalog = stored.items
            .filter { it.isActive }
            .sortedWith(compareBy({ it.category }, { it.sortOrder }))
        memberCatalogMetadata = stored.memberItems
        memberCatalog = memberCatalogMetadata
            .mapNotNull(::loadCachedMemberAvatar)
            .sortedWith(compareBy({ it.category }, { it.sortOrder }))
        standardLoaded = standardCatalog.isNotEmpty()
        publishCatalog()
    }

    private fun ensureMemberAccessObserver() {
        if (accessObserverStarted) return
        accessObserverStarted = true
        memberAccessRepository.ensureStarted()
        hasMemberAccess = memberAccessRepository.access.value.entitlements
            .includes(CosmeticEntitlement.PROFILE_AVATARS)
        publishCatalog()
        if (hasMemberAccess) scope.launch { fetchMemberCatalog() }
        scope.launch {
            memberAccessRepository.access.collectLatest { access ->
                val nextAccess = access.entitlements.includes(CosmeticEntitlement.PROFILE_AVATARS)
                if (nextAccess == hasMemberAccess) return@collectLatest
                hasMemberAccess = nextAccess
                if (nextAccess) {
                    fetchMemberCatalog()
                } else {
                    publishCatalog()
                }
            }
        }
    }

    private suspend fun fetchStandardCatalog() {
        if (standardFetchInFlight) return
        standardFetchInFlight = true
        try {
            val result = accountSync.getAvatarCatalog()
            val items = result
            standardCatalog = items.filter { it.isActive }.sortedWith(
                compareBy({ it.category }, { it.sortOrder }),
            )
            standardLoaded = true
            lastStandardRefresh = TimeSource.Monotonic.markNow()
            publishCatalog()
            saveCachedCatalog()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            log.e(error) { "Failed to fetch avatar catalog" }
        } finally {
            standardFetchInFlight = false
        }
    }

    private suspend fun fetchMemberCatalog() {
        if (memberFetchInFlight) return
        memberFetchInFlight = true
        try {
            val remote = accountSync.getMemberProfileAvatarCatalog()
            lastMemberRefresh = TimeSource.Monotonic.markNow()
            memberCatalogMetadata = remote
            saveCachedCatalog()
            memberCatalog = coroutineScope {
                remote.map { item ->
                    async { loadMemberAvatar(item) }
                }.awaitAll().filterNotNull()
            }.sortedWith(compareBy({ it.category }, { it.sortOrder }))
            publishCatalog()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            log.w(error) { "Unable to load supporter avatar catalog" }
        } finally {
            memberFetchInFlight = false
        }
    }

    private suspend fun loadMemberAvatar(item: MemberAvatarCatalogItem): AvatarCatalogItem? {
        return try {
            val cacheKey = memberAvatarCacheKey(item)
            val localImageUrl = memberAssetStorage.loadProfileAvatar(cacheKey)
                ?: accountSync.downloadAsset(MemberAvatarBucket, item.storagePath)
                    .let { bytes -> memberAssetStorage.saveProfileAvatar(cacheKey, bytes) }
                ?: return null
            item.toAvatarCatalogItem(localImageUrl)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            log.w(error) { "Unable to load supporter avatar ${item.id}" }
            null
        }
    }

    private fun loadCachedMemberAvatar(item: MemberAvatarCatalogItem): AvatarCatalogItem? {
        val localImageUrl = memberAssetStorage.loadProfileAvatar(memberAvatarCacheKey(item)) ?: return null
        return item.toAvatarCatalogItem(localImageUrl)
    }

    private fun memberAvatarCacheKey(item: MemberAvatarCatalogItem): String {
        val extension = item.storagePath.substringAfterLast('.', "img")
            .takeIf { it.length in 2..5 && it.all(Char::isLetterOrDigit) }
            ?: "img"
        return "${item.id}-v${item.assetVersion}.$extension"
    }

    private fun MemberAvatarCatalogItem.toAvatarCatalogItem(localImageUrl: String): AvatarCatalogItem =
        AvatarCatalogItem(
            id = id,
            displayName = displayName,
            storagePath = storagePath,
            category = category,
            sortOrder = sortOrder,
            bgColor = bgColor,
            localImageUrl = localImageUrl,
            memberOnly = true,
        )

    private fun saveCachedCatalog() {
        avatarStorage.savePayload(
            json.encodeToString(
                StoredAvatarCatalogPayload(
                    items = standardCatalog,
                    memberItems = memberCatalogMetadata,
                ),
            ),
        )
    }

    private fun publishCatalog() {
        _avatars.value = availableAvatarCatalog(
            standardCatalog = standardCatalog,
            memberCatalog = memberCatalog,
            hasMemberAccess = hasMemberAccess,
        )
    }
}

val AvatarRepository: AvatarRepositoryWorkflow get() = com.nuvio.app.workflows.avatarRepository
