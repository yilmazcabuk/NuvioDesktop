package com.nuvio.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingWindow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.nuvio.app.core.build.AppVersionConfig.PACKAGE_NAME
import com.nuvio.app.core.deeplink.AppDeepLinkRepository
import com.nuvio.app.core.deeplink.handleAppUrl
import com.nuvio.app.core.ui.NuvioTheme
import com.nuvio.app.core.ui.ProvideDesktopWindowInsets
import com.nuvio.app.core.ui.platformTouchScroll
import com.nuvio.app.features.player.InfusePlaybackCallbacks
import com.nuvio.app.features.player.PlatformPlayerSurface
import com.nuvio.app.features.player.desktop.DesktopAppFullscreenController
import com.nuvio.app.features.player.desktop.DesktopWindowGeometry
import com.nuvio.app.features.player.desktop.WindowsCaptionBackdrop
import com.nuvio.app.features.player.desktop.WindowsTitleBar
import com.nuvio.app.features.player.desktop.applyNativeDesktopWindowChrome
import com.nuvio.app.features.player.desktop.installDesktopAppFullscreenShortcuts
import com.nuvio.app.features.player.desktop.preloadNativePlayerBridgeAsync
import com.nuvio.app.features.player.desktop.registerDesktopAppFullscreenToggle
import com.nuvio.app.features.player.desktop.trackMaximizedBoundsForCurrentScreen
import com.nuvio.app.features.plugins.configureDesktopQuickJsLibrary
import com.nuvio.app.features.settings.LocalAppIconPreview
import com.nuvio.app.features.settings.WindowsAppShortcutIconUpdater
import com.nuvio.app.features.settings.applyDesktopRendererPreference
import com.nuvio.app.features.settings.transparentPreviewResource
import com.nuvio.app.features.settings.windowIcons
import com.nuvio.app.features.settings.windowsIconPreview
import com.nuvio.app.features.tracking.TrackingProviders
import java.awt.Color as AwtColor
import java.awt.Desktop
import javax.swing.JComponent
import org.jetbrains.compose.resources.painterResource

private val NuvioDesktopNativeBackground = AwtColor(0x0D, 0x0D, 0x0D)

