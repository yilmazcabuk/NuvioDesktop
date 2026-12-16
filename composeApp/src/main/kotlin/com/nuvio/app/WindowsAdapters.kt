package com.nuvio.app

import com.nuvio.app.core.storage.DesktopCache
import com.nuvio.app.core.storage.DesktopStorage
import com.nuvio.app.core.storage.WindowsStores
import com.nuvio.app.features.discordrpc.DiscordIpcClient
import com.nuvio.app.features.mdblist.PlatformMdbListAuthPersistence
import com.nuvio.app.features.search.StoredSearchHistoryRepository
import com.nuvio.app.features.trailer.WindowsTrailerExtraction
import com.nuvio.app.features.updater.AppUpdateReleaseSource
import com.nuvio.app.features.updater.GitHubReleaseRepository
import com.nuvio.app.features.updater.ReleaseResponse

class WindowsAdapters(
    wallClock: java.time.Clock = java.time.Clock.systemDefaultZone(),
    decorateRemote: (RemoteServices) -> RemoteServices = { it },
) : ApplicationAdapters {
    val graph = ApplicationGraph(this, wallClock)
    val dataServices = WindowsRemoteServices(graph)
    val desktopServices = DesktopServices(graph)
    override val remote by lazy { decorateRemote(dataServices) }

    override val messages = com.nuvio.app.text.ComposeMessages
    override suspend fun readVoiceModel() = messages.readVoiceModel()
    override val streamingEngine get() = dataServices.windowsStreamingEngine
    override val audioSpots get() = desktopServices.libmpvSpotReader
    override val recognizers get() = dataServices.desktopAudioSyncRecognizers
    override val pluginStore get() = dataServices.windowsPluginStore
    override val pluginExecutor get() = dataServices.quickJsPluginExecutor
    override fun initializeSpeechModel() = dataServices.desktopAsrModel.initialize()
    override fun discord(clientId: String) = DiscordIpcClient(clientId)
    override val session get() = dataServices.supabaseAccountSession
    override val deviceLink get() = dataServices.supabaseDeviceLinkSession
    override val mdbListPersistence by lazy { PlatformMdbListAuthPersistence(storage) }
    override val downloads get() = dataServices.windowsDownloads
    override val trailers get() = WindowsTrailerExtraction
    override val subtitleCache get() = dataServices.windowsSubtitleCache
    override val installer get() = dataServices.windowsUpdateInstaller
    override val autoSyncTransport get() = dataServices.windowsAutoSyncTransport
    override val videoHasher get() = dataServices.windowsVideoHasher
    override val collectionImages get() = dataServices.windowsCollectionImageSource
    override val subtitleFiles get() = dataServices.windowsAutoSyncMpvPlatform
    override val fontFiles get() = dataServices.windowsSubtitleFontFiles
    override val storage = DesktopStorage
    override val icons by lazy { com.nuvio.app.features.settings.WindowsAppIcons(storage) }
    override val visibility get() = com.nuvio.app.core.sync.WindowsVisibility
    override fun availablePlayers() = desktopServices.externalPlayerPlatform.availablePlayers()
    override fun downloadSubtitles(uri: String) = com.nuvio.app.features.downloads.WindowsDownloadSubtitles(uri)
    override fun createStores(keys: com.nuvio.app.core.storage.ProfileKeys) = WindowsStores(storage, keys)
    override val cache = DesktopCache
    override val transport by lazy { dataServices.windowsAddonTransport }
    override val searchHistory by lazy { StoredSearchHistoryRepository(storage.store("nuvio_search_history")) }

    override fun releases(source: AppUpdateReleaseSource) = GitHubReleaseRepository(source) { url, headers ->
        val response = graph.addonHttp.httpRequestRaw(method = "GET", url = url, headers = headers, body = "")
        ReleaseResponse(response.status, response.body)
    }
}
