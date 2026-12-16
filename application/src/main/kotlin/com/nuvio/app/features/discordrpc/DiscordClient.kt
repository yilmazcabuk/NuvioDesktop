package com.nuvio.app.features.discordrpc

enum class SetActivityResult { Applied, Rejected, Disconnected }

interface DiscordClient {
    suspend fun connect(): Boolean
    suspend fun setActivity(activity: DiscordActivity?): SetActivityResult
    suspend fun disconnect()
}
