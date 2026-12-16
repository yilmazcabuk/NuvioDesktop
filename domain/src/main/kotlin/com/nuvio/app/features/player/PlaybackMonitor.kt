package com.nuvio.app.features.player

data class ExternalPlaybackSample(
    val positionMs: Long,
    val durationMs: Long,
    val playing: Boolean,
    val ended: Boolean = false,
)

interface PlaybackMonitor : AutoCloseable {
    fun configure(builder: ProcessBuilder)
    suspend fun observe(process: Process, onSample: (ExternalPlaybackSample) -> Unit)
}
