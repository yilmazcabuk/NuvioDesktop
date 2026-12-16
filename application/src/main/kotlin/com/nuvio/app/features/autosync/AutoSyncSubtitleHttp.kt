package com.nuvio.app.features.autosync

import com.nuvio.app.features.addons.RawHttpResponse

/**
 * AutoSync-only subtitle HTTP path.
 *
 * Uses the platform's subtitle client through [autoSyncHttpGet], so cancelling an AutoSync
 * coroutine immediately cancels the underlying network call. This deliberately does not modify
 * Nuvio's shared httpRequestRaw() behavior used by plugins and other features.
 */
interface SubtitleHttp {
    suspend fun get(
        url: String,
        headers: Map<String, String>,
        maxResponseBodyBytes: Int,
        languageHint: String? = null,
    ): RawHttpResponse
}
