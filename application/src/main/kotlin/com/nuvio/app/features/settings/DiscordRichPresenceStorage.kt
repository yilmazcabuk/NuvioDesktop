package com.nuvio.app.features.settings


object DiscordRichPresencePlatform {
    val isSupported: Boolean = true
}

interface DiscordRichPresenceStore {
    fun loadEnabled(): Boolean?
    fun saveEnabled(enabled: Boolean)
}
