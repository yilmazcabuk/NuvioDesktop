package com.nuvio.app.features.audiosync

import kotlin.concurrent.Volatile
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.runBlocking

class SileroVadBundleWorkflow(
    private val readVoiceModel: suspend () -> ByteArray,
) {

    @Volatile
    private var cached: SileroVadWeights? = null
    private val lock = SynchronizedObject()

    fun load(): SileroVadWeights {
        cached?.let { return it }
        return synchronized(lock) {
            cached ?: SileroVadWeights.read(runBlocking { readVoiceModel() }).also { cached = it }
        }
    }
}

val SileroVadBundle: SileroVadBundleWorkflow get() = com.nuvio.app.workflows.sileroVadBundle
