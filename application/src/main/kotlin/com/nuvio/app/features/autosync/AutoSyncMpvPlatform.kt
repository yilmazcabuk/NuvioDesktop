package com.nuvio.app.features.autosync

/** What an mpv player needs from its platform to apply AutoSync results. */
interface AutoSyncMpvPlatform {
    /**
     * Writes [content] to the subtitle cache as [fileName], deletes the other files whose names
     * start with [stalePrefix], and returns the written file's path, or null when it cannot be written.
     */
    suspend fun writeSubtitleFile(fileName: String, stalePrefix: String, content: String): String?
}

val DesktopAutoSyncMpvPlatform: AutoSyncMpvPlatform get() = com.nuvio.app.adapters.subtitleFiles
