package com.nuvio.app.features.simkl

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.storage.Storage

class WindowsSimklSyncStore(storage: Storage, private val profileKeys: ProfileKeys) : SimklSyncStore {
    private val payloadKey = "simkl_sync_snapshot"
    private val store = storage.store("nuvio_simkl_sync")

    override fun loadPayload(): String? =
        store.getString(profileKeys.of(payloadKey))

    override fun savePayload(payload: String) {
        store.putString(profileKeys.of(payloadKey), payload)
    }

    override fun removeProfile(profileId: Int) {
        store.remove(profileKeys.of(payloadKey, profileId))
    }
}
