package com.nuvio.app.features.details

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.storage.Storage

class WindowsMetaScreenSettingsStore(storage: Storage, private val profileKeys: ProfileKeys) : MetaScreenSettingsStore {
    private val store = storage.store("nuvio_meta_screen_settings")

    override fun loadPayload(): String? =
        store.getString(profileKeys.of("meta_screen_settings"))

    override fun savePayload(payload: String) {
        store.putString(profileKeys.of("meta_screen_settings"), payload)
    }
}
