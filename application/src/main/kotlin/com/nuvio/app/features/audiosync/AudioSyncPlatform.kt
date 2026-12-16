package com.nuvio.app.features.audiosync

import com.nuvio.app.core.storage.appStorage
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

private val initialized = AtomicBoolean(false)

fun ensureAudioSyncInitialized() {
    if (!initialized.compareAndSet(false, true)) return
    val store = appStorage.store("audio_sync_settings")
    AudioSyncSettings.installPersistence(
        load = store::getBoolean,
        save = store::putBoolean,
        loadString = store::getString,
        saveString = store::putString,
    )
    com.nuvio.app.adapters.initializeSpeechModel()
}

fun startAudioSyncThread(name: String, body: () -> Unit) {
    thread(name = name, isDaemon = true, block = body)
}

fun audioSyncIso3Language(value: String, code: String): String? =
    runCatching { Locale.forLanguageTag(code).isO3Language }.getOrNull()?.takeIf { it.isNotEmpty() }
        ?: code.takeIf { it.length == 3 }
