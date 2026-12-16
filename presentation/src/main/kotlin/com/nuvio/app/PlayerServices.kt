package com.nuvio.app

import com.nuvio.app.core.network.NetworkStatusRepositoryWorkflow
import com.nuvio.app.core.network.ServerConfigurationRepositoryWorkflow
import com.nuvio.app.core.ui.AppPresenceState
import com.nuvio.app.core.ui.NuvioToastController
import com.nuvio.app.features.addons.AddonEventDispatcherWorkflow
import com.nuvio.app.features.addons.AddonHttp
import com.nuvio.app.features.addons.AddonRepositoryWorkflow
import com.nuvio.app.features.autosync.AutoSyncPreferencesRepositoryWorkflow
import com.nuvio.app.features.autosync.AutoSyncSyncedSubtitle
import com.nuvio.app.features.debrid.DebridSettingsRepositoryWorkflow
import com.nuvio.app.features.debrid.DirectDebridPlaybackResolverWorkflow
import com.nuvio.app.features.details.MetaDetailsRepositoryWorkflow
import com.nuvio.app.features.downloads.DownloadSubtitlesWorkflow
import com.nuvio.app.features.downloads.DownloadsRepositoryWorkflow
import com.nuvio.app.features.p2p.P2pSettingsRepositoryWorkflow
import com.nuvio.app.features.p2p.StreamingEngine
import com.nuvio.app.features.party.PartyChatWorkflow
import com.nuvio.app.features.party.PartyRepositoryWorkflow
import com.nuvio.app.features.player.ExternalSubtitleCache
import com.nuvio.app.features.player.PlayerLaunchStore
import com.nuvio.app.features.player.PlayerSettingsRepositoryWorkflow
import com.nuvio.app.features.player.PlayerStreamsRepositoryWorkflow
import com.nuvio.app.features.player.PlayerTrackPreferenceStore
import com.nuvio.app.features.player.SubtitleFonts
import com.nuvio.app.features.player.SubtitleRepositoryWorkflow
import com.nuvio.app.features.player.desktop.DesktopPlayerPictureInPicture
import com.nuvio.app.features.player.skip.SkipIntroRepositoryWorkflow
import com.nuvio.app.features.servers.ServerPlaybackWorkflow
import com.nuvio.app.features.servers.ServerStreamsWorkflow
import com.nuvio.app.features.streams.StreamAutoPlaySelectorWorkflow
import com.nuvio.app.features.streams.StreamLinkCacheRepositoryWorkflow
import com.nuvio.app.features.streams.YouTubeStreamResolver
import com.nuvio.app.features.tmdb.TmdbServiceWorkflow
import com.nuvio.app.features.tracking.TrackingScrobbleCoordinatorWorkflow
import com.nuvio.app.features.usenet.UsenetPlaybackWorkflow
import com.nuvio.app.features.usenet.UsenetRepositoryWorkflow
import com.nuvio.app.features.watching.application.WatchingStateWorkflow
import com.nuvio.app.features.watchprogress.WatchProgressRepositoryWorkflow
import com.nuvio.app.text.Messages

