package com.nuvio.app

import androidx.compose.runtime.getValue
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.setSingletonImageLoaderFactory
import coil3.request.CachePolicy
import coil3.request.crossfade
import coil3.svg.SvgDecoder
import com.nuvio.app.controller.ControllerManager
import com.nuvio.app.controller.DesktopControllerInput
import com.nuvio.app.controller.LocalIsControllerNavigationActive
import com.nuvio.app.controller.audio.DesktopControllerSound
import com.nuvio.app.core.diagnostics.SentryInitializer
import com.nuvio.app.core.poster.CustomPosterFallbackInterceptor
import com.nuvio.app.core.storage.DesktopJnaBootstrap
import com.nuvio.app.core.ui.LocalCardDepthStyleUiState
import com.nuvio.app.core.ui.LocalPosterCardStyleUiState
import com.nuvio.app.core.ui.NuvioTheme
import com.nuvio.app.core.ui.PlatformKeyboardNavigationHost
import com.nuvio.app.core.ui.addPlatformDecoders
import com.nuvio.app.core.ui.configurePlatformImageLoader
import com.nuvio.app.core.ui.desktopUiScaleForWindow
import com.nuvio.app.core.ui.nuvioTrackFocusPresence
import com.nuvio.app.core.ui.platformProvidesImageLoader
import com.nuvio.app.core.ui.rememberFocusBringIntoViewSpec
import com.nuvio.app.features.audiosync.LibmpvSpotReader
import com.nuvio.app.features.catalog.CatalogRepositoryWorkflow
import com.nuvio.app.features.collection.CollectionEditorRepositoryWorkflow
import com.nuvio.app.features.collection.FolderDetailRepositoryWorkflow
import com.nuvio.app.features.home.components.HomeHeroTrailerSources
import com.nuvio.app.features.player.ExternalPlayerPlatform
import com.nuvio.app.features.player.SubtitleFontStorage
import com.nuvio.app.features.player.SubtitleFonts
import com.nuvio.app.features.player.SubtitleForwarder
import com.nuvio.app.features.player.desktop.DesktopPlayerPictureInPicture
import com.nuvio.app.features.player.desktop.NativePlayerBridge
import com.nuvio.app.features.search.LocalSearchHistory
import com.nuvio.app.features.search.rememberSearchHistory
import com.nuvio.app.features.settings.SupportersContributorsRepository
import com.nuvio.app.features.streams.StreamsRepositoryWorkflow
import com.nuvio.app.features.watchprogress.ResumePromptRepositoryWorkflow
import com.nuvio.app.navigation.AppRoute
import com.nuvio.app.navigation.TabsRoute

fun disposeRoute(catalogRepository: CatalogRepositoryWorkflow, collectionEditorRepository: CollectionEditorRepositoryWorkflow, folderDetailRepository: FolderDetailRepositoryWorkflow, resumePromptRepository: ResumePromptRepositoryWorkflow, streamsRepository: StreamsRepositoryWorkflow, route: AppRoute) {
    disposeRouteResources(catalogRepository, collectionEditorRepository, folderDetailRepository, resumePromptRepository, streamsRepository, route)
}

