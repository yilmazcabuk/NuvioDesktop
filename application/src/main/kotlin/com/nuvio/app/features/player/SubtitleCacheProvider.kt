package com.nuvio.app.features.player

import com.nuvio.app.adapters

interface ExternalSubtitleCache {
    suspend fun cacheForExternalPlayer(subtitles: List<SubtitleInput>): List<SubtitleInput>?
}

val SubtitleCacheProvider: ExternalSubtitleCache get() = adapters.subtitleCache
