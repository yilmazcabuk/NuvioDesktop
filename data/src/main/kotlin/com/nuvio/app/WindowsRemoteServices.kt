package com.nuvio.app

import com.nuvio.app.core.auth.AccountSession
import com.nuvio.app.core.auth.DeviceLinkSession
import com.nuvio.app.core.auth.NuvioApiAccountSession
import com.nuvio.app.core.auth.NuvioApiDeviceLinkSession
import com.nuvio.app.core.auth.SupabaseAccountSession
import com.nuvio.app.core.auth.SupabaseDeviceLinkSession
import com.nuvio.app.core.network.NuvioApiClient
import com.nuvio.app.core.network.SupabaseProvider
import com.nuvio.app.core.sync.NuvioApiAccountSync
import com.nuvio.app.core.sync.SupabaseAccountSync
import com.nuvio.app.features.addons.WindowsAddonTransport
import com.nuvio.app.features.audiosync.DesktopAsrModel
import com.nuvio.app.features.audiosync.DesktopAudioSyncRecognizers
import com.nuvio.app.features.audiosync.DesktopSharedRecognizer
import com.nuvio.app.features.autosync.WindowsAutoSyncMpvPlatform
import com.nuvio.app.features.autosync.WindowsAutoSyncTransport
import com.nuvio.app.features.autosync.WindowsSubtitleHttp
import com.nuvio.app.features.cloud.PremiumizeCloudLibraryProviderApi
import com.nuvio.app.features.cloud.TorboxCloudLibraryProviderApi
import com.nuvio.app.features.debrid.debridAdapters
import com.nuvio.app.features.details.WindowsEpisodeRatingsSource
import com.nuvio.app.features.downloads.WindowsDownloads
import com.nuvio.app.features.home.components.WindowsCollectionImageSource
import com.nuvio.app.features.library.sync.NuvioApiLibrarySyncAdapter
import com.nuvio.app.features.library.sync.SupabaseLibrarySyncAdapter
import com.nuvio.app.features.mdblist.MdbListConfiguration
import com.nuvio.app.features.mdblist.MdbListNetworkEngine
import com.nuvio.app.features.membership.WindowsMemberAccessSource
import com.nuvio.app.features.membership.WindowsMembershipOverviewSource
import com.nuvio.app.features.p2p.DesktopEngineLibrary
import com.nuvio.app.features.p2p.WindowsStreamingEngine
import com.nuvio.app.features.party.SupabasePartyChannel
import com.nuvio.app.features.party.WindowsPartyGateway
import com.nuvio.app.features.player.WindowsSubtitleCache
import com.nuvio.app.features.player.WindowsSubtitleFontFiles
import com.nuvio.app.features.player.WindowsVideoHasher
import com.nuvio.app.features.player.skip.WindowsIntroSource
import com.nuvio.app.features.plugins.WindowsPluginStore
import com.nuvio.app.features.plugins.runtime.QuickJsPluginExecutor
import com.nuvio.app.features.servers.emby.EmbyProvider
import com.nuvio.app.features.servers.jellyfin.JellyfinProvider
import com.nuvio.app.features.servers.plex.PlexProvider
import com.nuvio.app.features.servers.silo.SiloProvider
import com.nuvio.app.features.updater.WindowsUpdateInstaller
import com.nuvio.app.features.watching.sync.NuvioApiProgressSyncAdapter
import com.nuvio.app.features.watching.sync.SupabaseProgressSyncAdapter
import com.nuvio.app.features.watching.sync.SupabaseWatchedSyncAdapter

class WindowsRemoteServices(private val graph: ApplicationGraph) : RemoteServices {
    val windowsAddonTransport: WindowsAddonTransport by lazy {
        WindowsAddonTransport(messages = graph.ports.messages)
    }

    val desktopAsrModel: DesktopAsrModel by lazy {
        DesktopAsrModel(subtitleSyncStatusRef = lazy { graph.subtitleSyncStatus }, storage = graph.ports.storage)
    }

    val desktopSharedRecognizer: DesktopSharedRecognizer by lazy {
        DesktopSharedRecognizer(desktopAsrModelRef = lazy { this.desktopAsrModel })
    }

    val desktopAudioSyncRecognizers: DesktopAudioSyncRecognizers by lazy {
        DesktopAudioSyncRecognizers(
            desktopAsrModelRef = lazy { this.desktopAsrModel },
            desktopSharedRecognizerRef = lazy { this.desktopSharedRecognizer },
        )
    }

    val windowsAutoSyncMpvPlatform: WindowsAutoSyncMpvPlatform by lazy {
        WindowsAutoSyncMpvPlatform(storage = graph.ports.storage)
    }

