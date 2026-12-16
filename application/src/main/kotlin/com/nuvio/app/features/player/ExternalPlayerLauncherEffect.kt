package com.nuvio.app.features.player

import com.nuvio.app.features.watchprogress.WatchProgressPlaybackSession

data class ExternalPlaybackResult(
    val positionMs: Long,
    val durationMs: Long?,
    val endedByUser: Boolean,
    val playbackSession: WatchProgressPlaybackSession? = null,
    val callbackId: String? = null,
)
