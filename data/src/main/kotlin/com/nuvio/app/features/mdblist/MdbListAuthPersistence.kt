package com.nuvio.app.features.mdblist

import com.nuvio.app.core.storage.Storage
import com.nuvio.app.core.storage.profileKey
import com.nuvio.app.features.profiles.MAX_PROFILES

class PlatformMdbListAuthPersistence(storage: Storage) : MdbListAuthPersistence {
    private val payloadKey = "mdblist_auth_payload"
    private val store = storage.store("nuvio_mdblist_auth")

    override fun read(profileId: Int): String? =
        store.getString(profileKey(payloadKey, profileId))

    override fun write(profileId: Int, value: String?) {
        store.putString(profileKey(payloadKey, profileId), value)
    }

    override fun clear() {
        store.removeAll((1..MAX_PROFILES).map { profileKey(payloadKey, it) })
    }
}
