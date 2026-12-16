package com.nuvio.app.features.player

interface VideoHasher {
    suspend fun computeVideoHash(
        url: String,
        headers: Map<String, String>,
    ): Pair<String, Long>?
}
