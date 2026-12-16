package com.nuvio.app.features.streams

import com.nuvio.app.core.i18n.localizedBadgeEnterUrl
import com.nuvio.app.core.i18n.localizedBadgeImportFailed
import com.nuvio.app.core.i18n.localizedBadgeImportLimit
import com.nuvio.app.core.i18n.localizedBadgeUrlSchemeInvalid
import com.nuvio.app.features.addons.AddonHttp
import com.nuvio.app.features.addons.httpGetText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class StreamBadgeSettingsUiState(
    val rules: StreamBadgeRules = StreamBadgeRules(),
    val showFileSizeBadges: Boolean = true,
    val showAddonLogo: Boolean = false,
    val showInPlayer: Boolean = false,
    val playerBadgeSource: String = "",
    val badgePlacement: StreamBadgePlacement = StreamBadgePlacement.BOTTOM,
    val backgroundMode: StreamBackgroundMode = StreamBackgroundMode.Normal,
)

enum class StreamBackgroundMode {
    Normal,
    Cinematic,
}

enum class StreamBadgePlacement {
    TOP,
    BOTTOM,
}

class StreamBadgeSettingsRepositoryWorkflow(
    private val streamBadgeSettingsStorage: StreamBadgeSettingsStore,
    private val addonHttp: AddonHttp,
) {
    private val _uiState = MutableStateFlow(StreamBadgeSettingsUiState())
    val uiState: StateFlow<StreamBadgeSettingsUiState> = _uiState.asStateFlow()

    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private var hasLoaded = false
    private var streamBadgeRules = StreamBadgeRules()
    private var showFileSizeBadges = true
    private var showAddonLogo = false
    private var showInPlayer = false
    private var playerBadgeSource = ""
    private var badgePlacement = StreamBadgePlacement.BOTTOM
    private var backgroundMode = StreamBackgroundMode.Normal

    fun ensureLoaded() {
        if (hasLoaded) return
        loadFromDisk()
    }

    fun onProfileChanged() {
        loadFromDisk()
    }

    fun clearLocalState() {
        hasLoaded = false
        streamBadgeRules = StreamBadgeRules()
        showFileSizeBadges = true
        showAddonLogo = false
        showInPlayer = false
        playerBadgeSource = ""
        badgePlacement = StreamBadgePlacement.BOTTOM
        backgroundMode = StreamBackgroundMode.Normal
        _uiState.value = StreamBadgeSettingsUiState()
    }

    fun snapshot(): StreamBadgeRules {
        ensureLoaded()
        return _uiState.value.rules
    }

    fun showFileSizeBadgesSnapshot(): Boolean {
        ensureLoaded()
        return _uiState.value.showFileSizeBadges
    }

    fun badgePlacementSnapshot(): StreamBadgePlacement {
        ensureLoaded()
        return _uiState.value.badgePlacement
    }

    suspend fun importStreamBadgeRulesFromUrl(url: String): StreamBadgeImportResult {
        ensureLoaded()
        val normalizedUrl = url.trim()
        if (normalizedUrl.isBlank()) {
            return StreamBadgeImportResult.Error(localizedBadgeEnterUrl())
        }
        if (!normalizedUrl.startsWith("https://", ignoreCase = true) &&
            !normalizedUrl.startsWith("http://", ignoreCase = true)
        ) {
            return StreamBadgeImportResult.Error(localizedBadgeUrlSchemeInvalid())
        }

        return try {
            val currentRules = streamBadgeRules.normalized()
            val isExistingImport = currentRules.imports.any { import ->
                import.sourceUrl.equals(normalizedUrl, ignoreCase = true)
            }
            if (!isExistingImport && currentRules.imports.size >= STREAM_BADGE_IMPORT_LIMIT) {
                return StreamBadgeImportResult.Error(localizedBadgeImportLimit(STREAM_BADGE_IMPORT_LIMIT))
            }
            val payload = addonHttp.httpGetText(normalizedUrl)
            val parsedImport = StreamBadgeRulesParser.parse(
                sourceUrl = normalizedUrl,
                payload = payload,
            )
            streamBadgeRules = currentRules.upsert(parsedImport, activate = true)
            saveStreamBadgeRules()
            publish()
            StreamBadgeImportResult.Success(streamBadgeRules)
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            StreamBadgeImportResult.Error(error.message ?: localizedBadgeImportFailed())
        }
    }

    fun setActiveStreamBadgeRulesSource(sourceUrl: String) {
        ensureLoaded()
        val currentRules = streamBadgeRules.normalized()
        val nextRules = currentRules.setActiveSource(sourceUrl)
        if (nextRules == currentRules) return
        streamBadgeRules = nextRules
        saveStreamBadgeRules()
        publish()
    }

    fun deleteStreamBadgeRulesSource(sourceUrl: String) {
        ensureLoaded()
        val currentRules = streamBadgeRules.normalized()
        val nextRules = currentRules.removeSource(sourceUrl)
        if (nextRules == currentRules) return
        streamBadgeRules = nextRules
        saveStreamBadgeRules()
        publish()
    }

    fun setShowFileSizeBadges(enabled: Boolean) {
        ensureLoaded()
        if (showFileSizeBadges == enabled) return
        showFileSizeBadges = enabled
        streamBadgeSettingsStorage.saveShowFileSizeBadges(enabled)
        publish()
    }

    fun setShowAddonLogo(enabled: Boolean) {
        ensureLoaded()
        if (showAddonLogo == enabled) return
        showAddonLogo = enabled
        streamBadgeSettingsStorage.saveShowAddonLogo(enabled)
        publish()
    }

    fun setShowInPlayer(enabled: Boolean) {
        ensureLoaded()
        if (showInPlayer == enabled) return
        showInPlayer = enabled
        streamBadgeSettingsStorage.saveShowInPlayer(enabled)
        publish()
    }

    fun setPlayerBadgeSource(source: String) {
        ensureLoaded()
        if (playerBadgeSource == source) return
        playerBadgeSource = source
        streamBadgeSettingsStorage.savePlayerBadgeSource(source)
        publish()
    }

    fun setBadgePlacement(placement: StreamBadgePlacement) {
        ensureLoaded()
        if (badgePlacement == placement) return
        badgePlacement = placement
        streamBadgeSettingsStorage.saveStreamBadgePlacement(placement.name)
        publish()
    }

    fun setBackgroundMode(mode: StreamBackgroundMode) {
        ensureLoaded()
        if (backgroundMode == mode) return
        backgroundMode = mode
        streamBadgeSettingsStorage.saveStreamBackgroundMode(mode.name.lowercase())
        publish()
    }

    private fun loadFromDisk() {
        hasLoaded = true
        val storedRules = parseStreamBadgeRules(streamBadgeSettingsStorage.loadStreamBadgeRules())
        val legacyRules = if (storedRules == null) {
            parseStreamBadgeRules(streamBadgeSettingsStorage.loadLegacyDebridStreamBadgeRules())
        } else {
            null
        }
        streamBadgeRules = storedRules ?: legacyRules ?: StreamBadgeRules()
        showFileSizeBadges = streamBadgeSettingsStorage.loadShowFileSizeBadges() ?: true
        showAddonLogo = streamBadgeSettingsStorage.loadShowAddonLogo() ?: false
        showInPlayer = streamBadgeSettingsStorage.loadShowInPlayer() ?: false
        playerBadgeSource = streamBadgeSettingsStorage.loadPlayerBadgeSource().orEmpty()
        backgroundMode = streamBadgeSettingsStorage.loadStreamBackgroundMode()
            ?.let { storedMode -> StreamBackgroundMode.entries.firstOrNull { it.name.equals(storedMode, ignoreCase = true) } }
            ?: StreamBackgroundMode.Normal
        badgePlacement = streamBadgeSettingsStorage.loadStreamBadgePlacement()
            ?.let { storedPlacement ->
                StreamBadgePlacement.entries.firstOrNull { placement ->
                    placement.name.equals(storedPlacement, ignoreCase = true)
                }
            }
            ?: StreamBadgePlacement.BOTTOM
        if (legacyRules != null) {
            saveStreamBadgeRules()
            streamBadgeSettingsStorage.clearLegacyDebridStreamBadgeRules()
        }
        publish()
    }

    private fun publish() {
        _uiState.value = StreamBadgeSettingsUiState(
            rules = streamBadgeRules,
            showFileSizeBadges = showFileSizeBadges,
            showAddonLogo = showAddonLogo,
            showInPlayer = showInPlayer,
            playerBadgeSource = playerBadgeSource,
            badgePlacement = badgePlacement,
            backgroundMode = backgroundMode,
        )
    }

    private fun saveStreamBadgeRules() {
        val normalizedRules = streamBadgeRules.normalized()
        val payload = if (normalizedRules.hasImport) {
            json.encodeToString(normalizedRules)
        } else {
            ""
        }
        streamBadgeSettingsStorage.saveStreamBadgeRules(payload)
    }

    private fun parseStreamBadgeRules(value: String?): StreamBadgeRules? {
        if (value.isNullOrBlank()) return null
        val decodedRules = try {
            json.decodeFromString<StreamBadgeRules>(value).normalized()
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
        if (decodedRules?.hasImport == true) return decodedRules

        val legacyRules = try {
            json.decodeFromString<LegacyStreamBadgeRules>(value)
                .toBadgeRules()
                .normalized()
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
        return legacyRules?.takeIf { it.hasImport } ?: decodedRules
    }
}

@Serializable
private data class LegacyStreamBadgeRules(
    val sourceUrl: String = "",
    val filters: List<StreamBadgeFilter> = emptyList(),
    val groups: List<StreamBadgeGroup> = emptyList(),
) {
    fun toBadgeRules(): StreamBadgeRules =
        StreamBadgeRules(
            imports = listOf(
                StreamBadgeImport(
                    sourceUrl = sourceUrl,
                    filters = filters,
                    groups = groups,
                ),
            ),
        )
}

val StreamBadgeSettingsRepository: StreamBadgeSettingsRepositoryWorkflow get() = com.nuvio.app.workflows.streamBadgeSettingsRepository
