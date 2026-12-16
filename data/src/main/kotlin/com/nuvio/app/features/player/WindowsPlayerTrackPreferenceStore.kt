package com.nuvio.app.features.player

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.storage.Storage

class WindowsPlayerTrackPreferenceStore(storage: Storage, private val profileKeys: ProfileKeys) : PlayerTrackPreferenceStore {
    private val subtitleTypeKey = "subtitle_type"
    private val subtitleLanguageKey = "subtitle_language"
    private val subtitleNameKey = "subtitle_name"
    private val subtitleTrackIdKey = "subtitle_track_id"
    private val subtitleIsForcedKey = "subtitle_is_forced"
    private val addonSubtitleIdKey = "addon_subtitle_id"
    private val addonSubtitleUrlKey = "addon_subtitle_url"
    private val addonSubtitleItemIdKey = "addon_subtitle_item_id"
    private val addonSubtitleAddonNameKey = "addon_subtitle_addon_name"
    private val audioLanguageKey = "audio_language"
    private val audioNameKey = "audio_name"
    private val audioTrackIdKey = "audio_track_id"
    private val subtitleDelayMsKey = "subtitle_delay_ms"
    private val audioDelayMsKey = "audio_delay_ms"
    private val store = storage.store("nuvio_player_track_preferences")

    override fun load(contentId: String): PersistedPlayerTrackPreference? {
        val id = contentId.normalizedStorageId() ?: return null
        val preference = PersistedPlayerTrackPreference(
            subtitleType = loadString(subtitleTypeKey, id),
            subtitleLanguage = loadString(subtitleLanguageKey, id),
            subtitleName = loadString(subtitleNameKey, id),
            subtitleTrackId = loadString(subtitleTrackIdKey, id),
            subtitleIsForced = loadBoolean(subtitleIsForcedKey, id),
            addonSubtitleId = loadString(addonSubtitleIdKey, id),
            addonSubtitleUrl = loadString(addonSubtitleUrlKey, id),
            addonSubtitleItemId = loadString(addonSubtitleItemIdKey, id),
            addonSubtitleAddonName = loadString(addonSubtitleAddonNameKey, id),
            audioLanguage = loadString(audioLanguageKey, id),
            audioName = loadString(audioNameKey, id),
            audioTrackId = loadString(audioTrackIdKey, id),
        )
        return preference.takeIf {
            listOf(
                it.subtitleType,
                it.subtitleLanguage,
                it.subtitleName,
                it.subtitleTrackId,
                it.addonSubtitleId,
                it.addonSubtitleUrl,
                it.addonSubtitleItemId,
                it.addonSubtitleAddonName,
                it.audioLanguage,
                it.audioName,
                it.audioTrackId,
            ).any { value -> !value.isNullOrBlank() }
        }
    }

    override fun save(contentId: String, preference: PersistedPlayerTrackPreference) {
        val id = contentId.normalizedStorageId() ?: return
        putOptionalString(subtitleTypeKey, id, preference.subtitleType)
        putOptionalString(subtitleLanguageKey, id, preference.subtitleLanguage)
        putOptionalString(subtitleNameKey, id, preference.subtitleName)
        putOptionalString(subtitleTrackIdKey, id, preference.subtitleTrackId)
        putOptionalBoolean(subtitleIsForcedKey, id, preference.subtitleIsForced)
        putOptionalString(addonSubtitleIdKey, id, preference.addonSubtitleId)
        putOptionalString(addonSubtitleUrlKey, id, preference.addonSubtitleUrl)
        putOptionalString(addonSubtitleItemIdKey, id, preference.addonSubtitleItemId)
        putOptionalString(addonSubtitleAddonNameKey, id, preference.addonSubtitleAddonName)
        putOptionalString(audioLanguageKey, id, preference.audioLanguage)
        putOptionalString(audioNameKey, id, preference.audioName)
        putOptionalString(audioTrackIdKey, id, preference.audioTrackId)
    }

    override fun loadSubtitleDelayMs(videoId: String): Int? {
        val id = videoId.normalizedStorageId() ?: return null
        return store.getInt(scopedKey(subtitleDelayMsKey, id))
    }

    override fun saveSubtitleDelayMs(videoId: String, delayMs: Int) {
        val id = videoId.normalizedStorageId() ?: return
        store.putInt(
            scopedKey(subtitleDelayMsKey, id),
            delayMs.coerceIn(SUBTITLE_DELAY_MIN_MS, SUBTITLE_DELAY_MAX_MS),
        )
    }

    override fun loadAudioDelayMs(audioOutputKey: String): Int? {
        val id = audioOutputKey.normalizedStorageId() ?: return null
        return store.getInt(scopedKey(audioDelayMsKey, id))
    }

    override fun saveAudioDelayMs(audioOutputKey: String, delayMs: Int) {
        val id = audioOutputKey.normalizedStorageId() ?: return
        store.putInt(
            scopedKey(audioDelayMsKey, id),
            delayMs.coerceIn(AUDIO_DELAY_MIN_MS, AUDIO_DELAY_MAX_MS),
        )
    }

    private fun loadString(field: String, contentId: String): String? =
        store.getString(scopedKey(field, contentId))?.takeIf { it.isNotBlank() }

    private fun loadBoolean(field: String, contentId: String): Boolean? =
        store.getBoolean(scopedKey(field, contentId))

    private fun putOptionalBoolean(field: String, contentId: String, value: Boolean?) {
        val key = scopedKey(field, contentId)
        if (value == null) {
            store.remove(key)
        } else {
            store.putBoolean(key, value)
        }
    }

    private fun putOptionalString(field: String, contentId: String, value: String?) {
        val key = scopedKey(field, contentId)
        if (value.isNullOrBlank()) {
            store.remove(key)
        } else {
            store.putString(key, value)
        }
    }

    private fun scopedKey(field: String, contentId: String): String =
        profileKeys.of("$field|$contentId")

    private fun String.normalizedStorageId(): String? =
        trim().takeIf { it.isNotBlank() }
}
