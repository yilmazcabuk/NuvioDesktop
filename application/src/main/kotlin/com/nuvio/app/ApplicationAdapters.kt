package com.nuvio.app

import com.nuvio.app.core.auth.AccountSession
import com.nuvio.app.core.auth.DeviceLinkSession
import com.nuvio.app.core.storage.FeatureStores
import com.nuvio.app.core.storage.ResourceCache
import com.nuvio.app.core.storage.Storage
import com.nuvio.app.features.addons.AddonTransport
import com.nuvio.app.features.audiosync.AudioSyncRecognizers
import com.nuvio.app.features.audiosync.AudioSyncSpotReader
import com.nuvio.app.features.autosync.AutoSyncMpvPlatform
import com.nuvio.app.features.autosync.AutoSyncTransport
import com.nuvio.app.features.discordrpc.DiscordClient
import com.nuvio.app.features.downloads.DownloadFiles
import com.nuvio.app.features.home.components.CollectionImageSource
import com.nuvio.app.features.mdblist.MdbListAuthPersistence
import com.nuvio.app.features.p2p.StreamingEngine
import com.nuvio.app.features.player.ExternalSubtitleCache
import com.nuvio.app.features.player.SubtitleFontFiles
import com.nuvio.app.features.player.VideoHasher
import com.nuvio.app.features.plugins.PluginStore
import com.nuvio.app.features.plugins.runtime.PluginExecutor
import com.nuvio.app.features.search.SearchHistoryRepository
import com.nuvio.app.features.trailer.TrailerExtraction
import com.nuvio.app.features.updater.AppUpdateReleaseSource
import com.nuvio.app.features.updater.ReleaseRepository
import com.nuvio.app.features.updater.UpdateInstaller

interface ApplicationAdapters {
    val messages: com.nuvio.app.text.Messages
    suspend fun readVoiceModel(): ByteArray
    val icons: com.nuvio.app.features.settings.AppIcons
    val visibility: com.nuvio.app.core.sync.VisibilityEvents
    fun availablePlayers(): List<com.nuvio.app.features.player.ExternalPlayerApp>
    fun downloadSubtitles(uri: String): com.nuvio.app.features.downloads.DownloadSubtitleStorage
    val streamingEngine: StreamingEngine
    val audioSpots: AudioSyncSpotReader
    val recognizers: AudioSyncRecognizers
    val pluginStore: PluginStore
    val pluginExecutor: PluginExecutor
    fun initializeSpeechModel()
    fun discord(clientId: String): DiscordClient
    val session: AccountSession
    val deviceLink: DeviceLinkSession
    val mdbListPersistence: MdbListAuthPersistence
    val downloads: DownloadFiles
    val trailers: TrailerExtraction
    val subtitleCache: ExternalSubtitleCache
    val installer: UpdateInstaller
    val autoSyncTransport: AutoSyncTransport
    val videoHasher: VideoHasher
    val collectionImages: CollectionImageSource
    val subtitleFiles: AutoSyncMpvPlatform
    val fontFiles: SubtitleFontFiles
    fun createStores(keys: com.nuvio.app.core.storage.ProfileKeys): FeatureStores
    val remote: RemoteServices
    val storage: Storage
    val cache: ResourceCache
    val transport: AddonTransport
    val searchHistory: SearchHistoryRepository
    fun releases(source: AppUpdateReleaseSource): ReleaseRepository
}
