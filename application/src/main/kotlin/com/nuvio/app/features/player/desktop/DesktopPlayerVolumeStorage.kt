package com.nuvio.app.features.player.desktop

import com.nuvio.app.workflows

interface DesktopPlayerVolumeStore {
    fun loadVolumeLevel(): Float?
    fun saveVolumeLevel(level: Float)
}

val DesktopPlayerVolumeStorage: DesktopPlayerVolumeStore get() = workflows.stores.desktopPlayerVolumeStore
