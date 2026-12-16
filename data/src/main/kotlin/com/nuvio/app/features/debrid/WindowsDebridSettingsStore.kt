package com.nuvio.app.features.debrid

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.sync.decodeSyncBoolean
import com.nuvio.app.core.sync.decodeSyncInt
import com.nuvio.app.core.sync.decodeSyncString
import com.nuvio.app.core.sync.encodeSyncBoolean
import com.nuvio.app.core.sync.encodeSyncInt
import com.nuvio.app.core.sync.encodeSyncString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import com.nuvio.app.core.storage.Storage

class WindowsDebridSettingsStore(storage: Storage, private val profileKeys: ProfileKeys) : DebridSettingsStore {
    private val enabledKey = "debrid_enabled"
    private val cloudLibraryEnabledKey = "debrid_cloud_library_enabled"
    private val preferredResolverProviderIdKey = "debrid_preferred_resolver_provider_id"
    private val torboxApiKeyKey = "debrid_torbox_api_key"
    private val realDebridApiKeyKey = "debrid_real_debrid_api_key"
    private val instantPlaybackPreparationLimitKey = "debrid_instant_playback_preparation_limit"
    private val streamMaxResultsKey = "debrid_stream_max_results"
    private val streamSortModeKey = "debrid_stream_sort_mode"
    private val streamMinimumQualityKey = "debrid_stream_minimum_quality"
    private val streamDolbyVisionFilterKey = "debrid_stream_dolby_vision_filter"
    private val streamHdrFilterKey = "debrid_stream_hdr_filter"
    private val streamCodecFilterKey = "debrid_stream_codec_filter"
    private val streamPreferencesKey = "debrid_stream_preferences"
    private val streamNameTemplateKey = "debrid_stream_name_template"
    private val streamDescriptionTemplateKey = "debrid_stream_description_template"
    private val pendingDeviceAuthorizationPrefix = "debrid_pending_device_authorization_"
    private val store = storage.store("nuvio_debrid_settings")

    override fun loadEnabled(): Boolean? = loadBoolean(enabledKey)
    override fun saveEnabled(enabled: Boolean) = saveBoolean(enabledKey, enabled)
    override fun loadCloudLibraryEnabled(): Boolean? = loadBoolean(cloudLibraryEnabledKey)
    override fun saveCloudLibraryEnabled(enabled: Boolean) = saveBoolean(cloudLibraryEnabledKey, enabled)
    override fun loadPreferredResolverProviderId(): String? = loadString(preferredResolverProviderIdKey)
    override fun savePreferredResolverProviderId(providerId: String) = saveString(preferredResolverProviderIdKey, providerId)
    override fun loadProviderApiKey(providerId: String): String? = loadString(providerApiKeyKey(providerId))
    override fun saveProviderApiKey(providerId: String, apiKey: String) = saveString(providerApiKeyKey(providerId), apiKey)
    override fun loadTorboxApiKey(): String? = loadProviderApiKey(DebridProviders.TORBOX_ID)
    override fun saveTorboxApiKey(apiKey: String) = saveProviderApiKey(DebridProviders.TORBOX_ID, apiKey)
    override fun loadRealDebridApiKey(): String? = loadProviderApiKey(DebridProviders.REAL_DEBRID_ID)
    override fun saveRealDebridApiKey(apiKey: String) = saveProviderApiKey(DebridProviders.REAL_DEBRID_ID, apiKey)
    override fun loadInstantPlaybackPreparationLimit(): Int? = loadInt(instantPlaybackPreparationLimitKey)
    override fun saveInstantPlaybackPreparationLimit(limit: Int) = saveInt(instantPlaybackPreparationLimitKey, limit)
    override fun loadStreamMaxResults(): Int? = loadInt(streamMaxResultsKey)
    override fun saveStreamMaxResults(maxResults: Int) = saveInt(streamMaxResultsKey, maxResults)
    override fun loadStreamSortMode(): String? = loadString(streamSortModeKey)
    override fun saveStreamSortMode(mode: String) = saveString(streamSortModeKey, mode)
    override fun loadStreamMinimumQuality(): String? = loadString(streamMinimumQualityKey)
    override fun saveStreamMinimumQuality(quality: String) = saveString(streamMinimumQualityKey, quality)
    override fun loadStreamDolbyVisionFilter(): String? = loadString(streamDolbyVisionFilterKey)
    override fun saveStreamDolbyVisionFilter(filter: String) = saveString(streamDolbyVisionFilterKey, filter)
    override fun loadStreamHdrFilter(): String? = loadString(streamHdrFilterKey)
    override fun saveStreamHdrFilter(filter: String) = saveString(streamHdrFilterKey, filter)
    override fun loadStreamCodecFilter(): String? = loadString(streamCodecFilterKey)
    override fun saveStreamCodecFilter(filter: String) = saveString(streamCodecFilterKey, filter)
    override fun loadStreamPreferences(): String? = loadString(streamPreferencesKey)
    override fun saveStreamPreferences(preferences: String) = saveString(streamPreferencesKey, preferences)
    override fun loadStreamNameTemplate(): String? = loadString(streamNameTemplateKey)
    override fun saveStreamNameTemplate(template: String) = saveString(streamNameTemplateKey, template)
    override fun loadStreamDescriptionTemplate(): String? = loadString(streamDescriptionTemplateKey)
    override fun saveStreamDescriptionTemplate(template: String) = saveString(streamDescriptionTemplateKey, template)
    override fun loadPendingDeviceAuthorization(providerId: String): String? =
        loadString(pendingDeviceAuthorizationKey(providerId))

