package com.nuvio.app.core.storage

import com.nuvio.app.controller.audio.WindowsControllerSoundSettingsStore
import com.nuvio.app.core.auth.WindowsAuthStore
import com.nuvio.app.core.network.WindowsServerConfigurationStore
import com.nuvio.app.core.poster.WindowsCustomPosterUrlStore
import com.nuvio.app.core.sync.WindowsSyncClientIdentityStore
import com.nuvio.app.core.ui.WindowsCardDepthStyleStore
import com.nuvio.app.core.ui.WindowsPosterCardStyleStore
import com.nuvio.app.features.addons.WindowsAddonStore
import com.nuvio.app.features.calendar.WindowsCalendarStore
import com.nuvio.app.features.collection.WindowsCollectionMobileSettingsStore
import com.nuvio.app.features.collection.WindowsCollectionStore
import com.nuvio.app.features.debrid.WindowsDebridSettingsStore
import com.nuvio.app.features.details.WindowsMetaScreenSettingsStore
import com.nuvio.app.features.details.WindowsSeasonViewModeStore
import com.nuvio.app.features.downloads.WindowsDownloadsStore
import com.nuvio.app.features.home.WindowsHomeCatalogSettingsStore
import com.nuvio.app.features.library.WindowsLibraryDisplaySettingsStore
import com.nuvio.app.features.library.WindowsLibraryStore
import com.nuvio.app.features.mdblist.WindowsMdbListSettingsStore
import com.nuvio.app.features.mdblist.WindowsMdbListSyncStorage
import com.nuvio.app.features.membership.WindowsMemberAssetStore
import com.nuvio.app.features.notifications.WindowsEpisodeReleaseNotificationsStore
import com.nuvio.app.features.p2p.WindowsP2pSettingsStore
import com.nuvio.app.features.player.desktop.WindowsDesktopPlayerVolumeStore
import com.nuvio.app.features.player.desktop.WindowsDesktopWindowModeStore
import com.nuvio.app.features.player.WindowsPlayerSettingsStore
import com.nuvio.app.features.player.WindowsPlayerTrackPreferenceStore
import com.nuvio.app.features.profiles.WindowsAvatarStore
import com.nuvio.app.features.profiles.WindowsProfilePinCacheStore
import com.nuvio.app.features.profiles.WindowsProfileStore
import com.nuvio.app.features.search.WindowsDiscoverSelectionStore
import com.nuvio.app.features.servers.WindowsServerStore
import com.nuvio.app.features.settings.WindowsDiscordRichPresenceStore
import com.nuvio.app.features.settings.WindowsSentrySettingsStore
import com.nuvio.app.features.settings.WindowsThemeSettingsStore
import com.nuvio.app.features.shuffle.WindowsEpisodeShuffleStore
import com.nuvio.app.features.simkl.WindowsSimklSyncStore
import com.nuvio.app.features.streams.WindowsBingeGroupCacheStore
import com.nuvio.app.features.streams.WindowsStreamBadgeSettingsStore
import com.nuvio.app.features.streams.WindowsStreamLinkCacheStore
import com.nuvio.app.features.tmdb.WindowsTmdbSettingsStore
import com.nuvio.app.features.trakt.WindowsTraktAuthStore
import com.nuvio.app.features.trakt.WindowsTraktCommentsStore
import com.nuvio.app.features.trakt.WindowsTraktLibraryStore
import com.nuvio.app.features.trakt.WindowsTraktSettingsStore
import com.nuvio.app.features.watched.WindowsWatchedStore
import com.nuvio.app.features.watchprogress.WindowsContinueWatchingEnrichmentStore
import com.nuvio.app.features.watchprogress.WindowsContinueWatchingPreferencesStore
import com.nuvio.app.features.watchprogress.WindowsResumePromptStore
import com.nuvio.app.features.watchprogress.WindowsWatchProgressStore

