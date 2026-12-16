package com.nuvio.app.features.watchprogress

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.storage.Storage

class WindowsContinueWatchingEnrichmentStore(storage: Storage, private val profileKeys: ProfileKeys) : ContinueWatchingEnrichmentStore {
    private val store = storage.store("nuvio_continue_watching_enrichment")

    override fun loadPayload(key: String): String? =
        store.getString(profileKeys.of(key.scopedKey()))

    override fun savePayload(key: String, payload: String) {
        store.putString(profileKeys.of(key.scopedKey()), payload)
    }

    override fun removePayload(key: String) {
        store.remove(profileKeys.of(key.scopedKey()))
    }

    private fun String.scopedKey(): String = "continue_watching_enrichment_$this"
}
