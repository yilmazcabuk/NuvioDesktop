package com.nuvio.app.features.plugins.runtime

import com.nuvio.app.features.plugins.PluginRuntimeResult
import com.nuvio.app.adapters

interface PluginExecutor {
    fun setSearchPaused(paused: Boolean)
    suspend fun executePlugin(
        code: String,
        tmdbId: String,
        mediaType: String,
        season: Int?,
        episode: Int?,
        scraperId: String,
        respectSearchPause: Boolean = true,
    ): List<PluginRuntimeResult>
    suspend fun getPluginSettingsLayout(
        code: String,
        scraperId: String,
    ): String?
}

val PluginRuntime: PluginExecutor get() = adapters.pluginExecutor