/** Only the player runtime owns this set of inputs. Lazy providers keep playback startup demand-driven. */
internal class PlayerServices(
    addonEventDispatcherRef: Lazy<AddonEventDispatcherWorkflow>,
    addonHttpRef: Lazy<AddonHttp>,
    addonRepositoryRef: Lazy<AddonRepositoryWorkflow>,
    appPresenceStateRef: Lazy<AppPresenceState>,
    autoSyncPreferencesRepositoryRef: Lazy<AutoSyncPreferencesRepositoryWorkflow>,
    autoSyncSyncedSubtitleRef: Lazy<AutoSyncSyncedSubtitle>,
    debridSettingsRepositoryRef: Lazy<DebridSettingsRepositoryWorkflow>,
    desktopPlayerPictureInPictureRef: Lazy<DesktopPlayerPictureInPicture>,
    directDebridPlaybackResolverRef: Lazy<DirectDebridPlaybackResolverWorkflow>,
    downloadSubtitlesRef: Lazy<DownloadSubtitlesWorkflow>,
    downloadsRepositoryRef: Lazy<DownloadsRepositoryWorkflow>,
    messagesRef: Lazy<Messages>,
    metaDetailsRepositoryRef: Lazy<MetaDetailsRepositoryWorkflow>,
    networkStatusRepositoryRef: Lazy<NetworkStatusRepositoryWorkflow>,
    nuvioToastControllerRef: Lazy<NuvioToastController>,
    p2pSettingsRepositoryRef: Lazy<P2pSettingsRepositoryWorkflow>,
    partyChatRef: Lazy<PartyChatWorkflow>,
    partyRepositoryRef: Lazy<PartyRepositoryWorkflow>,
    playerLaunchStoreRef: Lazy<PlayerLaunchStore>,
    playerSettingsRepositoryRef: Lazy<PlayerSettingsRepositoryWorkflow>,
    playerStreamsRepositoryRef: Lazy<PlayerStreamsRepositoryWorkflow>,
    playerTrackPreferenceStoreRef: Lazy<PlayerTrackPreferenceStore>,
    serverConfigurationRepositoryRef: Lazy<ServerConfigurationRepositoryWorkflow>,
    serverPlaybackRef: Lazy<ServerPlaybackWorkflow>,
    serverStreamsRef: Lazy<ServerStreamsWorkflow>,
    skipIntroRepositoryRef: Lazy<SkipIntroRepositoryWorkflow>,
    streamAutoPlaySelectorRef: Lazy<StreamAutoPlaySelectorWorkflow>,
    streamLinkCacheRepositoryRef: Lazy<StreamLinkCacheRepositoryWorkflow>,
    streamingEngineRef: Lazy<StreamingEngine>,
    subtitleCacheRef: Lazy<ExternalSubtitleCache>,
    subtitleFontsRef: Lazy<SubtitleFonts>,
    subtitleRepositoryRef: Lazy<SubtitleRepositoryWorkflow>,
    tmdbServiceRef: Lazy<TmdbServiceWorkflow>,
    trackingScrobbleCoordinatorRef: Lazy<TrackingScrobbleCoordinatorWorkflow>,
    usenetPlaybackRef: Lazy<UsenetPlaybackWorkflow>,
    usenetRepositoryRef: Lazy<UsenetRepositoryWorkflow>,
    watchProgressRepositoryRef: Lazy<WatchProgressRepositoryWorkflow>,
    watchingStateRef: Lazy<WatchingStateWorkflow>,
    youtubeResolverRef: Lazy<YouTubeStreamResolver>,
) {
    val addonEventDispatcher by addonEventDispatcherRef
    val addonHttp by addonHttpRef
    val addonRepository by addonRepositoryRef
    val appPresenceState by appPresenceStateRef
    val autoSyncPreferencesRepository by autoSyncPreferencesRepositoryRef
    val autoSyncSyncedSubtitle by autoSyncSyncedSubtitleRef
    val debridSettingsRepository by debridSettingsRepositoryRef
    val desktopPlayerPictureInPicture by desktopPlayerPictureInPictureRef
    val directDebridPlaybackResolver by directDebridPlaybackResolverRef
    val downloadSubtitles by downloadSubtitlesRef
    val downloadsRepository by downloadsRepositoryRef
    val messages by messagesRef
    val metaDetailsRepository by metaDetailsRepositoryRef
    val networkStatusRepository by networkStatusRepositoryRef
    val nuvioToastController by nuvioToastControllerRef
    val p2pSettingsRepository by p2pSettingsRepositoryRef
    val partyChat by partyChatRef
    val partyRepository by partyRepositoryRef
    val playerLaunchStore by playerLaunchStoreRef
    val playerSettingsRepository by playerSettingsRepositoryRef
    val playerStreamsRepository by playerStreamsRepositoryRef
    val playerTrackPreferenceStore by playerTrackPreferenceStoreRef
    val serverConfigurationRepository by serverConfigurationRepositoryRef
    val serverPlayback by serverPlaybackRef
    val serverStreams by serverStreamsRef
    val skipIntroRepository by skipIntroRepositoryRef
    val streamAutoPlaySelector by streamAutoPlaySelectorRef
    val streamLinkCacheRepository by streamLinkCacheRepositoryRef
    val streamingEngine by streamingEngineRef
    val subtitleCache by subtitleCacheRef
    val subtitleFonts by subtitleFontsRef
    val subtitleRepository by subtitleRepositoryRef
    val tmdbService by tmdbServiceRef
    val trackingScrobbleCoordinator by trackingScrobbleCoordinatorRef
    val usenetPlayback by usenetPlaybackRef
    val usenetRepository by usenetRepositoryRef
    val watchProgressRepository by watchProgressRepositoryRef
    val watchingState by watchingStateRef
    val youtubeResolver by youtubeResolverRef
}
