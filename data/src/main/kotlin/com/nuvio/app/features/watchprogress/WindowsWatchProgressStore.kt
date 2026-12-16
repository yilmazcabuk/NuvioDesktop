package com.nuvio.app.features.watchprogress

import com.nuvio.app.core.storage.Storage

class WindowsWatchProgressStore(storage: Storage) : WatchProgressStore {
    private val store = storage.store("nuvio_watch_progress")

    override fun loadPayload(profileId: Int): String? =
        store.getString("watch_progress_$profileId")

    override fun savePayload(profileId: Int, payload: String) {
        store.putString("watch_progress_$profileId", payload)
    }
}
