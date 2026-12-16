package com.nuvio.app.features.tmdb

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.sync.decodeSyncBoolean
import com.nuvio.app.core.sync.decodeSyncString
import com.nuvio.app.core.sync.encodeSyncBoolean
import com.nuvio.app.core.sync.encodeSyncString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import com.nuvio.app.core.storage.Storage

class WindowsTmdbSettingsStore(storage: Storage, private val profileKeys: ProfileKeys) : TmdbSettingsStore {
    private val enabledKey = "tmdb_enabled"
    private val apiKeyKey = "tmdb_api_key"
    private val languageKey = "tmdb_language"
    private val useTrailersKey = "tmdb_use_trailers"
    private val useArtworkKey = "tmdb_use_artwork"
    private val useBasicInfoKey = "tmdb_use_basic_info"
    private val useDetailsKey = "tmdb_use_details"
    private val useCreditsKey = "tmdb_use_credits"
    private val useProductionsKey = "tmdb_use_productions"
    private val useNetworksKey = "tmdb_use_networks"
    private val useEpisodesKey = "tmdb_use_episodes"
    private val useSeasonPostersKey = "tmdb_use_season_posters"
    private val useMoreLikeThisKey = "tmdb_use_more_like_this"
    private val useCollectionsKey = "tmdb_use_collections"
    private val syncKeys = listOf(
        enabledKey,
        languageKey,
        useTrailersKey,
        useArtworkKey,
        useBasicInfoKey,
        useDetailsKey,
        useCreditsKey,
        useProductionsKey,
        useNetworksKey,
        useEpisodesKey,
        useSeasonPostersKey,
        useMoreLikeThisKey,
        useCollectionsKey,
    )
    private val store = storage.store("nuvio_tmdb_settings")

    override fun loadEnabled(): Boolean? = loadBoolean(enabledKey)
    override fun saveEnabled(enabled: Boolean) = saveBoolean(enabledKey, enabled)
    override fun loadApiKey(): String? = loadString(apiKeyKey)
    override fun saveApiKey(apiKey: String) = saveString(apiKeyKey, apiKey)
    override fun loadLanguage(): String? = loadString(languageKey)
    override fun saveLanguage(language: String) = saveString(languageKey, language)
    override fun loadUseTrailers(): Boolean? = loadBoolean(useTrailersKey)
    override fun saveUseTrailers(enabled: Boolean) = saveBoolean(useTrailersKey, enabled)
    override fun loadUseArtwork(): Boolean? = loadBoolean(useArtworkKey)
    override fun saveUseArtwork(enabled: Boolean) = saveBoolean(useArtworkKey, enabled)
    override fun loadUseBasicInfo(): Boolean? = loadBoolean(useBasicInfoKey)
    override fun saveUseBasicInfo(enabled: Boolean) = saveBoolean(useBasicInfoKey, enabled)
    override fun loadUseDetails(): Boolean? = loadBoolean(useDetailsKey)
    override fun saveUseDetails(enabled: Boolean) = saveBoolean(useDetailsKey, enabled)
    override fun loadUseCredits(): Boolean? = loadBoolean(useCreditsKey)
    override fun saveUseCredits(enabled: Boolean) = saveBoolean(useCreditsKey, enabled)
    override fun loadUseProductions(): Boolean? = loadBoolean(useProductionsKey)
    override fun saveUseProductions(enabled: Boolean) = saveBoolean(useProductionsKey, enabled)
    override fun loadUseNetworks(): Boolean? = loadBoolean(useNetworksKey)
    override fun saveUseNetworks(enabled: Boolean) = saveBoolean(useNetworksKey, enabled)
    override fun loadUseEpisodes(): Boolean? = loadBoolean(useEpisodesKey)
    override fun saveUseEpisodes(enabled: Boolean) = saveBoolean(useEpisodesKey, enabled)
    override fun loadUseSeasonPosters(): Boolean? = loadBoolean(useSeasonPostersKey)
    override fun saveUseSeasonPosters(enabled: Boolean) = saveBoolean(useSeasonPostersKey, enabled)
    override fun loadUseMoreLikeThis(): Boolean? = loadBoolean(useMoreLikeThisKey)
    override fun saveUseMoreLikeThis(enabled: Boolean) = saveBoolean(useMoreLikeThisKey, enabled)
    override fun loadUseCollections(): Boolean? = loadBoolean(useCollectionsKey)
    override fun saveUseCollections(enabled: Boolean) = saveBoolean(useCollectionsKey, enabled)

    private fun loadString(key: String): String? = store.getString(profileKeys.of(key))
    private fun saveString(key: String, value: String) = store.putString(profileKeys.of(key), value)
    private fun loadBoolean(key: String): Boolean? = store.getBoolean(profileKeys.of(key))
    private fun saveBoolean(key: String, value: Boolean) = store.putBoolean(profileKeys.of(key), value)

    override fun exportToSyncPayload(): JsonObject = buildJsonObject {
        loadEnabled()?.let { put(enabledKey, encodeSyncBoolean(it)) }
        loadLanguage()?.let { put(languageKey, encodeSyncString(it)) }
        loadUseTrailers()?.let { put(useTrailersKey, encodeSyncBoolean(it)) }
        loadUseArtwork()?.let { put(useArtworkKey, encodeSyncBoolean(it)) }
        loadUseBasicInfo()?.let { put(useBasicInfoKey, encodeSyncBoolean(it)) }
        loadUseDetails()?.let { put(useDetailsKey, encodeSyncBoolean(it)) }
        loadUseCredits()?.let { put(useCreditsKey, encodeSyncBoolean(it)) }
        loadUseProductions()?.let { put(useProductionsKey, encodeSyncBoolean(it)) }
        loadUseNetworks()?.let { put(useNetworksKey, encodeSyncBoolean(it)) }
        loadUseEpisodes()?.let { put(useEpisodesKey, encodeSyncBoolean(it)) }
        loadUseSeasonPosters()?.let { put(useSeasonPostersKey, encodeSyncBoolean(it)) }
        loadUseMoreLikeThis()?.let { put(useMoreLikeThisKey, encodeSyncBoolean(it)) }
        loadUseCollections()?.let { put(useCollectionsKey, encodeSyncBoolean(it)) }
    }

    override fun replaceFromSyncPayload(payload: JsonObject) {
        store.removeAll(syncKeys.map(profileKeys::of))
        payload.decodeSyncBoolean(enabledKey)?.let(::saveEnabled)
        payload.decodeSyncString(languageKey)?.let(::saveLanguage)
        payload.decodeSyncBoolean(useTrailersKey)?.let(::saveUseTrailers)
        payload.decodeSyncBoolean(useArtworkKey)?.let(::saveUseArtwork)
        payload.decodeSyncBoolean(useBasicInfoKey)?.let(::saveUseBasicInfo)
        payload.decodeSyncBoolean(useDetailsKey)?.let(::saveUseDetails)
        payload.decodeSyncBoolean(useCreditsKey)?.let(::saveUseCredits)
        payload.decodeSyncBoolean(useProductionsKey)?.let(::saveUseProductions)
        payload.decodeSyncBoolean(useNetworksKey)?.let(::saveUseNetworks)
        payload.decodeSyncBoolean(useEpisodesKey)?.let(::saveUseEpisodes)
        payload.decodeSyncBoolean(useSeasonPostersKey)?.let(::saveUseSeasonPosters)
        payload.decodeSyncBoolean(useMoreLikeThisKey)?.let(::saveUseMoreLikeThis)
        payload.decodeSyncBoolean(useCollectionsKey)?.let(::saveUseCollections)
    }
}
