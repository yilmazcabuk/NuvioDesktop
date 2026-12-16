package com.nuvio.app.features.player

import com.nuvio.app.core.build.AppFeaturePolicy
import com.nuvio.app.features.player.skip.AutoSkipSegmentType
import com.nuvio.app.features.player.skip.NextEpisodeThresholdMode
import com.nuvio.app.features.streams.StreamAutoPlayMode
import com.nuvio.app.features.streams.StreamAutoPlaySource
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

val STREAM_AUTO_PLAY_TIMEOUT_VALUES: List<Int> = listOf(
    0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 15, 20, 25, 30, Int.MAX_VALUE
)

/**
 * Snaps [value] to the nearest allowed timeout value in [STREAM_AUTO_PLAY_TIMEOUT_VALUES].
 * Ties break to the lower value. Negative values snap to 0.
 */
fun snapToAllowedTimeout(value: Int): Int {
    if (value <= 0) return 0
    var bestValue = STREAM_AUTO_PLAY_TIMEOUT_VALUES[0]
    var bestDistance = Long.MAX_VALUE
    for (allowed in STREAM_AUTO_PLAY_TIMEOUT_VALUES) {
        val distance = abs(value.toLong() - allowed.toLong())
        if (distance < bestDistance || (distance == bestDistance && allowed < bestValue)) {
            bestDistance = distance
            bestValue = allowed
        }
    }
    return bestValue
}

data class PlayerSettingsUiState(
    val useLegacyPlayerLayout: Boolean = false,
    val showLoadingOverlay: Boolean = true,
    val showPlayerLoadingStatus: Boolean = true,
    val pauseOverlayEnabled: Boolean = true,
    val showParentalGuide: Boolean = true,
    val resizeMode: PlayerResizeMode = PlayerResizeMode.Fit,
    val holdToSpeedEnabled: Boolean = true,
    val holdToSpeedValue: Float = 2f,
    val touchGesturesEnabled: Boolean = true,
    val externalPlayerEnabled: Boolean = false,
    val externalPlayerForwardSubtitles: Boolean = false,
    val externalPlayerId: String? = null,
    val externalPlayerApp: ExternalPlayerApp? = null,
    val preferredAudioLanguage: String = AudioLanguageOption.DEVICE,
    val secondaryPreferredAudioLanguage: String? = null,
    val preferredSubtitleLanguage: String = SubtitleLanguageOption.NONE,
    val secondaryPreferredSubtitleLanguage: String? = null,
    val subtitleStyle: SubtitleStyleState = SubtitleStyleState.DEFAULT,
    val assSubtitleStyle: SubtitleStyleState = SubtitleStyleState.DEFAULT,
    val streamReuseLastLinkEnabled: Boolean = false,
    val streamReuseLastLinkCacheHours: Int = 24,
    val streamAutoPlayFallbackOnFailure: Boolean = false,
    val streamAutoPlayFallbackMaxSources: Int = DEFAULT_SOURCE_FALLBACK_MAX_SOURCES,
    val streamAutoPlayFallbackStartupTimeoutSeconds: Int = DEFAULT_SOURCE_STARTUP_TIMEOUT_SECONDS,
    val chaptersEnabled: Boolean = true,
    val chapterTitleEnabled: Boolean = true,
    val rememberAudioDelayPerDevice: Boolean = true,
    val persistAudioAmplification: Boolean = false,
    val audioAmplificationDb: Int = 0,
    val downmixEnabled: Boolean = false,
    val audioOutputChannels: AudioOutputChannels = AudioOutputChannels.default,
    val maintainOriginalAudioOnDownmix: Boolean = true,
    val centerMixLevelDb: Int = 0,
    val nightMode: NightMode = NightMode.OFF,
    val decoderPriority: Int = 1,
    val streamAutoPlayMode: StreamAutoPlayMode = StreamAutoPlayMode.MANUAL,
    val streamAutoPlaySource: StreamAutoPlaySource = StreamAutoPlaySource.ALL_SOURCES,
    val streamAutoPlaySelectedAddons: Set<String> = emptySet(),
    val streamAutoPlaySelectedPlugins: Set<String> = emptySet(),
    val streamAutoPlayRegex: String = "",
    val streamAutoPlayTimeoutSeconds: Int = 3,
    val skipIntroEnabled: Boolean = true,
    val autoSkipSegmentTypes: Set<AutoSkipSegmentType> = emptySet(),
    val animeSkipEnabled: Boolean = false,
    val animeSkipClientId: String = "",
    val introDbApiKey: String = "",
    val introSubmitEnabled: Boolean = false,
    val streamAutoPlayNextEpisodeEnabled: Boolean = false,
    val streamAutoPlayNextEpisodeFallbackEnabled: Boolean = true,
    val streamAutoPlayPreferBingeGroup: Boolean = true,
    val streamAutoPlayReuseBingeGroup: Boolean = false,
    val nextEpisodeThresholdMode: NextEpisodeThresholdMode = NextEpisodeThresholdMode.PERCENTAGE,
    val nextEpisodeThresholdPercent: Float = 99f,
    val nextEpisodeThresholdMinutesBeforeEnd: Float = 2f,
    val preloadNextEpisodeSources: Boolean = false,
    val stillWatchingEnabled: Boolean = false,
    val stillWatchingEpisodeThreshold: Int = DEFAULT_STILL_WATCHING_EPISODE_THRESHOLD,
    val useLibass: Boolean = true,
    val libassRenderType: String = "CUES",
    val libassRenderScale: String = "FULL",
    val libassRenderMode: String = "OVERLAY",
    val nvidiaRtxSuperResolutionEnabled: Boolean = false,
    val nvidiaRtxHdrEnabled: Boolean = false,
) {
    fun canOpenExternally(headers: Map<String, String>?): Boolean =
        externalPlayerApp?.acceptsHeaders(headers) == true
}

/** How many further sources falling back may try after the auto-selected one fails, by default and at most. */
const val DEFAULT_SOURCE_FALLBACK_MAX_SOURCES = 3
val SOURCE_FALLBACK_MAX_SOURCES_RANGE = 1..10

/** How long a source may take to start before falling back treats it as failed, by default and the allowed range, in seconds. */
const val DEFAULT_SOURCE_STARTUP_TIMEOUT_SECONDS = 15
val SOURCE_STARTUP_TIMEOUT_SECONDS_RANGE = 5..45
const val SOURCE_STARTUP_TIMEOUT_SECONDS_STEP = 5

/**
 * Falling back to the next matching source applies only while auto source selection picks the
 * stream and the internal player plays it.
 */
val PlayerSettingsUiState.streamAutoPlayFallbackActive: Boolean
    get() = streamAutoPlayFallbackOnFailure &&
        streamAutoPlayMode != StreamAutoPlayMode.MANUAL &&
        !externalPlayerEnabled

