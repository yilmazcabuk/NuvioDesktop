package com.nuvio.app.features.home


interface HomeCatalogSettingsStore {
    fun loadPayload(): String?
    fun savePayload(payload: String)
}
