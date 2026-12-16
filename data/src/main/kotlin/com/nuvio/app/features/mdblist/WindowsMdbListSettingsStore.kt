package com.nuvio.app.features.mdblist

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.sync.decodeSyncBoolean
import com.nuvio.app.core.sync.decodeSyncString
import com.nuvio.app.core.sync.encodeSyncBoolean
import com.nuvio.app.core.sync.encodeSyncString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import com.nuvio.app.core.storage.Storage

class WindowsMdbListSettingsStore(storage: Storage, private val profileKeys: ProfileKeys) : MdbListSettingsStore {
    private val enabledKey = "mdblist_enabled"
    private val apiKey = "mdblist_api_key"
    private val useImdbKey = "mdblist_use_imdb"
    private val useTmdbKey = "mdblist_use_tmdb"
    private val useTomatoesKey = "mdblist_use_tomatoes"
    private val useMetacriticKey = "mdblist_use_metacritic"
    private val useTraktKey = "mdblist_use_trakt"
    private val useLetterboxdKey = "mdblist_use_letterboxd"
    private val useAudienceKey = "mdblist_use_audience"
    private val useMalKey = "mdblist_use_mal"
    private val showOnHeroKey = "mdblist_show_on_hero"
    private val syncKeys = listOf(
        enabledKey,
        apiKey,
        useImdbKey,
        useTmdbKey,
        useTomatoesKey,
        useMetacriticKey,
        useTraktKey,
        useLetterboxdKey,
        useAudienceKey,
        useMalKey,
        showOnHeroKey,
    )
    private val store = storage.store("nuvio_mdblist_settings")

    override fun loadEnabled(): Boolean? = loadBoolean(enabledKey)
    override fun saveEnabled(enabled: Boolean) = saveBoolean(enabledKey, enabled)
    override fun loadApiKey(): String? = loadString(apiKey)
    override fun saveApiKey(apiKey: String) = saveString(this.apiKey, apiKey)
    override fun loadUseImdb(): Boolean? = loadBoolean(useImdbKey)
    override fun saveUseImdb(enabled: Boolean) = saveBoolean(useImdbKey, enabled)
    override fun loadUseTmdb(): Boolean? = loadBoolean(useTmdbKey)
    override fun saveUseTmdb(enabled: Boolean) = saveBoolean(useTmdbKey, enabled)
    override fun loadUseTomatoes(): Boolean? = loadBoolean(useTomatoesKey)
    override fun saveUseTomatoes(enabled: Boolean) = saveBoolean(useTomatoesKey, enabled)
    override fun loadUseMetacritic(): Boolean? = loadBoolean(useMetacriticKey)
    override fun saveUseMetacritic(enabled: Boolean) = saveBoolean(useMetacriticKey, enabled)
    override fun loadUseTrakt(): Boolean? = loadBoolean(useTraktKey)
    override fun saveUseTrakt(enabled: Boolean) = saveBoolean(useTraktKey, enabled)
    override fun loadUseLetterboxd(): Boolean? = loadBoolean(useLetterboxdKey)
    override fun saveUseLetterboxd(enabled: Boolean) = saveBoolean(useLetterboxdKey, enabled)
    override fun loadUseAudience(): Boolean? = loadBoolean(useAudienceKey)
    override fun saveUseAudience(enabled: Boolean) = saveBoolean(useAudienceKey, enabled)
    override fun loadUseMal(): Boolean? = loadBoolean(useMalKey)
    override fun saveUseMal(enabled: Boolean) = saveBoolean(useMalKey, enabled)
    override fun loadShowOnHero(): Boolean? = loadBoolean(showOnHeroKey)
    override fun saveShowOnHero(enabled: Boolean) = saveBoolean(showOnHeroKey, enabled)

    private fun loadString(key: String): String? = store.getString(profileKeys.of(key))
    private fun saveString(key: String, value: String) = store.putString(profileKeys.of(key), value)
    private fun loadBoolean(key: String): Boolean? = store.getBoolean(profileKeys.of(key))
    private fun saveBoolean(key: String, value: Boolean) = store.putBoolean(profileKeys.of(key), value)

    override fun exportToSyncPayload(): JsonObject = buildJsonObject {
        loadEnabled()?.let { put(enabledKey, encodeSyncBoolean(it)) }
        loadApiKey()?.let { put(apiKey, encodeSyncString(it)) }
        loadUseImdb()?.let { put(useImdbKey, encodeSyncBoolean(it)) }
        loadUseTmdb()?.let { put(useTmdbKey, encodeSyncBoolean(it)) }
        loadUseTomatoes()?.let { put(useTomatoesKey, encodeSyncBoolean(it)) }
        loadUseMetacritic()?.let { put(useMetacriticKey, encodeSyncBoolean(it)) }
        loadUseTrakt()?.let { put(useTraktKey, encodeSyncBoolean(it)) }
        loadUseLetterboxd()?.let { put(useLetterboxdKey, encodeSyncBoolean(it)) }
        loadUseAudience()?.let { put(useAudienceKey, encodeSyncBoolean(it)) }
        loadUseMal()?.let { put(useMalKey, encodeSyncBoolean(it)) }
        loadShowOnHero()?.let { put(showOnHeroKey, encodeSyncBoolean(it)) }
    }

    override fun replaceFromSyncPayload(payload: JsonObject) {
        store.removeAll(syncKeys.map(profileKeys::of))
        payload.decodeSyncBoolean(enabledKey)?.let(::saveEnabled)
        payload.decodeSyncString(apiKey)?.let(::saveApiKey)
        payload.decodeSyncBoolean(useImdbKey)?.let(::saveUseImdb)
        payload.decodeSyncBoolean(useTmdbKey)?.let(::saveUseTmdb)
        payload.decodeSyncBoolean(useTomatoesKey)?.let(::saveUseTomatoes)
        payload.decodeSyncBoolean(useMetacriticKey)?.let(::saveUseMetacritic)
        payload.decodeSyncBoolean(useTraktKey)?.let(::saveUseTrakt)
        payload.decodeSyncBoolean(useLetterboxdKey)?.let(::saveUseLetterboxd)
        payload.decodeSyncBoolean(useAudienceKey)?.let(::saveUseAudience)
        payload.decodeSyncBoolean(useMalKey)?.let(::saveUseMal)
        payload.decodeSyncBoolean(showOnHeroKey)?.let(::saveShowOnHero)
    }
}