    override fun savePendingDeviceAuthorization(providerId: String, payload: String) =
        saveString(pendingDeviceAuthorizationKey(providerId), payload)

    override fun clearPendingDeviceAuthorization(providerId: String) =
        store.remove(profileKeys.of(pendingDeviceAuthorizationKey(providerId)))

    private fun loadBoolean(key: String): Boolean? = store.getBoolean(profileKeys.of(key))
    private fun saveBoolean(key: String, value: Boolean) = store.putBoolean(profileKeys.of(key), value)
    private fun loadInt(key: String): Int? = store.getInt(profileKeys.of(key))
    private fun saveInt(key: String, value: Int) = store.putInt(profileKeys.of(key), value)
    private fun loadString(key: String): String? = store.getString(profileKeys.of(key))
    private fun saveString(key: String, value: String) = store.putString(profileKeys.of(key), value)

    override fun exportToSyncPayload(): JsonObject = buildJsonObject {
        loadEnabled()?.let { put(enabledKey, encodeSyncBoolean(it)) }
        loadCloudLibraryEnabled()?.let { put(cloudLibraryEnabledKey, encodeSyncBoolean(it)) }
        loadPreferredResolverProviderId()?.let { put(preferredResolverProviderIdKey, encodeSyncString(it)) }
        DebridProviders.all().forEach { provider ->
            loadProviderApiKey(provider.id)?.let { put(providerApiKeyKey(provider.id), encodeSyncString(it)) }
        }
        loadInstantPlaybackPreparationLimit()?.let { put(instantPlaybackPreparationLimitKey, encodeSyncInt(it)) }
        loadStreamMaxResults()?.let { put(streamMaxResultsKey, encodeSyncInt(it)) }
        loadStreamSortMode()?.let { put(streamSortModeKey, encodeSyncString(it)) }
        loadStreamMinimumQuality()?.let { put(streamMinimumQualityKey, encodeSyncString(it)) }
        loadStreamDolbyVisionFilter()?.let { put(streamDolbyVisionFilterKey, encodeSyncString(it)) }
        loadStreamHdrFilter()?.let { put(streamHdrFilterKey, encodeSyncString(it)) }
        loadStreamCodecFilter()?.let { put(streamCodecFilterKey, encodeSyncString(it)) }
        loadStreamPreferences()?.let { put(streamPreferencesKey, encodeSyncString(it)) }
        loadStreamNameTemplate()?.let { put(streamNameTemplateKey, encodeSyncString(it)) }
        loadStreamDescriptionTemplate()?.let { put(streamDescriptionTemplateKey, encodeSyncString(it)) }
    }

    override fun replaceFromSyncPayload(payload: JsonObject) {
        store.removeAll(syncKeys().map(profileKeys::of))
        payload.decodeSyncBoolean(enabledKey)?.let(::saveEnabled)
        payload.decodeSyncBoolean(cloudLibraryEnabledKey)?.let(::saveCloudLibraryEnabled)
        payload.decodeSyncString(preferredResolverProviderIdKey)?.let(::savePreferredResolverProviderId)
        DebridProviders.all().forEach { provider ->
            payload.decodeSyncString(providerApiKeyKey(provider.id))?.let { saveProviderApiKey(provider.id, it) }
        }
        payload.decodeSyncInt(instantPlaybackPreparationLimitKey)?.let(::saveInstantPlaybackPreparationLimit)
        payload.decodeSyncInt(streamMaxResultsKey)?.let(::saveStreamMaxResults)
        payload.decodeSyncString(streamSortModeKey)?.let(::saveStreamSortMode)
        payload.decodeSyncString(streamMinimumQualityKey)?.let(::saveStreamMinimumQuality)
        payload.decodeSyncString(streamDolbyVisionFilterKey)?.let(::saveStreamDolbyVisionFilter)
        payload.decodeSyncString(streamHdrFilterKey)?.let(::saveStreamHdrFilter)
        payload.decodeSyncString(streamCodecFilterKey)?.let(::saveStreamCodecFilter)
        payload.decodeSyncString(streamPreferencesKey)?.let(::saveStreamPreferences)
        payload.decodeSyncString(streamNameTemplateKey)?.let(::saveStreamNameTemplate)
        payload.decodeSyncString(streamDescriptionTemplateKey)?.let(::saveStreamDescriptionTemplate)
    }

    private fun syncKeys(): List<String> =
        listOf(
            enabledKey,
            cloudLibraryEnabledKey,
            preferredResolverProviderIdKey,
            instantPlaybackPreparationLimitKey,
            streamMaxResultsKey,
            streamSortModeKey,
            streamMinimumQualityKey,
            streamDolbyVisionFilterKey,
            streamHdrFilterKey,
            streamCodecFilterKey,
            streamPreferencesKey,
            streamNameTemplateKey,
            streamDescriptionTemplateKey,
        ) + DebridProviders.all().map { providerApiKeyKey(it.id) }

    private fun providerApiKeyKey(providerId: String): String {
        val normalized = DebridProviders.byId(providerId)?.id
            ?: providerId.trim().lowercase().replace(Regex("[^a-z0-9_]+"), "_")
        return when (normalized) {
            DebridProviders.TORBOX_ID -> torboxApiKeyKey
            DebridProviders.REAL_DEBRID_ID -> realDebridApiKeyKey
            else -> "debrid_${normalized}_api_key"
        }
    }

    private fun pendingDeviceAuthorizationKey(providerId: String): String {
        val normalized = DebridProviders.byId(providerId)?.id
            ?: providerId.trim().lowercase().replace(Regex("[^a-z0-9_]+"), "_")
        return "$pendingDeviceAuthorizationPrefix$normalized"
    }
}
