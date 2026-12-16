package com.nuvio.app.features.profiles


interface AvatarStore {
    fun loadPayload(): String?
    fun savePayload(payload: String)
}
