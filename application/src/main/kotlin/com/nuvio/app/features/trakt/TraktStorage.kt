package com.nuvio.app.features.trakt


interface TraktAuthStore {
    fun loadPayload(profileId: Int): String?
    fun savePayload(profileId: Int, payload: String)
    fun removeProfile(profileId: Int)
}


interface TraktLibraryStore {
    fun loadPayload(): String?
    fun savePayload(payload: String)
}


interface TraktSettingsStore {
    fun loadPayload(): String?
    fun savePayload(payload: String)
    fun loadPendingWatchProgressSourcePayload(profileId: Int): String?
    fun savePendingWatchProgressSourcePayload(profileId: Int, payload: String)
    fun clearPendingWatchProgressSourcePayload(profileId: Int)
}
