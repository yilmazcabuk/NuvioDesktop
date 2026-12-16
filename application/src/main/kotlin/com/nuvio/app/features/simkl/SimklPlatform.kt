package com.nuvio.app.features.simkl

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.storage.Storage
import com.nuvio.app.core.storage.appStorage
import java.security.MessageDigest
import java.security.SecureRandom

object SimklPlatformClock {
    fun nowEpochMs(): Long = System.currentTimeMillis()
}

object SimklPkceCrypto {
    private val secureRandom = SecureRandom()

    fun secureRandomBytes(size: Int): ByteArray =
        ByteArray(size).also(secureRandom::nextBytes)

    fun sha256(value: ByteArray): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(value)
}

class SimklAuthStorageWorkflow(
    private val profileScopedKey: ProfileKeys,
    private val appStorage: Storage,
) {

    private val metadataKey = "simkl_auth_metadata"
    private val accessTokenKey = "simkl_access_token"
    private val codeVerifierKey = "simkl_code_verifier"
    private val store = appStorage.store("nuvio_simkl_auth")

    fun loadMetadataPayload(): String? =
        store.getString(profileScopedKey.of(metadataKey))

    fun saveMetadataPayload(payload: String) {
        store.putString(profileScopedKey.of(metadataKey), payload)
    }

    fun loadAccessToken(): String? =
        store.getString(profileScopedKey.of(accessTokenKey))

    fun saveAccessToken(value: String?) {
        store.putString(profileScopedKey.of(accessTokenKey), value)
    }

    fun loadCodeVerifier(): String? =
        store.getString(profileScopedKey.of(codeVerifierKey))

    fun saveCodeVerifier(value: String?) {
        store.putString(profileScopedKey.of(codeVerifierKey), value)
    }

    fun removeProfile(profileId: Int) {
        store.removeAll(
            listOf(
                profileScopedKey.of(metadataKey, profileId),
                profileScopedKey.of(accessTokenKey, profileId),
                profileScopedKey.of(codeVerifierKey, profileId),
            ),
        )
    }
}
