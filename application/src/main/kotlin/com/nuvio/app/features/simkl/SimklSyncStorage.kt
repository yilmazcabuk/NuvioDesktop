package com.nuvio.app.features.simkl


interface SimklSyncStore {
    fun loadPayload(): String?
    fun savePayload(payload: String)
    fun removeProfile(profileId: Int)
}
