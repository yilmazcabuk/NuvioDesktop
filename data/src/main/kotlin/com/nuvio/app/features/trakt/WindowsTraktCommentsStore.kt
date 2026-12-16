package com.nuvio.app.features.trakt

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.sync.decodeSyncBoolean
import com.nuvio.app.core.sync.encodeSyncBoolean
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import com.nuvio.app.core.storage.Storage

class WindowsTraktCommentsStore(storage: Storage, private val profileKeys: ProfileKeys) : TraktCommentsStore {
    private val enabledKey = "trakt_comments_enabled"
    private val store = storage.store("nuvio_trakt_comments")

    override fun loadEnabled(): Boolean? =
        store.getBoolean(profileKeys.of(enabledKey))

    override fun saveEnabled(enabled: Boolean) {
        store.putBoolean(profileKeys.of(enabledKey), enabled)
    }

    override fun exportToSyncPayload(): JsonObject = buildJsonObject {
        loadEnabled()?.let { put(enabledKey, encodeSyncBoolean(it)) }
    }

    override fun replaceFromSyncPayload(payload: JsonObject) {
        store.remove(profileKeys.of(enabledKey))
        payload.decodeSyncBoolean(enabledKey)?.let(::saveEnabled)
    }
}
