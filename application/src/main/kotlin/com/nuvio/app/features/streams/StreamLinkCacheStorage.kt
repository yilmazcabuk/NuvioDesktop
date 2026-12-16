package com.nuvio.app.features.streams


interface StreamLinkCacheStore {
    fun loadEntry(hashedKey: String): String?
    fun saveEntry(hashedKey: String, payload: String)
    fun removeEntry(hashedKey: String)
}
