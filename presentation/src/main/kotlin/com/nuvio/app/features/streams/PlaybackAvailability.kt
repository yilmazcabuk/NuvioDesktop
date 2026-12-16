package com.nuvio.app.features.streams

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.build.AppFeaturePolicy
import com.nuvio.app.features.addons.AddonRepositoryWorkflow
import com.nuvio.app.features.addons.ManagedAddon
import com.nuvio.app.features.details.MetaDetailsRepositoryWorkflow
import com.nuvio.app.features.downloads.DownloadsRepositoryWorkflow
import com.nuvio.app.features.plugins.PluginRepositoryWorkflow
import com.nuvio.app.features.plugins.PluginsUiState
import com.nuvio.app.features.servers.ServerStreamsWorkflow
import com.nuvio.app.features.usenet.UsenetRepositoryWorkflow
import com.nuvio.app.features.usenet.UsenetStreamSource

internal fun hasCompatiblePlaybackSource(
    addons: List<ManagedAddon>,
    plugins: PluginsUiState,
    type: String,
    videoId: String,
): Boolean = addons.any { it.enabled && it.manifest?.supportsStream(type, videoId) == true } ||
    (plugins.pluginsEnabled && plugins.scrapers.any { it.enabled && it.supportsType(type) })

internal class PlaybackAvailability(
    private val downloadsRepositoryRef: Lazy<DownloadsRepositoryWorkflow>,
    private val metaDetailsRepositoryRef: Lazy<MetaDetailsRepositoryWorkflow>,
    private val serverStreamsRef: Lazy<ServerStreamsWorkflow>,
    private val usenetRepositoryRef: Lazy<UsenetRepositoryWorkflow>,
    private val addons: List<ManagedAddon>,
    private val plugins: PluginsUiState,
) {
    fun canStream(type: String, videoId: String): Boolean =
        hasCompatiblePlaybackSource(addons, plugins, type, videoId) ||
            metaDetailsRepositoryRef.value.findEmbeddedStreams(videoId).isNotEmpty() ||
            serverStreamsRef.value.canServe(type, videoId) ||
            // Built-in sources are searched on play, so a title can play even with no addon installed.
            UsenetStreamSource.create(usenetRepositoryRef.value, type, videoId, season = null, episode = null) != null

    fun canPlay(
        type: String,
        videoId: String,
        parentMetaId: String,
        seasonNumber: Int? = null,
        episodeNumber: Int? = null,
    ): Boolean = canStream(type, videoId) || downloadsRepositoryRef.value.findPlayableDownload(
        parentMetaId = parentMetaId,
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
        videoId = videoId,
    ) != null

    companion object {
        fun current(
            addonRepository: AddonRepositoryWorkflow,
            downloadsRepository: DownloadsRepositoryWorkflow,
            metaDetailsRepository: MetaDetailsRepositoryWorkflow,
            pluginRepository: PluginRepositoryWorkflow,
            serverStreams: ServerStreamsWorkflow,
            usenetRepository: UsenetRepositoryWorkflow,
        ): PlaybackAvailability = PlaybackAvailability(
            lazy { downloadsRepository },
            lazy { metaDetailsRepository },
            lazy { serverStreams },
            lazy { usenetRepository },
            addons = addonRepository.uiState.value.addons,
            plugins = if (AppFeaturePolicy.pluginsEnabled) {
                pluginRepository.uiState.value
            } else {
                PluginsUiState(pluginsEnabled = false)
            },
        )
    }
}

@Composable
internal fun rememberPlaybackAvailability(): PlaybackAvailability {
    val graph = com.nuvio.app.LocalGraph.current
    val addons by remember {
        graph.addonRepository.initialize()
        graph.addonRepository.uiState
    }.collectAsStateWithLifecycle()
    val plugins = if (AppFeaturePolicy.pluginsEnabled) {
        val state by remember {
            graph.pluginRepository.initialize()
            graph.pluginRepository.uiState
        }.collectAsStateWithLifecycle()
        state
    } else {
        PluginsUiState(pluginsEnabled = false)
    }
    val downloads by remember {
        graph.downloadsRepository.ensureLoaded()
        graph.downloadsRepository.uiState
    }.collectAsStateWithLifecycle()
    val servers by remember {
        graph.serverRepository.ensureLoaded()
        graph.serverRepository.uiState
    }.collectAsStateWithLifecycle()
    val usenet by remember {
        graph.usenetRepository.ensureLoaded()
        graph.usenetRepository.uiState
    }.collectAsStateWithLifecycle()
    return remember(addons, plugins, downloads, servers.revision, usenet.sources.ready) {
        PlaybackAvailability(
            lazy { graph.downloadsRepository },
            lazy { graph.metaDetailsRepository },
            lazy { graph.serverStreams },
            lazy { graph.usenetRepository },
            addons.addons,
            plugins,
        )
    }
}
