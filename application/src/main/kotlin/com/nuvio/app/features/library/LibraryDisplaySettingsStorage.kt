package com.nuvio.app.features.library


interface LibraryDisplaySettingsStore {
    fun loadPayload(): String?
    fun savePayload(payload: String)
}
