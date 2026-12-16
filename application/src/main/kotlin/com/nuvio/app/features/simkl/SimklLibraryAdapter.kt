package com.nuvio.app.features.simkl

import com.nuvio.app.features.library.LibraryItem
import com.nuvio.app.features.library.LibraryMembershipLookup
import com.nuvio.app.features.library.LibrarySection
import com.nuvio.app.features.profiles.ProfileRepositoryWorkflow
import com.nuvio.app.features.tracking.TrackingLibraryProvider
import com.nuvio.app.features.tracking.TrackingLibrarySnapshot
import com.nuvio.app.features.tracking.TrackingLibraryTab
import com.nuvio.app.features.tracking.TrackingLibraryTabKind
import com.nuvio.app.features.tracking.TrackingMembershipRemovalConfirmation
import com.nuvio.app.features.tracking.TrackingMembershipRemovalImpact
import com.nuvio.app.features.tracking.TrackingMembershipResolution
import com.nuvio.app.features.tracking.TrackingProviderId
import com.nuvio.app.features.tracking.TrackingRefreshIntent
import com.nuvio.app.features.tracking.TrackingSettingsRepositoryWorkflow
import com.nuvio.app.text.Messages
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

data class SimklLibraryUiState(
    val items: List<LibraryItem> = emptyList(),
    val sections: List<LibrarySection> = emptyList(),
    val isLoading: Boolean = false,
    val hasLoaded: Boolean = false,
    val errorMessage: String? = null,
)

