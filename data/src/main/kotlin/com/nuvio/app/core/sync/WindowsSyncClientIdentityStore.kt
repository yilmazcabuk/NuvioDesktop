package com.nuvio.app.core.sync

import com.nuvio.app.core.storage.Storage

class WindowsSyncClientIdentityStore(storage: Storage) : SyncClientIdentityStore {
    private val store = storage.store("nuvio_sync_client_identity")

    override fun loadClientId(): String? =
        store.getString("client_instance_id")

    override fun saveClientId(clientId: String) {
        store.putString("client_instance_id", clientId)
    }
}
