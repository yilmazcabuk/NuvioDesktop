package com.nuvio.app.features.downloads

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.storage.Storage

class WindowsDownloadsStore(storage: Storage, private val profileKeys: ProfileKeys) : DownloadsStore {
    private val store = storage.store("nuvio_downloads")

    override fun loadPayload(): String? =
        store.getString(profileKeys.of("downloads"))

    override fun savePayload(payload: String) {
        store.putString(profileKeys.of("downloads"), payload)
    }
}
