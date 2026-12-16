package com.nuvio.app.features.audiosync

import co.touchlab.kermit.Logger
import com.nuvio.app.features.autosync.AutoSyncMpvAudioFallback
import com.nuvio.app.features.autosync.AutoSyncMpvPlatform
import com.nuvio.app.features.autosync.AutoSyncPreferencesRepositoryWorkflow
import com.nuvio.app.features.autosync.AutoSyncSyncedSubtitle
import com.nuvio.app.features.autosync.AutomaticSubtitleSyncWorkflow
import com.nuvio.app.features.player.desktop.NativePlayerController
import kotlinx.coroutines.CoroutineScope

private val audioSyncLog = Logger.withTag("NuvioAudioSync")
private val audioSyncUrl = Regex("""https?://[^\s]+""")

internal fun createDesktopAudioSyncFallback(
    audioSyncSettings: AudioSyncSettings,
    autoSyncSyncedSubtitle: AutoSyncSyncedSubtitle,
    subtitleSyncStatus: SubtitleSyncStatus,
    initializeAudioSync: () -> Unit,
    autoSyncPreferencesRepository: AutoSyncPreferencesRepositoryWorkflow,
    automaticSubtitleSync: AutomaticSubtitleSyncWorkflow,
    subtitleFiles: AutoSyncMpvPlatform,
    sileroVadBundle: SileroVadBundleWorkflow,
    scope: CoroutineScope,
    reader: AudioSyncSpotReader,
    recognizers: AudioSyncRecognizers,
    controller: NativePlayerController,
    sourceUrl: String,
    sourceHeaders: Map<String, String>,
    getSubtitleHeaders: (String) -> Map<String, String>,
): AutoSyncMpvAudioFallback? {
    initializeAudioSync()
    if (!audioSyncSettings.fallbackEnabled.value) return null
    val host = object : MpvSpotAudioSyncHost {
        override fun positionMs(): Long = controller.snapshot().positionMs

        override fun durationMs(): Long = controller.snapshot().durationMs

        override fun isPlaying(): Boolean = controller.snapshot().isPlaying

        override fun selectedAudioLanguage(): String? =
            controller.getAudioTracks().firstOrNull { it.isSelected }?.language?.takeIf { it.isNotBlank() }

        override fun replaceSubtitle(replacedUrl: String, path: String) {
            controller.setSubtitleUri(path)
        }

        override fun setSubtitleDelayMs(delayMs: Int) {
            controller.setSubtitleDelayMs(delayMs)
        }

        override suspend fun writeSubtitleFile(fileName: String, stalePrefix: String, content: String): String? =
            subtitleFiles.writeSubtitleFile(fileName, stalePrefix, content)
    }
    return MpvSpotAudioSyncFallback(
        lazy { audioSyncSettings },
        lazy { autoSyncSyncedSubtitle },
        lazy { subtitleSyncStatus },
        lazy { autoSyncPreferencesRepository },
        lazy { automaticSubtitleSync },
        lazy { sileroVadBundle },
        scope = scope,
        host = host,
        reader = reader,
        recognizers = recognizers,
        sourceUrl = sourceUrl,
        sourceHeaders = sourceHeaders,
        getSubtitleHeaders = getSubtitleHeaders,
        log = { message -> audioSyncLog.d { audioSyncUrl.replace(message, "<url>") } },
    )
}
