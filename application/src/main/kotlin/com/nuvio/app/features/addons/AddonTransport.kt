package com.nuvio.app.features.addons

import com.nuvio.app.workflows

interface AddonStore {
    fun loadInstalledAddonUrls(profileId: Int): List<String>
    fun saveInstalledAddonUrls(profileId: Int, urls: List<String>)
    fun loadAddonEnabledStates(profileId: Int): Map<String, Boolean>
    fun saveAddonEnabledStates(profileId: Int, states: Map<String, Boolean>)
}


interface AddonTransport {
    suspend fun request(
        method: String,
        url: String,
        headers: Map<String, String>,
        body: String,
        followRedirects: Boolean,
        maxResponseBodyBytes: Int,
        bodyBytes: ByteArray?,
    ): RawHttpResponse

    suspend fun text(method: String, url: String, headers: Map<String, String>, body: String = ""): String
}

suspend fun httpGetText(url: String) = workflows.addonHttp.httpGetText(url)

suspend fun httpPostJson(url: String, body: String) = workflows.addonHttp.httpPostJson(url, body)

suspend fun httpGetTextWithHeaders(url: String, headers: Map<String, String>) =
    workflows.addonHttp.httpGetTextWithHeaders(url, headers)

suspend fun httpPostJsonWithHeaders(url: String, body: String, headers: Map<String, String>) =
    workflows.addonHttp.httpPostJsonWithHeaders(url, body, headers)

suspend fun httpRequestRaw(
    method: String,
    url: String,
    headers: Map<String, String>,
    body: String,
    followRedirects: Boolean = true,
    maxResponseBodyBytes: Int = DefaultRawHttpResponseMaxBytes,
    bodyBytes: ByteArray? = null,
): RawHttpResponse = workflows.addonHttp.httpRequestRaw(
    method, url, headers, body, followRedirects, maxResponseBodyBytes, bodyBytes,
)
