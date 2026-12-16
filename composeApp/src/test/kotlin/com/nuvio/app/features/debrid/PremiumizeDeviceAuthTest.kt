package com.nuvio.app.features.debrid

import com.nuvio.app.TestRemoteServices
import com.nuvio.app.WindowsAdapters
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class PremiumizeDeviceAuthTest {
    private val testApp by lazy { WindowsAdapters(::TestRemoteServices) }

    @Test
    fun `maps pending and slow down oauth states to pending`() {
        assertEquals(
            DebridDeviceAuthorizationTokenResult.Pending,
            premiumizeDeviceAuthorizationTokenResult(tokenError("authorization_pending")),
        )
        assertEquals(
            DebridDeviceAuthorizationTokenResult.Pending,
            premiumizeDeviceAuthorizationTokenResult(tokenError("slow_down")),
        )
    }

    @Test
    fun `maps success expired denied and invalid oauth states`() {
        assertTrue(
            premiumizeDeviceAuthorizationTokenResult(
                DebridApiResponse(
                    status = 200,
                    body = PremiumizeDeviceTokenDto(accessToken = "pm-token", tokenType = "Bearer"),
                    rawBody = "",
                ),
            ) is DebridDeviceAuthorizationTokenResult.Authorized,
        )
        assertEquals(
            DebridDeviceAuthorizationTokenResult.Expired,
            premiumizeDeviceAuthorizationTokenResult(tokenError("invalid_grant")),
        )
        assertTrue(
            premiumizeDeviceAuthorizationTokenResult(tokenError("access_denied")) is
                DebridDeviceAuthorizationTokenResult.Failed,
        )
    }

    @Test
    fun `missing Premiumize client id fails before device flow starts`() = runBlocking {
        val api = PremiumizeDebridProviderApi(lazy { testApp.graph.premiumizeApiClient }, clientIdProvider = { "" })

        val failed = try {
            api.startDeviceAuthorization("Nuvio")
            false
        } catch (_: IllegalStateException) {
            true
        }

        assertTrue(failed)
    }

    private fun tokenError(error: String): DebridApiResponse<PremiumizeDeviceTokenDto> =
        DebridApiResponse(
            status = 400,
            body = PremiumizeDeviceTokenDto(error = error, errorDescription = error),
            rawBody = """{"error":"$error"}""",
        )
}
