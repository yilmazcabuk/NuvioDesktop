package com.nuvio.app.features.watched

import com.nuvio.app.core.storage.Storage

class WindowsWatchedStore(storage: Storage) : WatchedStore {
    private val store = storage.store("nuvio_watched")

    override fun loadPayload(profileId: Int): String? =
        store.getString("watched_$profileId")

    override fun savePayload(profileId: Int, payload: String) {
        store.putString("watched_$profileId", payload)
    }
}
