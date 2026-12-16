package com.nuvio.app.features.player

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.sync.decodeSyncBoolean
import com.nuvio.app.core.sync.decodeSyncFloat
import com.nuvio.app.core.sync.decodeSyncInt
import com.nuvio.app.core.sync.decodeSyncString
import com.nuvio.app.core.sync.decodeSyncStringSet
import com.nuvio.app.core.sync.encodeSyncBoolean
import com.nuvio.app.core.sync.encodeSyncFloat
import com.nuvio.app.core.sync.encodeSyncInt
import com.nuvio.app.core.sync.encodeSyncString
import com.nuvio.app.core.sync.encodeSyncStringSet
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import com.nuvio.app.core.storage.Storage

class WindowsPlayerSettingsStore(storage: Storage, private val profileKeys: ProfileKeys) : PlayerSettingsStore {
    private val pendingExternalPlaybackKey = "pending_external_playback"
    private val playbackBrightnessKey = "playback_brightness"
    private val useLegacyPlayerLayoutKey = "use_legacy_player_layout"
    private val autoSkipMovieCreditsKey = "auto_skip_movie_credits"
    private val preloadNextEpisodeSourcesKey = "preload_next_episode_sources"
    private val stillWatchingEnabledKey = "still_watching_enabled"
    private val stillWatchingEpisodeThresholdKey = "still_watching_episode_threshold"
    private val autoSkipPostCreditsKey = "auto_skip_post_credits"
    private val showLoadingOverlayKey = "show_loading_overlay"
    private val showPlayerLoadingStatusKey = "show_player_loading_status"
    private val pauseOverlayEnabledKey = "pause_overlay_enabled"
    private val showParentalGuideKey = "show_parental_guide"
    private val resizeModeKey = "resize_mode"
    private val holdToSpeedEnabledKey = "hold_to_speed_enabled"
    private val holdToSpeedValueKey = "hold_to_speed_value"
    private val touchGesturesEnabledKey = "touch_gestures_enabled"
    private val externalPlayerEnabledKey = "desktop_external_player_enabled"
    private val externalPlayerForwardSubtitlesKey = "external_player_forward_subtitles"
    private val externalPlayerIdKey = "desktop_external_player_id"
    private val customPlayerPathKey = "desktop_custom_player_path"
    private val preferredAudioLanguageKey = "preferred_audio_language"
    private val secondaryPreferredAudioLanguageKey = "secondary_preferred_audio_language"
    private val preferredSubtitleLanguageKey = "preferred_subtitle_language"
    private val secondaryPreferredSubtitleLanguageKey = "secondary_preferred_subtitle_language"
    private val subtitleTextColorKey = "subtitle_text_color"
    private val subtitleAppearanceKey = "subtitle_appearance"
    private val assSubtitleStyleKey = "subtitle_ass_style"
    private val subtitleBackgroundColorKey = "subtitle_background_color"
    private val subtitleOutlineColorKey = "subtitle_outline_color"
    private val subtitleOutlineEnabledKey = "subtitle_outline_enabled"
    private val subtitleOutlineWidthKey = "subtitle_outline_width"
    private val subtitleBoldKey = "subtitle_bold"
    private val subtitleFontSizeSpKey = "subtitle_font_size_sp"
    private val subtitleBottomOffsetKey = "subtitle_bottom_offset"
    private val subtitleStripSdhKey = "subtitle_strip_sdh"
    private val subtitleUseForcedSubtitlesKey = "subtitle_use_forced_subtitles"
    private val subtitleShowOnlyPreferredLanguagesKey = "subtitle_show_only_preferred_languages"
    private val addonSubtitleStartupModeKey = "addon_subtitle_startup_mode"
    private val streamReuseLastLinkEnabledKey = "stream_reuse_last_link_enabled"
    private val streamReuseLastLinkCacheHoursKey = "stream_reuse_last_link_cache_hours"
    // Keep the original storage key for existing Windows profiles.
    private val chaptersEnabledKey = "android_exo_chapters_enabled"
    private val chapterTitleEnabledKey = "chapter_title_enabled"
    private val rememberAudioDelayPerDeviceKey = "remember_audio_delay_per_device"
    private val persistAudioAmplificationKey = "persist_audio_amplification"
    private val audioAmplificationDbKey = "audio_amplification_db"
    private val downmixEnabledKey = "downmix_enabled"
    private val audioOutputChannelsKey = "audio_output_channels"
    private val maintainOriginalAudioOnDownmixKey = "maintain_original_audio_on_downmix"
    private val centerMixLevelDbKey = "center_mix_level_db"
    private val nightModeKey = "night_mode"
    private val decoderPriorityKey = "decoder_priority"
    private val streamAutoPlayModeKey = "stream_auto_play_mode"
    private val streamAutoPlaySourceKey = "stream_auto_play_source"
    private val streamAutoPlaySelectedAddonsKey = "stream_auto_play_selected_addons"
    private val streamAutoPlaySelectedPluginsKey = "stream_auto_play_selected_plugins"
    private val streamAutoPlayRegexKey = "stream_auto_play_regex"
    private val streamAutoPlayTimeoutSecondsKey = "stream_auto_play_timeout_seconds"
    private val streamAutoPlayFallbackOnFailureKey = "stream_auto_play_fallback_on_failure"
    private val streamAutoPlayFallbackMaxSourcesKey = "stream_auto_play_fallback_max_sources"
    private val streamAutoPlayFallbackStartupTimeoutSecondsKey = "stream_auto_play_fallback_startup_timeout_seconds"
    private val skipIntroEnabledKey = "skip_intro_enabled"
    private val autoSkipSegmentTypesKey = "auto_skip_segment_types"
    private val animeSkipEnabledKey = "animeskip_enabled"
    private val animeSkipClientIdKey = "animeskip_client_id"
    private val introDbApiKeyKey = "introdb_api_key"
    private val introSubmitEnabledKey = "intro_submit_enabled"
    private val streamAutoPlayNextEpisodeEnabledKey = "stream_auto_play_next_episode_enabled"
    private val streamAutoPlayNextEpisodeFallbackEnabledKey = "stream_auto_play_next_episode_fallback_enabled"
    private val streamAutoPlayPreferBingeGroupKey = "stream_auto_play_prefer_binge_group"
    private val streamAutoPlayReuseBingeGroupKey = "stream_auto_play_reuse_binge_group"
    private val nextEpisodeThresholdModeKey = "next_episode_threshold_mode"
    private val nextEpisodeThresholdPercentKey = "next_episode_threshold_percent_v2"
    private val nextEpisodeThresholdMinutesBeforeEndKey = "next_episode_threshold_minutes_before_end_v2"
    private val useLibassKey = "use_libass"
    private val libassRenderTypeKey = "libass_render_type"
    private val libassRenderScaleKey = "libass_render_scale"
    private val libassRenderModeKey = "libass_render_mode"
    private val nvidiaRtxSuperResolutionEnabledKey = "nvidia_rtx_super_resolution_enabled"
    private val nvidiaRtxHdrEnabledKey = "nvidia_rtx_hdr_enabled"
    private val syncKeys = listOf(
        showLoadingOverlayKey,
        showPlayerLoadingStatusKey,
        pauseOverlayEnabledKey,
        showParentalGuideKey,
        resizeModeKey,
        holdToSpeedEnabledKey,
        holdToSpeedValueKey,
        nvidiaRtxSuperResolutionEnabledKey,
        nvidiaRtxHdrEnabledKey,
        touchGesturesEnabledKey,
        externalPlayerForwardSubtitlesKey,
        preferredAudioLanguageKey,
        secondaryPreferredAudioLanguageKey,
        preferredSubtitleLanguageKey,
        secondaryPreferredSubtitleLanguageKey,
        subtitleTextColorKey,
        subtitleAppearanceKey,
        assSubtitleStyleKey,
        subtitleBackgroundColorKey,
        subtitleOutlineColorKey,
        subtitleOutlineEnabledKey,
        subtitleOutlineWidthKey,
        subtitleBoldKey,
        subtitleFontSizeSpKey,
        subtitleBottomOffsetKey,
        subtitleStripSdhKey,
        subtitleUseForcedSubtitlesKey,
        subtitleShowOnlyPreferredLanguagesKey,
        addonSubtitleStartupModeKey,
        streamReuseLastLinkEnabledKey,
        streamReuseLastLinkCacheHoursKey,
        chaptersEnabledKey,
        chapterTitleEnabledKey,
        rememberAudioDelayPerDeviceKey,
        persistAudioAmplificationKey,
        audioAmplificationDbKey,
        downmixEnabledKey,
        audioOutputChannelsKey,
        maintainOriginalAudioOnDownmixKey,
        centerMixLevelDbKey,
        nightModeKey,
        decoderPriorityKey,
        streamAutoPlayModeKey,
        streamAutoPlaySourceKey,
        streamAutoPlaySelectedAddonsKey,
        streamAutoPlaySelectedPluginsKey,
        streamAutoPlayRegexKey,
        streamAutoPlayTimeoutSecondsKey,
        streamAutoPlayFallbackOnFailureKey,
        streamAutoPlayFallbackMaxSourcesKey,
        streamAutoPlayFallbackStartupTimeoutSecondsKey,
        skipIntroEnabledKey,
        autoSkipSegmentTypesKey,
        preloadNextEpisodeSourcesKey,
        stillWatchingEnabledKey,
        stillWatchingEpisodeThresholdKey,
        autoSkipMovieCreditsKey,
        autoSkipPostCreditsKey,
        animeSkipEnabledKey,
        animeSkipClientIdKey,
        streamAutoPlayNextEpisodeEnabledKey,
        streamAutoPlayNextEpisodeFallbackEnabledKey,
        streamAutoPlayPreferBingeGroupKey,
        streamAutoPlayReuseBingeGroupKey,
        nextEpisodeThresholdModeKey,
        nextEpisodeThresholdPercentKey,
        nextEpisodeThresholdMinutesBeforeEndKey,
        useLibassKey,
        libassRenderTypeKey,
        libassRenderScaleKey,
        libassRenderModeKey,
    )
    private val store = storage.store("nuvio_player_settings")

