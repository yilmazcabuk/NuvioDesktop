package com.nuvio.app.features.servers.plex

interface PlexAccounts {
    suspend fun startPin(strong: Boolean): PlexPin
    fun authPage(pin: PlexPin): String
    suspend fun checkPin(pin: PlexPin): PlexPinStatus
    suspend fun account(token: String): PlexAccount
    suspend fun servers(token: String): List<PlexServer>
    suspend fun homeUsers(account: PlexAccount): List<PlexHomeUser>
    suspend fun switchUser(account: PlexAccount, user: PlexHomeUser, pin: String?): PlexAccount?
    suspend fun reach(server: PlexServer, machineId: suspend (String) -> String?): PlexServer

    companion object {
        const val LINK_PAGE = "plex.tv/link"
    }
}
