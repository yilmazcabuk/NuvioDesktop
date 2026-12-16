package com.nuvio.app.features.trakt

import kotlinx.serialization.json.JsonObject

interface TraktCommentsStore {
    fun loadEnabled(): Boolean?
    fun saveEnabled(enabled: Boolean)
    fun exportToSyncPayload(): JsonObject
    fun replaceFromSyncPayload(payload: JsonObject)
}
