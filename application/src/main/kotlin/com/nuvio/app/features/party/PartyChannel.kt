package com.nuvio.app.features.party

import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

interface PartyChannel {
    val isConnected: Boolean
    suspend fun open(
        scope: CoroutineScope,
        onMessage: (String, JsonObject) -> Unit,
        onConnected: (Boolean) -> Unit,
        onPresence: ((joins: Map<String, JsonElement>, leaves: Map<String, JsonElement>) -> Unit)? = null,
    )

    suspend fun send(event: String, payload: JsonObject)
    suspend fun track(payload: JsonObject)
    suspend fun close()

    companion object {
        val PARTY_EVENTS = listOf("state", "state_request", "status", "control", "member_joined", "member_left", "ended", "media", "stream", "chat")
        val COMPANION_EVENTS = listOf("chat", "media", "member_left", "ended")
    }
}
