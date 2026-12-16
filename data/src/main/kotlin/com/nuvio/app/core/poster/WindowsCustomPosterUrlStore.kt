package com.nuvio.app.core.poster

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.storage.Storage

class WindowsCustomPosterUrlStore(storage: Storage, private val profileKeys: ProfileKeys) : CustomPosterUrlStore {
    private val store = storage.store("nuvio_custom_poster_url")

    override fun loadPattern(): String? =
        store.getString(profileKeys.of("custom_poster_url_pattern"))

    override fun savePattern(pattern: String?) {
        store.putString(
            profileKeys.of("custom_poster_url_pattern"),
            pattern?.trim()?.takeIf(String::isNotBlank),
        )
    }

    override fun loadEnabledScreens(): Set<String>? =
        store.getStringSet(profileKeys.of("custom_poster_enabled_screens"))

    override fun saveEnabledScreens(keys: Set<String>?) {
        val key = profileKeys.of("custom_poster_enabled_screens")
        if (keys == null) store.remove(key) else store.putStringSet(key, keys)
    }
}
