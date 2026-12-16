package com.nuvio.app.controller.audio

import com.nuvio.app.core.storage.Storage

class WindowsControllerSoundSettingsStore(storage: Storage) : ControllerSoundSettingsStore {
    private val enabledKey = "enabled"
    private val store = storage.store("nuvio_controller_sound")

    override fun loadEnabled(): Boolean? =
        if (store.contains(enabledKey)) store.getBoolean(enabledKey) else null

    override fun saveEnabled(enabled: Boolean) {
        store.putBoolean(enabledKey, enabled)
    }
}
