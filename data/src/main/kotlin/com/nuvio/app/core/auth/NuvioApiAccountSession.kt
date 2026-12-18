package com.nuvio.app.core.auth

import co.touchlab.kermit.Logger
import com.nuvio.app.core.build.AppVersionConfig
import com.nuvio.app.core.network.NuvioApiAuthResponseDto
import com.nuvio.app.core.network.NuvioApiClient
import com.nuvio.app.core.network.NuvioApiException
import com.nuvio.app.core.storage.LocalAccountDataCleanerWorkflow
import com.nuvio.app.text.MessageKey
import com.nuvio.app.text.Messages
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val KEY_HAD_ACCOUNT_SESSION = "had_account_session"
private const val KEY_SIGNED_OUT_NOTICE = "signed_out_notice"

@Serializable
private data class ApiDeviceMetadataDto(
    @SerialName("client_name") val clientName: String,
    @SerialName("client_version") val clientVersion: String? = null,
    val platform: String,
    @SerialName("device_name") val deviceName: String? = null,
)

@Serializable
private data class ApiCredentialsRequestDto(
    val email: String,
    val password: String,
    val device: ApiDeviceMetadataDto,
)

@Serializable
private data class ApiLogoutRequestDto(
    @SerialName("refresh_token") val refreshToken: String,
)

/**
 * Native `AccountSession` adapter backed by the Rust/Axum `nuvio-api` v1 auth endpoints.
 */
