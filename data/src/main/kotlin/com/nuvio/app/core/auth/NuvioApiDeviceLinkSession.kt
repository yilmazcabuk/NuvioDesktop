package com.nuvio.app.core.auth

import co.touchlab.kermit.Logger
import com.nuvio.app.core.network.NuvioApiAuthResponseDto
import com.nuvio.app.core.network.NuvioApiClient
import com.nuvio.app.core.network.ServerConfigurationRepositoryWorkflow
import io.ktor.http.encodeURLQueryComponent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class StartTvLoginReqDto(
    @SerialName("device_name") val deviceName: String? = null,
)

@Serializable
private data class StartTvLoginResDto(
    val code: String,
    @SerialName("device_nonce") val deviceNonce: String,
    @SerialName("poll_interval_seconds") val pollIntervalSeconds: Int = 3,
    @SerialName("expires_at") val expiresAt: String = "",
)

@Serializable
private data class PollTvLoginResDto(
    val status: String,
    @SerialName("poll_interval_seconds") val pollIntervalSeconds: Int = 3,
)

@Serializable
private data class ExchangeTvLoginReqDto(
    val code: String,
    @SerialName("device_nonce") val deviceNonce: String,
)

/**
 * Native `DeviceLinkSession` adapter backed by `nuvio-api` v1 TV login endpoints.
 */
class NuvioApiDeviceLinkSession(
    private val apiClientRef: Lazy<NuvioApiClient>,
    private val serverConfigurationRepositoryRef: Lazy<ServerConfigurationRepositoryWorkflow>,
) : DeviceLinkSession {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val log = Logger.withTag("NuvioApiDeviceLinkSession")

    private val _state = MutableStateFlow<DeviceLinkAuthState>(DeviceLinkAuthState.Idle)
    override val state: StateFlow<DeviceLinkAuthState> = _state.asStateFlow()

    private var activeJob: Job? = null

    override fun start() {
        if (_state.value is DeviceLinkAuthState.Starting || _state.value is DeviceLinkAuthState.Waiting) return

        activeJob?.cancel()
        activeJob = scope.launch {
            _state.value = DeviceLinkAuthState.Starting
            val client = apiClientRef.value
            val config = serverConfigurationRepositoryRef.value.active.value
            try {
                val startRaw = client.postJsonText(
                    path = "/v1/auth/tv-login/start",
                    bodyJson = client.json.encodeToString(
                        StartTvLoginReqDto.serializer(),
                        StartTvLoginReqDto(deviceName = currentDeviceClientMetadata().deviceName),
                    ),
                    authenticated = false,
                )
                val started = client.json.decodeFromString(StartTvLoginResDto.serializer(), startRaw)
                val verificationUrl = "${config.backendUrl.trimEnd('/')}/tv-login?code=${started.code.encodeURLQueryComponent()}"
                _state.value = DeviceLinkAuthState.Waiting(
                    code = started.code,
                    verificationUrl = verificationUrl,
                )

                var attempts = 0
                val intervalMs = (started.pollIntervalSeconds.coerceAtLeast(2) * 1000L)
                while (isActive && attempts < 120) {
                    delay(intervalMs)
                    attempts++
                    val pollPath = "/v1/auth/tv-login/poll?code=${started.code.encodeURLQueryComponent()}&device_nonce=${started.deviceNonce.encodeURLQueryComponent()}"
                    val pollRaw = client.getText(pollPath, authenticated = false)
                    val poll = client.json.decodeFromString(PollTvLoginResDto.serializer(), pollRaw)
                    when (poll.status) {
                        "approved" -> {
                            _state.value = DeviceLinkAuthState.Waiting(
                                code = started.code,
                                verificationUrl = verificationUrl,
                                isCompleting = true,
                            )
                            val exRaw = client.postJsonText(
                                path = "/v1/auth/tv-login/exchange",
                                bodyJson = client.json.encodeToString(
                                    ExchangeTvLoginReqDto.serializer(),
                                    ExchangeTvLoginReqDto(started.code, started.deviceNonce),
                                ),
                                authenticated = false,
                            )
                            val tokens = client.json.decodeFromString(NuvioApiAuthResponseDto.serializer(), exRaw)
                            client.saveSession(tokens)
                            _state.value = DeviceLinkAuthState.Idle
                            return@launch
                        }
                        "expired", "cancelled" -> {
                            _state.value = DeviceLinkAuthState.Failed(DeviceLinkAuthFailure.Expired)
                            return@launch
                        }
                    }
                }
                _state.value = DeviceLinkAuthState.Failed(DeviceLinkAuthFailure.Expired)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                log.w(e) { "NuvioApi device-link login failed" }
                _state.value = DeviceLinkAuthState.Failed(DeviceLinkAuthFailure.Start)
            }
        }
    }

    override fun cancel() {
        activeJob?.cancel()
        activeJob = null
        _state.value = DeviceLinkAuthState.Idle
    }
}
