package com.nuvio.app.features.trailer

import com.nuvio.app.adapters

interface TrailerExtraction {
    val diagnosticsEnabled: Boolean
    val defaultHeaders: Map<String, String>
    fun supportsSeparateVideo(candidate: StreamCandidate): Boolean
    fun supportsSeparateAudio(candidate: StreamCandidate): Boolean
    fun diagnostic(message: String)
    fun describeUrl(url: String): String
    suspend fun performRequest(
        url: String,
        method: String,
        headers: Map<String, String>,
        body: String?,
        timeoutMillis: Long,
    ): TrailerRequestResponse
    suspend fun buildPlaybackSource(
        bestManifest: ManifestCandidate?,
        bestProgressive: StreamCandidate?,
        bestVideo: StreamCandidate?,
        bestAudio: StreamCandidate?,
    ): TrailerPlaybackSource?
}

val TrailerExtractionPlatform: TrailerExtraction get() = adapters.trailers
