package com.nuvio.app.features.watchprogress


interface ResumePromptStore {
    fun loadWasInPlayer(): Boolean
    fun saveWasInPlayer(value: Boolean)
    fun loadLastPlayerVideoId(): String?
    fun saveLastPlayerVideoId(videoId: String?)
}
