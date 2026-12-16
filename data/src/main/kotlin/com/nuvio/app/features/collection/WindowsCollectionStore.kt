package com.nuvio.app.features.collection

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.storage.Storage

class WindowsCollectionStore(storage: Storage, private val profileKeys: ProfileKeys) : CollectionStore {
    private val store = storage.store("nuvio_collections")

    override fun loadPayload(): String? =
        store.getString(profileKeys.of("collections"))

    override fun savePayload(payload: String) {
        store.putString(profileKeys.of("collections"), payload)
    }
}
