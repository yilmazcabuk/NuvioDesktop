package com.nuvio.app.features.servers

interface ServerStore {
    fun read(key: String): String?
    fun write(key: String, value: String?)
    fun clear()
}
