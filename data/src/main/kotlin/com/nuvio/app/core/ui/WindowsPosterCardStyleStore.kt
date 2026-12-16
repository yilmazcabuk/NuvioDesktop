package com.nuvio.app.core.ui

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.storage.Storage

class WindowsPosterCardStyleStore(storage: Storage, private val profileKeys: ProfileKeys) : PosterCardStyleStore {
    private val store = storage.store("nuvio_poster_card_style")

    override fun loadPayload(): String? =
        store.getString(profileKeys.of("poster_card_style"))

    override fun savePayload(payload: String) {
        store.putString(profileKeys.of("poster_card_style"), payload)
    }
}
