package com.nuvio.app.features.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.settings_playback_auto_sync_mode_aggressive
import nuvio.composeapp.generated.resources.settings_playback_auto_sync_mode_aggressive_description
import nuvio.composeapp.generated.resources.settings_playback_auto_sync_mode_passive
import nuvio.composeapp.generated.resources.settings_playback_auto_sync_mode_passive_description
import nuvio.composeapp.generated.resources.settings_playback_auto_sync_tolerance
import nuvio.composeapp.generated.resources.settings_playback_auto_sync_tolerance_description
import nuvio.composeapp.generated.resources.settings_playback_auto_sync_tolerance_off
import nuvio.composeapp.generated.resources.settings_playback_auto_sync_tolerance_value
import nuvio.composeapp.generated.resources.settings_playback_subtitle_auto_sync
import nuvio.composeapp.generated.resources.settings_playback_subtitle_auto_sync_description
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AutoSyncPlaybackSettingsRows(
    isTablet: Boolean,
    enabled: Boolean,
) {
    val graph = com.nuvio.app.LocalGraph.current
    val preferredSubtitleAutoSyncOnStart by remember {
        graph.autoSyncPreferencesRepository.ensureLoaded()
        graph.autoSyncPreferencesRepository.preferredSubtitleAutoSyncOnStart
    }.collectAsStateWithLifecycle()
    val aggressiveMode by remember {
        graph.autoSyncPreferencesRepository.ensureLoaded()
        graph.autoSyncPreferencesRepository.aggressiveMode
    }.collectAsStateWithLifecycle()
    val syncToleranceMs by remember {
        graph.autoSyncPreferencesRepository.ensureLoaded()
        graph.autoSyncPreferencesRepository.syncToleranceMs
    }.collectAsStateWithLifecycle()

    SettingsSwitchRow(
        title = stringResource(Res.string.settings_playback_subtitle_auto_sync),
        description = stringResource(
            Res.string.settings_playback_subtitle_auto_sync_description,
        ),
        checked = preferredSubtitleAutoSyncOnStart,
        enabled = enabled,
        isTablet = isTablet,
        onCheckedChange = graph.autoSyncPreferencesRepository::setPreferredSubtitleAutoSyncOnStart,
    )
    if (!preferredSubtitleAutoSyncOnStart) return
    SettingsGroupDivider(isTablet = isTablet)
    SettingsSwitchRow(
        title = stringResource(
            if (aggressiveMode) {
                Res.string.settings_playback_auto_sync_mode_aggressive
            } else {
                Res.string.settings_playback_auto_sync_mode_passive
            },
        ),
        description = stringResource(
            if (aggressiveMode) {
                Res.string.settings_playback_auto_sync_mode_aggressive_description
            } else {
                Res.string.settings_playback_auto_sync_mode_passive_description
            },
        ),
        checked = aggressiveMode,
        enabled = enabled,
        isTablet = isTablet,
        onCheckedChange = graph.autoSyncPreferencesRepository::setAggressiveMode,
    )
    SettingsGroupDivider(isTablet = isTablet)
    SettingsNavigationRow(
        title = stringResource(
            Res.string.settings_playback_auto_sync_tolerance,
            if (syncToleranceMs > 0) {
                stringResource(Res.string.settings_playback_auto_sync_tolerance_value, syncToleranceMs)
            } else {
                stringResource(Res.string.settings_playback_auto_sync_tolerance_off)
            },
        ),
        description = stringResource(
            Res.string.settings_playback_auto_sync_tolerance_description,
        ),
        enabled = enabled,
        isTablet = isTablet,
        onClick = {
            val options = graph.autoSyncPreferencesRepository.syncToleranceOptionsMs
            val next = options[(options.indexOf(syncToleranceMs) + 1) % options.size]
            graph.autoSyncPreferencesRepository.setSyncToleranceMs(next)
        },
    )
}
