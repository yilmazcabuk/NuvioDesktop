package com.nuvio.app.features.streams

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.storage.Storage

class WindowsStreamLinkCacheStore(storage: Storage, private val profileKeys: ProfileKeys) : StreamLinkCacheStore {
    private val store = storage.store("nuvio_stream_link_cache")

    override fun loadEntry(hashedKey: String): String? =
        store.getString(profileKeys.of(hashedKey))

    override fun saveEntry(hashedKey: String, payload: String) {
        store.putString(profileKeys.of(hashedKey), payload)
    }

    override fun removeEntry(hashedKey: String) {
        store.remove(profileKeys.of(hashedKey))
    }
}
