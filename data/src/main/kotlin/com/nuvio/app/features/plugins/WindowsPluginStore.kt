package com.nuvio.app.features.plugins

import com.nuvio.app.core.storage.Storage

class WindowsPluginStore(
    private val storage: Storage,
) : PluginStore {
    private val pluginsStateKey = "plugins_state"
    private val store = storage.store("nuvio_plugins")

    override fun loadState(profileId: Int): String? =
        store.getString("${pluginsStateKey}_$profileId")

    override fun saveState(profileId: Int, payload: String) {
        store.putString("${pluginsStateKey}_$profileId", payload)
    }

    override fun hasScraperCode(profileId: Int, scraperId: String): Boolean =
        store.contains(scraperCodeKey(profileId, scraperId))

    override fun loadScraperCode(profileId: Int, scraperId: String): String? =
        store.getString(scraperCodeKey(profileId, scraperId))

    override fun saveScraperCode(
        profileId: Int,
        scraperId: String,
        code: String,
        overwrite: Boolean,
    ): Boolean {
        val key = scraperCodeKey(profileId, scraperId)
        if (!overwrite && store.contains(key)) return true
        return runCatching { store.putString(key, code) }.isSuccess
    }

    override fun loadScraperSettings(scraperId: String): String? =
        store.getString("settings_${scraperId}")

    override fun saveScraperSettings(scraperId: String, payload: String) {
        store.putString("settings_${scraperId}", payload)
    }

    private fun scraperCodeKey(profileId: Int, scraperId: String): String =
        "scraper_code_${profileId}_${pluginDigestHex("SHA256", scraperId)}"
}
