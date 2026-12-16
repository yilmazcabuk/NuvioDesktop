package com.nuvio.app.features.watched


interface WatchedStore {
    fun loadPayload(profileId: Int): String?
    fun savePayload(profileId: Int, payload: String)
}
