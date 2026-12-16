package com.nuvio.app.features.plugins

import com.nuvio.app.adapters
import java.util.Locale

interface PluginStore {
    fun loadState(profileId: Int): String?
    fun saveState(profileId: Int, payload: String)
    fun hasScraperCode(profileId: Int, scraperId: String): Boolean
    fun loadScraperCode(profileId: Int, scraperId: String): String?
    fun saveScraperCode(profileId: Int, scraperId: String, code: String, overwrite: Boolean): Boolean
    fun loadScraperSettings(scraperId: String): String?
    fun saveScraperSettings(scraperId: String, payload: String)
}

val PluginStorage: PluginStore get() = adapters.pluginStore

fun currentPluginPlatform(): String = "desktop"

fun currentPluginPlatformTags(): Set<String> {
    val osName = System.getProperty("os.name").orEmpty().lowercase(Locale.ROOT)
    val osTag = when {
        osName.contains("win") -> "windows"
        else -> null
    }
    return buildSet {
        add(currentPluginPlatform())
        add("jvm")
        osTag?.let(::add)
    }
}

fun currentEpochMillis(): Long = System.currentTimeMillis()
