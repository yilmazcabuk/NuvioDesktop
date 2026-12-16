package com.nuvio.app.features.party

import kotlinx.serialization.json.Json

data class PartyIdentity(
    val deviceId: String,
    val displayName: String,
    val avatarUrl: String?,
    val avatarColor: String?,
    val profileIndex: Int?,
)

interface PartyGateway {
    val json: Json
    suspend fun create(identity: PartyIdentity, media: PartyMedia, playback: PartyPlayback?): PartySnapshot
    suspend fun join(code: String, identity: PartyIdentity): PartySnapshot
    suspend fun linkProfile(deviceId: String, profileIndex: Int, memberId: String?): PartySnapshot
    suspend fun preview(code: String): PartyPreview
    suspend fun heartbeat(partyId: String, deviceId: String): PartySnapshot
    suspend fun update(partyId: String, deviceId: String, media: PartyMedia?, playback: PartyPlayback?): PartySnapshot
    suspend fun leave(partyId: String, deviceId: String): PartySnapshot
    suspend fun end(partyId: String, deviceId: String): PartySnapshot
    suspend fun setHostOnly(partyId: String, deviceId: String, hostOnly: Boolean): PartySnapshot
    suspend fun removeMember(partyId: String, deviceId: String, memberId: String): PartySnapshot
    suspend fun sendMessage(partyId: String, deviceId: String, body: String, clientId: String): PartyChatSendResult
    suspend fun listMessages(partyId: String, deviceId: String, after: Long?): PartyChatHistory
    suspend fun clock(): Long
    suspend fun enabled(): Boolean
}
