package com.nuvio.app.features.collection


interface CollectionMobileSettingsStore {
    fun loadPayload(): String?
    fun savePayload(payload: String)
}
