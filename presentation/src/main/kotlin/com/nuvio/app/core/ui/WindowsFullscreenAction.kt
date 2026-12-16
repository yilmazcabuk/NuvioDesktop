package com.nuvio.app.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.nuvio.app.features.player.desktop.DesktopAppFullscreen
import com.nuvio.app.features.player.desktop.isDesktopAppFullscreen
import com.nuvio.app.features.player.desktop.toggleDesktopAppFullscreen

internal val isFullscreenActionSupported: Boolean = true

@Composable
internal fun isFullscreenActionActive(): Boolean {
    val screenDesktop = com.nuvio.app.LocalDesktop.current
    val version by screenDesktop.desktopAppFullscreen.changes.collectAsState()
    version
    return isDesktopAppFullscreen(screenDesktop.desktopAppFullscreen)
}

internal fun toggleFullscreenAction(desktopAppFullscreen: DesktopAppFullscreen) {
    toggleDesktopAppFullscreen(desktopAppFullscreen)
}
