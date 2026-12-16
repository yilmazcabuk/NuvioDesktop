package com.nuvio.app.core.ui

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.storage.Storage

class WindowsCardDepthStyleStore(storage: Storage, private val profileKeys: ProfileKeys) : CardDepthStyleStore {
    private val payloadKey = "card_depth_style_payload"
    private val store = storage.store("nuvio_card_depth_style")

    override fun loadPayload(): String? =
        store.getString(profileKeys.of(payloadKey))

    override fun savePayload(payload: String) {
        store.putString(profileKeys.of(payloadKey), payload)
    }
}