class SimklLibraryRepositoryWorkflow(
    private val trackingSettingsRepositoryRef: Lazy<TrackingSettingsRepositoryWorkflow>,
    profileRepositoryRef: Lazy<ProfileRepositoryWorkflow>,
    simklAuthRepositoryRef: Lazy<SimklAuthRepositoryWorkflow>,
    simklMutationRepositoryRef: Lazy<SimklMutationRepositoryWorkflow>,
    simklSyncRepositoryRef: Lazy<SimklSyncRepositoryWorkflow>,
) {
    private val profileRepository by profileRepositoryRef
    private val simklAuthRepository by simklAuthRepositoryRef
    private val simklMutationRepository by simklMutationRepositoryRef
    private val simklSyncRepository by simklSyncRepositoryRef

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _uiState = MutableStateFlow(SimklLibraryUiState())
    val uiState: StateFlow<SimklLibraryUiState> = _uiState.asStateFlow()
    private val publicationLock = SynchronizedObject()
    private val projectionCache = SimklSnapshotProjectionCache({ it.toSimklLibraryProjection(trackingSettingsRepositoryRef.value) })
    private var publishedSyncState: SimklSyncUiState? = null

    init {
        scope.launch {
            simklSyncRepository.state.collectLatest(::publish)
        }
    }

    fun ensureLoaded() {
        simklAuthRepository.ensureLoaded()
        simklSyncRepository.ensureLoaded()
        publish(simklSyncRepository.state.value)
    }

    suspend fun refresh(intent: TrackingRefreshIntent) {
        simklSyncRepository.refresh(
            intent = intent,
            origin = SimklRefreshOrigin.LIBRARY,
        )
        publish(simklSyncRepository.state.value)
    }

    fun isTracked(contentId: String, contentType: String? = null): Boolean {
        ensureLoaded()
        return findItem(contentId, contentType) != null
    }

    fun statusMembership(contentId: String, contentType: String? = null): Map<String, Boolean> {
        ensureLoaded()
        val listKeys = findItem(contentId, contentType)?.listKeys.orEmpty()
        return simklLibraryStatusDefinitions.associate { definition ->
            definition.key to (definition.key in listKeys)
        }
    }

    suspend fun applyStatusMembership(
        profileId: Int,
        item: LibraryItem,
        desiredMembership: Map<String, Boolean>,
        destructiveRemovalConfirmed: Boolean = false,
    ): TrackingMembershipResolution? {
        if (profileId != profileRepository.activeProfileId) return null
        ensureLoaded()
        val desiredStatuses = simklLibraryStatusDefinitions.filter { definition ->
            desiredMembership[definition.key] == true
        }
        require(desiredStatuses.size <= 1) { "A Simkl item can have only one list status" }
        val desiredStatus = desiredStatuses.singleOrNull()
        require(desiredStatus == null || desiredStatus.supportedContentTypes.any { supported ->
            supported.equals(item.type, ignoreCase = true)
        }) { "${desiredStatus?.title} does not support ${item.type}" }
        val currentStatus = findItem(item.id, item.type)?.listKeys.orEmpty()
            .firstNotNullOfOrNull(::simklLibraryStatusDefinition)
        if (desiredStatus == currentStatus) return null

        val snapshot = simklSyncRepository.state.value.snapshot
        val media = snapshot.mediaReference(
            trackingSettingsRepositoryRef.value,
            contentId = item.id,
            contentType = item.type,
            title = item.name,
            releaseInfo = item.releaseInfo,
            posterUrl = item.poster,
        )
        val result = when {
            desiredStatus != null -> simklMutationRepository.moveToList(
                profileId = profileId,
                items = listOf(media),
                destination = desiredStatus.trackingStatus,
            )

            currentStatus != null -> {
                require(
                    snapshot.membershipRemovalConfirmation(trackingSettingsRepositoryRef.value, item.id) == null ||
                        destructiveRemovalConfirmed,
                ) {
                    "Removing this item from Simkl would also clear watched history or a rating"
                }
                simklMutationRepository.removeFromList(profileId = profileId, items = listOf(media))
            }

            else -> return null
        }
        check(result.isComplete) {
            "Simkl could not match ${result.notFoundCount} of ${result.attemptedCount} library items"
        }
        val resolution = desiredStatus?.let { requested ->
            result.resolvedListStatuses
                .singleOrNull()
                ?.let(::simklLibraryStatusDefinition)
                ?.let { resolved ->
                    TrackingMembershipResolution(
                        providerId = TrackingProviderId.SIMKL,
                        requestedListKey = requested.key,
                        resolvedListKey = resolved.key,
                    )
                }
        }
        return resolution
    }

    fun membershipRemovalConfirmation(
        item: LibraryItem,
        desiredMembership: Map<String, Boolean>,
    ): TrackingMembershipRemovalConfirmation? {
        ensureLoaded()
        val removesStatus = simklLibraryStatusDefinitions.none { definition ->
            desiredMembership[definition.key] == true
        } && findItem(item.id, item.type)?.listKeys.orEmpty().any { key ->
            simklLibraryStatusDefinition(key) != null
        }
        if (!removesStatus) return null
        return simklSyncRepository.state.value.snapshot.membershipRemovalConfirmation(trackingSettingsRepositoryRef.value, item.id)
    }

    private fun publish(syncState: SimklSyncUiState) {
        synchronized(publicationLock) {
            if (syncState === publishedSyncState || syncState !== simklSyncRepository.state.value) return
            val projection = projectionCache.get(syncState)
            _uiState.value = SimklLibraryUiState(
                items = projection.items,
                sections = projection.sections,
                isLoading = syncState.isLoading,
                hasLoaded = syncState.hasLoaded,
                errorMessage = syncState.errorMessage,
            )
            publishedSyncState = syncState
        }
    }

    private fun findItem(contentId: String, contentType: String?): LibraryItem? =
        uiState.value.items.firstOrNull { item ->
            item.id.equals(contentId, ignoreCase = true) &&
                (contentType == null || item.type.equals(contentType, ignoreCase = true))
        }
}

