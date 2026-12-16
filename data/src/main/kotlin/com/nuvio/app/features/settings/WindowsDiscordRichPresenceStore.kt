package com.nuvio.app.features.settings

import com.nuvio.app.core.storage.Storage

class WindowsDiscordRichPresenceStore(storage: Storage) : DiscordRichPresenceStore {
    private val enabledKey = "enabled"
    private val store = storage.store("nuvio_discord_rich_presence")

    override fun loadEnabled(): Boolean? =
        if (store.contains(enabledKey)) store.getBoolean(enabledKey) else null

    override fun saveEnabled(enabled: Boolean) {
        store.putBoolean(enabledKey, enabled)
    }
}