    override fun loadPendingExternalPlayback(): String? = store.getString(pendingExternalPlaybackKey)
    override fun savePendingExternalPlayback(value: String?) = store.putString(pendingExternalPlaybackKey, value)
    override fun loadPlaybackBrightness(): Float? = loadFloat(playbackBrightnessKey)
    override fun savePlaybackBrightness(level: Float) = saveFloat(playbackBrightnessKey, level)
    override fun loadUseLegacyPlayerLayout(): Boolean? = loadBoolean(useLegacyPlayerLayoutKey)
    override fun saveUseLegacyPlayerLayout(enabled: Boolean) = saveBoolean(useLegacyPlayerLayoutKey, enabled)
    override fun loadPreloadNextEpisodeSources(): Boolean? = loadBoolean(preloadNextEpisodeSourcesKey)
    override fun savePreloadNextEpisodeSources(enabled: Boolean) = saveBoolean(preloadNextEpisodeSourcesKey, enabled)
    override fun loadStillWatchingEnabled(): Boolean? = loadBoolean(stillWatchingEnabledKey)
    override fun saveStillWatchingEnabled(enabled: Boolean) = saveBoolean(stillWatchingEnabledKey, enabled)
    override fun loadStillWatchingEpisodeThreshold(): Int? = loadInt(stillWatchingEpisodeThresholdKey)
    override fun saveStillWatchingEpisodeThreshold(threshold: Int) = saveInt(stillWatchingEpisodeThresholdKey, threshold)
    override fun loadAutoSkipMovieCredits(): Boolean? = loadBoolean(autoSkipMovieCreditsKey)
    override fun saveAutoSkipMovieCredits(enabled: Boolean) = saveBoolean(autoSkipMovieCreditsKey, enabled)
    override fun loadAutoSkipPostCredits(): Boolean? = loadBoolean(autoSkipPostCreditsKey)
    override fun saveAutoSkipPostCredits(enabled: Boolean) = saveBoolean(autoSkipPostCreditsKey, enabled)
    override fun loadShowLoadingOverlay(): Boolean? = loadBoolean(showLoadingOverlayKey)
    override fun saveShowLoadingOverlay(enabled: Boolean) = saveBoolean(showLoadingOverlayKey, enabled)
    override fun loadShowPlayerLoadingStatus(): Boolean? = loadBoolean(showPlayerLoadingStatusKey)
    override fun saveShowPlayerLoadingStatus(enabled: Boolean) = saveBoolean(showPlayerLoadingStatusKey, enabled)
    override fun loadPauseOverlayEnabled(): Boolean? = loadBoolean(pauseOverlayEnabledKey)
    override fun savePauseOverlayEnabled(enabled: Boolean) = saveBoolean(pauseOverlayEnabledKey, enabled)
    override fun loadShowParentalGuide(): Boolean? = loadBoolean(showParentalGuideKey)
    override fun saveShowParentalGuide(enabled: Boolean) = saveBoolean(showParentalGuideKey, enabled)
    override fun loadResizeMode(): String? = loadString(resizeModeKey)
    override fun saveResizeMode(mode: String) = saveString(resizeModeKey, mode)
    override fun loadHoldToSpeedEnabled(): Boolean? = loadBoolean(holdToSpeedEnabledKey)
    override fun saveHoldToSpeedEnabled(enabled: Boolean) = saveBoolean(holdToSpeedEnabledKey, enabled)
    override fun loadHoldToSpeedValue(): Float? = loadFloat(holdToSpeedValueKey)
    override fun saveHoldToSpeedValue(speed: Float) = saveFloat(holdToSpeedValueKey, speed)
    override fun loadTouchGesturesEnabled(): Boolean? = loadBoolean(touchGesturesEnabledKey)
    override fun saveTouchGesturesEnabled(enabled: Boolean) = saveBoolean(touchGesturesEnabledKey, enabled)
    override fun loadExternalPlayerEnabled(): Boolean? = loadBoolean(externalPlayerEnabledKey)
    override fun saveExternalPlayerEnabled(enabled: Boolean) = saveBoolean(externalPlayerEnabledKey, enabled)
    override fun loadExternalPlayerForwardSubtitles(): Boolean? = loadBoolean(externalPlayerForwardSubtitlesKey)
    override fun saveExternalPlayerForwardSubtitles(enabled: Boolean) = saveBoolean(externalPlayerForwardSubtitlesKey, enabled)
    override fun loadCustomPlayerPath(): String? = loadString(customPlayerPathKey)
    override fun saveCustomPlayerPath(path: String?) = saveOptionalString(customPlayerPathKey, path)
    override fun loadExternalPlayerId(): String? = loadString(externalPlayerIdKey)
    override fun saveExternalPlayerId(playerId: String?) = saveOptionalString(externalPlayerIdKey, playerId)
    override fun loadPreferredAudioLanguage(): String? = loadString(preferredAudioLanguageKey)
    override fun savePreferredAudioLanguage(language: String) = saveString(preferredAudioLanguageKey, language)
    override fun loadSecondaryPreferredAudioLanguage(): String? = loadString(secondaryPreferredAudioLanguageKey)
    override fun saveSecondaryPreferredAudioLanguage(language: String?) = saveOptionalString(secondaryPreferredAudioLanguageKey, language)
    override fun loadPreferredSubtitleLanguage(): String? = loadString(preferredSubtitleLanguageKey)
    override fun savePreferredSubtitleLanguage(language: String) = saveString(preferredSubtitleLanguageKey, language)
    override fun loadSecondaryPreferredSubtitleLanguage(): String? = loadString(secondaryPreferredSubtitleLanguageKey)
    override fun saveSecondaryPreferredSubtitleLanguage(language: String?) = saveOptionalString(secondaryPreferredSubtitleLanguageKey, language)
    override fun loadSubtitleTextColor(): String? = loadString(subtitleTextColorKey)
    override fun saveSubtitleTextColor(colorHex: String) = saveString(subtitleTextColorKey, colorHex)
    override fun loadSubtitleAppearance(): String? = loadString(subtitleAppearanceKey)
    override fun saveSubtitleAppearance(value: String) = saveString(subtitleAppearanceKey, value)
    override fun loadAssSubtitleStyle(): String? = loadString(assSubtitleStyleKey)
    override fun saveAssSubtitleStyle(value: String) = saveString(assSubtitleStyleKey, value)
    override fun loadSubtitleBackgroundColor(): String? = loadString(subtitleBackgroundColorKey)
    override fun saveSubtitleBackgroundColor(colorHex: String) = saveString(subtitleBackgroundColorKey, colorHex)
    override fun loadSubtitleOutlineColor(): String? = loadString(subtitleOutlineColorKey)
    override fun saveSubtitleOutlineColor(colorHex: String) = saveString(subtitleOutlineColorKey, colorHex)
    override fun loadSubtitleOutlineEnabled(): Boolean? = loadBoolean(subtitleOutlineEnabledKey)
    override fun saveSubtitleOutlineEnabled(enabled: Boolean) = saveBoolean(subtitleOutlineEnabledKey, enabled)
    override fun loadSubtitleOutlineWidth(): Int? = loadInt(subtitleOutlineWidthKey)
    override fun saveSubtitleOutlineWidth(width: Int) = saveInt(subtitleOutlineWidthKey, width)
    override fun loadSubtitleBold(): Boolean? = loadBoolean(subtitleBoldKey)
    override fun saveSubtitleBold(enabled: Boolean) = saveBoolean(subtitleBoldKey, enabled)
    override fun loadSubtitleFontSizeSp(): Int? = loadInt(subtitleFontSizeSpKey)
    override fun saveSubtitleFontSizeSp(fontSizeSp: Int) = saveInt(subtitleFontSizeSpKey, fontSizeSp)
    override fun loadSubtitleBottomOffset(): Int? = loadInt(subtitleBottomOffsetKey)
    override fun saveSubtitleBottomOffset(bottomOffset: Int) = saveInt(subtitleBottomOffsetKey, bottomOffset)
    override fun loadSubtitleStripSdh(): Boolean? = loadBoolean(subtitleStripSdhKey)
    override fun saveSubtitleStripSdh(enabled: Boolean) = saveBoolean(subtitleStripSdhKey, enabled)
    override fun loadSubtitleUseForcedSubtitles(): Boolean? = loadBoolean(subtitleUseForcedSubtitlesKey)
    override fun saveSubtitleUseForcedSubtitles(enabled: Boolean) = saveBoolean(subtitleUseForcedSubtitlesKey, enabled)
    override fun loadSubtitleShowOnlyPreferredLanguages(): Boolean? = loadBoolean(subtitleShowOnlyPreferredLanguagesKey)
    override fun saveSubtitleShowOnlyPreferredLanguages(enabled: Boolean) = saveBoolean(subtitleShowOnlyPreferredLanguagesKey, enabled)
    override fun loadAddonSubtitleStartupMode(): String? = loadString(addonSubtitleStartupModeKey)
    override fun saveAddonSubtitleStartupMode(mode: String) = saveString(addonSubtitleStartupModeKey, mode)
    override fun loadStreamReuseLastLinkEnabled(): Boolean? = loadBoolean(streamReuseLastLinkEnabledKey)
    override fun saveStreamReuseLastLinkEnabled(enabled: Boolean) = saveBoolean(streamReuseLastLinkEnabledKey, enabled)
    override fun loadStreamReuseLastLinkCacheHours(): Int? = loadInt(streamReuseLastLinkCacheHoursKey)
    override fun saveStreamReuseLastLinkCacheHours(hours: Int) = saveInt(streamReuseLastLinkCacheHoursKey, hours)
    override fun loadChaptersEnabled(): Boolean? = loadBoolean(chaptersEnabledKey)
    override fun saveChaptersEnabled(enabled: Boolean) = saveBoolean(chaptersEnabledKey, enabled)
    override fun loadChapterTitleEnabled(): Boolean? = loadBoolean(chapterTitleEnabledKey)
    override fun saveChapterTitleEnabled(enabled: Boolean) = saveBoolean(chapterTitleEnabledKey, enabled)
    override fun loadRememberAudioDelayPerDevice(): Boolean? = loadBoolean(rememberAudioDelayPerDeviceKey)
    override fun saveRememberAudioDelayPerDevice(enabled: Boolean) = saveBoolean(rememberAudioDelayPerDeviceKey, enabled)
    override fun loadPersistAudioAmplification(): Boolean? = loadBoolean(persistAudioAmplificationKey)
    override fun savePersistAudioAmplification(enabled: Boolean) = saveBoolean(persistAudioAmplificationKey, enabled)
    override fun loadAudioAmplificationDb(): Int? = loadInt(audioAmplificationDbKey)
    override fun saveAudioAmplificationDb(db: Int) = saveInt(audioAmplificationDbKey, db)
    override fun loadDownmixEnabled(): Boolean? = loadBoolean(downmixEnabledKey)
    override fun saveDownmixEnabled(enabled: Boolean) = saveBoolean(downmixEnabledKey, enabled)
    override fun loadAudioOutputChannels(): String? = loadString(audioOutputChannelsKey)
    override fun saveAudioOutputChannels(value: String) = saveString(audioOutputChannelsKey, value)
    override fun loadMaintainOriginalAudioOnDownmix(): Boolean? = loadBoolean(maintainOriginalAudioOnDownmixKey)
    override fun saveMaintainOriginalAudioOnDownmix(enabled: Boolean) = saveBoolean(maintainOriginalAudioOnDownmixKey, enabled)
    override fun loadCenterMixLevelDb(): Int? = loadInt(centerMixLevelDbKey)
    override fun saveCenterMixLevelDb(db: Int) = saveInt(centerMixLevelDbKey, db)
    override fun loadNightMode(): String? = loadString(nightModeKey)
    override fun saveNightMode(value: String) = saveString(nightModeKey, value)
    override fun loadDecoderPriority(): Int? = loadInt(decoderPriorityKey)
    override fun saveDecoderPriority(priority: Int) = saveInt(decoderPriorityKey, priority)
    override fun loadStreamAutoPlayMode(): String? = loadString(streamAutoPlayModeKey)
    override fun saveStreamAutoPlayMode(mode: String) = saveString(streamAutoPlayModeKey, mode)
    override fun loadStreamAutoPlaySource(): String? = loadString(streamAutoPlaySourceKey)
    override fun saveStreamAutoPlaySource(source: String) = saveString(streamAutoPlaySourceKey, source)
    override fun loadStreamAutoPlaySelectedAddons(): Set<String>? = loadStringSet(streamAutoPlaySelectedAddonsKey)
    override fun saveStreamAutoPlaySelectedAddons(addons: Set<String>) = saveStringSet(streamAutoPlaySelectedAddonsKey, addons)
    override fun loadStreamAutoPlaySelectedPlugins(): Set<String>? = loadStringSet(streamAutoPlaySelectedPluginsKey)
    override fun saveStreamAutoPlaySelectedPlugins(plugins: Set<String>) = saveStringSet(streamAutoPlaySelectedPluginsKey, plugins)
    override fun loadStreamAutoPlayRegex(): String? = loadString(streamAutoPlayRegexKey)
    override fun saveStreamAutoPlayRegex(regex: String) = saveString(streamAutoPlayRegexKey, regex)
    override fun loadStreamAutoPlayTimeoutSeconds(): Int? = loadInt(streamAutoPlayTimeoutSecondsKey)
    override fun saveStreamAutoPlayTimeoutSeconds(seconds: Int) = saveInt(streamAutoPlayTimeoutSecondsKey, seconds)
    override fun loadStreamAutoPlayFallbackOnFailure(): Boolean? = loadBoolean(streamAutoPlayFallbackOnFailureKey)
    override fun saveStreamAutoPlayFallbackOnFailure(enabled: Boolean) = saveBoolean(streamAutoPlayFallbackOnFailureKey, enabled)
    override fun loadStreamAutoPlayFallbackMaxSources(): Int? = loadInt(streamAutoPlayFallbackMaxSourcesKey)
    override fun saveStreamAutoPlayFallbackMaxSources(count: Int) = saveInt(streamAutoPlayFallbackMaxSourcesKey, count)
    override fun loadStreamAutoPlayFallbackStartupTimeoutSeconds(): Int? = loadInt(streamAutoPlayFallbackStartupTimeoutSecondsKey)
    override fun saveStreamAutoPlayFallbackStartupTimeoutSeconds(seconds: Int) = saveInt(streamAutoPlayFallbackStartupTimeoutSecondsKey, seconds)
    override fun loadSkipIntroEnabled(): Boolean? = loadBoolean(skipIntroEnabledKey)
    override fun saveSkipIntroEnabled(enabled: Boolean) = saveBoolean(skipIntroEnabledKey, enabled)
    override fun loadAutoSkipSegmentTypes(): Set<String>? = loadStringSet(autoSkipSegmentTypesKey)
    override fun saveAutoSkipSegmentTypes(segmentTypes: Set<String>) = saveStringSet(autoSkipSegmentTypesKey, segmentTypes)
    override fun loadAnimeSkipEnabled(): Boolean? = loadBoolean(animeSkipEnabledKey)
    override fun saveAnimeSkipEnabled(enabled: Boolean) = saveBoolean(animeSkipEnabledKey, enabled)
    override fun loadAnimeSkipClientId(): String? = loadString(animeSkipClientIdKey)
    override fun saveAnimeSkipClientId(clientId: String) = saveString(animeSkipClientIdKey, clientId)
    override fun loadIntroDbApiKey(): String? = loadString(introDbApiKeyKey)
    override fun saveIntroDbApiKey(apiKey: String) = saveString(introDbApiKeyKey, apiKey)
    override fun loadIntroSubmitEnabled(): Boolean? = loadBoolean(introSubmitEnabledKey)
    override fun saveIntroSubmitEnabled(enabled: Boolean) = saveBoolean(introSubmitEnabledKey, enabled)
    override fun loadStreamAutoPlayNextEpisodeEnabled(): Boolean? = loadBoolean(streamAutoPlayNextEpisodeEnabledKey)
    override fun saveStreamAutoPlayNextEpisodeEnabled(enabled: Boolean) = saveBoolean(streamAutoPlayNextEpisodeEnabledKey, enabled)
    override fun loadStreamAutoPlayNextEpisodeFallbackEnabled(): Boolean? =
        loadBoolean(streamAutoPlayNextEpisodeFallbackEnabledKey)
    override fun saveStreamAutoPlayNextEpisodeFallbackEnabled(enabled: Boolean) =
        saveBoolean(streamAutoPlayNextEpisodeFallbackEnabledKey, enabled)
    override fun loadStreamAutoPlayPreferBingeGroup(): Boolean? = loadBoolean(streamAutoPlayPreferBingeGroupKey)
    override fun saveStreamAutoPlayPreferBingeGroup(enabled: Boolean) = saveBoolean(streamAutoPlayPreferBingeGroupKey, enabled)
    override fun loadStreamAutoPlayReuseBingeGroup(): Boolean? = loadBoolean(streamAutoPlayReuseBingeGroupKey)
    override fun saveStreamAutoPlayReuseBingeGroup(enabled: Boolean) = saveBoolean(streamAutoPlayReuseBingeGroupKey, enabled)
    override fun loadNextEpisodeThresholdMode(): String? = loadString(nextEpisodeThresholdModeKey)
    override fun saveNextEpisodeThresholdMode(mode: String) = saveString(nextEpisodeThresholdModeKey, mode)
    override fun loadNextEpisodeThresholdPercent(): Float? = loadFloat(nextEpisodeThresholdPercentKey)
    override fun saveNextEpisodeThresholdPercent(percent: Float) = saveFloat(nextEpisodeThresholdPercentKey, percent)
    override fun loadNextEpisodeThresholdMinutesBeforeEnd(): Float? = loadFloat(nextEpisodeThresholdMinutesBeforeEndKey)
    override fun saveNextEpisodeThresholdMinutesBeforeEnd(minutes: Float) = saveFloat(nextEpisodeThresholdMinutesBeforeEndKey, minutes)
    override fun loadUseLibass(): Boolean? = loadBoolean(useLibassKey)
    override fun saveUseLibass(enabled: Boolean) = saveBoolean(useLibassKey, enabled)
    override fun loadLibassRenderType(): String? = loadString(libassRenderTypeKey)
    override fun saveLibassRenderType(renderType: String) = saveString(libassRenderTypeKey, renderType)
    override fun loadLibassRenderScale(): String? = loadString(libassRenderScaleKey)
    override fun saveLibassRenderScale(scale: String) = saveString(libassRenderScaleKey, scale)
    override fun loadLibassRenderMode(): String? = loadString(libassRenderModeKey)
    override fun saveLibassRenderMode(mode: String) = saveString(libassRenderModeKey, mode)