class SimklTrackingLibraryProviderWorkflow(
    private val messages: Messages,
    private val trackingSettingsRepositoryRef: Lazy<TrackingSettingsRepositoryWorkflow>,
    simklLibraryRepositoryRef: Lazy<SimklLibraryRepositoryWorkflow>,
    simklSyncRepositoryRef: Lazy<SimklSyncRepositoryWorkflow>,
) : TrackingLibraryProvider {
    private val simklLibraryRepository by simklLibraryRepositoryRef
    private val simklSyncRepository by simklSyncRepositoryRef

    override val providerId: TrackingProviderId = TrackingProviderId.SIMKL
    override val changes: Flow<Unit> = simklLibraryRepository.uiState.map { Unit }
    override val connectionRefreshIntent: TrackingRefreshIntent = simklConnectionRefreshIntent

    override fun ensureLoaded() = simklLibraryRepository.ensureLoaded()

    override fun onProfileChanged() = simklLibraryRepository.ensureLoaded()

    override suspend fun refresh(intent: TrackingRefreshIntent) =
        simklLibraryRepository.refresh(intent)

    override fun snapshot(): TrackingLibrarySnapshot {
        val state = simklLibraryRepository.uiState.value
        return TrackingLibrarySnapshot(
            items = state.items,
            sections = state.sections,
            tabs = simklLibraryStatusDefinitions.map { definition ->
                TrackingLibraryTab(
                    key = definition.key,
                    title = definition.localizedTitle(messages),
                    providerId = TrackingProviderId.SIMKL,
                    kind = if (definition.status == SimklListStatus.PLAN_TO_WATCH) {
                        TrackingLibraryTabKind.WATCHLIST
                    } else {
                        TrackingLibraryTabKind.STATUS
                    },
                    selectionGroup = SIMKL_STATUS_SELECTION_GROUP,
                    supportedContentTypes = definition.supportedContentTypes,
                    isMembershipDestination = definition.isMembershipDestination,
                )
            },
            hasLoaded = state.hasLoaded,
            isLoading = state.isLoading,
            errorMessage = state.errorMessage,
        )
    }

    override fun contains(contentId: String, contentType: String?): Boolean =
        simklLibraryRepository.isTracked(contentId, contentType)

    override fun membershipLookup(): LibraryMembershipLookup =
        simklSyncRepository.state.value.snapshot.libraryMembershipLookup(trackingSettingsRepositoryRef.value)

    override fun find(contentId: String): LibraryItem? =
        simklLibraryRepository.uiState.value.items.firstOrNull { item ->
            item.id.equals(contentId, ignoreCase = true)
        }

    override suspend fun membership(item: LibraryItem): Map<String, Boolean> =
        simklLibraryRepository.statusMembership(item.id, item.type)

    override fun toggledDefaultMembership(
        currentMembership: Map<String, Boolean>,
    ): Map<String, Boolean> = currentMembership.mapValues { false }.toMutableMap().apply {
        if (currentMembership.values.none { isSelected -> isSelected }) {
            this[simklLibraryStatusDefinitions.single { definition ->
                definition.status == SimklListStatus.PLAN_TO_WATCH
            }.key] = true
        }
    }

    override fun membershipRemovalConfirmation(
        item: LibraryItem,
        desiredMembership: Map<String, Boolean>,
    ): TrackingMembershipRemovalConfirmation? =
        simklLibraryRepository.membershipRemovalConfirmation(item, desiredMembership)

    override suspend fun applyMembership(
        profileId: Int,
        item: LibraryItem,
        desiredMembership: Map<String, Boolean>,
        destructiveRemovalConfirmed: Boolean,
    ): TrackingMembershipResolution? =
        simklLibraryRepository.applyStatusMembership(
            profileId = profileId,
            item = item,
            desiredMembership = desiredMembership,
            destructiveRemovalConfirmed = destructiveRemovalConfirmed,
        )
}

fun SimklSyncSnapshot.membershipRemovalConfirmation(
    trackingSettingsRepository: TrackingSettingsRepositoryWorkflow,
    contentId: String,
): TrackingMembershipRemovalConfirmation? =
    entries.firstOrNull { entry -> entry.media?.canonicalContentId(trackingSettingsRepository).equals(contentId, ignoreCase = true) }
        ?.takeUnless { entry ->
            entry.status == SimklListStatus.PLAN_TO_WATCH &&
                entry.lastWatchedAt == null &&
                entry.userRating == null &&
                entry.seasons.none { season -> season.episodes.any { episode -> episode.watchedAt != null } }
        }
        ?.let {
            TrackingMembershipRemovalConfirmation(
                providerId = TrackingProviderId.SIMKL,
                impacts = setOf(
                    TrackingMembershipRemovalImpact.WATCHED_HISTORY,
                    TrackingMembershipRemovalImpact.RATING,
                ),
            )
        }
