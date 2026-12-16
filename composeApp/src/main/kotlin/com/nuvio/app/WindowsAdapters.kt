package com.nuvio.app

import com.nuvio.app.core.auth.SupabaseAccountSession
import com.nuvio.app.core.auth.SupabaseDeviceLinkSession
import com.nuvio.app.core.storage.DesktopCache
import com.nuvio.app.core.storage.DesktopStorage
import com.nuvio.app.core.storage.WindowsStores
import com.nuvio.app.features.addons.WindowsAddonTransport
import com.nuvio.app.features.addons.httpRequestRaw
import com.nuvio.app.features.audiosync.DesktopAsrModel
import com.nuvio.app.features.audiosync.DesktopAudioSyncRecognizers
import com.nuvio.app.features.audiosync.LibmpvSpotReader
import com.nuvio.app.features.autosync.WindowsAutoSyncMpvPlatform
import com.nuvio.app.features.autosync.WindowsAutoSyncTransport
import com.nuvio.app.features.discordrpc.DiscordIpcClient
import com.nuvio.app.features.downloads.WindowsDownloads
import com.nuvio.app.features.home.components.WindowsCollectionImageSource
import com.nuvio.app.features.mdblist.PlatformMdbListAuthPersistence
import com.nuvio.app.features.p2p.WindowsStreamingEngine
import com.nuvio.app.features.player.WindowsSubtitleCache
import com.nuvio.app.features.player.WindowsSubtitleFontFiles
import com.nuvio.app.features.player.WindowsVideoHasher
import com.nuvio.app.features.plugins.WindowsPluginStore
import com.nuvio.app.features.plugins.runtime.QuickJsPluginExecutor
import com.nuvio.app.features.search.StoredSearchHistoryRepository
import com.nuvio.app.features.trailer.WindowsTrailerExtraction
import com.nuvio.app.features.updater.AppUpdateReleaseSource
import com.nuvio.app.features.updater.GitHubReleaseRepository
import com.nuvio.app.features.updater.ReleaseResponse
import com.nuvio.app.features.updater.WindowsUpdateInstaller

class WindowsAdapters(
    override val remote: RemoteServices = WindowsRemoteServices,
) : ApplicationAdapters {
    override val messages = com.nuvio.app.text.ComposeMessages
    override suspend fun readVoiceModel() = messages.readVoiceModel()
    override val streamingEngine get() = WindowsStreamingEngine
    override val audioSpots get() = LibmpvSpotReader
    override val recognizers get() = DesktopAudioSyncRecognizers
    override val pluginStore get() = WindowsPluginStore
    override val pluginExecutor get() = QuickJsPluginExecutor
    override fun initializeSpeechModel() = DesktopAsrModel.initialize()
    override fun discord(clientId: String) = DiscordIpcClient(clientId)
    override val session get() = SupabaseAccountSession
    override val deviceLink get() = SupabaseDeviceLinkSession
    override val mdbListPersistence by lazy { PlatformMdbListAuthPersistence(storage) }
    override val downloads get() = WindowsDownloads
    override val trailers get() = WindowsTrailerExtraction
    override val subtitleCache get() = WindowsSubtitleCache
    override val installer get() = WindowsUpdateInstaller
    override val autoSyncTransport get() = WindowsAutoSyncTransport
    override val videoHasher get() = WindowsVideoHasher
    override val collectionImages get() = WindowsCollectionImageSource
    override val subtitleFiles get() = WindowsAutoSyncMpvPlatform
    override val fontFiles get() = WindowsSubtitleFontFiles
    override val storage = DesktopStorage
    override val icons by lazy { com.nuvio.app.features.settings.WindowsAppIcons(storage) }
    override val visibility get() = com.nuvio.app.core.sync.WindowsVisibility
    override fun availablePlayers() = com.nuvio.app.features.player.ExternalPlayerPlatform.availablePlayers()
    override fun downloadSubtitles(uri: String) = com.nuvio.app.features.downloads.WindowsDownloadSubtitles(uri)
    override fun createStores(keys: com.nuvio.app.core.storage.ProfileKeys) = WindowsStores(storage, keys)
    override val cache = DesktopCache
    override val transport by lazy { WindowsAddonTransport }
    override val searchHistory by lazy { StoredSearchHistoryRepository() }

    override fun releases(source: AppUpdateReleaseSource) = GitHubReleaseRepository(source) { url, headers ->
        val response = httpRequestRaw(method = "GET", url = url, headers = headers, body = "")
        ReleaseResponse(response.status, response.body)
    }
}
