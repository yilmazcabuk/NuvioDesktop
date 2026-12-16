package com.nuvio.app.features.library

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.storage.Storage

class WindowsLibraryDisplaySettingsStore(storage: Storage, private val profileKeys: ProfileKeys) : LibraryDisplaySettingsStore {
    private val payloadKey = "library_display_settings_payload"
    private val store = storage.store("nuvio_library_display_settings")

    override fun loadPayload(): String? =
        store.getString(profileKeys.of(payloadKey))

    override fun savePayload(payload: String) {
        store.putString(profileKeys.of(payloadKey), payload)
    }
}
