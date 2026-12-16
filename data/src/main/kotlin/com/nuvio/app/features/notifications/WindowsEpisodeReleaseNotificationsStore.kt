package com.nuvio.app.features.notifications

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.storage.Storage

class WindowsEpisodeReleaseNotificationsStore(storage: Storage, private val profileKeys: ProfileKeys) : EpisodeReleaseNotificationsStore {
    private val store = storage.store("nuvio_episode_release_notifications")

    override fun loadPayload(): String? =
        store.getString(profileKeys.of("episode_release_notifications"))

    override fun savePayload(payload: String) {
        store.putString(profileKeys.of("episode_release_notifications"), payload)
    }
}
