package com.nuvio.app.features.player

import com.nuvio.app.adapters

interface VideoHasher {
    suspend fun computeVideoHash(
        url: String,
        headers: Map<String, String>,
    ): Pair<String, Long>?
}

suspend fun computeVideoHash(
    url: String,
    headers: Map<String, String>,
): Pair<String, Long>? = adapters.videoHasher.computeVideoHash(url, headers)
