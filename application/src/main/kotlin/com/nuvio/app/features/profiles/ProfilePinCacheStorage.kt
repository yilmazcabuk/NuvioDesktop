package com.nuvio.app.features.profiles


interface ProfilePinCacheStore {
    fun loadPayload(profileIndex: Int): String?
    fun savePayload(profileIndex: Int, payload: String)
    fun removePayload(profileIndex: Int)
}
