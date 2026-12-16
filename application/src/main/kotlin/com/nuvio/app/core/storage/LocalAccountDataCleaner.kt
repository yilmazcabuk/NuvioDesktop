package com.nuvio.app.core.storage

import com.nuvio.app.core.build.AppFeaturePolicy
import com.nuvio.app.core.sync.ProfileSettingsSyncWorkflow
import com.nuvio.app.core.sync.SyncManagerWorkflow
import com.nuvio.app.core.ui.CardDepthStyleRepositoryWorkflow
import com.nuvio.app.core.ui.PosterCardStyleRepositoryWorkflow
import com.nuvio.app.features.addons.AddonRepositoryWorkflow
import com.nuvio.app.features.calendar.CalendarRepositoryWorkflow
import com.nuvio.app.features.catalog.CatalogRepositoryWorkflow
import com.nuvio.app.features.collection.CollectionMobileSettingsRepositoryWorkflow
import com.nuvio.app.features.collection.CollectionRepositoryWorkflow
import com.nuvio.app.features.details.MetaDetailsRepositoryWorkflow
import com.nuvio.app.features.details.MetaScreenSettingsRepositoryWorkflow
import com.nuvio.app.features.home.HomeCatalogSettingsRepositoryWorkflow
import com.nuvio.app.features.home.HomeRepositoryWorkflow
import com.nuvio.app.features.library.LibraryDisplaySettingsRepositoryWorkflow
import com.nuvio.app.features.library.LibraryRepositoryWorkflow
import com.nuvio.app.features.membership.MemberAccessRepositoryWorkflow
import com.nuvio.app.features.notifications.EpisodeReleaseNotificationsRepositoryWorkflow
import com.nuvio.app.features.p2p.P2pSettingsRepositoryWorkflow
import com.nuvio.app.features.player.PlayerLaunchStore
import com.nuvio.app.features.player.PlayerSettingsRepositoryWorkflow
import com.nuvio.app.features.player.SubtitleRepositoryWorkflow
import com.nuvio.app.features.plugins.PluginRepositoryWorkflow
import com.nuvio.app.features.profiles.MAX_PROFILES
import com.nuvio.app.features.profiles.ProfileRepositoryWorkflow
import com.nuvio.app.features.search.SearchRepositoryWorkflow
import com.nuvio.app.features.servers.ServerRepositoryWorkflow
import com.nuvio.app.features.settings.ThemeSettingsRepositoryWorkflow
import com.nuvio.app.features.shuffle.EpisodeShuffleRepositoryWorkflow
import com.nuvio.app.features.streams.StreamBadgeSettingsRepositoryWorkflow
import com.nuvio.app.features.streams.StreamContextStore
import com.nuvio.app.features.streams.StreamLaunchStore
import com.nuvio.app.features.streams.StreamsRepositoryWorkflow
import com.nuvio.app.features.tracking.TrackingProviders
import com.nuvio.app.features.tracking.TrackingSettingsRepositoryWorkflow
import com.nuvio.app.features.usenet.UsenetRepositoryWorkflow
import com.nuvio.app.features.watched.WatchedRepositoryWorkflow
import com.nuvio.app.features.watchprogress.ContinueWatchingEnrichmentCacheWorkflow
import com.nuvio.app.features.watchprogress.ContinueWatchingPreferencesRepositoryWorkflow
import com.nuvio.app.features.watchprogress.WatchProgressRepositoryWorkflow
import com.nuvio.app.features.watchprogress.WatchProgressSourceCoordinatorWorkflow

