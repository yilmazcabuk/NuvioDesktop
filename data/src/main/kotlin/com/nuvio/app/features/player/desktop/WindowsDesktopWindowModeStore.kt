package com.nuvio.app.features.player.desktop

import com.nuvio.app.core.storage.Storage

class WindowsDesktopWindowModeStore(storage: Storage) : DesktopWindowModeStore {
    private val WasFullscreenKey = "was_fullscreen"
    private val WasMaximizedKey = "was_maximized"
    private val WindowXKey = "window_x"
    private val WindowYKey = "window_y"
    private val WindowWidthKey = "window_width"
    private val WindowHeightKey = "window_height"
    private val store = storage.store("nuvio_window_state")

    override fun loadWasFullscreen(): Boolean =
        store.getBoolean(WasFullscreenKey) ?: false

    override fun saveWasFullscreen(fullscreen: Boolean) {
        store.putBoolean(WasFullscreenKey, fullscreen)
    }

    override fun loadWasMaximized(): Boolean? =
        store.getBoolean(WasMaximizedKey)

    override fun saveWasMaximized(maximized: Boolean) {
        store.putBoolean(WasMaximizedKey, maximized)
    }

    override fun loadWindowedGeometry(): DesktopWindowGeometry? {
        val x = store.getFloat(WindowXKey) ?: return null
        val y = store.getFloat(WindowYKey) ?: return null
        val width = store.getFloat(WindowWidthKey) ?: return null
        val height = store.getFloat(WindowHeightKey) ?: return null
        val geometry = DesktopWindowGeometry(x = x, y = y, width = width, height = height)
        if (!geometry.hasUsableSize) return null
        val onScreen = runCatching {
            java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().screenDevices.any { device ->
                val bounds = device.defaultConfiguration.bounds
                val centerX = x + width / 2
                val centerY = y + height / 2
                centerX >= bounds.x && centerX < bounds.x + bounds.width &&
                    centerY >= bounds.y && centerY < bounds.y + bounds.height
            }
        }.getOrDefault(true)
        if (!onScreen) return null
        return geometry
    }

    override fun saveWindowedGeometry(geometry: DesktopWindowGeometry) {
        if (!geometry.hasUsableSize) return
        store.putFloat(WindowXKey, geometry.x)
        store.putFloat(WindowYKey, geometry.y)
        store.putFloat(WindowWidthKey, geometry.width)
        store.putFloat(WindowHeightKey, geometry.height)
    }
}
