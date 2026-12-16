package com.nuvio.app.features.servers

import com.nuvio.app.workflows

interface ServerStore {
    fun read(key: String): String?
    fun write(key: String, value: String?)
    fun clear()
}

val ServerStorage: ServerStore get() = workflows.stores.serverStore
