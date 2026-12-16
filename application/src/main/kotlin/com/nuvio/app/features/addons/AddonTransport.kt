package com.nuvio.app.features.addons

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
