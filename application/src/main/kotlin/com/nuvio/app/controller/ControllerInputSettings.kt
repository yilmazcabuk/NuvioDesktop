package com.nuvio.app.controller

import com.nuvio.app.core.storage.appStorage

private val store = appStorage.store("nuvio_controller_input")

@Volatile
var controllerInputEnabled: Boolean = store.getBoolean("enabled") ?: true
    set(value) {
        field = value
        store.putBoolean("enabled", value)
    }