@OptIn(ExperimentalComposeUiApi::class)
fun launchWindowsApplication(args: Array<String>, graph: ApplicationGraph, images: ImageServices, desktopServices: DesktopServices) {
    check(System.getProperty("os.name").startsWith("Windows")) { "Nuvio requires Windows." }
    applyDesktopRendererPreference(graph.desktopRendererSettings)
    desktopServices.sentryInitializer.start()
    desktopServices.desktopJnaBootstrap.configure()
    configureDesktopQuickJsLibrary(graph.ports.cache)
    installDesktopOpenUriHandler(graph.appDeepLinkRepository, graph.infuseCallbacks, graph::registerTrackingProviders, graph.trackingProviders)
    handleDesktopLaunchArgs(graph.appDeepLinkRepository, graph.infuseCallbacks, graph::registerTrackingProviders, graph.trackingProviders, args)
    preloadNativePlayerBridgeAsync(desktopServices.nativePlayerBridge)
    // Load cached profile data synchronously so the profile color is available
    // on the very first Compose frame.
    graph.profileRepository.loadCachedProfiles()
    graph.appIconRepository.ensureLoaded()
    graph.autoSyncPreferencesDesktop.initialize()
    graph.discordPresenceManager.start()

    application {
        val appIconState by graph.appIconRepository.state.collectAsState()
        val smokePlayerUrl = (
            System.getProperty("nuvio.desktop.smokePlayerUrl")
                ?: System.getenv("NUVIO_DESKTOP_SMOKE_PLAYER_URL")
            )
            ?.takeIf { it.isNotBlank() }
        val wasFullscreenOnLastExit = remember { graph.stores.desktopWindowModeStore.loadWasFullscreen() }
        val wasMaximizedOnLastExit = remember { graph.stores.desktopWindowModeStore.loadWasMaximized() }
        val savedGeometry = remember { graph.stores.desktopWindowModeStore.loadWindowedGeometry() }
        val windowedPlacement = if (wasMaximizedOnLastExit != false || savedGeometry == null) {
            WindowPlacement.Maximized
        } else {
            WindowPlacement.Floating
        }
        val windowState = rememberWindowState(
            width = savedGeometry?.width?.dp ?: 1280.dp,
            height = savedGeometry?.height?.dp ?: 820.dp,
            position = savedGeometry?.let { WindowPosition.Absolute(x = it.x.dp, y = it.y.dp) }
                ?: WindowPosition.PlatformDefault,
            // Windows fullscreen is emulated natively (see DesktopAppFullscreenController)
            // rather than driven by WindowPlacement, so it's restored separately below.
            placement = windowedPlacement,
        )
        val fullscreenController = remember { DesktopAppFullscreenController(lazy { desktopServices.nativePlayerBridge }) }
        val closeApplication = {
            graph.ports.streamingEngine.shutdown()
            graph.discordPresenceManager.shutdown()
            desktopServices.sentryInitializer.close()
            exitApplication()
        }

        SwingWindow(
            init = {},
            onCloseRequest = closeApplication,
            title = if (smokePlayerUrl == null) PACKAGE_NAME else "$PACKAGE_NAME Player Smoke",
            state = windowState,
            icon = remember(appIconState.selected) { windowsIconPreview(appIconState.selected) }
                ?: painterResource(appIconState.selected.transparentPreviewResource),
        ) {
            SideEffect {
                window.background = NuvioDesktopNativeBackground
                window.rootPane.background = NuvioDesktopNativeBackground
                window.contentPane.background = NuvioDesktopNativeBackground
                (window.contentPane as? JComponent)?.isOpaque = true
            }
            LaunchedEffect(window, appIconState.selected) {
                val images = appIconState.selected.windowIcons()
                if (images.isNotEmpty()) window.iconImages = images
                WindowsAppShortcutIconUpdater.refreshCachedIcon(appIconState.selected)
            }

            var captionHwnd by remember(window) { mutableStateOf<Long?>(null) }
            LaunchedEffect(window) {
                captionHwnd = applyNativeDesktopWindowChrome(desktopServices.nativePlayerBridge, window, extendTitleBar = smokePlayerUrl == null)
                installWindowsTouchScroll()
                // Windows fullscreen is emulated natively and isn't reflected by
                // WindowPlacement, so it must be re-applied once the window peer exists.
                fullscreenController.applyRestoredFullscreenState(window, windowState, wasFullscreenOnLastExit)
            }
            LaunchedEffect(windowState) {
                // Only persist geometry while windowed: fullscreen/native-Windows-fullscreen
                // coordinates aren't a meaningful "windowed position" to restore later.
                snapshotFlow {
                    if (windowState.isMinimized) null else Triple(windowState.placement, windowState.position, windowState.size)
                }.collect { geometry ->
                    val (placement, position, size) = geometry ?: return@collect
                    if (fullscreenController.isFullscreen(window)) return@collect
                        graph.stores.desktopWindowModeStore.saveWasMaximized(placement == WindowPlacement.Maximized)
                    if (placement == WindowPlacement.Floating && position.isSpecified) {
                        graph.stores.desktopWindowModeStore.saveWindowedGeometry(
                            DesktopWindowGeometry(
                                x = position.x.value,
                                y = position.y.value,
                                width = size.width.value,
                                height = size.height.value,
                            ),
                        )
                    }
                }
            }
            DisposableEffect(window, windowState) {
                val unregisterFullscreenToggle = registerDesktopAppFullscreenToggle(
                    desktopServices.desktopAppFullscreen,
                    handler = { targetWindow ->
                        if (targetWindow == null || targetWindow === window) {
                            fullscreenController.toggle(window, windowState)
                            graph.stores.desktopWindowModeStore.saveWasFullscreen(
                                fullscreenController.isFullscreen(window),
                            )
                        }
                    },
                    isFullscreen = { targetWindow ->
                        (targetWindow == null || targetWindow === window) &&
                            fullscreenController.isFullscreen(window)
                    },
                )
                val uninstallFullscreenShortcuts = installDesktopAppFullscreenShortcuts(desktopServices.desktopAppFullscreen, window)
                val untrackMaximizedBounds = window.trackMaximizedBoundsForCurrentScreen()
                onDispose {
                    fullscreenController.dispose(window)
                    uninstallFullscreenShortcuts()
                    untrackMaximizedBounds()
                    unregisterFullscreenToggle()
                }
            }

            WindowDependencies(graph, images, desktopServices) {
                if (smokePlayerUrl == null) {
                    ClickableHandCursor(window)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .platformTouchScroll(desktopServices.platformTouchScrollState),
                    ) {
                        val fullscreen = fullscreenController.isFullscreen(window)
                        val search = remember(window) { TitleBarSearch() }.takeIf { captionHwnd != null }
                        ProvideDesktopWindowInsets(
                            isFullscreen = fullscreen,
                            windowsTitleBar = captionHwnd != null,
                        ) {
                            CompositionLocalProvider(
                                LocalTitleBarSearch provides search,
                                LocalLaunchIcon provides appIconState.selected,
                                LocalAppIconPreview provides ::windowsIconPreview,
                            ) {
                                WindowsCaptionBackdrop(enabled = captionHwnd != null && !fullscreen) {
                                    MiddleClickAutoscroll { App() }
                                }
                            }
                        }
                        captionHwnd?.let { hwnd ->
                            if (!fullscreen) WindowsTitleBar(hwnd, windowState, search, closeApplication)
                        }
                    }
                } else {
                    // The player surface reads LocalNuvioPlatformDensity, which only
                    // NuvioTheme provides — the bare smoke harness must supply it too.
                    NuvioTheme {
                        PlatformPlayerSurface(
                            sourceUrl = smokePlayerUrl,
                            modifier = Modifier.fillMaxSize(),
                            onControllerReady = {},
                            onSnapshot = {},
                            onError = {},
                        )
                    }
                }
            }
        }
    }
}

private fun installDesktopOpenUriHandler(appDeepLinkRepository: AppDeepLinkRepository, infuseCallbacks: InfusePlaybackCallbacks, registerProviders: () -> Unit, trackingProviders: TrackingProviders) {
    if (!Desktop.isDesktopSupported()) return
    val desktop = runCatching { Desktop.getDesktop() }.getOrNull() ?: return
    if (!desktop.isSupported(Desktop.Action.APP_OPEN_URI)) return

    runCatching {
        desktop.setOpenURIHandler { event ->
            event.uri
                ?.toString()
                ?.trim()
                ?.takeIf(::isDesktopAppUrl)
                ?.let({ handleAppUrl(appDeepLinkRepository, infuseCallbacks, registerProviders, trackingProviders, it) })
        }
    }
}

private fun handleDesktopLaunchArgs(appDeepLinkRepository: AppDeepLinkRepository, infuseCallbacks: InfusePlaybackCallbacks, registerProviders: () -> Unit, trackingProviders: TrackingProviders, args: Array<String>) {
    args.asSequence()
        .map(String::trim)
        .filter(::isDesktopAppUrl)
        .forEach({ handleAppUrl(appDeepLinkRepository, infuseCallbacks, registerProviders, trackingProviders, it) })
}

private fun isDesktopAppUrl(value: String): Boolean =
    value.startsWith("nuvio://", ignoreCase = true) ||
        value.startsWith("stremio://", ignoreCase = true)
