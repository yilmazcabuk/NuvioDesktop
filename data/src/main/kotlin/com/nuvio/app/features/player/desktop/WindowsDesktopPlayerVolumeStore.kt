package com.nuvio.app.features.player.desktop

import javax.swing.Timer
import com.nuvio.app.core.storage.Storage

class WindowsDesktopPlayerVolumeStore(storage: Storage) : DesktopPlayerVolumeStore {
    private val VolumeLevelKey = "volume_level"
    private val PersistDelayMs = 250

    private val store = storage.store("nuvio_player_runtime")

    private var pendingVolumeLevel: Float? = null

    private val persistTimer = Timer(PersistDelayMs) {
        pendingVolumeLevel?.let { level ->
            store.putFloat(VolumeLevelKey, level)
            pendingVolumeLevel = null
        }
    }.apply {
        isRepeats = false
    }

    override fun loadVolumeLevel(): Float? =
        store.getFloat(VolumeLevelKey)?.coerceDesktopPlayerVolumeLevel()

    override fun saveVolumeLevel(level: Float) {
        pendingVolumeLevel = level.coerceDesktopPlayerVolumeLevel()
        persistTimer.restart()
    }
}
