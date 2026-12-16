package com.nuvio.app.core.network

class SupabaseEndpointConfigWorkflow(
    serverConfigurationRepositoryRef: Lazy<ServerConfigurationRepositoryWorkflow>,
) {
    private val serverConfigurationRepository by serverConfigurationRepositoryRef

    private val primaryBaseUrl: String
        get() = serverConfigurationRepository.active.value.backendUrl.normalizedBaseUrl()
    private val fallbackBaseUrl: String
        get() = serverConfigurationRepository.active.value.fallbackBackendUrl.orEmpty().normalizedBaseUrl()

    val hasFallback: Boolean
        get() = fallbackBaseUrl.isNotBlank() && !fallbackBaseUrl.equals(primaryBaseUrl, ignoreCase = true)

    fun restEndpointUrls(): List<String> =
        endpointUrls("/rest/v1/")

    fun realtimeUrl(backendUrl: String): String {
        val base = backendUrl.normalizedBaseUrl()
        val socketBase = when {
            base.startsWith("https://", ignoreCase = true) -> "wss://" + base.substring("https://".length)
            base.startsWith("http://", ignoreCase = true) -> "ws://" + base.substring("http://".length)
            else -> base
        }
        return "$socketBase/realtime/v1?nuvio_realtime=1"
    }

    fun fallbackUrlFor(requestUrl: String): String? {
        if (!hasFallback || primaryBaseUrl.isBlank()) return null
        val trimmedUrl = requestUrl.trim()
        if (!trimmedUrl.startsWith(primaryBaseUrl, ignoreCase = true)) return null
        return fallbackBaseUrl + trimmedUrl.substring(primaryBaseUrl.length)
    }

    fun shouldRetryWithFallback(requestUrl: String, cause: Throwable): Boolean {
        return fallbackUrlFor(requestUrl) != null && cause.isOriginFailure()
    }

    fun shouldRetryWithFallback(requestUrl: String, statusCode: Int): Boolean {
        return fallbackUrlFor(requestUrl) != null && statusCode.isOriginFailureStatus()
    }

    private fun endpointUrls(path: String): List<String> =
        buildList {
            if (primaryBaseUrl.isNotBlank()) add(primaryBaseUrl + path)
            if (hasFallback) add(fallbackBaseUrl + path)
        }

    private fun String.normalizedBaseUrl(): String =
        trim().trimEnd('/')

    private fun Int.isOriginFailureStatus(): Boolean =
        this in 520..526 || this == 502 || this == 503 || this == 504

    private fun Throwable.isOriginFailure(): Boolean {
        val text = generateSequence(this) { it.cause }
            .joinToString(separator = " ") { error ->
                listOfNotNull(error::class.simpleName, error.message).joinToString(separator = " ")
            }
            .lowercase()

        return originFailureMarkers.any(text::contains)
    }

    private val originFailureMarkers = listOf(
        "ssl",
        "tls",
        "certificate",
        "certpath",
        "handshake",
        "timeout",
        "timed out",
        "connection reset",
        "failed to connect",
        "unable to resolve host",
        "network is unreachable",
        "closed",
    )
}

val SupabaseEndpointConfig: SupabaseEndpointConfigWorkflow get() = com.nuvio.app.workflows.supabaseEndpointConfig
