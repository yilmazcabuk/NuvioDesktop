package com.nuvio.app.features.trakt

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.storage.Storage

class WindowsTraktSettingsStore(storage: Storage, private val profileKeys: ProfileKeys) : TraktSettingsStore {
    private val store = storage.store("nuvio_trakt_settings")
    private val pendingWatchProgressSourceKey = "pending_watch_progress_source"

    override fun loadPayload(): String? =
        store.getString(profileKeys.of("trakt_settings"))

    override fun savePayload(payload: String) {
        store.putString(profileKeys.of("trakt_settings"), payload)
    }

    override fun loadPendingWatchProgressSourcePayload(profileId: Int): String? =
        store.getString(profileKeys.of(pendingWatchProgressSourceKey, profileId))

    override fun savePendingWatchProgressSourcePayload(profileId: Int, payload: String) {
        store.putString(profileKeys.of(pendingWatchProgressSourceKey, profileId), payload)
    }

    override fun clearPendingWatchProgressSourcePayload(profileId: Int) {
        store.remove(profileKeys.of(pendingWatchProgressSourceKey, profileId))
    }
}
