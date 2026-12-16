package com.nuvio.app.features.collection

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.storage.Storage

class WindowsCollectionMobileSettingsStore(storage: Storage, private val profileKeys: ProfileKeys) : CollectionMobileSettingsStore {
    private val store = storage.store("nuvio_collection_mobile_settings")

    override fun loadPayload(): String? =
        store.getString(profileKeys.of("collection_mobile_settings"))

    override fun savePayload(payload: String) {
        store.putString(profileKeys.of("collection_mobile_settings"), payload)
    }
}
