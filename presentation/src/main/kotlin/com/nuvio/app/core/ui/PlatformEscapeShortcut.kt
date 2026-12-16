package com.nuvio.app.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState

@Composable
internal fun PlatformEscapeShortcut(handler: () -> Unit) {
    val screenGraph = com.nuvio.app.LocalGraph.current
    val current = rememberUpdatedState(handler)
    DisposableEffect(Unit) {
        val bridged: () -> Unit = { current.value() }
        screenGraph.desktopEscapeShortcut.register(bridged)
        onDispose { screenGraph.desktopEscapeShortcut.unregister(bridged) }
    }
}
