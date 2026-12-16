package com.nuvio.app.controller.audio


object ControllerSoundSettingsPlatform {
    val isSupported: Boolean = true
}

interface ControllerSoundSettingsStore {
    fun loadEnabled(): Boolean?
    fun saveEnabled(enabled: Boolean)
}
