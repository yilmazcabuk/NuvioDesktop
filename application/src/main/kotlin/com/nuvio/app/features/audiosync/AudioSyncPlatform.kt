package com.nuvio.app.features.audiosync

import java.util.Locale
import kotlin.concurrent.thread

fun initializeAudio(storage: com.nuvio.app.core.storage.Storage, initializeSpeechModel: () -> Unit) {
    val store = storage.store("audio_sync_settings")
    AudioSyncSettings.installPersistence(
        load = store::getBoolean,
        save = store::putBoolean,
        loadString = store::getString,
        saveString = store::putString,
    )
    initializeSpeechModel()
}

fun startAudioSyncThread(name: String, body: () -> Unit) {
    thread(name = name, isDaemon = true, block = body)
}

fun audioSyncIso3Language(value: String, code: String): String? =
    runCatching { Locale.forLanguageTag(code).isO3Language }.getOrNull()?.takeIf { it.isNotEmpty() }
        ?: code.takeIf { it.length == 3 }
