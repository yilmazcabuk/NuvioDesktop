package com.nuvio.app.features.streams

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.sync.decodeSyncBoolean
import com.nuvio.app.core.sync.decodeSyncString
import com.nuvio.app.core.sync.encodeSyncBoolean
import com.nuvio.app.core.sync.encodeSyncString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import com.nuvio.app.core.storage.Storage

class WindowsStreamBadgeSettingsStore(storage: Storage, private val profileKeys: ProfileKeys) : StreamBadgeSettingsStore {
    private val streamBadgeRulesKey = "stream_badge_rules"
    private val showFileSizeBadgesKey = "show_file_size_badges"
    private val showAddonLogoKey = "show_addon_logo"
    private val showInPlayerKey = "show_badges_in_player"
    private val playerBadgeSourceKey = "player_badge_source"
    private val streamBackgroundModeKey = "stream_background_mode"
    private val streamBadgePlacementKey = "stream_badge_placement"
    private val legacyDebridStreamBadgeRulesKey = "debrid_stream_badge_rules"
    private val syncKeys = listOf(streamBadgeRulesKey, showFileSizeBadgesKey, showInPlayerKey, playerBadgeSourceKey, streamBadgePlacementKey, streamBackgroundModeKey)
    private val store = storage.store("nuvio_stream_badge_settings")
    private val legacyDebridStore = storage.store("nuvio_debrid_settings")

    override fun loadStreamBadgeRules(): String? = loadString(streamBadgeRulesKey)
    override fun saveStreamBadgeRules(rules: String) = saveString(streamBadgeRulesKey, rules)
    override fun loadShowFileSizeBadges(): Boolean? = loadBoolean(showFileSizeBadgesKey)
    override fun saveShowFileSizeBadges(enabled: Boolean) = saveBoolean(showFileSizeBadgesKey, enabled)
    override fun loadShowAddonLogo(): Boolean? = loadBoolean(showAddonLogoKey)
    override fun saveShowAddonLogo(enabled: Boolean) = saveBoolean(showAddonLogoKey, enabled)
    override fun loadShowInPlayer(): Boolean? = loadBoolean(showInPlayerKey)
    override fun saveShowInPlayer(enabled: Boolean) = saveBoolean(showInPlayerKey, enabled)
    override fun loadPlayerBadgeSource(): String? = loadString(playerBadgeSourceKey)
    override fun savePlayerBadgeSource(source: String) = saveString(playerBadgeSourceKey, source)
    override fun loadStreamBackgroundMode(): String? = loadString(streamBackgroundModeKey)
    override fun saveStreamBackgroundMode(mode: String) = saveString(streamBackgroundModeKey, mode)
    override fun loadStreamBadgePlacement(): String? = loadString(streamBadgePlacementKey)
    override fun saveStreamBadgePlacement(placement: String) = saveString(streamBadgePlacementKey, placement)

    override fun loadLegacyDebridStreamBadgeRules(): String? =
        legacyDebridStore.getString(profileKeys.of(legacyDebridStreamBadgeRulesKey))

    override fun clearLegacyDebridStreamBadgeRules() {
        legacyDebridStore.remove(profileKeys.of(legacyDebridStreamBadgeRulesKey))
    }

    private fun loadString(key: String): String? = store.getString(profileKeys.of(key))
    private fun saveString(key: String, value: String) = store.putString(profileKeys.of(key), value)
    private fun loadBoolean(key: String): Boolean? = store.getBoolean(profileKeys.of(key))
    private fun saveBoolean(key: String, value: Boolean) = store.putBoolean(profileKeys.of(key), value)

    override fun exportToSyncPayload(): JsonObject = buildJsonObject {
        loadStreamBadgeRules()?.let { put(streamBadgeRulesKey, encodeSyncString(it)) }
        loadShowFileSizeBadges()?.let { put(showFileSizeBadgesKey, encodeSyncBoolean(it)) }
        loadShowInPlayer()?.let { put(showInPlayerKey, encodeSyncBoolean(it)) }
        loadPlayerBadgeSource()?.let { put(playerBadgeSourceKey, encodeSyncString(it)) }
        loadStreamBackgroundMode()?.let { put(streamBackgroundModeKey, encodeSyncString(it)) }
        loadStreamBadgePlacement()?.let { put(streamBadgePlacementKey, encodeSyncString(it)) }
    }

    override fun replaceFromSyncPayload(payload: JsonObject) {
        store.removeAll(syncKeys.map(profileKeys::of))
        payload.decodeSyncString(streamBadgeRulesKey)?.let(::saveStreamBadgeRules)
        payload.decodeSyncBoolean(showFileSizeBadgesKey)?.let(::saveShowFileSizeBadges)
        payload.decodeSyncBoolean(showInPlayerKey)?.let(::saveShowInPlayer)
        payload.decodeSyncString(playerBadgeSourceKey)?.let(::savePlayerBadgeSource)
        payload.decodeSyncString(streamBackgroundModeKey)?.let(::saveStreamBackgroundMode)
        payload.decodeSyncString(streamBadgePlacementKey)?.let(::saveStreamBadgePlacement)
    }
}
