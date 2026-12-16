package com.nuvio.app.features.search

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.storage.Storage

class WindowsDiscoverSelectionStore(storage: Storage, private val profileKeys: ProfileKeys) : DiscoverSelectionStore {
    private val store = storage.store("nuvio_discover_selection")

    override fun loadCatalogKey(): String? =
        store.getString(profileKeys.of("discover_catalog_key"))

    override fun saveCatalogKey(catalogKey: String) {
        store.putString(profileKeys.of("discover_catalog_key"), catalogKey)
    }
}