class NuvioApiAccountSession(
    private val apiClientRef: Lazy<NuvioApiClient>,
    private val localAccountDataCleanerRef: Lazy<LocalAccountDataCleanerWorkflow>,
    private val messages: Messages,
    private val authStore: AuthStore,
) : AccountSession {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val log = Logger.withTag("NuvioApiAccountSession")

    private val _state = MutableStateFlow<AuthState>(AuthState.Loading)
    override val state: StateFlow<AuthState> = _state.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    override val error: StateFlow<String?> = _error.asStateFlow()

    private var initialized = false
    private var collectJob: Job? = null

    override fun initialize() {
        if (initialized) return
        initialized = true

        val savedAnonId = authStore.loadAnonymousUserId()
        if (savedAnonId != null) {
            _state.value = AuthState.Authenticated(
                userId = savedAnonId,
                email = null,
                isAnonymous = true,
            )
        }

        collectJob = scope.launch {
            if (authStore.loadFlag(KEY_SIGNED_OUT_NOTICE)) {
                _error.value = messages.resolve(MessageKey.auth_notice_signed_out)
            }
            apiClientRef.value.session.collect { stored ->
                if (authStore.loadAnonymousUserId() != null) return@collect
                if (stored != null) {
                    authStore.saveFlag(KEY_HAD_ACCOUNT_SESSION, true)
                    authStore.saveFlag(KEY_SIGNED_OUT_NOTICE, false)
                    _state.value = AuthState.Authenticated(
                        userId = stored.userId,
                        email = stored.email.ifBlank { null },
                        isAnonymous = false,
                    )
                } else {
                    _state.value = AuthState.Unauthenticated
                }
            }
        }
    }

    @OptIn(ExperimentalUuidApi::class)
    override fun signInAnonymously() {
        _error.value = null
        val userId = Uuid.random().toString()
        authStore.saveAnonymousUserId(userId)
        _state.value = AuthState.Authenticated(
            userId = userId,
            email = null,
            isAnonymous = true,
        )
    }

    override suspend fun signUpWithEmail(email: String, password: String): Result<Unit> = runCatching {
        _error.value = null
        val client = apiClientRef.value
        val payload = ApiCredentialsRequestDto(
            email = email,
            password = password,
            device = deviceMetadata(),
        )
        val raw = client.postJsonText(
            path = "/v1/auth/signup",
            bodyJson = client.json.encodeToString(ApiCredentialsRequestDto.serializer(), payload),
            authenticated = false,
        )
        val auth = client.json.decodeFromString(NuvioApiAuthResponseDto.serializer(), raw)
        authStore.clearAnonymousUserId()
        client.saveSession(auth)
    }.onFailure { e ->
        if (e is CancellationException) throw e
        log.e(e) { "NuvioApi sign-up failed" }
        _error.value = (e as? NuvioApiException)?.message
            ?: messages.resolve(MessageKey.auth_sign_up_failed)
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<Unit> = runCatching {
        _error.value = null
        val client = apiClientRef.value
        val payload = ApiCredentialsRequestDto(
            email = email,
            password = password,
            device = deviceMetadata(),
        )
        val raw = client.postJsonText(
            path = "/v1/auth/login",
            bodyJson = client.json.encodeToString(ApiCredentialsRequestDto.serializer(), payload),
            authenticated = false,
        )
        val auth = client.json.decodeFromString(NuvioApiAuthResponseDto.serializer(), raw)
        authStore.clearAnonymousUserId()
        client.saveSession(auth)
    }.onFailure { e ->
        if (e is CancellationException) throw e
        log.e(e) { "NuvioApi sign-in failed" }
        _error.value = (e as? NuvioApiException)?.message
            ?: messages.resolve(MessageKey.auth_sign_in_failed)
    }

    override suspend fun signOut(): Result<Unit> = runCatching {
        _error.value = null
        val client = apiClientRef.value
        val refresh = client.currentSession()?.refreshToken
        if (refresh != null) {
            runCatching {
                client.postJsonText(
                    path = "/v1/auth/logout",
                    bodyJson = client.json.encodeToString(
                        ApiLogoutRequestDto.serializer(),
                        ApiLogoutRequestDto(refresh),
                    ),
                    authenticated = false,
                )
            }
        }
        client.clearSession()
        authStore.clearAnonymousUserId()
        authStore.saveFlag(KEY_HAD_ACCOUNT_SESSION, false)
        authStore.saveFlag(KEY_SIGNED_OUT_NOTICE, false)
        localAccountDataCleanerRef.value.wipe()
        _state.value = AuthState.Unauthenticated
    }

    override suspend fun prepareForServerSwitch(): Result<Unit> = signOut()

    override fun reinitialize() {
        collectJob?.cancel()
        collectJob = null
        initialized = false
        initialize()
    }

    override suspend fun signOutIfSessionInvalid(error: Throwable, source: String): Boolean {
        val apiErr = error as? NuvioApiException ?: return false
        if (apiErr.statusCode != 401) return false
        log.w(error) { "Session invalidated on $source; signing out" }
        apiClientRef.value.clearSession()
        authStore.saveFlag(KEY_SIGNED_OUT_NOTICE, true)
        _state.value = AuthState.Unauthenticated
        return true
    }

    override suspend fun deleteAccount(): Result<Unit> = runCatching {
        _error.value = null
        val client = apiClientRef.value
        client.deleteRequest("/v1/auth/me", authenticated = true)
        client.clearSession()
        authStore.clearAnonymousUserId()
        authStore.saveFlag(KEY_HAD_ACCOUNT_SESSION, false)
        localAccountDataCleanerRef.value.wipe()
        _state.value = AuthState.Unauthenticated
    }.onFailure { e ->
        if (e is CancellationException) throw e
        log.e(e) { "NuvioApi deleteAccount failed" }
        _error.value = (e as? NuvioApiException)?.message ?: e.message
    }

    override fun clearError() {
        _error.value = null
    }

    private fun deviceMetadata(): ApiDeviceMetadataDto {
        val meta = currentDeviceClientMetadata()
        return ApiDeviceMetadataDto(
            clientName = meta.clientName,
            clientVersion = AppVersionConfig.VERSION_NAME.ifBlank { null },
            platform = meta.platform,
            deviceName = meta.deviceName,
        )
    }
}
