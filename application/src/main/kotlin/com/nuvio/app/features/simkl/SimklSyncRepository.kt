package com.nuvio.app.features.simkl

import co.touchlab.kermit.Logger
import com.nuvio.app.features.profiles.ProfileRepositoryWorkflow
import com.nuvio.app.features.tracking.TrackingMediaReference
import com.nuvio.app.features.tracking.TrackingProfileStore
import com.nuvio.app.features.tracking.TrackingProviderId
import com.nuvio.app.features.tracking.TrackingProviders
import com.nuvio.app.features.tracking.TrackingRefreshIntent
import com.nuvio.app.features.tracking.TrackingSettingsRepositoryWorkflow
import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class SimklSyncRepositoryWorkflow(
    private val simklApiRef: Lazy<SimklApiWorkflow>,
    private val simklWatchDiagnosticsRef: Lazy<SimklWatchDiagnostics>,
    private val trackingSettingsRepositoryRef: Lazy<TrackingSettingsRepositoryWorkflow>,
    private val trackingProviders: TrackingProviders,
    profileRepositoryRef: Lazy<ProfileRepositoryWorkflow>,
    simklAuthRepositoryRef: Lazy<SimklAuthRepositoryWorkflow>,
    private val simklSyncStorage: SimklSyncStore,
) : TrackingProfileStore {
    private val profileRepository by profileRepositoryRef
    private val simklAuthRepository by simklAuthRepositoryRef

    override val providerId: TrackingProviderId = TrackingProviderId.SIMKL

    private val log = Logger.withTag("SimklSync")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val refreshGate = SimklRefreshGate()
    private val snapshotMutex = Mutex()
    private val refreshRequestSequence = atomic(0L)
    private val engine = SimklSyncEngine(
        lazy { trackingSettingsRepositoryRef.value },
        remote = SimklApiSyncRemote(lazy { simklApiRef.value }),
        nowEpochMs = SimklPlatformClock::nowEpochMs,
    )

    private val _state = MutableStateFlow(SimklSyncUiState())
    val state: StateFlow<SimklSyncUiState> = _state.asStateFlow()

    private var hasLoaded = false
    private var profileGeneration = 0L

    init {
        trackingProviders.registerProfileStore(this)
    }

    fun ensureLoaded() {
        if (hasLoaded) return
        hasLoaded = true
        val snapshot = simklSyncStorage.loadPayload()
            ?.trim()
            ?.takeIf(String::isNotEmpty)
            ?.let { payload ->
                runCatching { json.decodeFromString<SimklSyncSnapshot>(payload) }
                    .onFailure { error -> log.w { "Failed to parse Simkl sync snapshot: ${error.message}" } }
                    .getOrNull()
            }
            ?: SimklSyncSnapshot()
        _state.value = SimklSyncUiState(snapshot = snapshot, hasLoaded = true)
        simklWatchDiagnosticsRef.value.logSnapshot(stage = "cache-load", snapshot = snapshot)
    }

    fun refreshAsync(intent: TrackingRefreshIntent) {
        refreshAsync(intent, SimklRefreshOrigin.UNKNOWN)
    }

    internal fun refreshAsync(
        intent: TrackingRefreshIntent,
        origin: SimklRefreshOrigin,
    ) {
        scope.launch { refresh(intent, origin) }
    }

    suspend fun refresh(intent: TrackingRefreshIntent): Boolean =
        refresh(intent, SimklRefreshOrigin.MANUAL_SYNC)

    internal suspend fun refresh(
        intent: TrackingRefreshIntent,
        origin: SimklRefreshOrigin,
    ): Boolean {
        ensureLoaded()
        val requestId = refreshRequestSequence.incrementAndGet()
        val requestedGeneration = profileGeneration
        val requestedProfileId = profileRepository.activeProfileId
        val before = _state.value
        simklWatchDiagnosticsRef.value.logRefreshRequest(
            requestId = requestId,
            origin = origin,
            intent = intent,
            profileId = requestedProfileId,
            profileGeneration = requestedGeneration,
            authenticated = simklAuthRepository.isAuthenticated.value,
            snapshot = before.snapshot,
            errorMessage = before.errorMessage,
        )
        val outcome = refreshGate.runIfNeeded(
            profileGeneration = requestedGeneration,
            shouldRun = {
                val current = _state.value
                val authenticated = simklAuthRepository.isAuthenticated.value
                val nowEpochMs = SimklPlatformClock.nowEpochMs()
                val eligible = requestedGeneration == profileGeneration &&
                    authenticated &&
                    shouldRunSimklRefresh(
                        intent = intent,
                        lastCheckedAtEpochMs = current.snapshot.lastCheckedAtEpochMs,
                        nowEpochMs = nowEpochMs,
                        hasError = current.errorMessage != null,
                    )
                simklWatchDiagnosticsRef.value.logRefreshDecision(
                    requestId = requestId,
                    origin = origin,
                    intent = intent,
                    nowEpochMs = nowEpochMs,
                    lastCheckedAtEpochMs = current.snapshot.lastCheckedAtEpochMs,
                    authenticated = authenticated,
                    hasError = current.errorMessage != null,
                    eligible = eligible,
                )
                eligible
            },
        ) {
            refreshSnapshot(requestedGeneration)
        }
        simklWatchDiagnosticsRef.value.logRefreshCompletion(
            requestId = requestId,
            origin = origin,
            intent = intent,
            outcome = outcome,
            before = before,
            after = _state.value,
        )
        val completed = _state.value
        return requestedGeneration == profileGeneration &&
            requestedProfileId == profileRepository.activeProfileId &&
            simklAuthRepository.isAuthenticated.value &&
            completed.hasLoaded &&
            completed.errorMessage == null
    }

    private suspend fun refreshSnapshot(generation: Long) = snapshotMutex.withLock {
        val profileId = profileRepository.activeProfileId
        val previous = _state.value
        _state.value = previous.copy(isLoading = true, errorMessage = null)

        val result = try {
            engine.synchronize(previous.snapshot)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            log.w { "Simkl sync failed: ${error.message}" }
            if (generation == profileGeneration && profileId == profileRepository.activeProfileId) {
                _state.value = previous.copy(
                    isLoading = false,
                    hasLoaded = true,
                    errorMessage = error.message ?: "Unable to sync Simkl",
                )
            }
            return@withLock
        }

        if (generation != profileGeneration || profileId != profileRepository.activeProfileId) {
            return@withLock
        }
        simklAuthRepository.synchronizeUserSettings(result.activities?.settings?.all)
        if (generation != profileGeneration || profileId != profileRepository.activeProfileId) {
            return@withLock
        }
        simklSyncStorage.savePayload(json.encodeToString(result))
        _state.value = SimklSyncUiState(
            snapshot = result,
            hasLoaded = true,
        )
        simklWatchDiagnosticsRef.value.logSnapshot(stage = "network-commit", snapshot = result)
    }

    internal suspend fun commitPlaybackRemoval(sessionIds: Set<Long>) {
        if (sessionIds.isEmpty()) return
        ensureLoaded()
        snapshotMutex.withLock {
            val current = _state.value
            val updatedPlayback = current.snapshot.playback.filterNot { session -> session.id in sessionIds }
            if (updatedPlayback.size == current.snapshot.playback.size) return@withLock
            val updatedSnapshot = current.snapshot.copy(playback = updatedPlayback)
            simklSyncStorage.savePayload(json.encodeToString(updatedSnapshot))
            _state.value = current.copy(snapshot = updatedSnapshot)
            simklWatchDiagnosticsRef.value.logSnapshot(stage = "playback-removal", snapshot = updatedSnapshot)
        }
    }

    internal suspend fun commitScrobble(result: SimklScrobbleResult) {
        ensureLoaded()
        val generation = profileGeneration
        val profileId = profileRepository.activeProfileId
        snapshotMutex.withLock {
            if (generation != profileGeneration || profileId != profileRepository.activeProfileId) {
                return@withLock
            }
            val current = _state.value
            val snapshot = current.snapshot.applyScrobbleResult(
                trackingSettingsRepositoryRef.value,
                result = result,
                committedAtEpochMs = SimklPlatformClock.nowEpochMs(),
            )
            if (snapshot == current.snapshot) return@withLock
            simklSyncStorage.savePayload(json.encodeToString(snapshot))
            if (generation == profileGeneration && profileId == profileRepository.activeProfileId) {
                _state.value = current.copy(snapshot = snapshot)
                simklWatchDiagnosticsRef.value.logSnapshot(stage = "scrobble-commit", snapshot = snapshot)
            }
        }
    }

    internal suspend fun commitMutation(receipt: SimklMutationReceipt) {
        ensureLoaded()
        val generation = profileGeneration
        val profileId = profileRepository.activeProfileId
        snapshotMutex.withLock {
            if (generation != profileGeneration || profileId != profileRepository.activeProfileId) {
                return@withLock
            }
            val current = _state.value
            val snapshot = current.snapshot.applyMutationReceipt(
                trackingSettingsRepositoryRef.value,
                receipt = receipt,
                committedAtEpochMs = SimklPlatformClock.nowEpochMs(),
            )
            if (snapshot == current.snapshot) return@withLock
            simklSyncStorage.savePayload(json.encodeToString(snapshot))
            if (generation == profileGeneration && profileId == profileRepository.activeProfileId) {
                _state.value = current.copy(snapshot = snapshot)
                simklWatchDiagnosticsRef.value.logSnapshot(stage = "mutation-commit", snapshot = snapshot)
            }
        }
    }

    internal suspend fun commitRating(media: TrackingMediaReference, rating: Int?) {
        ensureLoaded()
        val generation = profileGeneration
        val profileId = profileRepository.activeProfileId
        val ratedAt = SimklPlatformClock.nowEpochMs().epochMsToUtcIso()
        val committed = snapshotMutex.withLock {
            if (generation != profileGeneration || profileId != profileRepository.activeProfileId) {
                return@withLock true
            }
            val current = _state.value
            val snapshot = current.snapshot.withRating(trackingSettingsRepositoryRef.value, media, rating, ratedAt) ?: return@withLock false
            simklSyncStorage.savePayload(json.encodeToString(snapshot))
            _state.value = current.copy(snapshot = snapshot)
            true
        }
        if (!committed) refreshAsync(TrackingRefreshIntent.INVALIDATED, SimklRefreshOrigin.MUTATION)
    }

    override fun onProfileChanged() {
        profileGeneration += 1L
        hasLoaded = false
        _state.value = SimklSyncUiState()
        ensureLoaded()
    }

    override fun clearLocalState() {
        profileGeneration += 1L
        hasLoaded = false
        _state.value = SimklSyncUiState()
        simklSyncStorage.savePayload("")
    }

    /**
     * Bumps the projection version to force downstream collectors (CW, library, watched badges)
     * to recompute their projections without re-fetching from the network.
     * Call this when a setting that affects projection output changes (e.g. anime ID preference).
     */
    fun invalidateProjections() {
        val current = _state.value
        _state.value = current.copy(projectionVersion = current.projectionVersion + 1L)
    }

    override fun removeStoredProfile(profileId: Int) {
        simklSyncStorage.removeProfile(profileId)
    }
}
