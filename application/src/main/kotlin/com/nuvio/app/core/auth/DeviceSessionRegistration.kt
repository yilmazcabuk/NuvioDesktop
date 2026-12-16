package com.nuvio.app.core.auth

import co.touchlab.kermit.Logger
import com.nuvio.app.core.build.AppVersionConfig
import com.nuvio.app.core.sync.AccountSync
import com.nuvio.app.core.sync.SyncClientIdentityWorkflow
import com.nuvio.app.core.sync.accountSync
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private val REGISTRATION_INTERVAL = 15.minutes

data class DeviceClientMetadata(
    val clientName: String,
    val deviceName: String,
    val platform: String,
)

class DeviceSessionRegistrationWorkflow(
    private val authRepository: AccountSession,
    syncClientIdentityRef: Lazy<SyncClientIdentityWorkflow>,
    private val accountSync: AccountSync,
) {
    private val syncClientIdentity by syncClientIdentityRef

    private val log = Logger.withTag("DeviceSessionRegistration")
    private val registrationMutex = Mutex()
    private var lastRegistration: TimeMark? = null

    suspend fun registerIfAuthenticated(force: Boolean = false): Boolean {
        val authState = authRepository.state.value as? AuthState.Authenticated ?: return false
        if (authState.isAnonymous) return false

        return registrationMutex.withLock {
            if (!force && lastRegistration?.elapsedNow()?.let { it < REGISTRATION_INTERVAL } == true) {
                return@withLock true
            }

            val metadata = currentDeviceClientMetadata()
            val params = buildDeviceRegistrationParams(
                installationId = syncClientIdentity.currentClientId(),
                clientVersion = AppVersionConfig.VERSION_NAME,
                metadata = metadata,
            )

            try {
                accountSync.registerCurrentDevice(params)
                lastRegistration = TimeSource.Monotonic.markNow()
                true
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                log.w(error) { "Device session registration failed" }
                false
            }
        }
    }
}

fun buildDeviceRegistrationParams(
    installationId: String,
    clientVersion: String,
    metadata: DeviceClientMetadata,
): JsonObject = buildJsonObject {
    put("p_installation_id", installationId)
    put("p_client_name", metadata.clientName)
    put("p_client_version", clientVersion)
    put("p_platform", metadata.platform)
    put("p_device_name", metadata.deviceName)
}

fun formatDeviceName(
    manufacturer: String,
    model: String,
    fallback: String,
): String {
    val normalizedManufacturer = manufacturer.trim()
    val normalizedModel = model.trim()

    return when {
        normalizedModel.isBlank() -> fallback
        normalizedManufacturer.isBlank() -> normalizedModel
        normalizedModel.startsWith(normalizedManufacturer, ignoreCase = true) -> normalizedModel
        else -> "$normalizedManufacturer $normalizedModel"
    }
}

val DeviceSessionRegistration: DeviceSessionRegistrationWorkflow get() = com.nuvio.app.workflows.deviceSessionRegistration
