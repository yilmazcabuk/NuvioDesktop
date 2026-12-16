package com.nuvio.app.features.profiles

import com.nuvio.app.core.sync.ProfileSettingsSyncWorkflow
import com.nuvio.app.features.addons.AddonRepositoryWorkflow
import com.nuvio.app.features.addons.enabledAddons
import com.nuvio.app.features.collection.CollectionRepositoryWorkflow
import com.nuvio.app.features.collection.CollectionSyncServiceWorkflow
import com.nuvio.app.features.downloads.DownloadsRepositoryWorkflow
import com.nuvio.app.features.home.HomeCatalogSettingsRepositoryWorkflow
import com.nuvio.app.features.library.LibraryRepositoryWorkflow
import com.nuvio.app.features.notifications.EpisodeReleaseNotificationsRepositoryWorkflow
import com.nuvio.app.features.p2p.P2pSettingsRepositoryWorkflow
import com.nuvio.app.features.player.PlayerSettingsRepositoryWorkflow
import com.nuvio.app.features.profiles.ProfileRepositoryWorkflow
import com.nuvio.app.features.trakt.TraktAuthRepositoryWorkflow
import com.nuvio.app.features.trakt.TraktSettingsRepositoryWorkflow
import com.nuvio.app.features.watched.WatchedRepositoryWorkflow
import com.nuvio.app.features.watchprogress.ContinueWatchingEnrichmentCacheWorkflow
import com.nuvio.app.features.watchprogress.ContinueWatchingPreferencesRepositoryWorkflow
import com.nuvio.app.features.watchprogress.WatchProgressRepositoryWorkflow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Loads the active profile before the home screen reads profile-scoped state. */
class ProfileStartupWorkflow(
    private val addonRepository: AddonRepositoryWorkflow,
    private val collectionRepository: CollectionRepositoryWorkflow,
    private val collectionSyncService: CollectionSyncServiceWorkflow,
    private val continueWatchingEnrichmentCache: ContinueWatchingEnrichmentCacheWorkflow,
    private val continueWatchingPreferencesRepository: ContinueWatchingPreferencesRepositoryWorkflow,
    private val downloadsRepository: DownloadsRepositoryWorkflow,
    private val episodeReleaseNotificationsRepository: EpisodeReleaseNotificationsRepositoryWorkflow,
    private val homeCatalogSettingsRepository: HomeCatalogSettingsRepositoryWorkflow,
    private val libraryRepository: LibraryRepositoryWorkflow,
    private val p2pSettingsRepository: P2pSettingsRepositoryWorkflow,
    private val playerSettingsRepository: PlayerSettingsRepositoryWorkflow,
    private val profileRepository: ProfileRepositoryWorkflow,
    private val profileSettingsSync: ProfileSettingsSyncWorkflow,
    private val traktAuthRepository: TraktAuthRepositoryWorkflow,
    private val traktSettingsRepository: TraktSettingsRepositoryWorkflow,
    private val watchProgressRepository: WatchProgressRepositoryWorkflow,
    private val watchedRepository: WatchedRepositoryWorkflow,
) {
    suspend fun warm() {
        withContext(Dispatchers.Default) {
            addonRepository.initialize()
            collectionRepository.initialize()
            val enabledAddons = addonRepository.uiState.value.addons.enabledAddons()
            continueWatchingPreferencesRepository.ensureLoaded()
            downloadsRepository.ensureLoaded()
            episodeReleaseNotificationsRepository.ensureLoaded()
            homeCatalogSettingsRepository.syncCatalogs(enabledAddons)
            libraryRepository.ensureLoaded()
            p2pSettingsRepository.ensureLoaded()
            playerSettingsRepository.ensureLoaded()
            traktAuthRepository.ensureLoaded()
            traktSettingsRepository.ensureLoaded()
            watchedRepository.ensureLoaded()
            watchProgressRepository.ensureLoaded()
            continueWatchingEnrichmentCache.warm(profileRepository.activeProfileId)
            collectionSyncService.startObserving()
            profileSettingsSync.startObserving()
        }
    }
}