class WindowsStores(private val storage: Storage, private val profileKeys: ProfileKeys) : FeatureStores {
    override val addonStore by lazy { WindowsAddonStore(storage) }
    override val authStore by lazy { WindowsAuthStore(storage) }
    override val avatarStore by lazy { WindowsAvatarStore(storage) }
    override val bingeGroupCacheStore by lazy { WindowsBingeGroupCacheStore(storage, profileKeys) }
    override val calendarStore by lazy { WindowsCalendarStore(storage, profileKeys) }
    override val cardDepthStyleStore by lazy { WindowsCardDepthStyleStore(storage, profileKeys) }
    override val collectionMobileSettingsStore by lazy { WindowsCollectionMobileSettingsStore(storage, profileKeys) }
    override val collectionStore by lazy { WindowsCollectionStore(storage, profileKeys) }
    override val continueWatchingEnrichmentStore by lazy { WindowsContinueWatchingEnrichmentStore(storage, profileKeys) }
    override val continueWatchingPreferencesStore by lazy { WindowsContinueWatchingPreferencesStore(storage, profileKeys) }
    override val controllerSoundSettingsStore by lazy { WindowsControllerSoundSettingsStore(storage) }
    override val customPosterUrlStore by lazy { WindowsCustomPosterUrlStore(storage, profileKeys) }
    override val debridSettingsStore by lazy { WindowsDebridSettingsStore(storage, profileKeys) }
    override val desktopPlayerVolumeStore by lazy { WindowsDesktopPlayerVolumeStore(storage) }
    override val desktopWindowModeStore by lazy { WindowsDesktopWindowModeStore(storage) }
    override val discordRichPresenceStore by lazy { WindowsDiscordRichPresenceStore(storage) }
    override val discoverSelectionStore by lazy { WindowsDiscoverSelectionStore(storage, profileKeys) }
    override val downloadsStore by lazy { WindowsDownloadsStore(storage, profileKeys) }
    override val episodeReleaseNotificationsStore by lazy { WindowsEpisodeReleaseNotificationsStore(storage, profileKeys) }
    override val episodeShuffleStore by lazy { WindowsEpisodeShuffleStore(storage) }
    override val homeCatalogSettingsStore by lazy { WindowsHomeCatalogSettingsStore(storage, profileKeys) }
    override val libraryDisplaySettingsStore by lazy { WindowsLibraryDisplaySettingsStore(storage, profileKeys) }
    override val libraryStore by lazy { WindowsLibraryStore(storage) }
    override val mdbListSettingsStore by lazy { WindowsMdbListSettingsStore(storage, profileKeys) }
    override val memberAssetStore by lazy { WindowsMemberAssetStore(storage) }
    override val metaScreenSettingsStore by lazy { WindowsMetaScreenSettingsStore(storage, profileKeys) }
    override val p2pSettingsStore by lazy { WindowsP2pSettingsStore(storage, profileKeys) }
    override val platformMdbListSyncStore by lazy { WindowsMdbListSyncStorage(storage) }
    override val playerSettingsStore by lazy { WindowsPlayerSettingsStore(storage, profileKeys) }
    override val playerTrackPreferenceStore by lazy { WindowsPlayerTrackPreferenceStore(storage, profileKeys) }
    override val posterCardStyleStore by lazy { WindowsPosterCardStyleStore(storage, profileKeys) }
    override val profilePinCacheStore by lazy { WindowsProfilePinCacheStore(storage) }
    override val profileStore by lazy { WindowsProfileStore(storage) }
    override val resumePromptStore by lazy { WindowsResumePromptStore(storage) }
    override val seasonViewModeStore by lazy { WindowsSeasonViewModeStore(storage, profileKeys) }
    override val sentrySettingsStore by lazy { WindowsSentrySettingsStore(storage) }
    override val serverConfigurationStore by lazy { WindowsServerConfigurationStore(storage) }
    override val serverStore by lazy { WindowsServerStore(storage) }
    override val simklSyncStore by lazy { WindowsSimklSyncStore(storage, profileKeys) }
    override val streamBadgeSettingsStore by lazy { WindowsStreamBadgeSettingsStore(storage, profileKeys) }
    override val streamLinkCacheStore by lazy { WindowsStreamLinkCacheStore(storage, profileKeys) }
    override val syncClientIdentityStore by lazy { WindowsSyncClientIdentityStore(storage) }
    override val themeSettingsStore by lazy { WindowsThemeSettingsStore(storage, profileKeys) }
    override val tmdbSettingsStore by lazy { WindowsTmdbSettingsStore(storage, profileKeys) }
    override val traktAuthStore by lazy { WindowsTraktAuthStore(storage) }
    override val traktCommentsStore by lazy { WindowsTraktCommentsStore(storage, profileKeys) }
    override val traktLibraryStore by lazy { WindowsTraktLibraryStore(storage, profileKeys) }
    override val traktSettingsStore by lazy { WindowsTraktSettingsStore(storage, profileKeys) }
    override val watchProgressStore by lazy { WindowsWatchProgressStore(storage) }
    override val watchedStore by lazy { WindowsWatchedStore(storage) }
}
