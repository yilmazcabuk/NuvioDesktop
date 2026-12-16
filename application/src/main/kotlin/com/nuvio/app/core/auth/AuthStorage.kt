package com.nuvio.app.core.auth

import com.nuvio.app.workflows

interface AuthStore {
    fun loadAnonymousUserId(): String?
    fun saveAnonymousUserId(userId: String)
    fun clearAnonymousUserId()
    fun loadFlag(key: String): Boolean
    fun saveFlag(key: String, value: Boolean)
}

val AuthStorage: AuthStore get() = workflows.stores.authStore
