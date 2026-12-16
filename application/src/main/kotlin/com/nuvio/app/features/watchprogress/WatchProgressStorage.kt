package com.nuvio.app.features.watchprogress


interface WatchProgressStore {
    fun loadPayload(profileId: Int): String?
    fun savePayload(profileId: Int, payload: String)
}
