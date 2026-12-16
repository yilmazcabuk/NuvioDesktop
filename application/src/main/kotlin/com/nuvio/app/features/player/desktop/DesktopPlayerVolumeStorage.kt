package com.nuvio.app.features.player.desktop

interface DesktopPlayerVolumeStore {
    fun loadVolumeLevel(): Float?
    fun saveVolumeLevel(level: Float)
}
