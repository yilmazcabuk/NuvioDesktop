package com.nuvio.app.core.auth

import com.nuvio.app.adapters
import kotlinx.coroutines.flow.StateFlow

interface AccountSession {
    val state: StateFlow<AuthState>
    val error: StateFlow<String?>
    fun initialize()
    fun signInAnonymously()
    suspend fun signUpWithEmail(email: String, password: String): Result<Unit>
    suspend fun signInWithEmail(email: String, password: String): Result<Unit>
    suspend fun signOut(): Result<Unit>
    suspend fun prepareForServerSwitch(): Result<Unit>
    fun reinitialize()
    suspend fun signOutIfSessionInvalid(error: Throwable, source: String): Boolean
    suspend fun deleteAccount(): Result<Unit>
    fun clearError()
}

val AuthRepository: AccountSession get() = adapters.session
