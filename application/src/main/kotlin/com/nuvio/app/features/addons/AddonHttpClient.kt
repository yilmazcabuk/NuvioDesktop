package com.nuvio.app.features.addons

suspend fun fetchAddonResponseText(
    url: String,
    forceRefresh: Boolean = false,
): String = com.nuvio.app.workflows.addonHttp.fetchAddonResponseText(url, forceRefresh)

class AddonHttp(private val transport: AddonTransport) {
    suspend fun fetchAddonResponseText(
        url: String,
        forceRefresh: Boolean = false,
    ): String =
        if (forceRefresh) {
            httpGetTextWithHeaders(
                url = url,
                headers = mapOf("Cache-Control" to "no-cache"),
            )
        } else {
            httpGetText(url)
        }

    suspend fun httpGetText(url: String): String =
        transport.text(
            method = "GET",
            url = url,
            headers = mapOf("Accept" to "application/json"),
        )

    suspend fun httpPostJson(url: String, body: String): String =
        transport.text(
            method = "POST",
            url = url,
            headers = mapOf(
                "Accept" to "application/json",
                "Content-Type" to "application/json",
            ),
            body = body,
        )

    suspend fun httpGetTextWithHeaders(
        url: String,
        headers: Map<String, String>,
    ): String =
        transport.text(
            method = "GET",
            url = url,
            headers = mapOf("Accept" to "application/json") + headers,
        )

    suspend fun httpPostJsonWithHeaders(
        url: String,
        body: String,
        headers: Map<String, String>,
    ): String =
        transport.text(
            method = "POST",
            url = url,
            headers = mapOf(
                "Accept" to "application/json",
                "Content-Type" to "application/json",
            ) + headers,
            body = body,
        )

    suspend fun httpRequestRaw(
        method: String,
        url: String,
        headers: Map<String, String>,
        body: String,
        followRedirects: Boolean = true,
        maxResponseBodyBytes: Int = DefaultRawHttpResponseMaxBytes,
        bodyBytes: ByteArray? = null,
    ): RawHttpResponse = transport.request(
        method, url, headers, body, followRedirects, maxResponseBodyBytes, bodyBytes,
    )
}
