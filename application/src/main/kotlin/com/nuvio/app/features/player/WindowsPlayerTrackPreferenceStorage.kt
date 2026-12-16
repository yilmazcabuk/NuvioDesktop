package com.nuvio.app.features.player

import com.nuvio.app.workflows

interface PlayerTrackPreferenceStore {
    fun load(contentId: String): PersistedPlayerTrackPreference?
    fun save(contentId: String, preference: PersistedPlayerTrackPreference)
    fun loadSubtitleDelayMs(videoId: String): Int?
    fun saveSubtitleDelayMs(videoId: String, delayMs: Int)
    fun loadAudioDelayMs(audioOutputKey: String): Int?
    fun saveAudioDelayMs(audioOutputKey: String, delayMs: Int)
}

val PlayerTrackPreferenceStorage: PlayerTrackPreferenceStore get() = workflows.stores.playerTrackPreferenceStore
