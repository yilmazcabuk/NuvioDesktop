package com.nuvio.app.features.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.IntSize
import com.nuvio.app.features.player.desktop.DesktopPlayerPictureInPicture
import com.nuvio.app.features.player.desktop.NativePlayerBridge

@Composable
fun LockPlayerToLandscape() = Unit

@Composable
fun FullscreenPlayerDialog(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    content()
}

@Composable
fun HidePlayerSystemBars() = Unit

@Composable
fun EnterImmersivePlayerMode(keepScreenAwake: Boolean) {
    val screenDesktop = com.nuvio.app.LocalDesktop.current
    val keepAwakeController = remember { DesktopKeepAwakeController(lazy { screenDesktop.nativePlayerBridge }) }

    SideEffect {
        keepAwakeController.setEnabled(keepScreenAwake)
    }

    DisposableEffect(keepAwakeController) {
        onDispose {
            keepAwakeController.close()
        }
    }
}

@Composable
fun ManagePlayerPictureInPicture(
    isPlaying: Boolean,
    videoSize: IntSize,
) {
    val screenDesktop = com.nuvio.app.LocalDesktop.current
    SideEffect {
        screenDesktop.desktopPlayerPictureInPicture.update(isPlaying = isPlaying, videoSize = videoSize)
    }

    DisposableEffect(Unit) {
        onDispose {
            screenDesktop.desktopPlayerPictureInPicture.clear()
        }
    }
}

@Composable
fun rememberIsInPictureInPicture(): Boolean {
    val screenDesktop = com.nuvio.app.LocalDesktop.current
    val version by screenDesktop.desktopPlayerPictureInPicture.changes.collectAsState()
    return version >= 0 && screenDesktop.desktopPlayerPictureInPicture.isEnabled
}

@Composable
internal fun rememberAudioOutputKey(enabled: Boolean): String? = null

internal fun togglePlayerPictureInPicture(desktopPlayerPictureInPicture: DesktopPlayerPictureInPicture) {
    desktopPlayerPictureInPicture.toggle()
}

@Composable
internal fun rememberPlatformPlayerGestureController(): PlayerGestureController? = null

private class DesktopKeepAwakeController(
    private val nativePlayerBridgeRef: Lazy<NativePlayerBridge>,
) : AutoCloseable {
    private var windowsDisplaySleepInhibited = false

    fun setEnabled(enabled: Boolean) {
        setWindowsDisplaySleepInhibited(enabled)
    }

    private fun setWindowsDisplaySleepInhibited(inhibited: Boolean) {
        if (windowsDisplaySleepInhibited == inhibited) return

        val applied = runCatching {
            nativePlayerBridgeRef.value.setWindowsDisplaySleepInhibited(inhibited)
        }.getOrDefault(false)
        if (applied) {
            windowsDisplaySleepInhibited = inhibited
        }
    }

    override fun close() {
        setWindowsDisplaySleepInhibited(false)
    }
}
