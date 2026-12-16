package com.nuvio.app.features.trakt

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.storage.Storage

class WindowsTraktLibraryStore(storage: Storage, private val profileKeys: ProfileKeys) : TraktLibraryStore {
    private val store = storage.store("nuvio_trakt_library")

    override fun loadPayload(): String? =
        store.getString(profileKeys.of("trakt_library"))

    override fun savePayload(payload: String) {
        store.putString(profileKeys.of("trakt_library"), payload)
    }
}
