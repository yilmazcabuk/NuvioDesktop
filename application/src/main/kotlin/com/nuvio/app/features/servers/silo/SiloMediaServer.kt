package com.nuvio.app.features.servers.silo

import com.nuvio.app.features.servers.ServerProvider
import com.nuvio.app.features.servers.ServerSignIn

enum class SiloSignInProblem { NOT_SILO, TEMPORARY_PASSWORD, PASSWORD_SIGN_IN_OFF, TOO_MANY_TRIES }

interface SiloMediaServer : ServerProvider {
    suspend fun findServer(typed: String): SiloServer
    suspend fun startCode(server: SiloServer): SiloCode
    suspend fun pollCode(server: SiloServer, code: SiloCode): SiloCodeStatus
    suspend fun cancelCode(server: SiloServer, code: SiloCode)
    suspend fun passwordSignIn(server: SiloServer, username: String, password: String): SiloTokens
    suspend fun checkUsable(server: SiloServer, tokens: SiloTokens)
    suspend fun profiles(server: SiloServer, tokens: SiloTokens): List<SiloProfile>
    suspend fun verifyPin(server: SiloServer, tokens: SiloTokens, profile: SiloProfile, pin: String): String?
    fun signIn(server: SiloServer, tokens: SiloTokens, profile: SiloProfile, profileToken: String?, profileCount: Int): ServerSignIn
    suspend fun abandon(server: SiloServer, tokens: SiloTokens)
    fun describeSignInProblem(error: Throwable): SiloSignInProblem?

    companion object {
        const val ID = "silo"
    }
}
