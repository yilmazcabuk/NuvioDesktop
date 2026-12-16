package com.nuvio.app.features.notifications


interface EpisodeReleaseNotificationsStore {
    fun loadPayload(): String?
    fun savePayload(payload: String)
}
