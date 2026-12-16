package com.nuvio.app.features.profiles

import com.nuvio.app.core.storage.Storage

class WindowsProfilePinCacheStore(storage: Storage) : ProfilePinCacheStore {
    private val store = storage.store("nuvio_profile_pin_cache")

    override fun loadPayload(profileIndex: Int): String? =
        store.getString(key(profileIndex))

    override fun savePayload(profileIndex: Int, payload: String) {
        store.putString(key(profileIndex), payload)
    }

    override fun removePayload(profileIndex: Int) {
        store.remove(key(profileIndex))
    }

    private fun key(profileIndex: Int): String = "profile_pin_$profileIndex"
}
