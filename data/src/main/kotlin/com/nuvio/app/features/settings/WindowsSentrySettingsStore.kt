package com.nuvio.app.features.settings

import com.nuvio.app.core.storage.Storage

class WindowsSentrySettingsStore(storage: Storage) : SentrySettingsStore {
    private val enabledKey = "enabled"
    private val store = storage.store("nuvio_sentry_settings")

    override fun loadEnabled(): Boolean? =
        if (store.contains(enabledKey)) store.getBoolean(enabledKey) else null

    override fun saveEnabled(enabled: Boolean) {
        store.putBoolean(enabledKey, enabled)
    }
}
