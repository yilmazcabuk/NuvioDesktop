package com.nuvio.app.features.profiles

import co.touchlab.kermit.Logger
import com.nuvio.app.core.auth.AccountSession
import com.nuvio.app.core.auth.AuthState
import com.nuvio.app.core.auth.isAnonymous
import com.nuvio.app.core.poster.CustomPosterUrlRepositoryWorkflow
import com.nuvio.app.core.sync.AccountSync
import com.nuvio.app.core.sync.ProfileSettingsSyncWorkflow
import com.nuvio.app.core.sync.SyncClientIdentityWorkflow
import com.nuvio.app.core.sync.putSyncOriginClientId
import com.nuvio.app.core.ui.CardDepthStyleRepositoryWorkflow
import com.nuvio.app.core.ui.PosterCardStyleRepositoryWorkflow
import com.nuvio.app.features.addons.AddonRepositoryWorkflow
import com.nuvio.app.features.collection.CollectionMobileSettingsRepositoryWorkflow
import com.nuvio.app.features.collection.CollectionRepositoryWorkflow
import com.nuvio.app.features.details.MetaScreenSettingsRepositoryWorkflow
import com.nuvio.app.features.downloads.DownloadsRepositoryWorkflow
import com.nuvio.app.features.home.HomeCatalogSettingsRepositoryWorkflow
import com.nuvio.app.features.home.HomeRepositoryWorkflow
import com.nuvio.app.features.library.LibraryDisplaySettingsRepositoryWorkflow
import com.nuvio.app.features.library.LibraryRepositoryWorkflow
import com.nuvio.app.features.mdblist.MdbListSettingsRepositoryWorkflow
import com.nuvio.app.features.notifications.EpisodeReleaseNotificationsRepositoryWorkflow
import com.nuvio.app.features.p2p.P2pSettingsRepositoryWorkflow
import com.nuvio.app.features.player.PlayerSettingsRepositoryWorkflow
import com.nuvio.app.features.plugins.PluginRepositoryWorkflow
import com.nuvio.app.features.search.SearchRepositoryWorkflow
import com.nuvio.app.features.servers.ServerRepositoryWorkflow
import com.nuvio.app.features.settings.ThemeSettingsRepositoryWorkflow
import com.nuvio.app.features.shuffle.EpisodeShuffleRepositoryWorkflow
import com.nuvio.app.features.streams.StreamBadgeSettingsRepositoryWorkflow
import com.nuvio.app.features.tmdb.TmdbSettingsRepositoryWorkflow
import com.nuvio.app.features.tracking.TrackingProviders
import com.nuvio.app.features.tracking.TrackingSettingsRepositoryWorkflow
import com.nuvio.app.features.usenet.UsenetRepositoryWorkflow
import com.nuvio.app.features.watched.WatchedRepositoryWorkflow
import com.nuvio.app.features.watchprogress.ContinueWatchingEnrichmentCacheWorkflow
import com.nuvio.app.features.watchprogress.ContinueWatchingPreferencesRepositoryWorkflow
import com.nuvio.app.features.watchprogress.WatchProgressRepositoryWorkflow
import com.nuvio.app.text.MessageKey
import com.nuvio.app.text.Messages
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.put

@Serializable
private data class StoredProfilePayload(
    val userId: String,
    val activeProfileIndex: Int = 1,
    val hasEverSelectedProfile: Boolean = false,
    val rememberLastProfileEnabled: Boolean = false,
    val profiles: List<NuvioProfile> = emptyList(),
)

