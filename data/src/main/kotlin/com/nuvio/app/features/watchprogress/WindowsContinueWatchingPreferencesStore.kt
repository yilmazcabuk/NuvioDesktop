package com.nuvio.app.features.watchprogress

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.storage.Storage

class WindowsContinueWatchingPreferencesStore(storage: Storage, private val profileKeys: ProfileKeys) : ContinueWatchingPreferencesStore {
    private val store = storage.store("nuvio_continue_watching_preferences")

    override fun loadPayload(): String? =
        store.getString(profileKeys.of("continue_watching_preferences"))

    override fun savePayload(payload: String) {
        store.putString(profileKeys.of("continue_watching_preferences"), payload)
    }
}
