package com.nuvio.app.features.details


interface MetaScreenSettingsStore {
    fun loadPayload(): String?
    fun savePayload(payload: String)
}