class ProfileRepositoryWorkflow(
    private val syncClientIdentityRef: Lazy<SyncClientIdentityWorkflow>,
    private val trackingProviders: TrackingProviders,
    private val registerProviders: () -> Unit,
    addonRepositoryRef: Lazy<AddonRepositoryWorkflow>,
    private val authRepository: AccountSession,
    cardDepthStyleRepositoryRef: Lazy<CardDepthStyleRepositoryWorkflow>,
    collectionMobileSettingsRepositoryRef: Lazy<CollectionMobileSettingsRepositoryWorkflow>,
    collectionRepositoryRef: Lazy<CollectionRepositoryWorkflow>,
    continueWatchingEnrichmentCacheRef: Lazy<ContinueWatchingEnrichmentCacheWorkflow>,
    continueWatchingPreferencesRepositoryRef: Lazy<ContinueWatchingPreferencesRepositoryWorkflow>,
    customPosterUrlRepositoryRef: Lazy<CustomPosterUrlRepositoryWorkflow>,
    downloadsRepositoryRef: Lazy<DownloadsRepositoryWorkflow>,
    episodeReleaseNotificationsRepositoryRef: Lazy<EpisodeReleaseNotificationsRepositoryWorkflow>,
    episodeShuffleRepositoryRef: Lazy<EpisodeShuffleRepositoryWorkflow>,
    homeCatalogSettingsRepositoryRef: Lazy<HomeCatalogSettingsRepositoryWorkflow>,
    homeRepositoryRef: Lazy<HomeRepositoryWorkflow>,
    libraryDisplaySettingsRepositoryRef: Lazy<LibraryDisplaySettingsRepositoryWorkflow>,
    libraryRepositoryRef: Lazy<LibraryRepositoryWorkflow>,
    mdbListSettingsRepositoryRef: Lazy<MdbListSettingsRepositoryWorkflow>,
    metaScreenSettingsRepositoryRef: Lazy<MetaScreenSettingsRepositoryWorkflow>,
    p2pSettingsRepositoryRef: Lazy<P2pSettingsRepositoryWorkflow>,
    playerSettingsRepositoryRef: Lazy<PlayerSettingsRepositoryWorkflow>,
    pluginRepositoryRef: Lazy<PluginRepositoryWorkflow>,
    posterCardStyleRepositoryRef: Lazy<PosterCardStyleRepositoryWorkflow>,
    private val profilePinCacheStorage: ProfilePinCacheStore,
    profileSettingsSyncRef: Lazy<ProfileSettingsSyncWorkflow>,
    private val profileStorage: ProfileStore,
    searchRepositoryRef: Lazy<SearchRepositoryWorkflow>,
    serverRepositoryRef: Lazy<ServerRepositoryWorkflow>,
    streamBadgeSettingsRepositoryRef: Lazy<StreamBadgeSettingsRepositoryWorkflow>,
    themeSettingsRepositoryRef: Lazy<ThemeSettingsRepositoryWorkflow>,
    tmdbSettingsRepositoryRef: Lazy<TmdbSettingsRepositoryWorkflow>,
    trackingSettingsRepositoryRef: Lazy<TrackingSettingsRepositoryWorkflow>,
    usenetRepositoryRef: Lazy<UsenetRepositoryWorkflow>,
    watchProgressRepositoryRef: Lazy<WatchProgressRepositoryWorkflow>,
    watchedRepositoryRef: Lazy<WatchedRepositoryWorkflow>,
    private val accountSync: AccountSync,
    private val messages: Messages,
) {
    private val addonRepository by addonRepositoryRef
    private val cardDepthStyleRepository by cardDepthStyleRepositoryRef
    private val collectionMobileSettingsRepository by collectionMobileSettingsRepositoryRef
    private val collectionRepository by collectionRepositoryRef
    private val continueWatchingEnrichmentCache by continueWatchingEnrichmentCacheRef
    private val continueWatchingPreferencesRepository by continueWatchingPreferencesRepositoryRef
    private val customPosterUrlRepository by customPosterUrlRepositoryRef
    private val downloadsRepository by downloadsRepositoryRef
    private val episodeReleaseNotificationsRepository by episodeReleaseNotificationsRepositoryRef
    private val episodeShuffleRepository by episodeShuffleRepositoryRef
    private val homeCatalogSettingsRepository by homeCatalogSettingsRepositoryRef
    private val homeRepository by homeRepositoryRef
    private val libraryDisplaySettingsRepository by libraryDisplaySettingsRepositoryRef
    private val libraryRepository by libraryRepositoryRef
    private val mdbListSettingsRepository by mdbListSettingsRepositoryRef
    private val metaScreenSettingsRepository by metaScreenSettingsRepositoryRef
    private val p2pSettingsRepository by p2pSettingsRepositoryRef
    private val playerSettingsRepository by playerSettingsRepositoryRef
    private val pluginRepository by pluginRepositoryRef
    private val posterCardStyleRepository by posterCardStyleRepositoryRef
    private val profileSettingsSync by profileSettingsSyncRef
    private val searchRepository by searchRepositoryRef
    private val serverRepository by serverRepositoryRef
    private val streamBadgeSettingsRepository by streamBadgeSettingsRepositoryRef
    private val themeSettingsRepository by themeSettingsRepositoryRef
    private val tmdbSettingsRepository by tmdbSettingsRepositoryRef
    private val trackingSettingsRepository by trackingSettingsRepositoryRef
    private val usenetRepository by usenetRepositoryRef
    private val watchProgressRepository by watchProgressRepositoryRef
    private val watchedRepository by watchedRepositoryRef

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val log = Logger.withTag("ProfileRepository")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val profileSwitchMutex = Mutex()
    private val profileCreationMutex = Mutex()
    private fun localizedString(resource: MessageKey): String = runBlocking { messages.resolve(resource) }

    private val _state = MutableStateFlow(ProfileState())
    val state: StateFlow<ProfileState> = _state.asStateFlow()

    private var activeProfileIndex: Int = 1
    private var loadedCacheForUserId: String? = null

    val activeProfileId: Int get() = activeProfileIndex

    fun setRememberLastProfileEnabled(enabled: Boolean) {
        if (_state.value.rememberLastProfileEnabled == enabled) return

        _state.value = _state.value.copy(rememberLastProfileEnabled = enabled)
        persist()
    }

    fun loadCachedProfiles(): Boolean {
        val stored = decodeStoredPayload() ?: return false
        loadedCacheForUserId = stored.userId
        applyStoredPayload(stored)
        themeSettingsRepository.onProfileChanged()
        return _state.value.profiles.isNotEmpty()
    }

    fun ensureLoaded(userId: String) {
        if (loadedCacheForUserId == userId && _state.value.isLoaded) return

        val stored = decodeStoredPayload()
        loadedCacheForUserId = userId
        if (stored == null) {
            _state.value = ProfileState()
            activeProfileIndex = 1
            return
        }

        if (stored.userId != userId) {
            _state.value = ProfileState()
            activeProfileIndex = 1
            return
        }

        applyStoredPayload(stored)
    }

    fun clearInMemory() {
        loadedCacheForUserId = null
        activeProfileIndex = 1
        _state.value = ProfileState()
    }

    suspend fun pullProfiles(): List<NuvioProfile>? {
        val authState = authRepository.state.value
        if (authState.isAnonymous) {
            if (!_state.value.isLoaded) {
                _state.value = _state.value.copy(isLoaded = true)
            }
            return _state.value.profiles
        }
        return try {
            val result = accountSync.pullProfiles()
            val profiles = result.sortedBy { it.profileIndex }
            if (authRepository.state.value != authState) return null
            _state.value = _state.value.copy(
                profiles = profiles,
                isLoaded = true,
                activeProfile = profiles.find { it.profileIndex == activeProfileIndex }
                    ?: profiles.firstOrNull(),
            )
            if (_state.value.activeProfile != null) {
                activeProfileIndex = _state.value.activeProfile!!.profileIndex
            }
            persist()
            profiles
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (authRepository.state.value != authState) return null
            if (authRepository.signOutIfSessionInvalid(e, "Profile pull")) return null
            log.e(e) { "Failed to pull profiles" }
            if (!_state.value.isLoaded) {
                _state.value = _state.value.copy(isLoaded = true)
            }
            null
        }
    }

    suspend fun preload(profileIndex: Int) {
        coroutineScope {
            launch { runCatching { watchedRepository.preload(profileIndex) } }
            launch { runCatching { watchProgressRepository.preload(profileIndex) } }
            if (com.nuvio.app.core.build.AppFeaturePolicy.pluginsEnabled) {
                launch { runCatching { pluginRepository.preload(profileIndex) } }
            }
        }
    }

    suspend fun switchToProfile(profileIndex: Int) {
        profileSwitchMutex.withLock {
            withContext(Dispatchers.Default) {
                selectProfile(profileIndex)
            }
        }
    }

    private fun selectProfile(profileIndex: Int) {
        activeProfileIndex = profileIndex
        customPosterUrlRepository.onProfileChanged()
        val selectedProfile = _state.value.profiles.find { it.profileIndex == profileIndex }
        _state.value = _state.value.copy(
            activeProfile = selectedProfile,
            hasEverSelectedProfile = selectedProfile != null || _state.value.hasEverSelectedProfile,
        )
        persist()
        watchedRepository.onProfileChanged(profileIndex)
        trackingSettingsRepository.onProfileChanged()
        registerProviders()
        trackingProviders.onProfileChanged()
        libraryRepository.onProfileChanged(profileIndex)
        libraryDisplaySettingsRepository.onProfileChanged()
        watchProgressRepository.onProfileChanged(profileIndex)
        addonRepository.onProfileChanged(profileIndex)
        if (com.nuvio.app.core.build.AppFeaturePolicy.pluginsEnabled) {
            pluginRepository.onProfileChanged(profileIndex)
        }
        themeSettingsRepository.onProfileChanged()
        posterCardStyleRepository.onProfileChanged()
        cardDepthStyleRepository.onProfileChanged()
        playerSettingsRepository.onProfileChanged()
        streamBadgeSettingsRepository.onProfileChanged()
        p2pSettingsRepository.onProfileChanged()
        usenetRepository.onProfileChanged()
        homeCatalogSettingsRepository.onProfileChanged()
        homeRepository.clear()
        metaScreenSettingsRepository.onProfileChanged()
        episodeShuffleRepository.onProfileChanged()
        continueWatchingPreferencesRepository.onProfileChanged()
        continueWatchingEnrichmentCache.onProfileChanged()
        episodeReleaseNotificationsRepository.onProfileChanged()
        tmdbSettingsRepository.onProfileChanged()
        mdbListSettingsRepository.onProfileChanged()
        searchRepository.reset()
        collectionRepository.onProfileChanged()
        collectionMobileSettingsRepository.onProfileChanged()
        downloadsRepository.onProfileChanged()
        serverRepository.onProfileChanged()
        profileSettingsSync.onProfileChanged()
    }

    private suspend fun pushProfiles(profiles: List<ProfilePushPayload>): Boolean {
        if (authRepository.state.value.isAnonymous) {
            applyPayloadsLocally(profiles)
            return true
        }
        try {
            val params = buildJsonObject {
                put("p_client_max_profiles", MAX_PROFILES)
                put("p_profiles", json.encodeToJsonElement(profiles))
                putSyncOriginClientId(syncClientIdentityRef.value)
            }
            accountSync.pushProfiles(params)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (!authRepository.signOutIfSessionInvalid(e, "Profile push")) {
                log.e(e) { "Failed to push profiles" }
            }
            return false
        }
        pullProfiles()
        return true
    }

    suspend fun createProfile(
        name: String,
        avatarColorHex: String,
        avatarId: String? = null,
        avatarUrl: String? = null,
        usesPrimaryAddons: Boolean = false,
    ): ProfileCreationResult = profileCreationMutex.withLock {
        val authState = authRepository.state.value as? AuthState.Authenticated
            ?: return@withLock ProfileCreationResult.SignInRequired
        val existing = if (authState.isAnonymous) {
            _state.value.profiles
        } else {
            pullProfiles()
        }
        if (authRepository.state.value != authState) return@withLock ProfileCreationResult.SignInRequired
        if (existing == null) return@withLock ProfileCreationResult.Failed
        val occupiedIndexes = existing.map { it.profileIndex }.toSet()
        val nextIndex = (1..MAX_PROFILES).firstOrNull { it !in occupiedIndexes }
            ?: return@withLock ProfileCreationResult.LimitReached

        val allPayloads = existing.map { profile ->
            ProfilePushPayload(
                profileIndex = profile.profileIndex,
                name = profile.name,
                avatarColorHex = profile.avatarColorHex,
                usesPrimaryAddons = profile.usesPrimaryAddons,
                usesPrimaryPlugins = profile.usesPrimaryPlugins,
                avatarId = profile.avatarId,
                avatarUrl = profile.avatarUrl,
                profileBackgroundId = profile.profileBackgroundId,
                profileBackgroundUrl = profile.profileBackgroundUrl,
            )
        } + ProfilePushPayload(
            profileIndex = nextIndex,
            name = name,
            avatarColorHex = avatarColorHex,
            usesPrimaryAddons = usesPrimaryAddons,
            avatarId = avatarId,
            avatarUrl = avatarUrl,
        )

        when {
            pushProfiles(allPayloads) -> ProfileCreationResult.Created
            authRepository.state.value != authState -> ProfileCreationResult.SignInRequired
            else -> ProfileCreationResult.Failed
        }
    }

    suspend fun updateProfile(
        profileIndex: Int,
        name: String,
        avatarColorHex: String,
        avatarId: String? = null,
        avatarUrl: String? = null,
        profileBackgroundId: String? = null,
        profileBackgroundUrl: String? = null,
        usesPrimaryAddons: Boolean = false,
    ) {
        val allPayloads = _state.value.profiles.map { profile ->
            if (profile.profileIndex == profileIndex) {
                ProfilePushPayload(
                    profileIndex = profileIndex,
                    name = name,
                    avatarColorHex = avatarColorHex,
                    usesPrimaryAddons = usesPrimaryAddons,
                    avatarId = avatarId,
                    avatarUrl = avatarUrl,
                    profileBackgroundId = profileBackgroundId,
                    profileBackgroundUrl = profileBackgroundUrl,
                )
            } else {
                ProfilePushPayload(
                    profileIndex = profile.profileIndex,
                    name = profile.name,
                    avatarColorHex = profile.avatarColorHex,
                    usesPrimaryAddons = profile.usesPrimaryAddons,
                    usesPrimaryPlugins = profile.usesPrimaryPlugins,
                    avatarId = profile.avatarId,
                    avatarUrl = profile.avatarUrl,
                    profileBackgroundId = profile.profileBackgroundId,
                    profileBackgroundUrl = profile.profileBackgroundUrl,
                )
            }
        }

        pushProfiles(allPayloads)
    }

    suspend fun deleteProfile(profileIndex: Int) {
        if (authRepository.state.value.isAnonymous) {
            val remaining = _state.value.profiles.filter { it.profileIndex != profileIndex }
            profilePinCacheStorage.removePayload(profileIndex)
            serverRepository.removeProfile(profileIndex)
            usenetRepository.removeProfile(profileIndex)
            _state.value = _state.value.copy(
                profiles = remaining,
                activeProfile = if (_state.value.activeProfile?.profileIndex == profileIndex) remaining.firstOrNull() else _state.value.activeProfile,
            )
            if (_state.value.activeProfile != null) {
                activeProfileIndex = _state.value.activeProfile!!.profileIndex
            }
            persist()
            return
        }
        try {
            val params = buildJsonObject {
                put("p_profile_id", profileIndex)
                putSyncOriginClientId(syncClientIdentityRef.value)
            }
            accountSync.deleteProfileData(params)
            serverRepository.removeProfile(profileIndex)
            usenetRepository.removeProfile(profileIndex)
            pullProfiles()
        } catch (e: Throwable) {
            if (authRepository.signOutIfSessionInvalid(e, "Profile delete")) return
            log.e(e) { "Failed to delete profile $profileIndex" }
        }
    }

    suspend fun verifyPin(profileIndex: Int, pin: String): PinVerifyResult {
        if (authRepository.state.value !is AuthState.Authenticated) {
            return verifyPinLocally(profileIndex, pin)
        }

        return runCatching {
            val params = buildJsonObject {
                put("p_profile_id", profileIndex)
                put("p_pin", pin)
            }
            val result = accountSync.verifyProfilePin(params)
            result.also { verifyResult ->
                if (verifyResult.unlocked) {
                    pullProfiles()
                    rememberVerifiedPin(profileIndex = profileIndex, pin = pin)
                }
            }
        }.getOrElse { e ->
            log.e(e) { "Failed to verify pin" }
            verifyPinLocally(profileIndex, pin)
        }
    }

    suspend fun setPin(profileIndex: Int, pin: String, currentPin: String? = null): PinVerifyResult {
        if (authRepository.state.value !is AuthState.Authenticated) {
            return PinVerifyResult(unlocked = false, message = messages.resolve(MessageKey.profile_pin_set_requires_internet))
        }

        return runCatching {
            val params = buildJsonObject {
                put("p_profile_id", profileIndex)
                put("p_pin", pin)
                currentPin?.let { put("p_current_pin", it) }
            }
            accountSync.setProfilePin(params)
            pullProfiles()
            rememberVerifiedPin(profileIndex = profileIndex, pin = pin)
            PinVerifyResult(unlocked = true)
        }.onFailure { e ->
            log.e(e) { "Failed to set pin" }
        }.getOrElse {
            PinVerifyResult(unlocked = false, message = messages.resolve(MessageKey.profile_pin_set_failed))
        }
    }

    suspend fun clearPin(profileIndex: Int, currentPin: String? = null): PinVerifyResult {
        if (authRepository.state.value !is AuthState.Authenticated) {
            return PinVerifyResult(unlocked = false, message = messages.resolve(MessageKey.profile_pin_clear_requires_internet))
        }

        return runCatching {
            val params = buildJsonObject {
                put("p_profile_id", profileIndex)
                currentPin?.let { put("p_current_pin", it) }
            }
            accountSync.clearProfilePin(params)
            pullProfiles()
            profilePinCacheStorage.removePayload(profileIndex)
            PinVerifyResult(unlocked = true)
        }.onFailure { e ->
            log.e(e) { "Failed to clear pin" }
        }.getOrElse {
            PinVerifyResult(unlocked = false, message = messages.resolve(MessageKey.profile_pin_clear_failed))
        }
    }

    suspend fun clearPinWithPassword(profileIndex: Int, accountPassword: String) {
        runCatching {
            val params = buildJsonObject {
                put("p_account_password", accountPassword)
                put("p_profile_id", profileIndex)
            }
            accountSync.clearProfilePinWithAccountPassword(params)
            pullProfiles()
            profilePinCacheStorage.removePayload(profileIndex)
        }.onFailure { e ->
            log.e(e) { "Failed to clear pin with password" }
        }
    }

    suspend fun pullProfileLocks(): List<ProfileLockState> {
        return runCatching {
            val result = accountSync.pullProfileLocks()
            result
        }.getOrElse { e ->
            log.e(e) { "Failed to pull profile locks" }
            emptyList()
        }
    }

    private fun applyPayloadsLocally(payloads: List<ProfilePushPayload>) {
        val authState = authRepository.state.value as? AuthState.Authenticated ?: return
        val profiles = payloads.map { p ->
            NuvioProfile(
                id = "",
                userId = authState.userId,
                profileIndex = p.profileIndex,
                name = p.name,
                avatarColorHex = p.avatarColorHex,
                avatarId = p.avatarId,
                avatarUrl = p.avatarUrl,
                profileBackgroundId = p.profileBackgroundId,
                profileBackgroundUrl = p.profileBackgroundUrl,
                usesPrimaryAddons = p.usesPrimaryAddons,
                usesPrimaryPlugins = p.usesPrimaryPlugins,
            )
        }.sortedBy { it.profileIndex }
        _state.value = _state.value.copy(
            profiles = profiles,
            isLoaded = true,
            activeProfile = profiles.find { it.profileIndex == activeProfileIndex } ?: profiles.firstOrNull(),
        )
        if (_state.value.activeProfile != null) {
            activeProfileIndex = _state.value.activeProfile!!.profileIndex
        }
        syncPinCache(profiles)
        persist()
    }

    private fun decodeStoredPayload(): StoredProfilePayload? {
        val payload = profileStorage.loadPayload().orEmpty().trim()
        if (payload.isEmpty()) return null

        return runCatching {
            json.decodeFromString<StoredProfilePayload>(payload)
        }.getOrNull()
    }

    private fun applyStoredPayload(stored: StoredProfilePayload) {
        val profiles = stored.profiles.sortedBy { it.profileIndex }
        activeProfileIndex = stored.activeProfileIndex
        _state.value = ProfileState(
            profiles = profiles,
            activeProfile = profiles.find { it.profileIndex == activeProfileIndex } ?: profiles.firstOrNull(),
            isLoaded = profiles.isNotEmpty(),
            hasEverSelectedProfile = stored.hasEverSelectedProfile,
            rememberLastProfileEnabled = stored.rememberLastProfileEnabled,
        )
        _state.value.activeProfile?.let { activeProfileIndex = it.profileIndex }
        syncPinCache(profiles)
    }

    private fun rememberVerifiedPin(profileIndex: Int, pin: String) {
        val profile = _state.value.profiles.find { it.profileIndex == profileIndex }
        val salt = generateProfilePinSalt()
        val payload = CachedProfilePinPayload(
            salt = salt,
            digest = hashProfilePin(profileIndex = profileIndex, salt = salt, pin = pin),
            profileUpdatedAt = profile?.updatedAt.orEmpty(),
        )
        profilePinCacheStorage.savePayload(profileIndex, json.encodeToString(payload))
    }

    private fun verifyPinLocally(profileIndex: Int, pin: String): PinVerifyResult {
        val profile = _state.value.profiles.find { it.profileIndex == profileIndex }
        if (profile?.pinEnabled != true) {
            return PinVerifyResult(unlocked = true)
        }

        val payload = profilePinCacheStorage.loadPayload(profileIndex).orEmpty().trim()
        if (payload.isEmpty()) {
            return PinVerifyResult(
                unlocked = false,
                message = localizedString(MessageKey.profile_pin_offline_verification_requires_online),
            )
        }

        val cached = runCatching {
            json.decodeFromString<CachedProfilePinPayload>(payload)
        }.getOrNull() ?: return PinVerifyResult(
            unlocked = false,
            message = localizedString(MessageKey.profile_pin_offline_verification_requires_online),
        )

        if (
            cached.profileUpdatedAt.isNotBlank() &&
            profile.updatedAt.isNotBlank() &&
            cached.profileUpdatedAt != profile.updatedAt
        ) {
            profilePinCacheStorage.removePayload(profileIndex)
            return PinVerifyResult(
                unlocked = false,
                message = localizedString(MessageKey.profile_pin_changed_requires_refresh),
            )
        }

        val digest = hashProfilePin(profileIndex = profileIndex, salt = cached.salt, pin = pin)
        return if (digest == cached.digest) {
            PinVerifyResult(unlocked = true)
        } else {
            PinVerifyResult(unlocked = false, message = localizedString(MessageKey.pin_incorrect))
        }
    }

    private fun syncPinCache(profiles: List<NuvioProfile>) {
        val profilesByIndex = profiles.associateBy { it.profileIndex }
        for (profileIndex in 1..MAX_PROFILES) {
            val profile = profilesByIndex[profileIndex]
            if (profile == null || !profile.pinEnabled) {
                profilePinCacheStorage.removePayload(profileIndex)
                continue
            }

            val raw = profilePinCacheStorage.loadPayload(profileIndex).orEmpty().trim()
            if (raw.isEmpty()) continue

            val cached = runCatching {
                json.decodeFromString<CachedProfilePinPayload>(raw)
            }.getOrNull() ?: run {
                profilePinCacheStorage.removePayload(profileIndex)
                continue
            }

            if (
                cached.profileUpdatedAt.isNotBlank() &&
                profile.updatedAt.isNotBlank() &&
                cached.profileUpdatedAt != profile.updatedAt
            ) {
                profilePinCacheStorage.removePayload(profileIndex)
            }
        }
    }

    private fun persist() {
        val authState = authRepository.state.value as? AuthState.Authenticated ?: return
        val state = _state.value
        profileStorage.savePayload(
            json.encodeToString(
                StoredProfilePayload(
                    userId = authState.userId,
                    activeProfileIndex = activeProfileIndex,
                    hasEverSelectedProfile = state.hasEverSelectedProfile,
                    rememberLastProfileEnabled = state.rememberLastProfileEnabled,
                    profiles = state.profiles,
                ),
            ),
        )
    }
}

@kotlinx.serialization.Serializable
data class ProfileLockState(
    @kotlinx.serialization.SerialName("profile_index") val profileIndex: Int,
    @kotlinx.serialization.SerialName("pin_enabled") val pinEnabled: Boolean = false,
    @kotlinx.serialization.SerialName("pin_locked_until") val pinLockedUntil: String? = null,
)
