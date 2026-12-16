package com.nuvio.app.features.profiles

import com.nuvio.app.core.storage.Storage

class WindowsProfileStore(storage: Storage) : ProfileStore {
    private val store = storage.store("nuvio_profiles")

    override fun loadPayload(): String? = store.getString("profiles")

    override fun savePayload(payload: String) {
        store.putString("profiles", payload)
    }
}
