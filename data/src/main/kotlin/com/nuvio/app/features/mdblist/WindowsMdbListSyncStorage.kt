package com.nuvio.app.features.mdblist

import com.nuvio.app.core.storage.profileKey
import com.nuvio.app.features.profiles.MAX_PROFILES
import com.nuvio.app.core.storage.Storage

class WindowsMdbListSyncStorage(storage: Storage) : ProfileSyncStore {
    private val payloadKey = "mdblist_sync_snapshot"
    private val store = storage.store("nuvio_mdblist_sync")

    override suspend fun load(profileId: Int): String? =
        store.getString(profileKey(payloadKey, profileId))

    override suspend fun save(profileId: Int, payload: String, checkScope: () -> Unit) {
        checkScope()
        store.putString(profileKey(payloadKey, profileId), payload)
    }

    override suspend fun remove(profileId: Int, checkScope: () -> Unit) {
        checkScope()
        store.remove(profileKey(payloadKey, profileId))
    }

    override fun clearAll() {
        store.removeAll((1..MAX_PROFILES).map { profileKey(payloadKey, it) })
    }
}