class PlayerSettingsRepositoryWorkflow(
    private val playerSettingsStorage: PlayerSettingsStore,
    private val availablePlayers: () -> List<ExternalPlayerApp>,
) {
    private val _uiState = MutableStateFlow(PlayerSettingsUiState())
    val uiState: StateFlow<PlayerSettingsUiState> = _uiState.asStateFlow()

    private var hasLoaded = false
    private var useLegacyPlayerLayout = false
    private var showLoadingOverlay = true
    private var showPlayerLoadingStatus = true
    private var pauseOverlayEnabled = true
    private var showParentalGuide = true
    private var resizeMode = PlayerResizeMode.Fit
    private var holdToSpeedEnabled = true
    private var holdToSpeedValue = 2f
    private var touchGesturesEnabled = true
    private var externalPlayerEnabled = false
    private var externalPlayerForwardSubtitles = false
    private var externalPlayerApp: ExternalPlayerApp? = null
    private var externalPlayerId: String? = null
    private var preferredAudioLanguage = AudioLanguageOption.DEVICE
    private var secondaryPreferredAudioLanguage: String? = null
    private var preferredSubtitleLanguage = SubtitleLanguageOption.NONE
    private var secondaryPreferredSubtitleLanguage: String? = null
    private var subtitleStyle = SubtitleStyleState.DEFAULT
    private var assSubtitleStyle = SubtitleStyleState.DEFAULT
    private var streamReuseLastLinkEnabled = false
    private var streamReuseLastLinkCacheHours = 24
    private var streamAutoPlayFallbackOnFailure = false
    private var streamAutoPlayFallbackMaxSources = DEFAULT_SOURCE_FALLBACK_MAX_SOURCES
    private var streamAutoPlayFallbackStartupTimeoutSeconds = DEFAULT_SOURCE_STARTUP_TIMEOUT_SECONDS
    private var chaptersEnabled = true
    private var chapterTitleEnabled = true
    private var rememberAudioDelayPerDevice = true
    private var persistAudioAmplification = false
    private var audioAmplificationDb = 0
    private var downmixEnabled = false
    private var audioOutputChannels = AudioOutputChannels.default
    private var maintainOriginalAudioOnDownmix = true
    private var centerMixLevelDb = 0
    private var nightMode = NightMode.OFF
    private var decoderPriority = 1
    private var streamAutoPlayMode = StreamAutoPlayMode.MANUAL
    private var streamAutoPlaySource = StreamAutoPlaySource.ALL_SOURCES
    private var streamAutoPlaySelectedAddons: Set<String> = emptySet()
    private var streamAutoPlaySelectedPlugins: Set<String> = emptySet()
    private var streamAutoPlayRegex = ""
    private var streamAutoPlayTimeoutSeconds = 3
    private var skipIntroEnabled = true
    private var autoSkipSegmentTypes: Set<AutoSkipSegmentType> = emptySet()
    private var animeSkipEnabled = false
    private var animeSkipClientId = ""
    private var introDbApiKey = ""
    private var introSubmitEnabled = false
    private var streamAutoPlayNextEpisodeEnabled = false
    private var streamAutoPlayNextEpisodeFallbackEnabled = true
    private var streamAutoPlayPreferBingeGroup = true
    private var streamAutoPlayReuseBingeGroup = false
    private var nextEpisodeThresholdMode = NextEpisodeThresholdMode.PERCENTAGE
    private var nextEpisodeThresholdPercent = 99f
    private var nextEpisodeThresholdMinutesBeforeEnd = 2f
    private var preloadNextEpisodeSources = false
    private var stillWatchingEnabled = false
    private var stillWatchingEpisodeThreshold = DEFAULT_STILL_WATCHING_EPISODE_THRESHOLD
    private var useLibass = true
    private var libassRenderType = "OVERLAY_OPEN_GL"
    private var libassRenderScale = "FULL"
    private var libassRenderMode = "OVERLAY"
    private var nvidiaRtxSuperResolutionEnabled = false
    private var nvidiaRtxHdrEnabled = false

    fun ensureLoaded() {
        if (hasLoaded) return
        loadFromDisk()
    }

    fun onProfileChanged() {
        loadFromDisk()
    }

    fun clearLocalState() {
        hasLoaded = false
        useLegacyPlayerLayout = false
        showLoadingOverlay = true
        showPlayerLoadingStatus = true
        pauseOverlayEnabled = true
        showParentalGuide = true
        resizeMode = PlayerResizeMode.Fit
        holdToSpeedEnabled = true
        holdToSpeedValue = 2f
        touchGesturesEnabled = true
        externalPlayerEnabled = false
        externalPlayerForwardSubtitles = false
        externalPlayerApp = null
        externalPlayerId = null
        preferredAudioLanguage = AudioLanguageOption.DEVICE
        secondaryPreferredAudioLanguage = null
        preferredSubtitleLanguage = SubtitleLanguageOption.NONE
        secondaryPreferredSubtitleLanguage = null
        subtitleStyle = SubtitleStyleState.DEFAULT
        assSubtitleStyle = SubtitleStyleState.DEFAULT
        streamReuseLastLinkEnabled = false
        streamReuseLastLinkCacheHours = 24
        streamAutoPlayFallbackOnFailure = false
        streamAutoPlayFallbackMaxSources = DEFAULT_SOURCE_FALLBACK_MAX_SOURCES
        streamAutoPlayFallbackStartupTimeoutSeconds = DEFAULT_SOURCE_STARTUP_TIMEOUT_SECONDS
        chaptersEnabled = true
        chapterTitleEnabled = true
        rememberAudioDelayPerDevice = true
        persistAudioAmplification = false
        audioAmplificationDb = 0
        downmixEnabled = false
        audioOutputChannels = AudioOutputChannels.default
        maintainOriginalAudioOnDownmix = true
        centerMixLevelDb = 0
        nightMode = NightMode.OFF
        decoderPriority = 1
        streamAutoPlayMode = StreamAutoPlayMode.MANUAL
        streamAutoPlaySource = StreamAutoPlaySource.ALL_SOURCES
        streamAutoPlaySelectedAddons = emptySet()
        streamAutoPlaySelectedPlugins = emptySet()
        streamAutoPlayRegex = ""
        streamAutoPlayTimeoutSeconds = 3
        skipIntroEnabled = true
        autoSkipSegmentTypes = emptySet()
        animeSkipEnabled = false
        animeSkipClientId = ""
        introDbApiKey = ""
        introSubmitEnabled = false
        streamAutoPlayNextEpisodeEnabled = false
        streamAutoPlayNextEpisodeFallbackEnabled = true
        streamAutoPlayPreferBingeGroup = true
        streamAutoPlayReuseBingeGroup = false
        nextEpisodeThresholdMode = NextEpisodeThresholdMode.PERCENTAGE
        nextEpisodeThresholdPercent = 99f
        nextEpisodeThresholdMinutesBeforeEnd = 2f
        preloadNextEpisodeSources = false
        stillWatchingEnabled = false
        stillWatchingEpisodeThreshold = DEFAULT_STILL_WATCHING_EPISODE_THRESHOLD
        useLibass = true
        libassRenderType = "OVERLAY_OPEN_GL"
        libassRenderScale = "FULL"
        libassRenderMode = "OVERLAY"
        nvidiaRtxSuperResolutionEnabled = false
        nvidiaRtxHdrEnabled = false
        publish()
    }

    private fun loadFromDisk() {
        hasLoaded = true
        useLegacyPlayerLayout = playerSettingsStorage.loadUseLegacyPlayerLayout() ?: false
        showLoadingOverlay = playerSettingsStorage.loadShowLoadingOverlay() ?: true
        showPlayerLoadingStatus = playerSettingsStorage.loadShowPlayerLoadingStatus() ?: true
        pauseOverlayEnabled = playerSettingsStorage.loadPauseOverlayEnabled() ?: true
        showParentalGuide = playerSettingsStorage.loadShowParentalGuide() ?: true
        resizeMode = playerSettingsStorage.loadResizeMode()
            ?.let { runCatching { PlayerResizeMode.valueOf(it) }.getOrNull() }
            ?: PlayerResizeMode.Fit
        holdToSpeedEnabled = playerSettingsStorage.loadHoldToSpeedEnabled() ?: true
        holdToSpeedValue = playerSettingsStorage.loadHoldToSpeedValue() ?: 2f
        touchGesturesEnabled = playerSettingsStorage.loadTouchGesturesEnabled() ?: true
        externalPlayerEnabled = if (AppFeaturePolicy.externalPlayerSupported) {
            playerSettingsStorage.loadExternalPlayerEnabled() ?: false
        } else {
            false
        }
        externalPlayerForwardSubtitles = if (AppFeaturePolicy.externalPlayerSupported) {
            playerSettingsStorage.loadExternalPlayerForwardSubtitles() ?: false
        } else {
            false
        }
        externalPlayerId = playerSettingsStorage.loadExternalPlayerId()
        val installed = availablePlayers()
        val selected = installed.firstOrNull { it.id == externalPlayerId }
        if (selected == null) externalPlayerEnabled = false
        externalPlayerApp = selected ?: installed.firstOrNull()
        externalPlayerId = externalPlayerApp?.id
        preferredAudioLanguage =
            normalizeLanguageCode(playerSettingsStorage.loadPreferredAudioLanguage())
                ?: AudioLanguageOption.DEVICE
        secondaryPreferredAudioLanguage =
            normalizeLanguageCode(playerSettingsStorage.loadSecondaryPreferredAudioLanguage())
        preferredSubtitleLanguage =
            normalizeLanguageCode(playerSettingsStorage.loadPreferredSubtitleLanguage())
                ?: SubtitleLanguageOption.NONE
        secondaryPreferredSubtitleLanguage =
            normalizeLanguageCode(playerSettingsStorage.loadSecondaryPreferredSubtitleLanguage())
        subtitleStyle = SubtitleStyleState(
            textColor = subtitleColorFromStorage(playerSettingsStorage.loadSubtitleTextColor())
                ?: SubtitleStyleState.DEFAULT.textColor,
            backgroundColor = subtitleColorFromStorage(playerSettingsStorage.loadSubtitleBackgroundColor())
                ?: SubtitleStyleState.DEFAULT.backgroundColor,
            outlineColor = subtitleColorFromStorage(playerSettingsStorage.loadSubtitleOutlineColor())
                ?: SubtitleStyleState.DEFAULT.outlineColor,
            outlineEnabled = playerSettingsStorage.loadSubtitleOutlineEnabled()
                ?: SubtitleStyleState.DEFAULT.outlineEnabled,
            outlineWidth = (playerSettingsStorage.loadSubtitleOutlineWidth()
                ?: SubtitleStyleState.DEFAULT.outlineWidth).coerceIn(subtitleOutlineWidthRange),
            bold = playerSettingsStorage.loadSubtitleBold()
                ?: SubtitleStyleState.DEFAULT.bold,
            fontSizeSp = (playerSettingsStorage.loadSubtitleFontSizeSp()
                ?: SubtitleStyleState.DEFAULT.fontSizeSp).coerceIn(subtitleFontSizeRangeSp),
            bottomOffset = playerSettingsStorage.loadSubtitleBottomOffset()
                ?: SubtitleStyleState.DEFAULT.bottomOffset,
            stripSdh = playerSettingsStorage.loadSubtitleStripSdh()
                ?: SubtitleStyleState.DEFAULT.stripSdh,
            useForcedSubtitles = playerSettingsStorage.loadSubtitleUseForcedSubtitles()
                ?: SubtitleStyleState.DEFAULT.useForcedSubtitles,
            showOnlyPreferredLanguages = playerSettingsStorage.loadSubtitleShowOnlyPreferredLanguages()
                ?: SubtitleStyleState.DEFAULT.showOnlyPreferredLanguages,
            appearance = decodeSubtitleAppearance(playerSettingsStorage.loadSubtitleAppearance()),
        )
        assSubtitleStyle = decodeAssSubtitleStyle(playerSettingsStorage.loadAssSubtitleStyle())
        streamReuseLastLinkEnabled = playerSettingsStorage.loadStreamReuseLastLinkEnabled() ?: false
        streamReuseLastLinkCacheHours = playerSettingsStorage.loadStreamReuseLastLinkCacheHours() ?: 24
        streamAutoPlayFallbackOnFailure = playerSettingsStorage.loadStreamAutoPlayFallbackOnFailure() ?: false
        streamAutoPlayFallbackMaxSources = playerSettingsStorage.loadStreamAutoPlayFallbackMaxSources()
            ?.coerceIn(SOURCE_FALLBACK_MAX_SOURCES_RANGE)
            ?: DEFAULT_SOURCE_FALLBACK_MAX_SOURCES
        streamAutoPlayFallbackStartupTimeoutSeconds = playerSettingsStorage.loadStreamAutoPlayFallbackStartupTimeoutSeconds()
            ?.coerceIn(SOURCE_STARTUP_TIMEOUT_SECONDS_RANGE)
            ?: DEFAULT_SOURCE_STARTUP_TIMEOUT_SECONDS
        chaptersEnabled = playerSettingsStorage.loadChaptersEnabled() ?: true
        chapterTitleEnabled = playerSettingsStorage.loadChapterTitleEnabled() ?: true
        rememberAudioDelayPerDevice = playerSettingsStorage.loadRememberAudioDelayPerDevice() ?: true
        persistAudioAmplification = playerSettingsStorage.loadPersistAudioAmplification() ?: false
        audioAmplificationDb = (playerSettingsStorage.loadAudioAmplificationDb() ?: 0)
            .coerceIn(AUDIO_AMPLIFICATION_MIN_DB, AUDIO_AMPLIFICATION_MAX_DB)
        downmixEnabled = playerSettingsStorage.loadDownmixEnabled() ?: false
        audioOutputChannels = AudioOutputChannels.fromSettingValue(playerSettingsStorage.loadAudioOutputChannels())
        maintainOriginalAudioOnDownmix = playerSettingsStorage.loadMaintainOriginalAudioOnDownmix() ?: true
        centerMixLevelDb = (playerSettingsStorage.loadCenterMixLevelDb() ?: 0)
            .coerceIn(CENTER_MIX_LEVEL_MIN_DB, CENTER_MIX_LEVEL_MAX_DB)
        nightMode = NightMode.fromSettingValue(playerSettingsStorage.loadNightMode())
        decoderPriority = playerSettingsStorage.loadDecoderPriority() ?: 1
        streamAutoPlayMode = playerSettingsStorage.loadStreamAutoPlayMode()
            ?.let { runCatching { StreamAutoPlayMode.valueOf(it) }.getOrNull() }
            ?: StreamAutoPlayMode.MANUAL
        streamAutoPlaySource = playerSettingsStorage.loadStreamAutoPlaySource()
            ?.let { runCatching { StreamAutoPlaySource.valueOf(it) }.getOrNull() }
            ?: StreamAutoPlaySource.ALL_SOURCES
        streamAutoPlaySelectedAddons = playerSettingsStorage.loadStreamAutoPlaySelectedAddons() ?: emptySet()
        streamAutoPlaySelectedPlugins = playerSettingsStorage.loadStreamAutoPlaySelectedPlugins() ?: emptySet()
        if (!AppFeaturePolicy.pluginsEnabled) {
            val normalizedSource = normalizeStreamAutoPlaySource(streamAutoPlaySource)
            if (normalizedSource != streamAutoPlaySource) {
                streamAutoPlaySource = normalizedSource
                playerSettingsStorage.saveStreamAutoPlaySource(normalizedSource.name)
            }
            if (streamAutoPlaySelectedPlugins.isNotEmpty()) {
                streamAutoPlaySelectedPlugins = emptySet()
                playerSettingsStorage.saveStreamAutoPlaySelectedPlugins(emptySet())
            }
        }
        streamAutoPlayRegex = playerSettingsStorage.loadStreamAutoPlayRegex() ?: ""
        streamAutoPlayTimeoutSeconds = playerSettingsStorage.loadStreamAutoPlayTimeoutSeconds() ?: 3
        // Legacy migration: 11 was the old sentinel for "unlimited"
        if (streamAutoPlayTimeoutSeconds == 11) {
            streamAutoPlayTimeoutSeconds = Int.MAX_VALUE
            playerSettingsStorage.saveStreamAutoPlayTimeoutSeconds(streamAutoPlayTimeoutSeconds)
        } else if (streamAutoPlayTimeoutSeconds !in STREAM_AUTO_PLAY_TIMEOUT_VALUES) {
            streamAutoPlayTimeoutSeconds = snapToAllowedTimeout(streamAutoPlayTimeoutSeconds)
            playerSettingsStorage.saveStreamAutoPlayTimeoutSeconds(streamAutoPlayTimeoutSeconds)
        }
        skipIntroEnabled = playerSettingsStorage.loadSkipIntroEnabled() ?: true
        autoSkipSegmentTypes = playerSettingsStorage.loadAutoSkipSegmentTypes()
            ?.mapNotNull(AutoSkipSegmentType::fromStoredValue)?.toSet() ?: buildSet {
                if (playerSettingsStorage.loadAutoSkipMovieCredits() == true) add(AutoSkipSegmentType.MOVIE_CREDITS)
            }
        animeSkipEnabled = playerSettingsStorage.loadAnimeSkipEnabled() ?: false
        animeSkipClientId = playerSettingsStorage.loadAnimeSkipClientId() ?: ""
        introDbApiKey = playerSettingsStorage.loadIntroDbApiKey() ?: ""
        introSubmitEnabled = playerSettingsStorage.loadIntroSubmitEnabled() ?: false
        streamAutoPlayNextEpisodeEnabled = playerSettingsStorage.loadStreamAutoPlayNextEpisodeEnabled() ?: false
        streamAutoPlayNextEpisodeFallbackEnabled = playerSettingsStorage.loadStreamAutoPlayNextEpisodeFallbackEnabled() ?: true
        streamAutoPlayPreferBingeGroup = playerSettingsStorage.loadStreamAutoPlayPreferBingeGroup() ?: true
        streamAutoPlayReuseBingeGroup = playerSettingsStorage.loadStreamAutoPlayReuseBingeGroup() ?: false
        nextEpisodeThresholdMode = playerSettingsStorage.loadNextEpisodeThresholdMode()
            ?.let { runCatching { NextEpisodeThresholdMode.valueOf(it) }.getOrNull() }
            ?: NextEpisodeThresholdMode.PERCENTAGE
        nextEpisodeThresholdPercent = playerSettingsStorage.loadNextEpisodeThresholdPercent() ?: 99f
        nextEpisodeThresholdMinutesBeforeEnd = playerSettingsStorage.loadNextEpisodeThresholdMinutesBeforeEnd() ?: 2f
        preloadNextEpisodeSources = playerSettingsStorage.loadPreloadNextEpisodeSources() ?: false
        stillWatchingEnabled = playerSettingsStorage.loadStillWatchingEnabled() ?: false
        stillWatchingEpisodeThreshold = (
            playerSettingsStorage.loadStillWatchingEpisodeThreshold() ?: DEFAULT_STILL_WATCHING_EPISODE_THRESHOLD
        ).coerceIn(MIN_STILL_WATCHING_EPISODE_THRESHOLD, MAX_STILL_WATCHING_EPISODE_THRESHOLD)
        useLibass = playerSettingsStorage.loadUseLibass() ?: true
        libassRenderType = playerSettingsStorage.loadLibassRenderType() ?: "CUES"
        libassRenderScale = playerSettingsStorage.loadLibassRenderScale() ?: "FULL"
        libassRenderMode = playerSettingsStorage.loadLibassRenderMode() ?: "OVERLAY"
        nvidiaRtxSuperResolutionEnabled = playerSettingsStorage.loadNvidiaRtxSuperResolutionEnabled() ?: false
        nvidiaRtxHdrEnabled = playerSettingsStorage.loadNvidiaRtxHdrEnabled() ?: false
        publish()
    }

    fun setUseLegacyPlayerLayout(enabled: Boolean) {
        ensureLoaded()
        if (useLegacyPlayerLayout == enabled) return
        useLegacyPlayerLayout = enabled
        publish()
        playerSettingsStorage.saveUseLegacyPlayerLayout(enabled)
    }

    fun setShowLoadingOverlay(enabled: Boolean) {
        ensureLoaded()
        if (showLoadingOverlay == enabled) return
        showLoadingOverlay = enabled
        publish()
        playerSettingsStorage.saveShowLoadingOverlay(enabled)
    }

    fun setShowPlayerLoadingStatus(enabled: Boolean) {
        ensureLoaded()
        if (showPlayerLoadingStatus == enabled) return
        showPlayerLoadingStatus = enabled
        publish()
        playerSettingsStorage.saveShowPlayerLoadingStatus(enabled)
    }

    fun setPauseOverlayEnabled(enabled: Boolean) {
        ensureLoaded()
        if (pauseOverlayEnabled == enabled) return
        pauseOverlayEnabled = enabled
        publish()
        playerSettingsStorage.savePauseOverlayEnabled(enabled)
    }

    fun setShowParentalGuide(enabled: Boolean) {
        ensureLoaded()
        if (showParentalGuide == enabled) return
        showParentalGuide = enabled
        publish()
        playerSettingsStorage.saveShowParentalGuide(enabled)
    }

    fun setResizeMode(mode: PlayerResizeMode) {
        ensureLoaded()
        if (resizeMode == mode) return
        resizeMode = mode
        publish()
        playerSettingsStorage.saveResizeMode(mode.name)
    }

    fun setHoldToSpeedEnabled(enabled: Boolean) {
        ensureLoaded()
        if (holdToSpeedEnabled == enabled) return
        holdToSpeedEnabled = enabled
        publish()
        playerSettingsStorage.saveHoldToSpeedEnabled(enabled)
    }

    fun setHoldToSpeedValue(speed: Float) {
        ensureLoaded()
        val normalized = speed.coerceIn(1f, 4f)
        if (holdToSpeedValue == normalized) return
        holdToSpeedValue = normalized
        publish()
        playerSettingsStorage.saveHoldToSpeedValue(normalized)
    }

    fun setTouchGesturesEnabled(enabled: Boolean) {
        ensureLoaded()
        if (touchGesturesEnabled == enabled) return
        touchGesturesEnabled = enabled
        publish()
        playerSettingsStorage.saveTouchGesturesEnabled(enabled)
    }

    fun setExternalPlayerEnabled(enabled: Boolean) {
        ensureLoaded()
        val normalizedEnabled = enabled && AppFeaturePolicy.externalPlayerSupported
        if (normalizedEnabled) {
            val installed = availablePlayers()
            val player = if (externalPlayerId == null) installed.firstOrNull() else installed.find { it.id == externalPlayerId }
            externalPlayerApp = player ?: return
            externalPlayerId = player.id
            playerSettingsStorage.saveExternalPlayerId(player.id)
        }
        if (externalPlayerEnabled == normalizedEnabled) {
            publish()
            return
        }
        externalPlayerEnabled = normalizedEnabled
        publish()
        if (AppFeaturePolicy.externalPlayerSupported) {
            playerSettingsStorage.saveExternalPlayerEnabled(normalizedEnabled)
        }
    }

    fun setExternalPlayerId(playerId: String?) {
        ensureLoaded()
        val normalized = playerId?.takeIf { it.isNotBlank() }
        if (externalPlayerId == normalized) return
        externalPlayerApp = availablePlayers().firstOrNull { it.id == normalized }
        externalPlayerId = normalized
        publish()
        playerSettingsStorage.saveExternalPlayerId(normalized)
    }

    fun setExternalPlayerForwardSubtitles(enabled: Boolean) {
        ensureLoaded()
        val normalizedEnabled = enabled && AppFeaturePolicy.externalPlayerSupported
        if (externalPlayerForwardSubtitles == normalizedEnabled) return
        externalPlayerForwardSubtitles = normalizedEnabled
        publish()
        if (AppFeaturePolicy.externalPlayerSupported) {
            playerSettingsStorage.saveExternalPlayerForwardSubtitles(normalizedEnabled)
        }
    }

    fun setPreferredAudioLanguage(language: String) {
        ensureLoaded()
        val normalized = normalizeLanguageCode(language) ?: AudioLanguageOption.DEVICE
        if (preferredAudioLanguage == normalized) return
        preferredAudioLanguage = normalized
        publish()
        playerSettingsStorage.savePreferredAudioLanguage(normalized)
    }

    fun setSecondaryPreferredAudioLanguage(language: String?) {
        ensureLoaded()
        val normalized = normalizeLanguageCode(language)
        if (secondaryPreferredAudioLanguage == normalized) return
        secondaryPreferredAudioLanguage = normalized
        publish()
        playerSettingsStorage.saveSecondaryPreferredAudioLanguage(normalized)
    }

    fun setPreferredSubtitleLanguage(language: String) {
        ensureLoaded()
        val normalized = normalizeLanguageCode(language) ?: SubtitleLanguageOption.NONE
        if (preferredSubtitleLanguage == normalized) return
        preferredSubtitleLanguage = normalized
        clearShowOnlyPreferredWithoutLanguage()
        publish()
        playerSettingsStorage.savePreferredSubtitleLanguage(normalized)
    }

    fun setSecondaryPreferredSubtitleLanguage(language: String?) {
        ensureLoaded()
        val normalized = normalizeLanguageCode(language)
        if (secondaryPreferredSubtitleLanguage == normalized) return
        secondaryPreferredSubtitleLanguage = normalized
        clearShowOnlyPreferredWithoutLanguage()
        publish()
        playerSettingsStorage.saveSecondaryPreferredSubtitleLanguage(normalized)
    }

    private fun clearShowOnlyPreferredWithoutLanguage() {
        if (!subtitleStyle.showOnlyPreferredLanguages) return
        if (hasPreferredSubtitleLanguage(preferredSubtitleLanguage, secondaryPreferredSubtitleLanguage)) return
        subtitleStyle = subtitleStyle.copy(showOnlyPreferredLanguages = false)
        playerSettingsStorage.saveSubtitleShowOnlyPreferredLanguages(false)
    }

    fun setSubtitleStyle(style: SubtitleStyleState) {
        ensureLoaded()
        val normalized = style.copy(
            fontSizeSp = style.fontSizeSp.coerceIn(subtitleFontSizeRangeSp),
            outlineWidth = style.outlineWidth.coerceIn(subtitleOutlineWidthRange),
            bottomOffset = style.bottomOffset.coerceIn(0, 200),
            appearance = style.appearance.normalized(),
        )
        if (subtitleStyle == normalized) return
        subtitleStyle = normalized
        publish()
        playerSettingsStorage.saveSubtitleTextColor(normalized.textColor.toStorageHexString())
        playerSettingsStorage.saveSubtitleBackgroundColor(normalized.backgroundColor.toStorageHexString())
        playerSettingsStorage.saveSubtitleAppearance(normalized.appearance.encode())
        playerSettingsStorage.saveSubtitleOutlineColor(normalized.outlineColor.toStorageHexString())
        playerSettingsStorage.saveSubtitleOutlineEnabled(normalized.outlineEnabled)
        playerSettingsStorage.saveSubtitleOutlineWidth(normalized.outlineWidth)
        playerSettingsStorage.saveSubtitleBold(normalized.bold)
        playerSettingsStorage.saveSubtitleFontSizeSp(normalized.fontSizeSp)
        playerSettingsStorage.saveSubtitleBottomOffset(normalized.bottomOffset)
        playerSettingsStorage.saveSubtitleStripSdh(normalized.stripSdh)
        playerSettingsStorage.saveSubtitleUseForcedSubtitles(normalized.useForcedSubtitles)
        playerSettingsStorage.saveSubtitleShowOnlyPreferredLanguages(normalized.showOnlyPreferredLanguages)
    }

    fun setAssSubtitleStyle(style: SubtitleStyleState) {
        ensureLoaded()
        setSubtitleStyle(
            subtitleStyle.copy(
                stripSdh = style.stripSdh,
                useForcedSubtitles = style.useForcedSubtitles,
                showOnlyPreferredLanguages = style.showOnlyPreferredLanguages,
            ),
        )
        val normalized = style.copy(
            fontSizeSp = style.fontSizeSp.coerceIn(subtitleFontSizeRangeSp),
            outlineWidth = style.outlineWidth.coerceIn(subtitleOutlineWidthRange),
            bottomOffset = style.bottomOffset.coerceIn(0, 200),
            appearance = style.appearance.normalized(),
        )
        if (assSubtitleStyle == normalized) return
        assSubtitleStyle = normalized
        publish()
        playerSettingsStorage.saveAssSubtitleStyle(normalized.encodeAssStyle())
    }

    fun setStreamReuseLastLinkEnabled(enabled: Boolean) {
        ensureLoaded()
        if (streamReuseLastLinkEnabled == enabled) return
        streamReuseLastLinkEnabled = enabled
        publish()
        playerSettingsStorage.saveStreamReuseLastLinkEnabled(enabled)
    }

    fun setStreamReuseLastLinkCacheHours(hours: Int) {
        ensureLoaded()
        if (streamReuseLastLinkCacheHours == hours) return
        streamReuseLastLinkCacheHours = hours
        publish()
        playerSettingsStorage.saveStreamReuseLastLinkCacheHours(hours)
    }

    fun setStreamAutoPlayFallbackOnFailure(enabled: Boolean) {
        ensureLoaded()
        if (streamAutoPlayFallbackOnFailure == enabled) return
        streamAutoPlayFallbackOnFailure = enabled
        publish()
        playerSettingsStorage.saveStreamAutoPlayFallbackOnFailure(enabled)
    }

    fun setStreamAutoPlayFallbackMaxSources(count: Int) {
        ensureLoaded()
        val normalized = count.coerceIn(SOURCE_FALLBACK_MAX_SOURCES_RANGE)
        if (streamAutoPlayFallbackMaxSources == normalized) return
        streamAutoPlayFallbackMaxSources = normalized
        publish()
        playerSettingsStorage.saveStreamAutoPlayFallbackMaxSources(normalized)
    }

    fun setStreamAutoPlayFallbackStartupTimeoutSeconds(seconds: Int) {
        ensureLoaded()
        val normalized = seconds.coerceIn(SOURCE_STARTUP_TIMEOUT_SECONDS_RANGE)
        if (streamAutoPlayFallbackStartupTimeoutSeconds == normalized) return
        streamAutoPlayFallbackStartupTimeoutSeconds = normalized
        publish()
        playerSettingsStorage.saveStreamAutoPlayFallbackStartupTimeoutSeconds(normalized)
    }

    fun setChaptersEnabled(enabled: Boolean) {
        ensureLoaded()
        if (chaptersEnabled == enabled) return
        chaptersEnabled = enabled
        publish()
        playerSettingsStorage.saveChaptersEnabled(enabled)
    }

    fun setChapterTitleEnabled(enabled: Boolean) {
        ensureLoaded()
        if (chapterTitleEnabled == enabled) return
        chapterTitleEnabled = enabled
        publish()
        playerSettingsStorage.saveChapterTitleEnabled(enabled)
    }

    fun setRememberAudioDelayPerDevice(enabled: Boolean) {
        ensureLoaded()
        if (rememberAudioDelayPerDevice == enabled) return
        rememberAudioDelayPerDevice = enabled
        publish()
        playerSettingsStorage.saveRememberAudioDelayPerDevice(enabled)
    }

    fun setPersistAudioAmplification(enabled: Boolean) {
        ensureLoaded()
        if (persistAudioAmplification == enabled) return
        persistAudioAmplification = enabled
        publish()
        playerSettingsStorage.savePersistAudioAmplification(enabled)
    }

    fun setAudioAmplificationDb(db: Int) {
        ensureLoaded()
        val clamped = db.coerceIn(AUDIO_AMPLIFICATION_MIN_DB, AUDIO_AMPLIFICATION_MAX_DB)
        if (audioAmplificationDb == clamped) return
        audioAmplificationDb = clamped
        publish()
        playerSettingsStorage.saveAudioAmplificationDb(clamped)
    }

    fun setDownmixEnabled(enabled: Boolean) {
        ensureLoaded()
        if (downmixEnabled == enabled) return
        downmixEnabled = enabled
        publish()
        playerSettingsStorage.saveDownmixEnabled(enabled)
    }

    fun setAudioOutputChannels(channels: AudioOutputChannels) {
        ensureLoaded()
        if (audioOutputChannels == channels) return
        audioOutputChannels = channels
        publish()
        playerSettingsStorage.saveAudioOutputChannels(channels.settingValue)
    }

    fun setMaintainOriginalAudioOnDownmix(enabled: Boolean) {
        ensureLoaded()
        if (maintainOriginalAudioOnDownmix == enabled) return
        maintainOriginalAudioOnDownmix = enabled
        publish()
        playerSettingsStorage.saveMaintainOriginalAudioOnDownmix(enabled)
    }

    fun setCenterMixLevelDb(db: Int) {
        ensureLoaded()
        val clamped = db.coerceIn(CENTER_MIX_LEVEL_MIN_DB, CENTER_MIX_LEVEL_MAX_DB)
        if (centerMixLevelDb == clamped) return
        centerMixLevelDb = clamped
        publish()
        playerSettingsStorage.saveCenterMixLevelDb(clamped)
    }

    fun setNightMode(mode: NightMode) {
        ensureLoaded()
        if (nightMode == mode) return
        nightMode = mode
        publish()
        playerSettingsStorage.saveNightMode(mode.settingValue)
    }

    fun setDecoderPriority(priority: Int) {
        ensureLoaded()
        if (decoderPriority == priority) return
        decoderPriority = priority
        publish()
        playerSettingsStorage.saveDecoderPriority(priority)
    }

    fun setStreamAutoPlayMode(mode: StreamAutoPlayMode) {
        ensureLoaded()
        if (streamAutoPlayMode == mode) return
        streamAutoPlayMode = mode
        publish()
        playerSettingsStorage.saveStreamAutoPlayMode(mode.name)
    }

    fun setStreamAutoPlaySource(source: StreamAutoPlaySource) {
        ensureLoaded()
        val normalizedSource = normalizeStreamAutoPlaySource(source)
        if (streamAutoPlaySource == normalizedSource) return
        streamAutoPlaySource = normalizedSource
        publish()
        playerSettingsStorage.saveStreamAutoPlaySource(normalizedSource.name)
    }

    fun setStreamAutoPlaySelectedAddons(addons: Set<String>) {
        ensureLoaded()
        if (streamAutoPlaySelectedAddons == addons) return
        streamAutoPlaySelectedAddons = addons
        publish()
        playerSettingsStorage.saveStreamAutoPlaySelectedAddons(addons)
    }

    fun setStreamAutoPlaySelectedPlugins(plugins: Set<String>) {
        ensureLoaded()
        val normalizedPlugins = if (AppFeaturePolicy.pluginsEnabled) plugins else emptySet()
        if (streamAutoPlaySelectedPlugins == normalizedPlugins) return
        streamAutoPlaySelectedPlugins = normalizedPlugins
        publish()
        playerSettingsStorage.saveStreamAutoPlaySelectedPlugins(normalizedPlugins)
    }

    fun setStreamAutoPlayRegex(regex: String) {
        ensureLoaded()
        if (streamAutoPlayRegex == regex) return
        streamAutoPlayRegex = regex
        publish()
        playerSettingsStorage.saveStreamAutoPlayRegex(regex)
    }

    fun setStreamAutoPlayTimeoutSeconds(seconds: Int) {
        ensureLoaded()
        if (streamAutoPlayTimeoutSeconds == seconds) return
        streamAutoPlayTimeoutSeconds = seconds
        publish()
        playerSettingsStorage.saveStreamAutoPlayTimeoutSeconds(seconds)
    }

    fun setSkipIntroEnabled(enabled: Boolean) {
        ensureLoaded()
        if (skipIntroEnabled == enabled) return
        skipIntroEnabled = enabled
        publish()
        playerSettingsStorage.saveSkipIntroEnabled(enabled)
    }

    fun setAutoSkipSegmentTypeEnabled(segmentType: AutoSkipSegmentType, enabled: Boolean) {
        ensureLoaded()
        val updated = if (enabled) autoSkipSegmentTypes + segmentType else autoSkipSegmentTypes - segmentType
        if (autoSkipSegmentTypes == updated) return
        autoSkipSegmentTypes = updated
        publish()
        playerSettingsStorage.saveAutoSkipSegmentTypes(updated.mapTo(linkedSetOf()) { it.storedValue })
    }

    fun setAnimeSkipEnabled(enabled: Boolean) {
        ensureLoaded()
        if (animeSkipEnabled == enabled) return
        animeSkipEnabled = enabled
        publish()
        playerSettingsStorage.saveAnimeSkipEnabled(enabled)
    }

    fun setAnimeSkipClientId(clientId: String) {
        ensureLoaded()
        if (animeSkipClientId == clientId) return
        animeSkipClientId = clientId
        publish()
        playerSettingsStorage.saveAnimeSkipClientId(clientId)
    }

    fun setIntroDbApiKey(apiKey: String) {
        ensureLoaded()
        if (introDbApiKey == apiKey) return
        introDbApiKey = apiKey
        publish()
        playerSettingsStorage.saveIntroDbApiKey(apiKey)
    }

    fun setIntroSubmitEnabled(enabled: Boolean) {
        ensureLoaded()
        if (introSubmitEnabled == enabled) return
        introSubmitEnabled = enabled
        publish()
        playerSettingsStorage.saveIntroSubmitEnabled(enabled)
    }

    fun setStreamAutoPlayNextEpisodeEnabled(enabled: Boolean) {
        ensureLoaded()
        if (streamAutoPlayNextEpisodeEnabled == enabled) return
        streamAutoPlayNextEpisodeEnabled = enabled
        publish()
        playerSettingsStorage.saveStreamAutoPlayNextEpisodeEnabled(enabled)
    }

    fun setStreamAutoPlayNextEpisodeFallbackEnabled(enabled: Boolean) {
        ensureLoaded()
        if (streamAutoPlayNextEpisodeFallbackEnabled == enabled) return
        streamAutoPlayNextEpisodeFallbackEnabled = enabled
        publish()
        playerSettingsStorage.saveStreamAutoPlayNextEpisodeFallbackEnabled(enabled)
    }

    fun setStreamAutoPlayPreferBingeGroup(enabled: Boolean) {
        ensureLoaded()
        if (streamAutoPlayPreferBingeGroup == enabled) return
        streamAutoPlayPreferBingeGroup = enabled
        publish()
        playerSettingsStorage.saveStreamAutoPlayPreferBingeGroup(enabled)
    }

    fun setStreamAutoPlayReuseBingeGroup(enabled: Boolean) {
        ensureLoaded()
        if (streamAutoPlayReuseBingeGroup == enabled) return
        streamAutoPlayReuseBingeGroup = enabled
        publish()
        playerSettingsStorage.saveStreamAutoPlayReuseBingeGroup(enabled)
    }

    fun setNextEpisodeThresholdMode(mode: NextEpisodeThresholdMode) {
        ensureLoaded()
        if (nextEpisodeThresholdMode == mode) return
        nextEpisodeThresholdMode = mode
        publish()
        playerSettingsStorage.saveNextEpisodeThresholdMode(mode.name)
    }

    fun setNextEpisodeThresholdPercent(percent: Float) {
        ensureLoaded()
        if (nextEpisodeThresholdPercent == percent) return
        nextEpisodeThresholdPercent = percent
        publish()
        playerSettingsStorage.saveNextEpisodeThresholdPercent(percent)
    }

    fun setNextEpisodeThresholdMinutesBeforeEnd(minutes: Float) {
        ensureLoaded()
        if (nextEpisodeThresholdMinutesBeforeEnd == minutes) return
        nextEpisodeThresholdMinutesBeforeEnd = minutes
        publish()
        playerSettingsStorage.saveNextEpisodeThresholdMinutesBeforeEnd(minutes)
    }

    fun setPreloadNextEpisodeSources(enabled: Boolean) {
        ensureLoaded()
        if (preloadNextEpisodeSources == enabled) return
        preloadNextEpisodeSources = enabled
        publish()
        playerSettingsStorage.savePreloadNextEpisodeSources(enabled)
    }

    fun setStillWatchingEnabled(enabled: Boolean) {
        ensureLoaded()
        if (stillWatchingEnabled == enabled) return
        stillWatchingEnabled = enabled
        publish()
        playerSettingsStorage.saveStillWatchingEnabled(enabled)
    }

    fun setStillWatchingEpisodeThreshold(threshold: Int) {
        ensureLoaded()
        val clamped = threshold.coerceIn(MIN_STILL_WATCHING_EPISODE_THRESHOLD, MAX_STILL_WATCHING_EPISODE_THRESHOLD)
        if (stillWatchingEpisodeThreshold == clamped) return
        stillWatchingEpisodeThreshold = clamped
        publish()
        playerSettingsStorage.saveStillWatchingEpisodeThreshold(clamped)
    }

    fun setUseLibass(enabled: Boolean) {
        ensureLoaded()
        if (useLibass == enabled) return
        useLibass = enabled
        publish()
        playerSettingsStorage.saveUseLibass(enabled)
    }

    fun setNvidiaRtxSuperResolutionEnabled(enabled: Boolean) {
        ensureLoaded()
        if (nvidiaRtxSuperResolutionEnabled == enabled) return
        nvidiaRtxSuperResolutionEnabled = enabled
        publish()
        playerSettingsStorage.saveNvidiaRtxSuperResolutionEnabled(enabled)
    }

    fun setNvidiaRtxHdrEnabled(enabled: Boolean) {
        ensureLoaded()
        if (nvidiaRtxHdrEnabled == enabled) return
        nvidiaRtxHdrEnabled = enabled
        publish()
        playerSettingsStorage.saveNvidiaRtxHdrEnabled(enabled)
    }

    fun setLibassRenderType(renderType: String) {
        ensureLoaded()
        if (libassRenderType == renderType) return
        libassRenderType = renderType
        publish()
        playerSettingsStorage.saveLibassRenderType(renderType)
    }

    fun setLibassRenderScale(scale: String) {
        ensureLoaded()
        if (libassRenderScale == scale) return
        libassRenderScale = scale
        publish()
        playerSettingsStorage.saveLibassRenderScale(scale)
    }

    fun setLibassRenderMode(mode: String) {
        ensureLoaded()
        if (libassRenderMode == mode) return
        libassRenderMode = mode
        publish()
        playerSettingsStorage.saveLibassRenderMode(mode)
    }

    private fun publish() {
        _uiState.value = PlayerSettingsUiState(
            useLegacyPlayerLayout = useLegacyPlayerLayout,
            showLoadingOverlay = showLoadingOverlay,
            showPlayerLoadingStatus = showPlayerLoadingStatus,
            pauseOverlayEnabled = pauseOverlayEnabled,
            showParentalGuide = showParentalGuide,
            resizeMode = resizeMode,
            holdToSpeedEnabled = holdToSpeedEnabled,
            holdToSpeedValue = holdToSpeedValue,
            touchGesturesEnabled = touchGesturesEnabled,
            externalPlayerEnabled = externalPlayerEnabled && AppFeaturePolicy.externalPlayerSupported,
            externalPlayerForwardSubtitles = externalPlayerForwardSubtitles &&
                externalPlayerApp?.supportsPlaybackOptions != false && AppFeaturePolicy.externalPlayerSupported,
            externalPlayerId = externalPlayerId,
            externalPlayerApp = externalPlayerApp,
            preferredAudioLanguage = preferredAudioLanguage,
            secondaryPreferredAudioLanguage = secondaryPreferredAudioLanguage,
            preferredSubtitleLanguage = preferredSubtitleLanguage,
            secondaryPreferredSubtitleLanguage = secondaryPreferredSubtitleLanguage,
            subtitleStyle = subtitleStyle,
            assSubtitleStyle = assSubtitleStyle.copy(
                stripSdh = subtitleStyle.stripSdh,
                useForcedSubtitles = subtitleStyle.useForcedSubtitles,
                showOnlyPreferredLanguages = subtitleStyle.showOnlyPreferredLanguages,
            ),
            streamReuseLastLinkEnabled = streamReuseLastLinkEnabled,
            streamReuseLastLinkCacheHours = streamReuseLastLinkCacheHours,
            streamAutoPlayFallbackOnFailure = streamAutoPlayFallbackOnFailure,
            streamAutoPlayFallbackMaxSources = streamAutoPlayFallbackMaxSources,
            streamAutoPlayFallbackStartupTimeoutSeconds = streamAutoPlayFallbackStartupTimeoutSeconds,
            chaptersEnabled = chaptersEnabled,
            chapterTitleEnabled = chapterTitleEnabled,
            rememberAudioDelayPerDevice = rememberAudioDelayPerDevice,
            persistAudioAmplification = persistAudioAmplification,
            audioAmplificationDb = audioAmplificationDb,
            downmixEnabled = downmixEnabled,
            audioOutputChannels = audioOutputChannels,
            maintainOriginalAudioOnDownmix = maintainOriginalAudioOnDownmix,
            centerMixLevelDb = centerMixLevelDb,
            nightMode = nightMode,
            decoderPriority = decoderPriority,
            streamAutoPlayMode = streamAutoPlayMode,
            streamAutoPlaySource = streamAutoPlaySource,
            streamAutoPlaySelectedAddons = streamAutoPlaySelectedAddons,
            streamAutoPlaySelectedPlugins = streamAutoPlaySelectedPlugins,
            streamAutoPlayRegex = streamAutoPlayRegex,
            streamAutoPlayTimeoutSeconds = streamAutoPlayTimeoutSeconds,
            skipIntroEnabled = skipIntroEnabled,
            autoSkipSegmentTypes = autoSkipSegmentTypes,
            animeSkipEnabled = animeSkipEnabled,
            animeSkipClientId = animeSkipClientId,
            introDbApiKey = introDbApiKey,
            introSubmitEnabled = introSubmitEnabled,
            streamAutoPlayNextEpisodeEnabled = streamAutoPlayNextEpisodeEnabled,
            streamAutoPlayNextEpisodeFallbackEnabled = streamAutoPlayNextEpisodeFallbackEnabled,
            streamAutoPlayPreferBingeGroup = streamAutoPlayPreferBingeGroup,
            streamAutoPlayReuseBingeGroup = streamAutoPlayReuseBingeGroup,
            nextEpisodeThresholdMode = nextEpisodeThresholdMode,
            nextEpisodeThresholdPercent = nextEpisodeThresholdPercent,
            nextEpisodeThresholdMinutesBeforeEnd = nextEpisodeThresholdMinutesBeforeEnd,
            preloadNextEpisodeSources = preloadNextEpisodeSources,
            stillWatchingEnabled = stillWatchingEnabled,
            stillWatchingEpisodeThreshold = stillWatchingEpisodeThreshold,
            useLibass = useLibass,
            libassRenderType = libassRenderType,
            libassRenderScale = libassRenderScale,
            libassRenderMode = libassRenderMode,
            nvidiaRtxSuperResolutionEnabled = nvidiaRtxSuperResolutionEnabled,
            nvidiaRtxHdrEnabled = nvidiaRtxHdrEnabled,
        )
    }

    private fun normalizeStreamAutoPlaySource(source: StreamAutoPlaySource): StreamAutoPlaySource {
        return if (!AppFeaturePolicy.pluginsEnabled && source == StreamAutoPlaySource.ENABLED_PLUGINS_ONLY) {
            StreamAutoPlaySource.ALL_SOURCES
        } else {
            source
        }
    }
}

val PlayerSettingsRepository: PlayerSettingsRepositoryWorkflow get() = com.nuvio.app.workflows.playerSettingsRepository
