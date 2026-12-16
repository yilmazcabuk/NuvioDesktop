package com.nuvio.app.features.autosync

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.storage.Storage
import com.nuvio.app.core.storage.appStorage

class AutoSyncPreferencesDesktopWorkflow(
    autoSyncPreferencesRepositoryRef: Lazy<AutoSyncPreferencesRepositoryWorkflow>,
    private val profileScopedKey: ProfileKeys,
    private val appStorage: Storage,
) {
    private val autoSyncPreferencesRepository by autoSyncPreferencesRepositoryRef

    private val preferredSubtitleAutoSyncOnStartKey = "preferred_subtitle_auto_sync_on_start"
    private val aggressiveModeKey = "auto_sync_aggressive_mode"
    private val syncToleranceMsKey = "auto_sync_tolerance_ms"

    fun initialize() {
        val store = appStorage.store("nuvio_autosync_settings")
        autoSyncPreferencesRepository.installPersistence(
            load = { store.getBoolean(profileScopedKey.of(preferredSubtitleAutoSyncOnStartKey)) },
            save = { store.putBoolean(profileScopedKey.of(preferredSubtitleAutoSyncOnStartKey), it) },
            loadAggressiveMode = { store.getBoolean(profileScopedKey.of(aggressiveModeKey)) },
            saveAggressiveMode = { store.putBoolean(profileScopedKey.of(aggressiveModeKey), it) },
            loadSyncToleranceMs = { store.getInt(profileScopedKey.of(syncToleranceMsKey)) },
            saveSyncToleranceMs = { store.putInt(profileScopedKey.of(syncToleranceMsKey), it) },
        )
    }
}
