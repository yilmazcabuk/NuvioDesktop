package com.nuvio.app.features.settings

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class DiscordRichPresenceRepositoryWorkflow(
    private val discordRichPresenceStorage: DiscordRichPresenceStore,
) {
    val isSupported: Boolean
        get() = DiscordRichPresencePlatform.isSupported

    private val _enabled = MutableStateFlow(false)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private var hasLoaded = false

    fun ensureLoaded() {
        if (hasLoaded) return
        hasLoaded = true
        _enabled.value = discordRichPresenceStorage.loadEnabled() ?: false
    }

    fun setEnabled(enabled: Boolean) {
        ensureLoaded()
        if (_enabled.value == enabled) return
        _enabled.value = enabled
        discordRichPresenceStorage.saveEnabled(enabled)
    }
}

val DiscordRichPresenceRepository: DiscordRichPresenceRepositoryWorkflow get() = com.nuvio.app.workflows.discordRichPresenceRepository
