package com.nuvio.app.features.watchprogress


interface ContinueWatchingPreferencesStore {
    fun loadPayload(): String?
    fun savePayload(payload: String)
}
