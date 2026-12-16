package com.nuvio.app.features.home

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.storage.Storage

class WindowsHomeCatalogSettingsStore(storage: Storage, private val profileKeys: ProfileKeys) : HomeCatalogSettingsStore {
    private val store = storage.store("nuvio_home_catalog_settings")

    override fun loadPayload(): String? =
        store.getString(profileKeys.of("home_catalog_settings"))

    override fun savePayload(payload: String) {
        store.putString(profileKeys.of("home_catalog_settings"), payload)
    }
}