    val windowsAutoSyncTransport: WindowsAutoSyncTransport by lazy {
        WindowsAutoSyncTransport(windowsAddonTransportRef = lazy { this.windowsAddonTransport })
    }

    val windowsSubtitleHttp: WindowsSubtitleHttp by lazy {
        WindowsSubtitleHttp(autoSyncTransport = graph.ports.autoSyncTransport)
    }

    val windowsEpisodeRatingsSource: WindowsEpisodeRatingsSource by lazy {
        WindowsEpisodeRatingsSource(addonHttp = graph.addonHttp)
    }

    val windowsDownloads: WindowsDownloads by lazy {
        WindowsDownloads(
            downloadTorrentStatsStoreRef = lazy { graph.downloadTorrentStatsStore },
            storage = graph.ports.storage,
            streamingEngine = graph.ports.streamingEngine,
        )
    }

    val windowsMemberAccessSource: WindowsMemberAccessSource by lazy {
        WindowsMemberAccessSource(supabaseProviderRef = lazy { this.supabaseProvider })
    }

    val windowsMembershipOverviewSource: WindowsMembershipOverviewSource by lazy {
        WindowsMembershipOverviewSource(supabaseProviderRef = lazy { this.supabaseProvider })
    }

    val desktopEngineLibrary: DesktopEngineLibrary by lazy {
        DesktopEngineLibrary(resourceCache = graph.ports.cache)
    }

    val windowsStreamingEngine: WindowsStreamingEngine by lazy {
        WindowsStreamingEngine(
            desktopEngineLibraryRef = lazy { this.desktopEngineLibrary },
            p2pSettingsRepositoryRef = lazy { graph.p2pSettingsRepository },
            messages = graph.ports.messages,
            storage = graph.ports.storage,
        )
    }

    val windowsPartyGateway: WindowsPartyGateway by lazy {
        WindowsPartyGateway(supabaseProviderRef = lazy { this.supabaseProvider })
    }

    val windowsSubtitleCache: WindowsSubtitleCache by lazy {
        WindowsSubtitleCache(
            windowsAddonTransportRef = lazy { this.windowsAddonTransport },
            storage = graph.ports.storage,
        )
    }

    val windowsSubtitleFontFiles: WindowsSubtitleFontFiles by lazy {
        WindowsSubtitleFontFiles(storage = graph.ports.storage)
    }

    val windowsVideoHasher: WindowsVideoHasher by lazy {
        WindowsVideoHasher(windowsAddonTransportRef = lazy { this.windowsAddonTransport })
    }

    val windowsPluginStore: WindowsPluginStore by lazy {
        WindowsPluginStore(storage = graph.ports.storage)
    }

    val windowsUpdateInstaller: WindowsUpdateInstaller by lazy {
        WindowsUpdateInstaller(
            messages = graph.ports.messages,
            storage = graph.ports.storage,
        )
    }

    val supabaseProgressSyncAdapter: SupabaseProgressSyncAdapter by lazy {
        SupabaseProgressSyncAdapter(
            supabaseProviderRef = lazy { this.supabaseProvider },
            syncClientIdentityRef = lazy { graph.syncClientIdentity },
        )
    }

    val supabaseWatchedSyncAdapter: SupabaseWatchedSyncAdapter by lazy {
        SupabaseWatchedSyncAdapter(
            supabaseProviderRef = lazy { this.supabaseProvider },
            syncClientIdentityRef = lazy { graph.syncClientIdentity },
        )
    }

    val quickJsPluginExecutor: QuickJsPluginExecutor by lazy {
        QuickJsPluginExecutor(
            addonHttp = graph.addonHttp,
            messages = graph.ports.messages,
            pluginStore = graph.ports.pluginStore,
            tmdbSettingsRepositoryRef = lazy { graph.tmdbSettingsRepository },
        )
    }

    val windowsIntroSource: WindowsIntroSource by lazy {
        WindowsIntroSource(addonHttp = graph.addonHttp)
    }

    val supabaseLibrarySyncAdapter: SupabaseLibrarySyncAdapter by lazy {
        SupabaseLibrarySyncAdapter(
            supabaseProviderRef = lazy { this.supabaseProvider },
            syncClientIdentityRef = lazy { graph.syncClientIdentity },
        )
    }

    val windowsCollectionImageSource: WindowsCollectionImageSource by lazy {
        WindowsCollectionImageSource(storage = graph.ports.storage)
    }

    val supabaseAccountSession: SupabaseAccountSession by lazy {
        SupabaseAccountSession(
            supabaseProviderRef = lazy { this.supabaseProvider },
            localAccountDataCleanerRef = lazy { graph.localAccountDataCleaner },
            messages = graph.ports.messages,
            authStore = graph.stores.authStore,
        )
    }

