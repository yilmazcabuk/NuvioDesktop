package com.nuvio.app.features.player.desktop


/**
 * Persists desktop window mode/geometry across launches:
 * - whether the app was last closed in fullscreen mode
 * - the last windowed (non-fullscreen) position and size
 *
 * This is intentionally a global (non profile-scoped) preference: it reflects
 * the state of the OS window itself rather than per-user app data.
 */
data class DesktopWindowGeometry(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
) {
    // A window caught mid-transition (fullscreen toggle, monitor change) can report
    // a sliver such as 1x38. Restoring that leaves an invisible window (#1116).
    val hasUsableSize: Boolean
        get() = width >= MinUsableSize && height >= MinUsableSize

    companion object {
        const val MinUsableSize = 200f
    }
}

interface DesktopWindowModeStore {
    fun loadWasFullscreen(): Boolean
    fun saveWasFullscreen(fullscreen: Boolean)
    fun loadWasMaximized(): Boolean?
    fun saveWasMaximized(maximized: Boolean)
    fun loadWindowedGeometry(): DesktopWindowGeometry?
    fun saveWindowedGeometry(geometry: DesktopWindowGeometry)
}
