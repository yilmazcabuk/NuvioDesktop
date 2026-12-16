package com.nuvio.app.core.auth

import com.nuvio.app.adapters
import kotlinx.coroutines.flow.StateFlow

sealed interface DeviceLinkAuthState {
    data object Idle : DeviceLinkAuthState
    data object Starting : DeviceLinkAuthState
    data class Waiting(
        val code: String,
        val verificationUrl: String,
        val isCompleting: Boolean = false,
    ) : DeviceLinkAuthState
    data class Failed(val reason: DeviceLinkAuthFailure) : DeviceLinkAuthState
}

enum class DeviceLinkAuthFailure {
    Start,
    Expired,
    Complete,
}

fun formatDeviceLinkCode(value: String): String {
    val normalized = value.uppercase().filter { it.isLetterOrDigit() }.take(6)
    return if (normalized.length <= 3) normalized else "${normalized.take(3)}-${normalized.drop(3)}"
}

interface DeviceLinkSession {
    val state: StateFlow<DeviceLinkAuthState>
    fun start()
    fun cancel()
}

val DeviceLinkAuthRepository: DeviceLinkSession get() = adapters.deviceLink
