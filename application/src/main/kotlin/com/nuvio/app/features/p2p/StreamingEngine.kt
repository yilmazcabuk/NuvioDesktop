package com.nuvio.app.features.p2p

import kotlinx.coroutines.flow.StateFlow

interface StreamingEngine {
    val state: StateFlow<P2pStreamingState>
    val cacheState: StateFlow<P2pCacheUiState>
    suspend fun startStream(request: P2pStreamRequest): String
    suspend fun clearCache(): P2pCacheClearResult
    suspend fun openDownloadStream(request: P2pStreamRequest): P2pDownloadStream
    suspend fun downloadStreamStats(streamId: String): P2pDownloadStreamStats?
    suspend fun closeDownloadStream(streamId: String)
    fun stopStream()
    fun shutdown()
}
