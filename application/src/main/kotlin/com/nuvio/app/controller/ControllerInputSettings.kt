package com.nuvio.app.controller

class ControllerInputSettings(storage: com.nuvio.app.core.storage.Storage) {
    private val store = storage.store("nuvio_controller_input")

    @Volatile
    var enabled: Boolean = store.getBoolean("enabled") ?: true
        set(value) {
            field = value
            store.putBoolean("enabled", value)
        }
}
