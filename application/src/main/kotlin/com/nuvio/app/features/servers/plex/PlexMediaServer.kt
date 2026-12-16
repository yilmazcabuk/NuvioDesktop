package com.nuvio.app.features.servers.plex

import com.nuvio.app.features.servers.ServerProvider
import com.nuvio.app.features.servers.ServerSignIn

interface PlexMediaServer : ServerProvider {
    val account: PlexAccounts
    suspend fun machineId(address: String): String?
    suspend fun reach(server: PlexServer): PlexServer
    fun signIn(server: PlexServer, user: PlexAccount): ServerSignIn
    suspend fun serverFor(user: PlexAccount, owner: PlexAccount, server: PlexServer): PlexServer

    companion object {
        const val ID = "plex"
    }
}
