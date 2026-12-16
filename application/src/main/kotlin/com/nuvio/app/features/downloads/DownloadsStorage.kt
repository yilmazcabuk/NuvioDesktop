package com.nuvio.app.features.downloads


interface DownloadsStore {
    fun loadPayload(): String?
    fun savePayload(payload: String)
}
