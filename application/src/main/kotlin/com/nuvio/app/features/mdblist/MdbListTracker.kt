package com.nuvio.app.features.mdblist

import com.nuvio.app.core.build.AppVersionConfig
import com.nuvio.app.features.addons.AddonHttp
import com.nuvio.app.features.profiles.ProfileRepositoryWorkflow
import com.nuvio.app.features.tracking.TrackingAuthProvider
import com.nuvio.app.features.tracking.TrackingCapability
import com.nuvio.app.features.tracking.TrackingProviderDescriptor
import com.nuvio.app.features.tracking.TrackingProviderId
import com.nuvio.app.features.tracking.TrackingProviders
import com.nuvio.app.features.tracking.TrackingSettingsRepositoryWorkflow
import com.nuvio.app.features.trakt.TraktEpisodeMappingServiceWorkflow
import com.nuvio.app.text.Messages
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MdbListTrackerWorkflow(
    private val addonHttp: AddonHttp,
    private val messages: Messages,
    private val tmdbMdbListEpisodesRef: Lazy<TmdbMdbListEpisodesWorkflow>,
    private val trackingSettingsRepositoryRef: Lazy<TrackingSettingsRepositoryWorkflow>,
    private val traktEpisodeMappingServiceRef: Lazy<TraktEpisodeMappingServiceWorkflow>,
    private val trackingProviders: TrackingProviders,
    private val platformMdbListSyncStorage: ProfileSyncStore,
    profileRepositoryRef: Lazy<ProfileRepositoryWorkflow>,
    private val mdbListPersistence: MdbListAuthPersistence,
    private val createHttpEngine: (MdbListConfiguration) -> MdbListHttpEngine,
) : TrackingAuthProvider {
    private val profileRepository by profileRepositoryRef

    private val coroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val activeProfile = MutableStateFlow(profileRepository.activeProfileId)
    val store = MdbListAuthStore(mdbListPersistence, activeProfile.value)
    private val configuration = MdbListConfiguration(MdbListConfig.CLIENT_ID, AppVersionConfig.VERSION_NAME)
    private val http = MdbListHttpClient(createHttpEngine(configuration))
    val auth = MdbListAuthRepository(http, configuration, store)
    internal val api = MdbListApiClient(http, auth, store)
    internal val ratings = MdbListRatingsClient(addonHttp, api, store)
    val sync = MdbListSyncRepository(lazy { trackingSettingsRepositoryRef.value }, platformMdbListSyncStorage, store, api, activeProfile, coroutineScope)
    val library = MdbListLibraryService(messages, api, sync, store, activeProfile, coroutineScope)
    private val history = MdbListHistoryService(api, sync)
    private val scrobble = MdbListScrobbleService(api, sync)
    private val episodeMappings = MdbListEpisodeMappingService(lazy { tmdbMdbListEpisodesRef.value }, lazy { traktEpisodeMappingServiceRef.value }, coroutineScope)
    val account = MdbListAccountController(auth, store, coroutineScope, { api.refreshUser(it) })
    private val authenticated = MutableStateFlow(store.state.value.isAuthenticated)
    override val isAuthenticated = authenticated.asStateFlow()
    override val accountGeneration: Long get() = store.scope().generation
    override val descriptor = TrackingProviderDescriptor(
        TrackingProviderId.MDBLIST, "MDBList", setOf(
            TrackingCapability.AUTHENTICATION, TrackingCapability.WATCHED_READ, TrackingCapability.WATCHED_WRITE,
            TrackingCapability.PROGRESS_READ, TrackingCapability.PROGRESS_WRITE, TrackingCapability.SCROBBLE,
            TrackingCapability.LIBRARY_READ, TrackingCapability.LIBRARY_WRITE, TrackingCapability.RATINGS,
        )
    )
    val writes = MdbListTrackingWrites(sync, history, scrobble, episodeMappings)
    val progressProvider = MdbListTrackingProgressProvider(messages, sync, scrobble, episodeMappings, store, activeProfile, ::ensureLoaded)
    val watchedProvider = MdbListWatchedSyncAdapter(sync, history, episodeMappings, store, activeProfile)
    val libraryProvider = MdbListTrackingLibraryProvider(library, sync, ::ensureLoaded)
    val ratingProvider = MdbListUserRatings(api, sync)

    init {
        coroutineScope.launch {
            store.state.collectLatest { state ->
                authenticated.value = state.scope.profileId == activeProfile.value && state.isAuthenticated
            }
        }
    }

    fun register() {
        if (trackingProviders.authProvider(providerId) === this) return
        trackingProviders.register(this)
        trackingProviders.registerHistoryWriter(writes)
        trackingProviders.registerScrobbler(writes)
        trackingProviders.registerProgressProvider(progressProvider)
        trackingProviders.registerWatchedProvider(watchedProvider)
        trackingProviders.registerLibraryProvider(libraryProvider)
        trackingProviders.registerRatingProvider(ratingProvider)
    }

    override fun ensureLoaded() {
        if (activeProfile.value != profileRepository.activeProfileId) onProfileChanged()
        authenticated.value = store.state.value.isAuthenticated
    }

    override fun onProfileChanged() {
        account.stopPolling()
        // Profiles can use different addons, which number episodes their own way.
        episodeMappings.clear()
        activeProfile.value = profileRepository.activeProfileId
        store.selectProfile(activeProfile.value)
        authenticated.value = store.state.value.isAuthenticated
    }

    override fun clearLocalState() {
        account.stopPolling()
        store.clearAllProfiles()
        platformMdbListSyncStorage.clearAll()
        authenticated.value = false
    }

    override fun removeStoredProfile(profileId: Int) {
        store.removeProfile(profileId)
        val scope = store.scope()
        coroutineScope.launch {
            platformMdbListSyncStorage.remove(profileId) { store.checkScope(scope) }
        }
    }
}
