package com.nuvio.app.features.shuffle

import com.nuvio.app.core.storage.profileKey
import com.nuvio.app.core.storage.Storage

class WindowsEpisodeShuffleStore(storage: Storage) : EpisodeShuffleStore {
    private val store = storage.store("episode_shuffle")

    override fun load(profileId: Int): String? =
        store.getString(profileKey("episode_shuffle", profileId))

    override fun save(profileId: Int, payload: String) {
        store.putString(profileKey("episode_shuffle", profileId), payload)
    }
}