    val supabaseDeviceLinkSession: SupabaseDeviceLinkSession by lazy {
        SupabaseDeviceLinkSession(
            supabaseProviderRef = lazy { this.supabaseProvider },
            serverConfigurationRepositoryRef = lazy { graph.serverConfigurationRepository },
        )
    }

    val supabaseProvider: SupabaseProvider by lazy {
        SupabaseProvider(
            serverConfigurationRepositoryRef = lazy { graph.serverConfigurationRepository },
            supabaseEndpointConfigRef = lazy { graph.supabaseEndpointConfig },
        )
    }

    val nuvioApiClient: NuvioApiClient by lazy {
        NuvioApiClient(
            serverConfigurationRepositoryRef = lazy { graph.serverConfigurationRepository },
            storage = graph.ports.storage,
        )
    }

    val nuvioApiAccountSession: NuvioApiAccountSession by lazy {
        NuvioApiAccountSession(
            apiClientRef = lazy { this.nuvioApiClient },
            localAccountDataCleanerRef = lazy { graph.localAccountDataCleaner },
            messages = graph.ports.messages,
            authStore = graph.stores.authStore,
        )
    }

    val nuvioApiDeviceLinkSession: NuvioApiDeviceLinkSession by lazy {
        NuvioApiDeviceLinkSession(
            apiClientRef = lazy { this.nuvioApiClient },
            serverConfigurationRepositoryRef = lazy { graph.serverConfigurationRepository },
        )
    }

    val nuvioApiAccountSync: NuvioApiAccountSync by lazy {
        NuvioApiAccountSync(apiClientRef = lazy { this.nuvioApiClient })
    }

    val nuvioApiLibrarySyncAdapter: NuvioApiLibrarySyncAdapter by lazy {
        NuvioApiLibrarySyncAdapter(apiClientRef = lazy { this.nuvioApiClient })
    }

    val nuvioApiProgressSyncAdapter: NuvioApiProgressSyncAdapter by lazy {
        NuvioApiProgressSyncAdapter(apiClientRef = lazy { this.nuvioApiClient })
    }

    val supabaseAccountSync: SupabaseAccountSync by lazy {
        SupabaseAccountSync(supabaseProviderRef = lazy { this.supabaseProvider })
    }

    private val useNativeApi: Boolean
        get() = graph.serverConfigurationRepository.active.value.isNativeApi

    val activeAccountSession: AccountSession
        get() = if (useNativeApi) this.nuvioApiAccountSession else this.supabaseAccountSession

    val activeDeviceLinkSession: DeviceLinkSession
        get() = if (useNativeApi) this.nuvioApiDeviceLinkSession else this.supabaseDeviceLinkSession

    override suspend fun resetConnection() {
        this.supabaseProvider.reset()
    }
    override fun partyChannel(partyId: String, memberId: String, events: List<String>) =
        SupabasePartyChannel(lazy { this.supabaseProvider }, partyId, memberId, events)
    override val accounts get() = if (useNativeApi) this.nuvioApiAccountSync else this.supabaseAccountSync
    override val librarySync get() = if (useNativeApi) this.nuvioApiLibrarySyncAdapter else this.supabaseLibrarySyncAdapter
    override val watchedSync get() = this.supabaseWatchedSyncAdapter
    override val progressSync get() = if (useNativeApi) this.nuvioApiProgressSyncAdapter else this.supabaseProgressSyncAdapter
    override fun servers() = listOf(JellyfinProvider(lazy { graph.serverRepository }, lazy { graph.syncClientIdentity }), EmbyProvider(lazy { graph.serverRepository }, lazy { graph.syncClientIdentity }), PlexProvider(lazy { graph.syncClientIdentity }), SiloProvider(lazy { graph.syncClientIdentity }))
    override fun cloudProviders() = listOf(TorboxCloudLibraryProviderApi(lazy { graph.torboxApiClient }), PremiumizeCloudLibraryProviderApi(lazy { graph.premiumizeApiClient }))
    override fun debridProviders() = debridAdapters(graph.premiumizeApiClient, graph.realDebridApiClient, graph.torboxApiClient)
    override fun mdbList(configuration: MdbListConfiguration) = MdbListNetworkEngine(configuration)
    override val party get() = this.windowsPartyGateway
    override val ratings get() = this.windowsEpisodeRatingsSource
    override val subtitleHttp get() = this.windowsSubtitleHttp
    override val memberAccess get() = this.windowsMemberAccessSource
    override val membership get() = this.windowsMembershipOverviewSource
    override val intros get() = this.windowsIntroSource
}
