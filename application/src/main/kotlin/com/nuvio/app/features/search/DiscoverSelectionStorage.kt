package com.nuvio.app.features.search


interface DiscoverSelectionStore {
    fun loadCatalogKey(): String?
    fun saveCatalogKey(catalogKey: String)
}
