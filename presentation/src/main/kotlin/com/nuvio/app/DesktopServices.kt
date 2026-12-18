package com.nuvio.app

import com.nuvio.app.controller.ControllerFocusEngine
import com.nuvio.app.controller.ControllerManager
import com.nuvio.app.controller.DesktopControllerInput
import com.nuvio.app.controller.audio.DesktopControllerSound
import com.nuvio.app.core.diagnostics.SentryInitializer
import com.nuvio.app.core.storage.DesktopJnaBootstrap
import com.nuvio.app.core.ui.ContentEntry
import com.nuvio.app.core.ui.FirstPosterEntry
import com.nuvio.app.core.ui.FocusPresence
import com.nuvio.app.core.ui.NavRailFocus
import com.nuvio.app.core.ui.PlatformTouchScrollState
import com.nuvio.app.core.ui.PosterZoomAnchorHolder
import com.nuvio.app.core.ui.PosterZoomOverlayCoordinator
import com.nuvio.app.core.ui.RailEntry
import com.nuvio.app.core.ui.TopBarFocus
import com.nuvio.app.core.ui.WindowFonts
import com.nuvio.app.features.audiosync.LibmpvSpotReader
import com.nuvio.app.features.autosync.AutoSyncSyncedSubtitle
import com.nuvio.app.features.home.components.HomeHeroTrailerSources
import com.nuvio.app.features.player.ExternalPlayerPlatform
import com.nuvio.app.features.player.SubtitleFontStorage
import com.nuvio.app.features.player.SubtitleFonts
import com.nuvio.app.features.player.SubtitleForwarder
import com.nuvio.app.features.player.desktop.DesktopAppFullscreen
import com.nuvio.app.features.player.desktop.DesktopPlayerPictureInPicture
import com.nuvio.app.features.player.desktop.NativePlayerBridge
import com.nuvio.app.features.player.desktop.WebviewImages
import com.nuvio.app.features.settings.MediaServerSelection
import com.nuvio.app.features.settings.SupportersContributorsRepository

class DesktopServices(private val graph: ApplicationGraph) {
    internal val windowFonts by lazy { WindowFonts(graph.ports.storage.rootDir.resolve("ui-fonts")) }

    internal val catalogLaunchStore: CatalogLaunchStore by lazy {
        CatalogLaunchStore()
    }

    val controllerFocusEngine: ControllerFocusEngine by lazy {
        ControllerFocusEngine(
            controllerSoundPlayerRef = lazy { graph.controllerSoundPlayer },
            controllerManagerRef = lazy { this.controllerManager },
            platformVirtualKeyboardRef = lazy { graph.platformVirtualKeyboard },
        )
    }

    val controllerManager: ControllerManager by lazy {
        ControllerManager(controllerFocusEngineRef = lazy { this.controllerFocusEngine })
    }

    internal val autoSyncSyncedSubtitle: AutoSyncSyncedSubtitle by lazy {
        AutoSyncSyncedSubtitle()
    }

    internal val mediaServerSelection: MediaServerSelection by lazy {
        MediaServerSelection()
    }

    internal val desktopAppFullscreen: DesktopAppFullscreen by lazy {
        DesktopAppFullscreen()
    }

    val webviewImages: WebviewImages by lazy {
        WebviewImages()
    }

    internal val focusPresence: FocusPresence by lazy {
        FocusPresence()
    }

    internal val navRailFocus: NavRailFocus by lazy {
        NavRailFocus()
    }

    internal val topBarFocus: TopBarFocus by lazy {
        TopBarFocus()
    }

    internal val contentEntry: ContentEntry by lazy {
        ContentEntry()
    }

    internal val firstPosterEntry: FirstPosterEntry by lazy {
        FirstPosterEntry()
    }

    internal val railEntry: RailEntry by lazy {
        RailEntry()
    }

    internal val platformTouchScrollState: PlatformTouchScrollState by lazy {
        PlatformTouchScrollState()
    }

    val posterZoomAnchorHolder: PosterZoomAnchorHolder by lazy {
        PosterZoomAnchorHolder(posterZoomOverlayCoordinatorRef = lazy { this.posterZoomOverlayCoordinator })
    }

    val posterZoomOverlayCoordinator: PosterZoomOverlayCoordinator by lazy {
        PosterZoomOverlayCoordinator()
    }