class LocalAccountDataCleanerWorkflow(
    private val playerLaunchStoreRef: Lazy<PlayerLaunchStore>,
    private val streamContextStoreRef: Lazy<StreamContextStore>,
    private val streamLaunchStoreRef: Lazy<StreamLaunchStore>,
    private val trackingProviders: TrackingProviders,
    private val registerProviders: () -> Unit,
    addonRepositoryRef: Lazy<AddonRepositoryWorkflow>,
    calendarRepositoryRef: Lazy<CalendarRepositoryWorkflow>,
    cardDepthStyleRepositoryRef: Lazy<CardDepthStyleRepositoryWorkflow>,
    catalogRepositoryRef: Lazy<CatalogRepositoryWorkflow>,
    collectionMobileSettingsRepositoryRef: Lazy<CollectionMobileSettingsRepositoryWorkflow>,
    collectionRepositoryRef: Lazy<CollectionRepositoryWorkflow>,
    continueWatchingEnrichmentCacheRef: Lazy<ContinueWatchingEnrichmentCacheWorkflow>,
    continueWatchingPreferencesRepositoryRef: Lazy<ContinueWatchingPreferencesRepositoryWorkflow>,
    episodeReleaseNotificationsRepositoryRef: Lazy<EpisodeReleaseNotificationsRepositoryWorkflow>,
    episodeShuffleRepositoryRef: Lazy<EpisodeShuffleRepositoryWorkflow>,
    homeCatalogSettingsRepositoryRef: Lazy<HomeCatalogSettingsRepositoryWorkflow>,
    homeRepositoryRef: Lazy<HomeRepositoryWorkflow>,
    libraryDisplaySettingsRepositoryRef: Lazy<LibraryDisplaySettingsRepositoryWorkflow>,
    libraryRepositoryRef: Lazy<LibraryRepositoryWorkflow>,
    memberAccessRepositoryRef: Lazy<MemberAccessRepositoryWorkflow>,
    metaDetailsRepositoryRef: Lazy<MetaDetailsRepositoryWorkflow>,
    metaScreenSettingsRepositoryRef: Lazy<MetaScreenSettingsRepositoryWorkflow>,
    p2pSettingsRepositoryRef: Lazy<P2pSettingsRepositoryWorkflow>,
    platformLocalAccountDataCleanerRef: Lazy<PlatformLocalAccountDataCleanerWorkflow>,
    playerSettingsRepositoryRef: Lazy<PlayerSettingsRepositoryWorkflow>,
    pluginRepositoryRef: Lazy<PluginRepositoryWorkflow>,
    posterCardStyleRepositoryRef: Lazy<PosterCardStyleRepositoryWorkflow>,
    profileRepositoryRef: Lazy<ProfileRepositoryWorkflow>,
    profileSettingsSyncRef: Lazy<ProfileSettingsSyncWorkflow>,
    searchRepositoryRef: Lazy<SearchRepositoryWorkflow>,
    serverRepositoryRef: Lazy<ServerRepositoryWorkflow>,
    streamBadgeSettingsRepositoryRef: Lazy<StreamBadgeSettingsRepositoryWorkflow>,
    streamsRepositoryRef: Lazy<StreamsRepositoryWorkflow>,
    subtitleRepositoryRef: Lazy<SubtitleRepositoryWorkflow>,
    syncManagerRef: Lazy<SyncManagerWorkflow>,
    themeSettingsRepositoryRef: Lazy<ThemeSettingsRepositoryWorkflow>,
    trackingSettingsRepositoryRef: Lazy<TrackingSettingsRepositoryWorkflow>,
    usenetRepositoryRef: Lazy<UsenetRepositoryWorkflow>,
    watchProgressRepositoryRef: Lazy<WatchProgressRepositoryWorkflow>,
    watchProgressSourceCoordinatorRef: Lazy<WatchProgressSourceCoordinatorWorkflow>,
    watchedRepositoryRef: Lazy<WatchedRepositoryWorkflow>,
) {
    private val addonRepository by addonRepositoryRef
    private val calendarRepository by calendarRepositoryRef
    private val cardDepthStyleRepository by cardDepthStyleRepositoryRef
    private val catalogRepository by catalogRepositoryRef
    private val collectionMobileSettingsRepository by collectionMobileSettingsRepositoryRef
    private val collectionRepository by collectionRepositoryRef
    private val continueWatchingEnrichmentCache by continueWatchingEnrichmentCacheRef
    private val continueWatchingPreferencesRepository by continueWatchingPreferencesRepositoryRef
    private val episodeReleaseNotificationsRepository by episodeReleaseNotificationsRepositoryRef
    private val episodeShuffleRepository by episodeShuffleRepositoryRef
    private val homeCatalogSettingsRepository by homeCatalogSettingsRepositoryRef
    private val homeRepository by homeRepositoryRef
    private val libraryDisplaySettingsRepository by libraryDisplaySettingsRepositoryRef
    private val libraryRepository by libraryRepositoryRef
    private val memberAccessRepository by memberAccessRepositoryRef
    private val metaDetailsRepository by metaDetailsRepositoryRef
    private val metaScreenSettingsRepository by metaScreenSettingsRepositoryRef
    private val p2pSettingsRepository by p2pSettingsRepositoryRef
    private val platformLocalAccountDataCleaner by platformLocalAccountDataCleanerRef
    private val playerSettingsRepository by playerSettingsRepositoryRef
    private val pluginRepository by pluginRepositoryRef
    private val posterCardStyleRepository by posterCardStyleRepositoryRef
    private val profileRepository by profileRepositoryRef
    private val profileSettingsSync by profileSettingsSyncRef
    private val searchRepository by searchRepositoryRef
    private val serverRepository by serverRepositoryRef
    private val streamBadgeSettingsRepository by streamBadgeSettingsRepositoryRef
    private val streamsRepository by streamsRepositoryRef
    private val subtitleRepository by subtitleRepositoryRef
    private val syncManager by syncManagerRef
    private val themeSettingsRepository by themeSettingsRepositoryRef
    private val trackingSettingsRepository by trackingSettingsRepositoryRef
    private val usenetRepository by usenetRepositoryRef
    private val watchProgressRepository by watchProgressRepositoryRef
    private val watchProgressSourceCoordinator by watchProgressSourceCoordinatorRef
    private val watchedRepository by watchedRepositoryRef

    fun wipe() {
        registerProviders()
        trackingProviders.removeStoredProfiles(1..MAX_PROFILES)
        syncManager.cancelAccountSync()
        watchProgressSourceCoordinator.clearLocalState()
        profileSettingsSync.clearAccountState()
        continueWatchingEnrichmentCache.clearLocalState()
        watchProgressRepository.clearLocalState()
        watchedRepository.clearLocalState()
        libraryRepository.runAccountStorageWipe {
            wipePlatformStorage()
        }

        profileRepository.clearInMemory()
        memberAccessRepository.clearLocalState()
        addonRepository.clearLocalState()
        serverRepository.clearLocalState()
        if (AppFeaturePolicy.pluginsEnabled) {
            pluginRepository.clearLocalState()
        }
        homeRepository.clear()
        homeCatalogSettingsRepository.clearLocalState()
        metaScreenSettingsRepository.clearLocalState()
        episodeShuffleRepository.clearLocalState()
        libraryRepository.clearLocalState()
        libraryDisplaySettingsRepository.clearLocalState()
        continueWatchingPreferencesRepository.clearLocalState()
        episodeReleaseNotificationsRepository.clearLocalState()
        calendarRepository.clearLocalState()
        collectionMobileSettingsRepository.clearLocalState()
        collectionRepository.clearLocalState()
        themeSettingsRepository.clearLocalState()
        posterCardStyleRepository.clearLocalState()
        cardDepthStyleRepository.clearLocalState()
        trackingProviders.clearLocalState()
        trackingSettingsRepository.clearLocalState()
        playerSettingsRepository.clearLocalState()
        streamBadgeSettingsRepository.clearLocalState()
        p2pSettingsRepository.clearLocalState()
        usenetRepository.clearLocalState()
        catalogRepository.clear()
        streamsRepository.clear()
        metaDetailsRepository.clear()
        searchRepository.reset()
        subtitleRepository.clear()
        playerLaunchStoreRef.value.clear()
        streamLaunchStoreRef.value.clear()
        streamContextStoreRef.value.clear()
    }

    internal fun wipePlatformStorage(wipeStorage: () -> Unit = platformLocalAccountDataCleaner::wipe) {
        try {
            wipeStorage()
        } finally {
            continueWatchingEnrichmentCache.clearLocalState()
        }
    }
}
