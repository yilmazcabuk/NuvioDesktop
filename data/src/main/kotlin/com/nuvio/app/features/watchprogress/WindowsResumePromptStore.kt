package com.nuvio.app.features.watchprogress

import com.nuvio.app.core.storage.Storage

class WindowsResumePromptStore(storage: Storage) : ResumePromptStore {
    private val store = storage.store("nuvio_resume_prompt")

    override fun loadWasInPlayer(): Boolean =
        store.getBoolean("was_in_player") ?: false

    override fun saveWasInPlayer(value: Boolean) {
        store.putBoolean("was_in_player", value)
    }

    override fun loadLastPlayerVideoId(): String? =
        store.getString("last_player_video_id")

    override fun saveLastPlayerVideoId(videoId: String?) {
        store.putString("last_player_video_id", videoId?.takeIf { it.isNotBlank() })
    }
}