    internal val trailerApi = lazy { com.nuvio.app.features.trailer.desktop.LibMpv.load(nativePlayerBridge, graph.ports.trailers) }
    internal val player by lazy {
        PlayerServices(
            addonEventDispatcherRef = lazy { graph.addonEventDispatcher },
            addonHttpRef = lazy { graph.addonHttp },
            addonRepositoryRef = lazy { graph.addonRepository },
            appPresenceStateRef = lazy { graph.appPresenceState },
            autoSyncPreferencesRepositoryRef = lazy { graph.autoSyncPreferencesRepository },
            autoSyncSyncedSubtitleRef = lazy { this.autoSyncSyncedSubtitle },
            debridSettingsRepositoryRef = lazy { graph.debridSettingsRepository },
            desktopPlayerPictureInPictureRef = lazy { this.desktopPlayerPictureInPicture },
            directDebridPlaybackResolverRef = lazy { graph.directDebridPlaybackResolver },
            downloadSubtitlesRef = lazy { graph.downloadSubtitles },
            downloadsRepositoryRef = lazy { graph.downloadsRepository },
            messagesRef = lazy { graph.ports.messages },
            metaDetailsRepositoryRef = lazy { graph.metaDetailsRepository },
            networkStatusRepositoryRef = lazy { graph.networkStatusRepository },
            nuvioToastControllerRef = lazy { graph.nuvioToastController },
            p2pSettingsRepositoryRef = lazy { graph.p2pSettingsRepository },
            partyChatRef = lazy { graph.partyChat },
            partyRepositoryRef = lazy { graph.partyRepository },
            playerLaunchStoreRef = lazy { graph.playerLaunchStore },
            playerSettingsRepositoryRef = lazy { graph.playerSettingsRepository },
            playerStreamsRepositoryRef = lazy { graph.playerStreamsRepository },
            playerTrackPreferenceStoreRef = lazy { graph.stores.playerTrackPreferenceStore },
            serverConfigurationRepositoryRef = lazy { graph.serverConfigurationRepository },
            serverPlaybackRef = lazy { graph.serverPlayback },
            serverStreamsRef = lazy { graph.serverStreams },
            skipIntroRepositoryRef = lazy { graph.skipIntroRepository },
            streamAutoPlaySelectorRef = lazy { graph.streamAutoPlaySelector },
            streamLinkCacheRepositoryRef = lazy { graph.streamLinkCacheRepository },
            streamingEngineRef = lazy { graph.ports.streamingEngine },
            subtitleCacheRef = lazy { graph.ports.subtitleCache },
            subtitleFontsRef = lazy { this.subtitleFonts },
            subtitleRepositoryRef = lazy { graph.subtitleRepository },
            tmdbServiceRef = lazy { graph.tmdbService },
            trackingScrobbleCoordinatorRef = lazy { graph.trackingScrobbleCoordinator },
            usenetPlaybackRef = lazy { graph.usenetPlayback },
            usenetRepositoryRef = lazy { graph.usenetRepository },
            watchProgressRepositoryRef = lazy { graph.watchProgressRepository },
            watchingStateRef = lazy { graph.watchingState },
            youtubeResolverRef = lazy { graph.youtubeResolver },
        )
    }

    internal val desktopControllerInput: DesktopControllerInput by lazy {
        DesktopControllerInput(controllerManagerRef = lazy { this.controllerManager }, controllerInput = graph.controllerInput)
    }

    val libmpvSpotReader: LibmpvSpotReader by lazy {
        LibmpvSpotReader(
            nativePlayerBridgeRef = lazy { this.nativePlayerBridge },
            storage = graph.ports.storage,
        )
    }

    internal val subtitleFonts: SubtitleFonts by lazy {
        SubtitleFonts(subtitleFontStorageRef = lazy { this.subtitleFontStorage })
    }

    val subtitleForwarder: SubtitleForwarder by lazy {
        SubtitleForwarder(subtitleRepositoryRef = lazy { graph.subtitleRepository })
    }

    val externalPlayerPlatform: ExternalPlayerPlatform by lazy {
        ExternalPlayerPlatform(
            addonEventDispatcherRef = lazy { graph.addonEventDispatcher },
            profileRepositoryRef = lazy { graph.profileRepository },
            playerSettingsStore = graph.stores.playerSettingsStore,
            trackingScrobbleCoordinatorRef = lazy { graph.trackingScrobbleCoordinator },
            watchProgressRepositoryRef = lazy { graph.watchProgressRepository },
        )
    }

    internal val subtitleFontStorage: SubtitleFontStorage by lazy {
        SubtitleFontStorage(fontFiles = graph.ports.fontFiles)
    }

    internal val supportersContributorsRepository: SupportersContributorsRepository by lazy {
        SupportersContributorsRepository(addonHttp = graph.addonHttp)
    }

    internal val desktopPlayerPictureInPicture: DesktopPlayerPictureInPicture by lazy {
        DesktopPlayerPictureInPicture(
            appIconRepositoryRef = lazy { graph.appIconRepository },
            nativePlayerBridgeRef = lazy { this.nativePlayerBridge },
        )
    }

    val nativePlayerBridge: NativePlayerBridge by lazy {
        NativePlayerBridge(resourceCache = graph.ports.cache, fonts = windowFonts)
    }

    internal val homeHeroTrailerSources: HomeHeroTrailerSources by lazy {
        HomeHeroTrailerSources(
            metaDetailsRepositoryRef = lazy { graph.metaDetailsRepository },
            trailerPlaybackResolverRef = lazy { graph.trailerPlaybackResolver },
        )
    }

    val sentryInitializer: SentryInitializer by lazy {
        SentryInitializer(
            storage = graph.ports.storage,
            sentrySettingsRepositoryRef = lazy { graph.sentrySettingsRepository },
        )
    }

    val desktopJnaBootstrap: DesktopJnaBootstrap by lazy {
        DesktopJnaBootstrap(resourceCache = graph.ports.cache)
    }

    val desktopControllerSound: DesktopControllerSound by lazy {
        DesktopControllerSound(controllerSoundPlayerRef = lazy { graph.controllerSoundPlayer }, controllerSoundSettingsRef = lazy { graph.controllerSoundSettings })
    }
}

internal val LocalDesktop = androidx.compose.runtime.staticCompositionLocalOf<DesktopServices> {
    error("DesktopServices must be supplied by the window")
}
