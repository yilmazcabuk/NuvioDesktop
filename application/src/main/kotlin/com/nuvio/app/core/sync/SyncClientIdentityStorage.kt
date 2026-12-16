package com.nuvio.app.core.sync


interface SyncClientIdentityStore {
    fun loadClientId(): String?
    fun saveClientId(clientId: String)
}
