package com.nuvio.app

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.nuvio.app.features.search.LocalSearchHistory
import com.nuvio.app.features.search.rememberSearchHistory
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.setSingletonImageLoaderFactory
import coil3.request.CachePolicy
import coil3.request.crossfade
import coil3.svg.SvgDecoder
import com.nuvio.app.controller.ControllerManager
import com.nuvio.app.controller.LocalIsControllerNavigationActive
import com.nuvio.app.core.poster.CustomPosterFallbackInterceptor
import com.nuvio.app.core.ui.LocalCardDepthStyleUiState
import com.nuvio.app.core.ui.LocalPosterCardStyleUiState
import com.nuvio.app.core.ui.NuvioTheme
import com.nuvio.app.core.ui.nuvioTrackFocusPresence
import com.nuvio.app.core.ui.PlatformKeyboardNavigationHost
import com.nuvio.app.core.ui.addPlatformDecoders
import com.nuvio.app.core.ui.configurePlatformImageLoader
import com.nuvio.app.core.ui.desktopUiScaleForWindow
import com.nuvio.app.core.ui.platformProvidesImageLoader
import com.nuvio.app.core.ui.rememberFocusBringIntoViewSpec
import com.nuvio.app.navigation.AppRoute
import com.nuvio.app.navigation.TabsRoute

fun disposeRoute(route: AppRoute) {
    disposeRouteResources(route)
}

@OptIn(ExperimentalCoilApi::class)
@Composable
fun App(
    graph: ApplicationGraph,
    images: ImageServices,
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
    CompositionLocalProvider(LocalGraph provides graph) {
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

internal val LocalGraph = androidx.compose.runtime.staticCompositionLocalOf { workflows }