    override fun loadNvidiaRtxSuperResolutionEnabled(): Boolean? = loadBoolean(nvidiaRtxSuperResolutionEnabledKey)
    override fun saveNvidiaRtxSuperResolutionEnabled(enabled: Boolean) = saveBoolean(nvidiaRtxSuperResolutionEnabledKey, enabled)
    override fun loadNvidiaRtxHdrEnabled(): Boolean? = loadBoolean(nvidiaRtxHdrEnabledKey)
    override fun saveNvidiaRtxHdrEnabled(enabled: Boolean) = saveBoolean(nvidiaRtxHdrEnabledKey, enabled)

    private fun scoped(key: String): String = profileKeys.of(key)
    private fun loadString(key: String): String? = store.getString(scoped(key))
    private fun saveString(key: String, value: String) = store.putString(scoped(key), value)
    private fun saveOptionalString(key: String, value: String?) = store.putString(scoped(key), value?.takeIf { it.isNotBlank() })
    private fun loadBoolean(key: String): Boolean? = store.getBoolean(scoped(key))
    private fun saveBoolean(key: String, value: Boolean) = store.putBoolean(scoped(key), value)
    private fun loadInt(key: String): Int? = store.getInt(scoped(key))
    private fun saveInt(key: String, value: Int) = store.putInt(scoped(key), value)
    private fun loadFloat(key: String): Float? = store.getFloat(scoped(key))
    private fun saveFloat(key: String, value: Float) = store.putFloat(scoped(key), value)
    private fun loadStringSet(key: String): Set<String>? = store.getStringSet(scoped(key))
    private fun saveStringSet(key: String, values: Set<String>) = store.putStringSet(scoped(key), values)

