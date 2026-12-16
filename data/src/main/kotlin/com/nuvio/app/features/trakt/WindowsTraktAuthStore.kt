package com.nuvio.app.features.trakt

import com.nuvio.app.core.storage.profileKey
import com.nuvio.app.core.storage.Storage

class WindowsTraktAuthStore(storage: Storage) : TraktAuthStore {
    private val store = storage.store("nuvio_trakt_auth")
    private val legacyPayloadKey = "trakt_auth"
    private val payloadKey = "trakt_auth_payload"

    override fun loadPayload(profileId: Int): String? =
        store.getString(profileKey(payloadKey, profileId))
            ?: migrateLegacyPrimaryProfilePayload(profileId)

    override fun savePayload(profileId: Int, payload: String) {
        store.putString(profileKey(payloadKey, profileId), payload)
    }

    override fun removeProfile(profileId: Int) {
        store.remove(profileKey(payloadKey, profileId))
    }

    private fun migrateLegacyPrimaryProfilePayload(profileId: Int): String? {
        if (profileId != 1) return null
        val payload = store.getString(legacyPayloadKey)?.takeIf { it.isNotBlank() } ?: return null
        store.putString(profileKey(payloadKey, profileId), payload)
        store.remove(legacyPayloadKey)
        return payload
    }
}
