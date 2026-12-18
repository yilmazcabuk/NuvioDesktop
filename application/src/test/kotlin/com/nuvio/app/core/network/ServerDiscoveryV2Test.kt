package com.nuvio.app.core.network

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ServerDiscoveryV2Test {
    @Test
    fun parsesV2RustApiDiscoveryDocumentWithoutPublishableKey() {
        val doc = """
            {
              "version": 2,
              "service": "nuvio",
              "api_version": "v1",
              "self_hosted": true,
              "backend_url": "https://nuvio.example.com/",
              "capabilities": {
                "email_password_auth": true,
                "tv_login": true,
                "signup_enabled": true
              }
            }
        """.trimIndent()

        val config = ServerDiscoveryPolicy.parse("https://nuvio.example.com/.well-known/nuvio", doc)
        assertEquals("https://nuvio.example.com", config.backendUrl)
        assertEquals("", config.publishableKey)
        assertEquals("v1", config.apiVersion)
        assertTrue(config.isNativeApi)
        assertTrue(config.isCustom)
        assertTrue(config.capabilities.emailPasswordAuth)
        assertTrue(config.capabilities.tvLogin)
    }

    @Test
    fun parsesV1SupabaseDiscoveryDocumentAsNonNativeApi() {
        val doc = """
            {
              "version": 1,
              "service": "nuvio",
              "self_hosted": true,
              "backend_url": "https://legacy.example.com",
              "publishable_key": "sb_publishable_123",
              "capabilities": {
                "email_password_auth": true,
                "tv_login": true
              }
            }
        """.trimIndent()

        val config = ServerDiscoveryPolicy.parse("https://legacy.example.com/.well-known/nuvio", doc)
        assertFalse(config.isNativeApi)
        assertEquals("sb_publishable_123", config.publishableKey)
    }

    @Test
    fun rejectsV2WithUnsupportedApiVersion() {
        val doc = """
            {
              "version": 2,
              "service": "nuvio",
              "api_version": "v99",
              "self_hosted": true,
              "backend_url": "https://nuvio.example.com",
              "capabilities": {
                "email_password_auth": true,
                "tv_login": true
              }
            }
        """.trimIndent()

        val ex = assertFailsWith<ServerDiscoveryException> {
            ServerDiscoveryPolicy.parse("https://nuvio.example.com/.well-known/nuvio", doc)
        }
        assertEquals(ServerDiscoveryFailure.UnsupportedVersion, ex.failure)
    }
}