    override fun exportToSyncPayload(): JsonObject = buildJsonObject {
        loadShowLoadingOverlay()?.let { put(showLoadingOverlayKey, encodeSyncBoolean(it)) }
        loadShowPlayerLoadingStatus()?.let { put(showPlayerLoadingStatusKey, encodeSyncBoolean(it)) }
        loadPauseOverlayEnabled()?.let { put(pauseOverlayEnabledKey, encodeSyncBoolean(it)) }
        loadShowParentalGuide()?.let { put(showParentalGuideKey, encodeSyncBoolean(it)) }
        loadResizeMode()?.let { put(resizeModeKey, encodeSyncString(it)) }
        loadHoldToSpeedEnabled()?.let { put(holdToSpeedEnabledKey, encodeSyncBoolean(it)) }
        loadHoldToSpeedValue()?.let { put(holdToSpeedValueKey, encodeSyncFloat(it)) }
        loadTouchGesturesEnabled()?.let { put(touchGesturesEnabledKey, encodeSyncBoolean(it)) }
        loadExternalPlayerForwardSubtitles()?.let { put(externalPlayerForwardSubtitlesKey, encodeSyncBoolean(it)) }
        loadPreferredAudioLanguage()?.let { put(preferredAudioLanguageKey, encodeSyncString(it)) }
        loadSecondaryPreferredAudioLanguage()?.let { put(secondaryPreferredAudioLanguageKey, encodeSyncString(it)) }
        loadPreferredSubtitleLanguage()?.let { put(preferredSubtitleLanguageKey, encodeSyncString(it)) }
        loadSecondaryPreferredSubtitleLanguage()?.let { put(secondaryPreferredSubtitleLanguageKey, encodeSyncString(it)) }
        loadSubtitleTextColor()?.let { put(subtitleTextColorKey, encodeSyncString(it)) }
        loadSubtitleAppearance()?.let { put(subtitleAppearanceKey, encodeSyncString(it)) }
        loadAssSubtitleStyle()?.let { put(assSubtitleStyleKey, encodeSyncString(it)) }
        loadSubtitleBackgroundColor()?.let { put(subtitleBackgroundColorKey, encodeSyncString(it)) }
        loadSubtitleOutlineColor()?.let { put(subtitleOutlineColorKey, encodeSyncString(it)) }
        loadSubtitleOutlineEnabled()?.let { put(subtitleOutlineEnabledKey, encodeSyncBoolean(it)) }
        loadSubtitleOutlineWidth()?.let { put(subtitleOutlineWidthKey, encodeSyncInt(it)) }
        loadSubtitleBold()?.let { put(subtitleBoldKey, encodeSyncBoolean(it)) }
        loadSubtitleFontSizeSp()?.let { put(subtitleFontSizeSpKey, encodeSyncInt(it)) }
        loadSubtitleBottomOffset()?.let { put(subtitleBottomOffsetKey, encodeSyncInt(it)) }
        loadSubtitleStripSdh()?.let { put(subtitleStripSdhKey, encodeSyncBoolean(it)) }
        loadSubtitleUseForcedSubtitles()?.let { put(subtitleUseForcedSubtitlesKey, encodeSyncBoolean(it)) }
        loadSubtitleShowOnlyPreferredLanguages()?.let { put(subtitleShowOnlyPreferredLanguagesKey, encodeSyncBoolean(it)) }
        loadAddonSubtitleStartupMode()?.let { put(addonSubtitleStartupModeKey, encodeSyncString(it)) }
        loadStreamReuseLastLinkEnabled()?.let { put(streamReuseLastLinkEnabledKey, encodeSyncBoolean(it)) }
        loadStreamReuseLastLinkCacheHours()?.let { put(streamReuseLastLinkCacheHoursKey, encodeSyncInt(it)) }
        loadChaptersEnabled()?.let { put(chaptersEnabledKey, encodeSyncBoolean(it)) }
        loadChapterTitleEnabled()?.let { put(chapterTitleEnabledKey, encodeSyncBoolean(it)) }
        loadRememberAudioDelayPerDevice()?.let { put(rememberAudioDelayPerDeviceKey, encodeSyncBoolean(it)) }
        loadPersistAudioAmplification()?.let { put(persistAudioAmplificationKey, encodeSyncBoolean(it)) }
        loadAudioAmplificationDb()?.let { put(audioAmplificationDbKey, encodeSyncInt(it)) }
        loadDownmixEnabled()?.let { put(downmixEnabledKey, encodeSyncBoolean(it)) }
        loadAudioOutputChannels()?.let { put(audioOutputChannelsKey, encodeSyncString(it)) }
        loadMaintainOriginalAudioOnDownmix()?.let { put(maintainOriginalAudioOnDownmixKey, encodeSyncBoolean(it)) }
        loadCenterMixLevelDb()?.let { put(centerMixLevelDbKey, encodeSyncInt(it)) }
        loadNightMode()?.let { put(nightModeKey, encodeSyncString(it)) }
        loadDecoderPriority()?.let { put(decoderPriorityKey, encodeSyncInt(it)) }
        loadStreamAutoPlayMode()?.let { put(streamAutoPlayModeKey, encodeSyncString(it)) }
        loadStreamAutoPlaySource()?.let { put(streamAutoPlaySourceKey, encodeSyncString(it)) }
        loadStreamAutoPlaySelectedAddons()?.let { put(streamAutoPlaySelectedAddonsKey, encodeSyncStringSet(it)) }
        loadStreamAutoPlaySelectedPlugins()?.let { put(streamAutoPlaySelectedPluginsKey, encodeSyncStringSet(it)) }
        loadStreamAutoPlayRegex()?.let { put(streamAutoPlayRegexKey, encodeSyncString(it)) }
        loadStreamAutoPlayTimeoutSeconds()?.let { put(streamAutoPlayTimeoutSecondsKey, encodeSyncInt(it)) }
        loadStreamAutoPlayFallbackOnFailure()?.let { put(streamAutoPlayFallbackOnFailureKey, encodeSyncBoolean(it)) }
        loadStreamAutoPlayFallbackMaxSources()?.let { put(streamAutoPlayFallbackMaxSourcesKey, encodeSyncInt(it)) }
        loadStreamAutoPlayFallbackStartupTimeoutSeconds()?.let { put(streamAutoPlayFallbackStartupTimeoutSecondsKey, encodeSyncInt(it)) }
        loadSkipIntroEnabled()?.let { put(skipIntroEnabledKey, encodeSyncBoolean(it)) }
        loadPreloadNextEpisodeSources()?.let { put(preloadNextEpisodeSourcesKey, encodeSyncBoolean(it)) }
        loadStillWatchingEnabled()?.let { put(stillWatchingEnabledKey, encodeSyncBoolean(it)) }
        loadStillWatchingEpisodeThreshold()?.let { put(stillWatchingEpisodeThresholdKey, encodeSyncInt(it)) }
        loadAutoSkipMovieCredits()?.let { put(autoSkipMovieCreditsKey, encodeSyncBoolean(it)) }
        loadAutoSkipPostCredits()?.let { put(autoSkipPostCreditsKey, encodeSyncBoolean(it)) }
        loadAutoSkipSegmentTypes()?.let { put(autoSkipSegmentTypesKey, encodeSyncStringSet(it)) }
        loadAnimeSkipEnabled()?.let { put(animeSkipEnabledKey, encodeSyncBoolean(it)) }
        loadAnimeSkipClientId()?.let { put(animeSkipClientIdKey, encodeSyncString(it)) }
        loadStreamAutoPlayNextEpisodeEnabled()?.let { put(streamAutoPlayNextEpisodeEnabledKey, encodeSyncBoolean(it)) }
        loadStreamAutoPlayNextEpisodeFallbackEnabled()?.let {
            put(streamAutoPlayNextEpisodeFallbackEnabledKey, encodeSyncBoolean(it))
        }
        loadStreamAutoPlayPreferBingeGroup()?.let { put(streamAutoPlayPreferBingeGroupKey, encodeSyncBoolean(it)) }
        loadStreamAutoPlayReuseBingeGroup()?.let { put(streamAutoPlayReuseBingeGroupKey, encodeSyncBoolean(it)) }
        loadNextEpisodeThresholdMode()?.let { put(nextEpisodeThresholdModeKey, encodeSyncString(it)) }
        loadNextEpisodeThresholdPercent()?.let { put(nextEpisodeThresholdPercentKey, encodeSyncFloat(it)) }
        loadNextEpisodeThresholdMinutesBeforeEnd()?.let { put(nextEpisodeThresholdMinutesBeforeEndKey, encodeSyncFloat(it)) }
        loadUseLibass()?.let { put(useLibassKey, encodeSyncBoolean(it)) }
        loadLibassRenderType()?.let { put(libassRenderTypeKey, encodeSyncString(it)) }
        loadLibassRenderScale()?.let { put(libassRenderScaleKey, encodeSyncString(it)) }
        loadLibassRenderMode()?.let { put(libassRenderModeKey, encodeSyncString(it)) }
        loadNvidiaRtxSuperResolutionEnabled()?.let { put(nvidiaRtxSuperResolutionEnabledKey, encodeSyncBoolean(it)) }
        loadNvidiaRtxHdrEnabled()?.let { put(nvidiaRtxHdrEnabledKey, encodeSyncBoolean(it)) }
    }

