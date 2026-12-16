package com.nuvio.app.core.storage

import com.nuvio.app.controller.audio.ControllerSoundSettingsStore
import com.nuvio.app.core.auth.AuthStore
import com.nuvio.app.core.network.ServerConfigurationStore
import com.nuvio.app.core.poster.CustomPosterUrlStore
import com.nuvio.app.core.sync.SyncClientIdentityStore
import com.nuvio.app.core.ui.CardDepthStyleStore
import com.nuvio.app.core.ui.PosterCardStyleStore
import com.nuvio.app.features.addons.AddonStore
import com.nuvio.app.features.calendar.CalendarStore
import com.nuvio.app.features.collection.CollectionMobileSettingsStore
import com.nuvio.app.features.collection.CollectionStore
import com.nuvio.app.features.debrid.DebridSettingsStore
import com.nuvio.app.features.details.MetaScreenSettingsStore
import com.nuvio.app.features.details.SeasonViewModeStore
import com.nuvio.app.features.downloads.DownloadsStore
import com.nuvio.app.features.home.HomeCatalogSettingsStore
import com.nuvio.app.features.library.LibraryDisplaySettingsStore
import com.nuvio.app.features.library.LibraryStore
import com.nuvio.app.features.mdblist.MdbListSettingsStore
import com.nuvio.app.features.mdblist.ProfileSyncStore
import com.nuvio.app.features.membership.MemberAssetStore
import com.nuvio.app.features.notifications.EpisodeReleaseNotificationsStore
import com.nuvio.app.features.p2p.P2pSettingsStore
import com.nuvio.app.features.player.desktop.DesktopPlayerVolumeStore
import com.nuvio.app.features.player.desktop.DesktopWindowModeStore
import com.nuvio.app.features.player.PlayerSettingsStore
import com.nuvio.app.features.player.PlayerTrackPreferenceStore
import com.nuvio.app.features.profiles.AvatarStore
import com.nuvio.app.features.profiles.ProfilePinCacheStore
import com.nuvio.app.features.profiles.ProfileStore
import com.nuvio.app.features.search.DiscoverSelectionStore
import com.nuvio.app.features.servers.ServerStore
import com.nuvio.app.features.settings.DiscordRichPresenceStore
import com.nuvio.app.features.settings.SentrySettingsStore
import com.nuvio.app.features.settings.ThemeSettingsStore
import com.nuvio.app.features.shuffle.EpisodeShuffleStore
import com.nuvio.app.features.simkl.SimklSyncStore
import com.nuvio.app.features.streams.BingeGroupCacheStore
import com.nuvio.app.features.streams.StreamBadgeSettingsStore
import com.nuvio.app.features.streams.StreamLinkCacheStore
import com.nuvio.app.features.tmdb.TmdbSettingsStore
import com.nuvio.app.features.trakt.TraktAuthStore
import com.nuvio.app.features.trakt.TraktCommentsStore
import com.nuvio.app.features.trakt.TraktLibraryStore
import com.nuvio.app.features.trakt.TraktSettingsStore
import com.nuvio.app.features.watched.WatchedStore
import com.nuvio.app.features.watchprogress.ContinueWatchingEnrichmentStore
import com.nuvio.app.features.watchprogress.ContinueWatchingPreferencesStore
import com.nuvio.app.features.watchprogress.ResumePromptStore
import com.nuvio.app.features.watchprogress.WatchProgressStore

interface FeatureStores {
    val addonStore: AddonStore
    val authStore: AuthStore
    val avatarStore: AvatarStore
    val bingeGroupCacheStore: BingeGroupCacheStore
    val calendarStore: CalendarStore
    val cardDepthStyleStore: CardDepthStyleStore
    val collectionMobileSettingsStore: CollectionMobileSettingsStore
    val collectionStore: CollectionStore
    val continueWatchingEnrichmentStore: ContinueWatchingEnrichmentStore
    val continueWatchingPreferencesStore: ContinueWatchingPreferencesStore
    val controllerSoundSettingsStore: ControllerSoundSettingsStore
    val customPosterUrlStore: CustomPosterUrlStore
    val debridSettingsStore: DebridSettingsStore
    val desktopPlayerVolumeStore: DesktopPlayerVolumeStore
    val desktopWindowModeStore: DesktopWindowModeStore
    val discordRichPresenceStore: DiscordRichPresenceStore
    val discoverSelectionStore: DiscoverSelectionStore
    val downloadsStore: DownloadsStore
    val episodeReleaseNotificationsStore: EpisodeReleaseNotificationsStore
    val episodeShuffleStore: EpisodeShuffleStore
    val homeCatalogSettingsStore: HomeCatalogSettingsStore
    val libraryDisplaySettingsStore: LibraryDisplaySettingsStore
    val libraryStore: LibraryStore
    val mdbListSettingsStore: MdbListSettingsStore
    val memberAssetStore: MemberAssetStore
    val metaScreenSettingsStore: MetaScreenSettingsStore
    val p2pSettingsStore: P2pSettingsStore
    val platformMdbListSyncStore: ProfileSyncStore
    val playerSettingsStore: PlayerSettingsStore
    val playerTrackPreferenceStore: PlayerTrackPreferenceStore
    val posterCardStyleStore: PosterCardStyleStore
    val profilePinCacheStore: ProfilePinCacheStore
    val profileStore: ProfileStore
    val resumePromptStore: ResumePromptStore
    val seasonViewModeStore: SeasonViewModeStore
    val sentrySettingsStore: SentrySettingsStore
    val serverConfigurationStore: ServerConfigurationStore
    val serverStore: ServerStore
    val simklSyncStore: SimklSyncStore
    val streamBadgeSettingsStore: StreamBadgeSettingsStore
    val streamLinkCacheStore: StreamLinkCacheStore
    val syncClientIdentityStore: SyncClientIdentityStore
    val themeSettingsStore: ThemeSettingsStore
    val tmdbSettingsStore: TmdbSettingsStore
    val traktAuthStore: TraktAuthStore
    val traktCommentsStore: TraktCommentsStore
    val traktLibraryStore: TraktLibraryStore
    val traktSettingsStore: TraktSettingsStore
    val watchProgressStore: WatchProgressStore
    val watchedStore: WatchedStore
}
