package com.nuvio.app.core.auth

import com.nuvio.app.core.storage.Storage

class WindowsAuthStore(storage: Storage) : AuthStore {
    private val store = storage.store("nuvio_auth")

    override fun loadAnonymousUserId(): String? =
        store.getString("anonymous_user_id")

    override fun saveAnonymousUserId(userId: String) {
        store.putString("anonymous_user_id", userId)
    }

    override fun clearAnonymousUserId() {
        store.remove("anonymous_user_id")
    }

    override fun loadFlag(key: String): Boolean =
        store.getBoolean(key) == true

    override fun saveFlag(key: String, value: Boolean) {
        store.putBoolean(key, value)
    }
}
