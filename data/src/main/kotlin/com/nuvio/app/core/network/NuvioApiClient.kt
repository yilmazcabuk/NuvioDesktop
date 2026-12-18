package com.nuvio.app.core.network

import co.touchlab.kermit.Logger
import com.nuvio.app.core.storage.Storage
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class NuvioApiException(
    val statusCode: Int,
    val errorCode: String,
    override val message: String,
) : Exception(message)

@Serializable
data class NuvioApiErrorBody(
    val error: String = "unknown_error",
    val message: String = "Request failed",
)

@Serializable
data class NuvioApiUserDto(
    val id: String,
    val email: String,
    @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class NuvioApiAuthResponseDto(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("token_type") val tokenType: String = "Bearer",
    @SerialName("expires_in") val expiresIn: Long = 900,
    val user: NuvioApiUserDto,
)

data class NuvioApiStoredSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
)

/**
 * Ktor CIO client for the self-hosted Rust/Axum `nuvio-api` v1 REST backend.
 * Manages JWT access tokens and atomic refresh-token rotation with mutex protection.
 */
class NuvioApiClient(
    private val serverConfigurationRepositoryRef: Lazy<ServerConfigurationRepositoryWorkflow>,
    storage: Storage,
) {
    private val log = Logger.withTag("NuvioApiClient")
    private val store = storage.store("nuvio_api_auth")
    private val refreshMutex = Mutex()

    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    private val http = HttpClient(CIO) {
        expectSuccess = false
    }

    private val _session = MutableStateFlow(loadStoredSession())
    val session: StateFlow<NuvioApiStoredSession?> = _session.asStateFlow()

    val baseUrl: String
        get() = serverConfigurationRepositoryRef.value.active.value.backendUrl.trimEnd('/')

    fun currentSession(): NuvioApiStoredSession? = _session.value

    fun saveSession(auth: NuvioApiAuthResponseDto) {
        val next = NuvioApiStoredSession(
            accessToken = auth.accessToken,
            refreshToken = auth.refreshToken,
            userId = auth.user.id,
            email = auth.user.email,
        )
        store.putString(KEY_ACCESS_TOKEN, next.accessToken)
        store.putString(KEY_REFRESH_TOKEN, next.refreshToken)
        store.putString(KEY_USER_ID, next.userId)
        store.putString(KEY_EMAIL, next.email)
        _session.value = next
    }

    fun clearSession() {
        store.removeAll(listOf(KEY_ACCESS_TOKEN, KEY_REFRESH_TOKEN, KEY_USER_ID, KEY_EMAIL))
        _session.value = null
    }

    suspend fun refreshTokens(): Boolean = refreshMutex.withLock {
        val current = _session.value ?: return@withLock false
        val body = """{"refresh_token":${json.encodeToString(kotlinx.serialization.serializer<String>(), current.refreshToken)}}"""
        val response = runCatching {
            http.post("$baseUrl/v1/auth/refresh") {
                contentType(ContentType.Application.Json)
                setBody(body)
            }
        }.getOrElse { err ->
            log.w(err) { "Token refresh request failed" }
            return@withLock false
        }

        if (response.status.value in 200..299) {
            val refreshed = json.decodeFromString<NuvioApiAuthResponseDto>(response.bodyAsText())
            saveSession(refreshed)
            true
        } else {
            if (response.status == HttpStatusCode.Unauthorized || response.status == HttpStatusCode.Forbidden) {
                clearSession()
            }
            false
        }
    }

    suspend fun getText(path: String, authenticated: Boolean = true): String =
        executeWithRetry(authenticated) { token ->
            http.get("$baseUrl$path") {
                header(HttpHeaders.Accept, ContentType.Application.Json.toString())
                if (token != null) header(HttpHeaders.Authorization, "Bearer $token")
            }
        }.bodyAsText()

    suspend fun getBytes(path: String, authenticated: Boolean = false): ByteArray =
        executeWithRetry(authenticated) { token ->
            http.get("$baseUrl$path") {
                if (token != null) header(HttpHeaders.Authorization, "Bearer $token")
            }
        }.bodyAsBytes()

    suspend fun postJsonText(
        path: String,
        bodyJson: String,
        authenticated: Boolean = true,
    ): String =
        executeWithRetry(authenticated) { token ->
            http.post("$baseUrl$path") {
                contentType(ContentType.Application.Json)
                header(HttpHeaders.Accept, ContentType.Application.Json.toString())
                if (token != null) header(HttpHeaders.Authorization, "Bearer $token")
                setBody(bodyJson)
            }
        }.bodyAsText()

    suspend fun putJsonText(
        path: String,
        bodyJson: String,
        authenticated: Boolean = true,
    ): String =
        executeWithRetry(authenticated) { token ->
            http.put("$baseUrl$path") {
                contentType(ContentType.Application.Json)
                header(HttpHeaders.Accept, ContentType.Application.Json.toString())
                if (token != null) header(HttpHeaders.Authorization, "Bearer $token")
                setBody(bodyJson)
            }
        }.bodyAsText()

    suspend fun deleteRequest(
        path: String,
        authenticated: Boolean = true,
    ) {
        executeWithRetry(authenticated) { token ->
            http.delete("$baseUrl$path") {
                if (token != null) header(HttpHeaders.Authorization, "Bearer $token")
            }
        }
    }

    private suspend fun executeWithRetry(
        authenticated: Boolean,
        block: suspend (token: String?) -> HttpResponse,
    ): HttpResponse {
        val initialToken = if (authenticated) _session.value?.accessToken else null
        var response = block(initialToken)

        if (authenticated && response.status == HttpStatusCode.Unauthorized && _session.value?.refreshToken != null) {
            if (refreshTokens()) {
                response = block(_session.value?.accessToken)
            }
        }

        if (response.status.value !in 200..299) {
            val raw = runCatching { response.bodyAsText() }.getOrDefault("")
            val parsed = runCatching { json.decodeFromString<NuvioApiErrorBody>(raw) }.getOrNull()
            throw NuvioApiException(
                statusCode = response.status.value,
                errorCode = parsed?.error ?: "http_${response.status.value}",
                message = parsed?.message ?: raw.ifBlank { "HTTP ${response.status.value}" },
            )
        }
        return response
    }

    private fun loadStoredSession(): NuvioApiStoredSession? {
        val access = store.getString(KEY_ACCESS_TOKEN)?.takeIf { it.isNotBlank() } ?: return null
        val refresh = store.getString(KEY_REFRESH_TOKEN)?.takeIf { it.isNotBlank() } ?: return null
        val userId = store.getString(KEY_USER_ID)?.takeIf { it.isNotBlank() } ?: return null
        val email = store.getString(KEY_EMAIL).orEmpty()
        return NuvioApiStoredSession(access, refresh, userId, email)
    }

    companion object {
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_EMAIL = "email"
    }
}