@OptIn(ExperimentalCoilApi::class)
@Composable
fun App(
    graph: ApplicationGraph,
    images: ImageServices,
    desktopServices: DesktopServices,
    initialTab: AppScreenTab = AppScreenTab.Home,
    initialRoute: AppRoute = TabsRoute,
    useNativeNavigation: Boolean = false,
    ownsAppRuntime: Boolean = true,
    bypassAppGate: Boolean = false,
    onNavigate: ((AppRoute, launchSingleTop: Boolean) -> Unit)? = null,
    onGoBack: (() -> Unit)? = null,
    onReplace: ((AppRoute) -> Unit)? = null,
    onActivate: ((AppScreenTab) -> Unit)? = null,
    onAppReady: ((Boolean) -> Unit)? = null,
    appGateController: AppGateController? = null,
) {
    CompositionLocalProvider(LocalGraph provides graph, LocalDesktop provides desktopServices) {
        AppEnvironment(graph, images) {
            AppGate(
                initialTab = initialTab,
                initialRoute = initialRoute,
                useNativeNavigation = useNativeNavigation,
                ownsAppRuntime = ownsAppRuntime,
                bypassAppGate = bypassAppGate,
                renderMainContent = true,
                onNavigate = onNavigate,
                onGoBack = onGoBack,
                onReplace = onReplace,
                onActivate = onActivate,
                onAppReady = onAppReady,
                onMainContentMountChanged = null,
                onMainContentVisibleChanged = null,
                appGateController = appGateController,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AppEnvironment(graph: ApplicationGraph, images: ImageServices, content: @Composable () -> Unit) {
    if (!platformProvidesImageLoader) {
        setSingletonImageLoaderFactory { context ->
            ImageLoader.Builder(context)
                .crossfade(true)
                .diskCachePolicy(CachePolicy.ENABLED)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .components {
                    add(CustomPosterFallbackInterceptor())
                    images.interceptors.forEach { add(it) }
                    addPlatformDecoders(images.client)
                    add(SvgDecoder.Factory())
                    add(
                        coil3.network.ktor3.KtorNetworkFetcherFactory(
                            cacheStrategy = { coil3.network.cachecontrol.CacheControlCacheStrategy() },
                        ),
                    )
                }
                .configurePlatformImageLoader()
                .build()
        }
    }
    val selectedTheme by remember {
        graph.themeSettingsRepository.ensureLoaded()
        graph.themeSettingsRepository.selectedTheme
    }.collectAsStateWithLifecycle()
    val amoledEnabled by remember {
        graph.themeSettingsRepository.amoledEnabled
    }.collectAsStateWithLifecycle()

    val customThemeColors by graph.themeSettingsRepository.customThemeColors.collectAsStateWithLifecycle()
    val posterCardStyleUiState by remember {
        graph.posterCardStyleRepository.ensureLoaded()
        graph.posterCardStyleRepository.uiState
    }.collectAsState()
    val cardDepthStyleUiState by remember {
        graph.cardDepthStyleRepository.ensureLoaded()
        graph.cardDepthStyleRepository.uiState
    }.collectAsState()
    val isControllerNavigationActive by ControllerManager.isNavigationActive.collectAsState()

    BoxWithConstraints(modifier = Modifier.fillMaxSize().nuvioTrackFocusPresence()) {
        NuvioTheme(
            appTheme = selectedTheme,
            amoled = amoledEnabled,
            customThemeColors = customThemeColors,
            desktopUiScale = desktopUiScaleForWindow(maxWidth.value, maxHeight.value),
        ) {
            CompositionLocalProvider(
                LocalImages provides images,
                LocalSearchHistory provides rememberSearchHistory(),
                LocalPosterCardStyleUiState provides posterCardStyleUiState,
                LocalCardDepthStyleUiState provides cardDepthStyleUiState,
                LocalIsControllerNavigationActive provides isControllerNavigationActive,
                LocalBringIntoViewSpec provides rememberFocusBringIntoViewSpec(),
            ) {
                PlatformKeyboardNavigationHost()
                content()
            }
        }
    }
}

class ImageServices(
    val client: coil3.network.NetworkClient,
    val interceptors: List<coil3.intercept.Interceptor>,
) {
    internal val badges = com.nuvio.app.features.streams.BadgeImageLoader(client)
}

internal val LocalImages = androidx.compose.runtime.staticCompositionLocalOf<ImageServices> { error("Image services missing") }

internal val LocalGraph = androidx.compose.runtime.staticCompositionLocalOf<ApplicationGraph> { error("ApplicationGraph must be supplied by the window") }

class DesktopServices(private val graph: ApplicationGraph) {
    internal val trailerApi = lazy { com.nuvio.app.features.trailer.desktop.LibMpv.load(nativePlayerBridge, graph.ports.trailers) }
    internal val player by lazy { PlayerServices(this, graph) }

    internal val desktopControllerInput: DesktopControllerInput by lazy {
        DesktopControllerInput(controllerInput = graph.controllerInput)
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
        NativePlayerBridge(resourceCache = graph.ports.cache)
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
        DesktopControllerSound(controllerSoundSettingsRef = lazy { graph.controllerSoundSettings })
    }
}

internal class PlayerServices(private val desktop: DesktopServices, private val graph: ApplicationGraph) {
    val addonEventDispatcher get() = graph.addonEventDispatcher
    val addonHttp get() = graph.addonHttp
    val addonRepository get() = graph.addonRepository
    val autoSyncPreferencesRepository get() = graph.autoSyncPreferencesRepository
    val debridSettingsRepository get() = graph.debridSettingsRepository
    val desktopPlayerPictureInPicture get() = desktop.desktopPlayerPictureInPicture
    val subtitleFonts get() = desktop.subtitleFonts
    val directDebridPlaybackResolver get() = graph.directDebridPlaybackResolver
    val downloadSubtitles get() = graph.downloadSubtitles
    val downloadsRepository get() = graph.downloadsRepository
    val metaDetailsRepository get() = graph.metaDetailsRepository
    val networkStatusRepository get() = graph.networkStatusRepository
    val p2pSettingsRepository get() = graph.p2pSettingsRepository
    val partyChat get() = graph.partyChat
    val partyRepository get() = graph.partyRepository
    val playerSettingsRepository get() = graph.playerSettingsRepository
    val playerStreamsRepository get() = graph.playerStreamsRepository
    val messages get() = graph.ports.messages
    val streamingEngine get() = graph.ports.streamingEngine
    val subtitleCache get() = graph.ports.subtitleCache
    val serverConfigurationRepository get() = graph.serverConfigurationRepository
    val serverPlayback get() = graph.serverPlayback
    val serverStreams get() = graph.serverStreams
    val skipIntroRepository get() = graph.skipIntroRepository
    val playerTrackPreferenceStore get() = graph.stores.playerTrackPreferenceStore
    val streamAutoPlaySelector get() = graph.streamAutoPlaySelector
    val streamLinkCacheRepository get() = graph.streamLinkCacheRepository
    val subtitleRepository get() = graph.subtitleRepository
    val tmdbService get() = graph.tmdbService
    val trackingScrobbleCoordinator get() = graph.trackingScrobbleCoordinator
    val usenetPlayback get() = graph.usenetPlayback
    val usenetRepository get() = graph.usenetRepository
    val watchProgressRepository get() = graph.watchProgressRepository
    val watchingState get() = graph.watchingState
    val youtubeResolver get() = graph.youtubeResolver
}

internal val LocalDesktop = androidx.compose.runtime.staticCompositionLocalOf<DesktopServices> {
    error("DesktopServices must be supplied by the window")
}
