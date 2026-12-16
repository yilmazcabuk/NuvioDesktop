package com.nuvio.app.features.servers

import com.nuvio.app.core.storage.Storage

class WindowsServerStore(storage: Storage) : ServerStore {
    private val store = storage.store("server_credentials")
    private val indexKey = "__keys"

    override fun read(key: String): String? = store.getString(key)

    override fun write(key: String, value: String?) {
        val keys = store.getStringSet(indexKey).orEmpty()
        if (value == null) {
            store.remove(key)
            store.putStringSet(indexKey, keys - key)
        } else {
            store.putString(key, value)
            store.putStringSet(indexKey, keys + key)
        }
    }

    override fun clear() {
        store.removeAll(store.getStringSet(indexKey).orEmpty() + indexKey)
    }
}
