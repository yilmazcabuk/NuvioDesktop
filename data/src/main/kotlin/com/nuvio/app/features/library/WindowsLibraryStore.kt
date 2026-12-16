package com.nuvio.app.features.library

import com.nuvio.app.core.storage.Storage

class WindowsLibraryStore(storage: Storage) : LibraryStore {
    private val store = storage.store("nuvio_library")

    override fun loadPayload(profileId: Int): String? =
        store.getString("library_$profileId")

    override fun savePayload(profileId: Int, payload: String) {
        store.putString("library_$profileId", payload)
    }
}
