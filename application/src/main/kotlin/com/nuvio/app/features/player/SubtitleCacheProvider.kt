package com.nuvio.app.features.player

interface ExternalSubtitleCache {
    suspend fun cacheForExternalPlayer(subtitles: List<SubtitleInput>): List<SubtitleInput>?
}
