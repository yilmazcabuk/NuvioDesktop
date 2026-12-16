package com.nuvio.app.features.streams


interface BingeGroupCacheStore {
    fun load(hashedKey: String): String?
    fun save(hashedKey: String, value: String)
    fun remove(hashedKey: String)
}
