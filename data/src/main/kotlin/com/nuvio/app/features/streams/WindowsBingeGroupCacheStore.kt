package com.nuvio.app.features.streams

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.storage.Storage

class WindowsBingeGroupCacheStore(storage: Storage, private val profileKeys: ProfileKeys) : BingeGroupCacheStore {
    private val store = storage.store("nuvio_binge_group_cache")

    override fun load(hashedKey: String): String? =
        store.getString(profileKeys.of(hashedKey))

    override fun save(hashedKey: String, value: String) {
        store.putString(profileKeys.of(hashedKey), value)
    }

    override fun remove(hashedKey: String) {
        store.remove(profileKeys.of(hashedKey))
    }
}
