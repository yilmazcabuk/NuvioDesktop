package com.nuvio.app.features.profiles


interface ProfileStore {
    fun loadPayload(): String?
    fun savePayload(payload: String)
}