    override fun replaceFromSyncPayload(payload: JsonObject) {
        store.removeAll(syncKeys.map(::scoped))
        payload.decodeSyncBoolean(showLoadingOverlayKey)?.let(::saveShowLoadingOverlay)
        payload.decodeSyncBoolean(showPlayerLoadingStatusKey)?.let(::saveShowPlayerLoadingStatus)
        payload.decodeSyncBoolean(pauseOverlayEnabledKey)?.let(::savePauseOverlayEnabled)
        payload.decodeSyncBoolean(showParentalGuideKey)?.let(::saveShowParentalGuide)
        payload.decodeSyncString(resizeModeKey)?.let(::saveResizeMode)
        payload.decodeSyncBoolean(holdToSpeedEnabledKey)?.let(::saveHoldToSpeedEnabled)
        payload.decodeSyncFloat(holdToSpeedValueKey)?.let(::saveHoldToSpeedValue)
        payload.decodeSyncBoolean(touchGesturesEnabledKey)?.let(::saveTouchGesturesEnabled)
        payload.decodeSyncBoolean(externalPlayerForwardSubtitlesKey)?.let(::saveExternalPlayerForwardSubtitles)
        payload.decodeSyncString(preferredAudioLanguageKey)?.let(::savePreferredAudioLanguage)
        payload.decodeSyncString(secondaryPreferredAudioLanguageKey)?.let(::saveSecondaryPreferredAudioLanguage)
        payload.decodeSyncString(preferredSubtitleLanguageKey)?.let(::savePreferredSubtitleLanguage)
        payload.decodeSyncString(secondaryPreferredSubtitleLanguageKey)?.let(::saveSecondaryPreferredSubtitleLanguage)
        payload.decodeSyncString(subtitleTextColorKey)?.let(::saveSubtitleTextColor)
        payload.decodeSyncString(subtitleAppearanceKey)?.let(::saveSubtitleAppearance)
        payload.decodeSyncString(assSubtitleStyleKey)?.let(::saveAssSubtitleStyle)
        payload.decodeSyncString(subtitleBackgroundColorKey)?.let(::saveSubtitleBackgroundColor)
        payload.decodeSyncString(subtitleOutlineColorKey)?.let(::saveSubtitleOutlineColor)
        payload.decodeSyncBoolean(subtitleOutlineEnabledKey)?.let(::saveSubtitleOutlineEnabled)
        payload.decodeSyncInt(subtitleOutlineWidthKey)?.let(::saveSubtitleOutlineWidth)
        payload.decodeSyncBoolean(subtitleBoldKey)?.let(::saveSubtitleBold)
        payload.decodeSyncInt(subtitleFontSizeSpKey)?.let(::saveSubtitleFontSizeSp)
        payload.decodeSyncInt(subtitleBottomOffsetKey)?.let(::saveSubtitleBottomOffset)
        payload.decodeSyncBoolean(subtitleStripSdhKey)?.let(::saveSubtitleStripSdh)
        payload.decodeSyncBoolean(subtitleUseForcedSubtitlesKey)?.let(::saveSubtitleUseForcedSubtitles)
        payload.decodeSyncBoolean(subtitleShowOnlyPreferredLanguagesKey)?.let(::saveSubtitleShowOnlyPreferredLanguages)
        payload.decodeSyncString(addonSubtitleStartupModeKey)?.let(::saveAddonSubtitleStartupMode)
        payload.decodeSyncBoolean(streamReuseLastLinkEnabledKey)?.let(::saveStreamReuseLastLinkEnabled)
        payload.decodeSyncInt(streamReuseLastLinkCacheHoursKey)?.let(::saveStreamReuseLastLinkCacheHours)
        payload.decodeSyncBoolean(chaptersEnabledKey)?.let(::saveChaptersEnabled)
        payload.decodeSyncBoolean(chapterTitleEnabledKey)?.let(::saveChapterTitleEnabled)
        payload.decodeSyncBoolean(rememberAudioDelayPerDeviceKey)?.let(::saveRememberAudioDelayPerDevice)
        payload.decodeSyncBoolean(persistAudioAmplificationKey)?.let(::savePersistAudioAmplification)
        payload.decodeSyncInt(audioAmplificationDbKey)?.let(::saveAudioAmplificationDb)
        payload.decodeSyncBoolean(downmixEnabledKey)?.let(::saveDownmixEnabled)
        payload.decodeSyncString(audioOutputChannelsKey)?.let(::saveAudioOutputChannels)
        payload.decodeSyncBoolean(maintainOriginalAudioOnDownmixKey)?.let(::saveMaintainOriginalAudioOnDownmix)
        payload.decodeSyncInt(centerMixLevelDbKey)?.let(::saveCenterMixLevelDb)
        payload.decodeSyncString(nightModeKey)?.let(::saveNightMode)
        payload.decodeSyncInt(decoderPriorityKey)?.let(::saveDecoderPriority)
        payload.decodeSyncString(streamAutoPlayModeKey)?.let(::saveStreamAutoPlayMode)
        payload.decodeSyncString(streamAutoPlaySourceKey)?.let(::saveStreamAutoPlaySource)
        payload.decodeSyncStringSet(streamAutoPlaySelectedAddonsKey)?.let(::saveStreamAutoPlaySelectedAddons)
        payload.decodeSyncStringSet(streamAutoPlaySelectedPluginsKey)?.let(::saveStreamAutoPlaySelectedPlugins)
        payload.decodeSyncString(streamAutoPlayRegexKey)?.let(::saveStreamAutoPlayRegex)
        payload.decodeSyncInt(streamAutoPlayTimeoutSecondsKey)?.let(::saveStreamAutoPlayTimeoutSeconds)
        payload.decodeSyncBoolean(streamAutoPlayFallbackOnFailureKey)?.let(::saveStreamAutoPlayFallbackOnFailure)
        payload.decodeSyncInt(streamAutoPlayFallbackMaxSourcesKey)?.let(::saveStreamAutoPlayFallbackMaxSources)
        payload.decodeSyncInt(streamAutoPlayFallbackStartupTimeoutSecondsKey)?.let(::saveStreamAutoPlayFallbackStartupTimeoutSeconds)
        payload.decodeSyncBoolean(skipIntroEnabledKey)?.let(::saveSkipIntroEnabled)
        payload.decodeSyncBoolean(preloadNextEpisodeSourcesKey)?.let(::savePreloadNextEpisodeSources)
        payload.decodeSyncBoolean(stillWatchingEnabledKey)?.let(::saveStillWatchingEnabled)
        payload.decodeSyncInt(stillWatchingEpisodeThresholdKey)?.let(::saveStillWatchingEpisodeThreshold)
        payload.decodeSyncBoolean(autoSkipMovieCreditsKey)?.let(::saveAutoSkipMovieCredits)
        payload.decodeSyncBoolean(autoSkipPostCreditsKey)?.let(::saveAutoSkipPostCredits)
        payload.decodeSyncStringSet(autoSkipSegmentTypesKey)?.let(::saveAutoSkipSegmentTypes)
        payload.decodeSyncBoolean(animeSkipEnabledKey)?.let(::saveAnimeSkipEnabled)
        payload.decodeSyncString(animeSkipClientIdKey)?.let(::saveAnimeSkipClientId)
        payload.decodeSyncString(introDbApiKeyKey)?.let(::saveIntroDbApiKey)
        payload.decodeSyncBoolean(introSubmitEnabledKey)?.let(::saveIntroSubmitEnabled)
        payload.decodeSyncBoolean(streamAutoPlayNextEpisodeEnabledKey)?.let(::saveStreamAutoPlayNextEpisodeEnabled)
        payload.decodeSyncBoolean(streamAutoPlayNextEpisodeFallbackEnabledKey)
            ?.let(::saveStreamAutoPlayNextEpisodeFallbackEnabled)
        payload.decodeSyncBoolean(streamAutoPlayPreferBingeGroupKey)?.let(::saveStreamAutoPlayPreferBingeGroup)
        payload.decodeSyncBoolean(streamAutoPlayReuseBingeGroupKey)?.let(::saveStreamAutoPlayReuseBingeGroup)
        payload.decodeSyncString(nextEpisodeThresholdModeKey)?.let(::saveNextEpisodeThresholdMode)
        payload.decodeSyncFloat(nextEpisodeThresholdPercentKey)?.let(::saveNextEpisodeThresholdPercent)
        payload.decodeSyncFloat(nextEpisodeThresholdMinutesBeforeEndKey)?.let(::saveNextEpisodeThresholdMinutesBeforeEnd)
        payload.decodeSyncBoolean(useLibassKey)?.let(::saveUseLibass)
        payload.decodeSyncString(libassRenderTypeKey)?.let(::saveLibassRenderType)
        payload.decodeSyncString(libassRenderScaleKey)?.let(::saveLibassRenderScale)
        payload.decodeSyncString(libassRenderModeKey)?.let(::saveLibassRenderMode)
        payload.decodeSyncBoolean(nvidiaRtxSuperResolutionEnabledKey)?.let(::saveNvidiaRtxSuperResolutionEnabled)
        payload.decodeSyncBoolean(nvidiaRtxHdrEnabledKey)?.let(::saveNvidiaRtxHdrEnabled)
    }
}
