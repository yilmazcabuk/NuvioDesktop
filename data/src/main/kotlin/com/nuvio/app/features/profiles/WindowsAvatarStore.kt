package com.nuvio.app.features.profiles

import com.nuvio.app.core.storage.Storage

class WindowsAvatarStore(storage: Storage) : AvatarStore {
    private val store = storage.store("nuvio_avatars")

    override fun loadPayload(): String? = store.getString("avatars")

    override fun savePayload(payload: String) {
        store.putString("avatars", payload)
    }
}
