package com.nuvio.app

import com.nuvio.app.controller.PlatformVirtualKeyboard
import com.nuvio.app.controller.audio.ControllerSoundPlayer
import com.nuvio.app.controller.audio.ControllerSoundSettingsWorkflow
import com.nuvio.app.core.auth.DeviceSessionRegistrationWorkflow
import com.nuvio.app.core.deeplink.AppDeepLinkRepository
import com.nuvio.app.core.network.NetworkStatusRepositoryWorkflow
import com.nuvio.app.core.network.ServerConfigurationRepositoryWorkflow
import com.nuvio.app.core.network.ServerDiscoveryServiceWorkflow
import com.nuvio.app.core.network.SupabaseEndpointConfigWorkflow
import com.nuvio.app.core.poster.CustomPosterUrlRepositoryWorkflow
import com.nuvio.app.core.storage.LocalAccountDataCleanerWorkflow
import com.nuvio.app.core.storage.PlatformLocalAccountDataCleanerWorkflow
import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.sync.MediaServerSyncWorkflow
import com.nuvio.app.core.sync.ProfileSettingsSyncWorkflow
import com.nuvio.app.core.sync.ProviderCredentialSyncWorkflow
import com.nuvio.app.core.sync.SyncClientIdentityWorkflow
import com.nuvio.app.core.sync.SyncManagerWorkflow
import com.nuvio.app.core.ui.AppPresenceState
import com.nuvio.app.core.ui.CardDepthStyleRepositoryWorkflow
import com.nuvio.app.core.ui.DesktopEscapeShortcut
import com.nuvio.app.core.ui.NuvioToastController
import com.nuvio.app.core.ui.PosterCardStyleRepositoryWorkflow
import com.nuvio.app.features.addons.AddonEventDispatcherWorkflow
import com.nuvio.app.features.addons.AddonHttp
import com.nuvio.app.features.addons.AddonManifestParserWorkflow
import com.nuvio.app.features.addons.AddonRepositoryWorkflow
import com.nuvio.app.features.audiosync.AudioSyncSettings
import com.nuvio.app.features.audiosync.SileroVadBundleWorkflow
import com.nuvio.app.features.audiosync.SubtitleSyncStatus
import com.nuvio.app.features.autosync.AutoSyncDelayPreflightWorkflow
import com.nuvio.app.features.autosync.AutoSyncPreferencesDesktopWorkflow
import com.nuvio.app.features.autosync.AutoSyncPreferencesRepositoryWorkflow
import com.nuvio.app.features.autosync.AutomaticSubtitleSyncWorkflow
import com.nuvio.app.features.autosync.EmbeddedSubtitleCueStore
import com.nuvio.app.features.autosync.EmbeddedSubtitleTimelineLoaderWorkflow
import com.nuvio.app.features.calendar.CalendarRepositoryWorkflow
import com.nuvio.app.features.calendar.CalendarSyncWorkflow
import com.nuvio.app.features.catalog.CatalogRepositoryWorkflow
import com.nuvio.app.features.cloud.CloudLibraryProviderApisWorkflow
import com.nuvio.app.features.cloud.CloudLibraryRepositoryWorkflow
import com.nuvio.app.features.collection.CollectionEditorRepositoryWorkflow
import com.nuvio.app.features.collection.CollectionMobileSettingsRepositoryWorkflow
import com.nuvio.app.features.collection.CollectionRepositoryWorkflow
import com.nuvio.app.features.collection.CollectionSyncServiceWorkflow
import com.nuvio.app.features.collection.FolderDetailRepositoryWorkflow
import com.nuvio.app.features.collection.TmdbCollectionSourceResolverWorkflow
import com.nuvio.app.features.debrid.DebridCredentialValidatorWorkflow
import com.nuvio.app.features.debrid.DebridProviderApisWorkflow
import com.nuvio.app.features.debrid.DebridSettingsRepositoryWorkflow
import com.nuvio.app.features.debrid.DirectDebridPlaybackResolverWorkflow
import com.nuvio.app.features.debrid.DirectDebridStreamPreparerWorkflow
import com.nuvio.app.features.debrid.LocalDebridAvailabilityServiceWorkflow
import com.nuvio.app.features.debrid.LocalDebridServiceWorkflow
import com.nuvio.app.features.debrid.PremiumizeApiClientWorkflow
import com.nuvio.app.features.debrid.RealDebridApiClientWorkflow
import com.nuvio.app.features.debrid.TorboxApiClientWorkflow
import com.nuvio.app.features.details.HeroTrailerAudioState
import com.nuvio.app.features.details.ImdbEpisodeRatingsRepositoryWorkflow
import com.nuvio.app.features.details.MetaDetailsParserWorkflow
import com.nuvio.app.features.details.MetaDetailsRepositoryWorkflow
import com.nuvio.app.features.details.MetaScreenSettingsRepositoryWorkflow
import com.nuvio.app.features.discordrpc.DiscordPresenceManagerWorkflow
import com.nuvio.app.features.downloads.DownloadSubtitlesWorkflow
import com.nuvio.app.features.downloads.DownloadTorrentStatsStore
import com.nuvio.app.features.downloads.DownloadsRepositoryWorkflow
import com.nuvio.app.features.home.HomeCatalogSettingsRepositoryWorkflow
import com.nuvio.app.features.home.HomeCatalogSettingsSyncServiceWorkflow
import com.nuvio.app.features.home.HomeHeroMetaRepositoryWorkflow
import com.nuvio.app.features.home.HomeRepositoryWorkflow
import com.nuvio.app.features.library.LibraryDisplaySettingsRepositoryWorkflow
import com.nuvio.app.features.library.LibraryRepositoryWorkflow
import com.nuvio.app.features.mdblist.MdbListMetadataServiceWorkflow
import com.nuvio.app.features.mdblist.MdbListSettingsRepositoryWorkflow
import com.nuvio.app.features.mdblist.MdbListTrackerWorkflow
import com.nuvio.app.features.mdblist.TmdbMdbListEpisodesWorkflow
import com.nuvio.app.features.membership.MemberAccessRepositoryWorkflow
import com.nuvio.app.features.membership.MembershipOverviewRepositoryWorkflow
import com.nuvio.app.features.membership.ProfileBackgroundRepositoryWorkflow
import com.nuvio.app.features.notifications.EpisodeReleaseNotificationsRepositoryWorkflow
import com.nuvio.app.features.p2p.P2pSettingsRepositoryWorkflow
import com.nuvio.app.features.party.PartyChatWorkflow
import com.nuvio.app.features.party.PartyCompanionWorkflow
import com.nuvio.app.features.party.PartyRepositoryWorkflow
import com.nuvio.app.features.player.ParentalGuideRepositoryWorkflow
import com.nuvio.app.features.player.PlayerControllerBridge
import com.nuvio.app.features.player.PlayerLaunchStore
import com.nuvio.app.features.player.PlayerSettingsRepositoryWorkflow
import com.nuvio.app.features.player.PlayerStreamsRepositoryWorkflow
import com.nuvio.app.features.player.SubtitleRepositoryWorkflow
import com.nuvio.app.features.player.skip.SimklIdResolverWorkflow
import com.nuvio.app.features.player.skip.SkipIntroRepositoryWorkflow
import com.nuvio.app.features.plugins.PluginManifestParserWorkflow
import com.nuvio.app.features.plugins.PluginRepositoryWorkflow
import com.nuvio.app.features.profiles.AvatarRepositoryWorkflow
import com.nuvio.app.features.profiles.ProfileRepositoryWorkflow
import com.nuvio.app.features.profiles.ProfileStartupWorkflow
import com.nuvio.app.features.search.SearchRepositoryWorkflow
import com.nuvio.app.features.servers.ServerCatalogWorkflow
import com.nuvio.app.features.servers.ServerMatcher
import com.nuvio.app.features.servers.ServerPlaybackWorkflow
import com.nuvio.app.features.servers.ServerProvidersWorkflow
import com.nuvio.app.features.servers.ServerRepositoryWorkflow
import com.nuvio.app.features.servers.ServerStreamsWorkflow
import com.nuvio.app.features.servers.ServerUserStateProjectionWorkflow
import com.nuvio.app.features.servers.ServerWatchedWorkflow
import com.nuvio.app.features.settings.AppIconRepositoryWorkflow
import com.nuvio.app.features.settings.DesktopRendererSettingsWorkflow
import com.nuvio.app.features.settings.DiscordRichPresenceRepositoryWorkflow
import com.nuvio.app.features.settings.SentrySettingsRepositoryWorkflow
import com.nuvio.app.features.settings.ThemeSettingsRepositoryWorkflow
import com.nuvio.app.features.shuffle.EpisodeShuffleRepositoryWorkflow
import com.nuvio.app.features.simkl.SimklAnimeWatchedFallbackWorkflow
import com.nuvio.app.features.simkl.SimklApiWorkflow
import com.nuvio.app.features.simkl.SimklAuthRepositoryWorkflow
import com.nuvio.app.features.simkl.SimklAuthStorageWorkflow
import com.nuvio.app.features.simkl.SimklLibraryRepositoryWorkflow
import com.nuvio.app.features.simkl.SimklMutationRepositoryWorkflow
import com.nuvio.app.features.simkl.SimklProgressRepositoryWorkflow
import com.nuvio.app.features.simkl.SimklRatingsWorkflow
import com.nuvio.app.features.simkl.SimklRelatedRepositoryWorkflow
import com.nuvio.app.features.simkl.SimklSyncRepositoryWorkflow
import com.nuvio.app.features.simkl.SimklTrackingLibraryProviderWorkflow
import com.nuvio.app.features.simkl.SimklTrackingProgressProviderWorkflow
import com.nuvio.app.features.simkl.SimklWatchDiagnostics
import com.nuvio.app.features.simkl.SimklWatchedSyncAdapterWorkflow
import com.nuvio.app.features.streams.BingeGroupCacheRepositoryWorkflow
import com.nuvio.app.features.streams.StreamAutoPlaySelectorWorkflow
import com.nuvio.app.features.streams.StreamBadgePresentation
import com.nuvio.app.features.streams.StreamBadgeSettingsRepositoryWorkflow
import com.nuvio.app.features.streams.StreamContextStore
import com.nuvio.app.features.streams.StreamLaunchStore
import com.nuvio.app.features.streams.StreamLinkCacheRepositoryWorkflow
import com.nuvio.app.features.streams.StreamSearchSessions
import com.nuvio.app.features.streams.StreamsRepositoryWorkflow
import com.nuvio.app.features.tmdb.TmdbMetadataServiceWorkflow
import com.nuvio.app.features.tmdb.TmdbServiceWorkflow
import com.nuvio.app.features.tmdb.TmdbSettingsRepositoryWorkflow
import com.nuvio.app.features.tracking.TrackingProviders
import com.nuvio.app.features.tracking.TrackingRatingsWorkflow
import com.nuvio.app.features.tracking.TrackingScrobbleCoordinatorWorkflow
import com.nuvio.app.features.tracking.TrackingSettingsRepositoryWorkflow
import com.nuvio.app.features.trailer.TrailerPlaybackResolverWorkflow
import com.nuvio.app.features.trakt.ProfileSettingsWatchSourceOutboxWorkflow
import com.nuvio.app.features.trakt.TraktAuthRepositoryWorkflow
import com.nuvio.app.features.trakt.TraktCommentsRepositoryWorkflow
import com.nuvio.app.features.trakt.TraktCommentsSettingsWorkflow
import com.nuvio.app.features.trakt.TraktEpisodeMappingServiceWorkflow
import com.nuvio.app.features.trakt.TraktLibraryRepositoryWorkflow
import com.nuvio.app.features.trakt.TraktProgressRepositoryWorkflow
import com.nuvio.app.features.trakt.TraktPublicListSourceResolverWorkflow
import com.nuvio.app.features.trakt.TraktRelatedRepositoryWorkflow
import com.nuvio.app.features.trakt.TraktScrobbleRepositoryWorkflow
import com.nuvio.app.features.trakt.TraktSettingsRepositoryWorkflow
import com.nuvio.app.features.trakt.TraktTrackingLibraryProviderWorkflow
import com.nuvio.app.features.trakt.TraktTrackingProgressProviderWorkflow
import com.nuvio.app.features.trakt.watchedSnapshotStore
import com.nuvio.app.features.updater.UpdatePreferences
import com.nuvio.app.features.usenet.AppUsenetCatalogSourceWorkflow
import com.nuvio.app.features.usenet.TmdbUsenetMetadataSourceWorkflow
import com.nuvio.app.features.usenet.UsenetMetadataWorkflow
import com.nuvio.app.features.usenet.UsenetPlaybackWorkflow
import com.nuvio.app.features.usenet.UsenetRepositoryWorkflow
import com.nuvio.app.features.usenet.UsenetStartupReports
import com.nuvio.app.features.watched.WatchedRepositoryWorkflow
import com.nuvio.app.features.watching.application.WatchingActionsWorkflow
import com.nuvio.app.features.watching.application.WatchingStateWorkflow
import com.nuvio.app.features.watching.sync.TraktWatchedSyncAdapterWorkflow
import com.nuvio.app.features.watchprogress.ContinueWatchingEnrichmentCacheWorkflow
import com.nuvio.app.features.watchprogress.ContinueWatchingPreferencesRepositoryWorkflow
import com.nuvio.app.features.watchprogress.ResumePromptRepositoryWorkflow
import com.nuvio.app.features.watchprogress.WatchProgressRepositoryWorkflow
import com.nuvio.app.features.watchprogress.WatchProgressSourceCoordinatorWorkflow

class ApplicationGraph(val ports: ApplicationAdapters, val clock: java.time.Clock) {
    val profileStartup by lazy {
        ProfileStartupWorkflow(
            addonRepository = addonRepository,
            collectionRepository = collectionRepository,
            collectionSyncService = collectionSyncService,
            continueWatchingEnrichmentCache = continueWatchingEnrichmentCache,
            continueWatchingPreferencesRepository = continueWatchingPreferencesRepository,
            downloadsRepository = downloadsRepository,
            episodeReleaseNotificationsRepository = episodeReleaseNotificationsRepository,
            homeCatalogSettingsRepository = homeCatalogSettingsRepository,
            libraryRepository = libraryRepository,
            p2pSettingsRepository = p2pSettingsRepository,
            playerSettingsRepository = playerSettingsRepository,
            profileRepository = profileRepository,
            profileSettingsSync = profileSettingsSync,
            traktAuthRepository = traktAuthRepository,
            traktSettingsRepository = traktSettingsRepository,
            watchProgressRepository = watchProgressRepository,
            watchedRepository = watchedRepository,
        )
    }

    val platformVirtualKeyboard: PlatformVirtualKeyboard by lazy {
        PlatformVirtualKeyboard()
    }

    val audioSyncSettings: AudioSyncSettings by lazy {
        AudioSyncSettings()
    }

    val subtitleSyncStatus: SubtitleSyncStatus by lazy {
        SubtitleSyncStatus()
    }

    val embeddedSubtitleCueStore: EmbeddedSubtitleCueStore by lazy {
        EmbeddedSubtitleCueStore()
    }

    val heroTrailerAudioState: HeroTrailerAudioState by lazy {
        HeroTrailerAudioState()
    }

    val downloadTorrentStatsStore: DownloadTorrentStatsStore by lazy {
        DownloadTorrentStatsStore()
    }

    val playerControllerBridge: PlayerControllerBridge by lazy {
        PlayerControllerBridge()
    }

    val playerLaunchStore: PlayerLaunchStore by lazy {
        PlayerLaunchStore()
    }

    val streamBadgePresentation: StreamBadgePresentation by lazy {
        StreamBadgePresentation()
    }

    val streamContextStore: StreamContextStore by lazy {
        StreamContextStore()
    }

    val streamLaunchStore: StreamLaunchStore by lazy {
        StreamLaunchStore()
    }

    val usenetStartupReports: UsenetStartupReports by lazy {
        UsenetStartupReports()
    }

    val appDeepLinkRepository: AppDeepLinkRepository by lazy {
        AppDeepLinkRepository()
    }

    val appPresenceState: AppPresenceState by lazy {
        AppPresenceState()
    }

    val desktopEscapeShortcut: DesktopEscapeShortcut by lazy {
        DesktopEscapeShortcut()
    }

    val nuvioToastController: NuvioToastController by lazy {
        NuvioToastController()
    }

    val controllerSoundPlayer: ControllerSoundPlayer by lazy {
        ControllerSoundPlayer()
    }

    val controllerInput by lazy { com.nuvio.app.controller.ControllerInputSettings(ports.storage) }
    val infuseCallbacks by lazy {
        com.nuvio.app.features.player.InfusePlaybackCallbacks(
            load = stores.playerSettingsStore::loadPendingExternalPlayback,
            save = stores.playerSettingsStore::savePendingExternalPlayback,
        )
    }
    val serverMatcher by lazy {
        ServerMatcher(
            metaDetailsRepositoryRef = lazy { metaDetailsRepository },
            serverRepositoryRef = lazy { serverRepository },
            tmdbMetadataServiceRef = lazy { tmdbMetadataService },
            tmdbServiceRef = lazy { tmdbService },
        )
    }
    val updatePreferences by lazy { UpdatePreferences(updateInstaller = ports.installer) }
    val youtubeResolver by lazy {
        com.nuvio.app.features.streams.YouTubeStreamResolver(
            inAppPlaybackEnabled = com.nuvio.app.core.build.AppFeaturePolicy.youTubeTrailerPlaybackEnabled,
            extractSingleUrl = { url -> trailerPlaybackResolver.resolveSingleUrlFromYouTubeUrl(url) },
        )
    }
    private val audioInitialized = java.util.concurrent.atomic.AtomicBoolean()
    fun audioInitialize() {
        if (audioInitialized.compareAndSet(false, true)) {
            com.nuvio.app.features.audiosync.initializeAudio(audioSyncSettings, ports.storage, ports::initializeSpeechModel)
        }
    }

    val simklWatchDiagnostics: SimklWatchDiagnostics by lazy {
        SimklWatchDiagnostics(trackingSettingsRepositoryRef = lazy { trackingSettingsRepository })
    }

    val streamSearchSessions: StreamSearchSessions by lazy {
        StreamSearchSessions(
            wallClock = clock,
            addonHttp = addonHttp,
            localDebridAvailabilityServiceRef = lazy { localDebridAvailabilityService },
            pluginRepositoryRef = lazy { pluginRepository },
            messages = ports.messages,
        )
    }

    val profileScopedKey = ProfileKeys { profileRepository.activeProfileId }
    val stores by lazy { ports.createStores(profileScopedKey) }
    val addonHttp by lazy { AddonHttp(ports.transport) }
    val trackingProviders by lazy { TrackingProviders() }
    val watchedSnapshots by lazy { watchedSnapshotStore(addonHttp, clock) }

    fun registerTrackingProviders() {
        mdbListTracker.register()
        traktAuthRepository.descriptor
        traktScrobbleRepository.ensureRegistered()
        simklAuthRepository.descriptor
        simklSyncRepository.state
        simklLibraryRepository.uiState
        simklProgressRepository.uiState
        simklMutationRepository.ensureRegistered()
        trackingProviders.registerLibraryProvider(traktTrackingLibraryProvider)
        trackingProviders.registerLibraryProvider(simklTrackingLibraryProvider)
        trackingProviders.registerWatchedProvider(traktWatchedSyncAdapter)
        trackingProviders.registerWatchedProvider(simklWatchedSyncAdapter)
        trackingProviders.registerProgressProvider(traktTrackingProgressProvider)
        trackingProviders.registerProgressProvider(simklTrackingProgressProvider)
        trackingProviders.registerRatingProvider(simklRatings)
    }

    val addonEventDispatcher: AddonEventDispatcherWorkflow by lazy {
        AddonEventDispatcherWorkflow(
            addonRepositoryRef = lazy { addonRepository },
            addonHttp = addonHttp,
        )
    }

    val addonManifestParser: AddonManifestParserWorkflow by lazy {
        AddonManifestParserWorkflow(
            messages = ports.messages,
        )
    }

    val addonRepository: AddonRepositoryWorkflow by lazy {
        AddonRepositoryWorkflow(
            syncClientIdentityRef = lazy { syncClientIdentity },
            addonManifestParserRef = lazy { addonManifestParser },
            addonStorage = stores.addonStore,
            authRepository = ports.session,
            profileRepositoryRef = lazy { profileRepository },
            accountSync = ports.remote.accounts,
            messages = ports.messages,
            addonHttp = addonHttp,
        )
    }

    val appIconRepository: AppIconRepositoryWorkflow by lazy {
        AppIconRepositoryWorkflow(
            appForegroundMonitor = ports.visibility,
            appIconPlatform = ports.icons,
            memberAccessRepositoryRef = lazy { memberAccessRepository },
        )
    }

    val appUsenetCatalogSource: AppUsenetCatalogSourceWorkflow by lazy {
        AppUsenetCatalogSourceWorkflow(
            metaDetailsRepositoryRef = lazy { metaDetailsRepository },
            simklIdResolverRef = lazy { simklIdResolver },
        )
    }

    val autoSyncDelayPreflight: AutoSyncDelayPreflightWorkflow by lazy {
        AutoSyncDelayPreflightWorkflow(
            automaticSubtitleSyncRef = lazy { automaticSubtitleSync },
        )
    }

    val autoSyncPreferencesDesktop: AutoSyncPreferencesDesktopWorkflow by lazy {
        AutoSyncPreferencesDesktopWorkflow(
            autoSyncPreferencesRepositoryRef = lazy { autoSyncPreferencesRepository },
            profileScopedKey = profileScopedKey,
            appStorage = ports.storage,
        )
    }

    val autoSyncPreferencesRepository: AutoSyncPreferencesRepositoryWorkflow by lazy {
        AutoSyncPreferencesRepositoryWorkflow(
            profileRepositoryRef = lazy { profileRepository },
        )
    }

    val automaticSubtitleSync: AutomaticSubtitleSyncWorkflow by lazy {
        AutomaticSubtitleSyncWorkflow(
            embeddedSubtitleCueStoreRef = lazy { embeddedSubtitleCueStore },
            autoSyncDelayPreflightRef = lazy { autoSyncDelayPreflight },
            autoSyncPreferencesRepositoryRef = lazy { autoSyncPreferencesRepository },
            autoSyncSubtitleHttp = ports.remote.subtitleHttp,
            embeddedSubtitleTimelineLoaderRef = lazy { embeddedSubtitleTimelineLoader },
        )
    }

    val avatarRepository: AvatarRepositoryWorkflow by lazy {
        AvatarRepositoryWorkflow(
            avatarStorage = stores.avatarStore,
            memberAccessRepositoryRef = lazy { memberAccessRepository },
            memberAssetStorage = stores.memberAssetStore,
            serverConfigurationRepositoryRef = lazy { serverConfigurationRepository },
            accountSync = ports.remote.accounts,
        )
    }

    val bingeGroupCacheRepository: BingeGroupCacheRepositoryWorkflow by lazy {
        BingeGroupCacheRepositoryWorkflow(
            bingeGroupCacheStorage = stores.bingeGroupCacheStore,
        )
    }

    val calendarRepository: CalendarRepositoryWorkflow by lazy {
        CalendarRepositoryWorkflow(
            wallClock = clock,
            metaDetailsRepositoryRef = lazy { metaDetailsRepository },
            simklAnimeWatchedFallbackRef = lazy { simklAnimeWatchedFallback },
            authRepository = ports.session,
            calendarStorage = stores.calendarStore,
            calendarSyncRef = lazy { calendarSync },
            continueWatchingEnrichmentCacheRef = lazy { continueWatchingEnrichmentCache },
            continueWatchingPreferencesRepositoryRef = lazy { continueWatchingPreferencesRepository },
            libraryRepositoryRef = lazy { libraryRepository },
            profileRepositoryRef = lazy { profileRepository },
            watchProgressRepositoryRef = lazy { watchProgressRepository },
            watchedRepositoryRef = lazy { watchedRepository },
        )
    }

    val calendarSync: CalendarSyncWorkflow by lazy {
        CalendarSyncWorkflow(
            accountSync = ports.remote.accounts,
        )
    }

    val cardDepthStyleRepository: CardDepthStyleRepositoryWorkflow by lazy {
        CardDepthStyleRepositoryWorkflow(
            cardDepthStyleStorage = stores.cardDepthStyleStore,
        )
    }

    val catalogRepository: CatalogRepositoryWorkflow by lazy {
        CatalogRepositoryWorkflow(
            addonHttp = addonHttp,
            collectionRepositoryRef = lazy { collectionRepository },
            profileRepositoryRef = lazy { profileRepository },
            tmdbCollectionSourceResolverRef = lazy { tmdbCollectionSourceResolver },
            trackingProviders = trackingProviders,
            traktPublicListSourceResolverRef = lazy { traktPublicListSourceResolver },
            customPosterUrlRepositoryRef = lazy { customPosterUrlRepository },
            homeCatalogSettingsRepositoryRef = lazy { homeCatalogSettingsRepository },
            libraryRepositoryRef = lazy { libraryRepository },
            serverCatalogRef = lazy { serverCatalog },
            messages = ports.messages,
        )
    }

    val cloudLibraryProviderApis: CloudLibraryProviderApisWorkflow by lazy {
        CloudLibraryProviderApisWorkflow(
            cloudProviders = ports.remote.cloudProviders(),
        )
    }

    val cloudLibraryRepository: CloudLibraryRepositoryWorkflow by lazy {
        CloudLibraryRepositoryWorkflow(
            cloudLibraryProviderApisRef = lazy { cloudLibraryProviderApis },
            debridSettingsRepositoryRef = lazy { debridSettingsRepository },
            messages = ports.messages,
        )
    }

    val collectionEditorRepository: CollectionEditorRepositoryWorkflow by lazy {
        CollectionEditorRepositoryWorkflow(
            collectionMobileSettingsRepositoryRef = lazy { collectionMobileSettingsRepository },
            collectionRepositoryRef = lazy { collectionRepository },
            tmdbCollectionSourceResolverRef = lazy { tmdbCollectionSourceResolver },
            traktPublicListSourceResolverRef = lazy { traktPublicListSourceResolver },
            messages = ports.messages,
        )
    }

    val collectionMobileSettingsRepository: CollectionMobileSettingsRepositoryWorkflow by lazy {
        CollectionMobileSettingsRepositoryWorkflow(
            collectionMobileSettingsStorage = stores.collectionMobileSettingsStore,
            collectionRepositoryRef = lazy { collectionRepository },
        )
    }

    val collectionRepository: CollectionRepositoryWorkflow by lazy {
        CollectionRepositoryWorkflow(
            addonRepositoryRef = lazy { addonRepository },
            collectionMobileSettingsRepositoryRef = lazy { collectionMobileSettingsRepository },
            collectionStorage = stores.collectionStore,
            messages = ports.messages,
        )
    }

    val collectionSyncService: CollectionSyncServiceWorkflow by lazy {
        CollectionSyncServiceWorkflow(
            syncClientIdentityRef = lazy { syncClientIdentity },
            authRepository = ports.session,
            collectionRepositoryRef = lazy { collectionRepository },
            profileRepositoryRef = lazy { profileRepository },
            accountSync = ports.remote.accounts,
        )
    }

    val continueWatchingEnrichmentCache: ContinueWatchingEnrichmentCacheWorkflow by lazy {
        ContinueWatchingEnrichmentCacheWorkflow(
            continueWatchingEnrichmentStorage = stores.continueWatchingEnrichmentStore,
            profileScopedKey = profileScopedKey,
        )
    }

    val continueWatchingPreferencesRepository: ContinueWatchingPreferencesRepositoryWorkflow by lazy {
        ContinueWatchingPreferencesRepositoryWorkflow(
            continueWatchingPreferencesStorage = stores.continueWatchingPreferencesStore,
        )
    }

    val controllerSoundSettings: ControllerSoundSettingsWorkflow by lazy {
        ControllerSoundSettingsWorkflow(
            controllerSoundSettingsStorage = stores.controllerSoundSettingsStore,
        )
    }

    val customPosterUrlRepository: CustomPosterUrlRepositoryWorkflow by lazy {
        CustomPosterUrlRepositoryWorkflow(
            customPosterUrlStorage = stores.customPosterUrlStore,
            homeRepositoryRef = lazy { homeRepository },
        )
    }

    val debridCredentialValidator: DebridCredentialValidatorWorkflow by lazy {
        DebridCredentialValidatorWorkflow(
            debridProviderApisRef = lazy { debridProviderApis },
        )
    }

    val debridProviderApis: DebridProviderApisWorkflow by lazy {
        DebridProviderApisWorkflow(
            debridProviders = ports.remote.debridProviders(),
        )
    }

    val debridSettingsRepository: DebridSettingsRepositoryWorkflow by lazy {
        DebridSettingsRepositoryWorkflow(
            debridSettingsStorage = stores.debridSettingsStore,
        )
    }

    val desktopRendererSettings: DesktopRendererSettingsWorkflow by lazy {
        DesktopRendererSettingsWorkflow(
            appStorage = ports.storage,
        )
    }

    val deviceSessionRegistration: DeviceSessionRegistrationWorkflow by lazy {
        DeviceSessionRegistrationWorkflow(
            authRepository = ports.session,
            syncClientIdentityRef = lazy { syncClientIdentity },
            accountSync = ports.remote.accounts,
        )
    }

    val directDebridPlaybackResolver: DirectDebridPlaybackResolverWorkflow by lazy {
        DirectDebridPlaybackResolverWorkflow(
            wallClock = clock,
            localDebridServiceRef = lazy { localDebridService },
            premiumizeApiClientRef = lazy { premiumizeApiClient },
            torboxApiClientRef = lazy { torboxApiClient },
            debridProviderApisRef = lazy { debridProviderApis },
            debridSettingsRepositoryRef = lazy { debridSettingsRepository },
        )
    }

    val directDebridStreamPreparer: DirectDebridStreamPreparerWorkflow by lazy {
        DirectDebridStreamPreparerWorkflow(
            wallClock = clock,
            debridSettingsRepositoryRef = lazy { debridSettingsRepository },
            directDebridPlaybackResolverRef = lazy { directDebridPlaybackResolver },
            streamAutoPlaySelectorRef = lazy { streamAutoPlaySelector },
        )
    }

    val discordPresenceManager: DiscordPresenceManagerWorkflow by lazy {
        DiscordPresenceManagerWorkflow(
            appPresenceStateRef = lazy { appPresenceState },
            discordRichPresenceRepositoryRef = lazy { discordRichPresenceRepository },
            createDiscordClient = ports::discord,
        )
    }

    val discordRichPresenceRepository: DiscordRichPresenceRepositoryWorkflow by lazy {
        DiscordRichPresenceRepositoryWorkflow(
            discordRichPresenceStorage = stores.discordRichPresenceStore,
        )
    }

    val downloadSubtitles: DownloadSubtitlesWorkflow by lazy {
        DownloadSubtitlesWorkflow(
            messages = ports.messages,
            addonHttp = addonHttp,
            downloadSubtitles = ports::downloadSubtitles,
        )
    }

    val downloadsRepository: DownloadsRepositoryWorkflow by lazy {
        DownloadsRepositoryWorkflow(
            wallClock = clock,
            addonRepositoryRef = lazy { addonRepository },
            downloadsPlatformDownloader = ports.downloads,
            downloadsStorage = stores.downloadsStore,
            p2pSettingsRepositoryRef = lazy { p2pSettingsRepository },
            messages = ports.messages,
        )
    }

    val embeddedSubtitleTimelineLoader: EmbeddedSubtitleTimelineLoaderWorkflow by lazy {
        EmbeddedSubtitleTimelineLoaderWorkflow(
            automaticSubtitleSyncRef = lazy { automaticSubtitleSync },
            autoSyncTransport = ports.autoSyncTransport,
        )
    }

    val episodeReleaseNotificationsRepository: EpisodeReleaseNotificationsRepositoryWorkflow by lazy {
        EpisodeReleaseNotificationsRepositoryWorkflow(
            wallClock = clock,
            calendarRepositoryRef = lazy { calendarRepository },
            episodeReleaseNotificationsStorage = stores.episodeReleaseNotificationsStore,
            profileRepositoryRef = lazy { profileRepository },
            messages = ports.messages,
        )
    }

    val episodeShuffleRepository: EpisodeShuffleRepositoryWorkflow by lazy {
        EpisodeShuffleRepositoryWorkflow(
            episodeShuffleStorage = stores.episodeShuffleStore,
            profileRepositoryRef = lazy { profileRepository },
        )
    }

    val folderDetailRepository: FolderDetailRepositoryWorkflow by lazy {
        FolderDetailRepositoryWorkflow(
            addonHttp = addonHttp,
            addonRepositoryRef = lazy { addonRepository },
            collectionRepositoryRef = lazy { collectionRepository },
            customPosterUrlRepositoryRef = lazy { customPosterUrlRepository },
            homeCatalogSettingsRepositoryRef = lazy { homeCatalogSettingsRepository },
            tmdbCollectionSourceResolverRef = lazy { tmdbCollectionSourceResolver },
            traktPublicListSourceResolverRef = lazy { traktPublicListSourceResolver },
            messages = ports.messages,
        )
    }

    val homeCatalogSettingsRepository: HomeCatalogSettingsRepositoryWorkflow by lazy {
        HomeCatalogSettingsRepositoryWorkflow(
            messages = ports.messages,
            addonRepositoryRef = lazy { addonRepository },
            collectionRepositoryRef = lazy { collectionRepository },
            homeCatalogSettingsStorage = stores.homeCatalogSettingsStore,
            homeCatalogSettingsSyncServiceRef = lazy { homeCatalogSettingsSyncService },
            homeRepositoryRef = lazy { homeRepository },
            serverCatalogRef = lazy { serverCatalog },
            serverRepositoryRef = lazy { serverRepository },
        )
    }

    val homeCatalogSettingsSyncService: HomeCatalogSettingsSyncServiceWorkflow by lazy {
        HomeCatalogSettingsSyncServiceWorkflow(
            syncClientIdentityRef = lazy { syncClientIdentity },
            authRepository = ports.session,
            homeCatalogSettingsRepositoryRef = lazy { homeCatalogSettingsRepository },
            profileRepositoryRef = lazy { profileRepository },
            accountSync = ports.remote.accounts,
        )
    }

    val homeHeroMetaRepository: HomeHeroMetaRepositoryWorkflow by lazy {
        HomeHeroMetaRepositoryWorkflow(
            mdbListMetadataServiceRef = lazy { mdbListMetadataService },
            metaDetailsRepositoryRef = lazy { metaDetailsRepository },
        )
    }

    val homeRepository: HomeRepositoryWorkflow by lazy {
        HomeRepositoryWorkflow(
            wallClock = clock,
            addonHttp = addonHttp,
            messages = ports.messages,
            addonRepositoryRef = lazy { addonRepository },
            collectionRepositoryRef = lazy { collectionRepository },
            customPosterUrlRepositoryRef = lazy { customPosterUrlRepository },
            homeCatalogSettingsRepositoryRef = lazy { homeCatalogSettingsRepository },
            serverCatalogRef = lazy { serverCatalog },
            tmdbCollectionSourceResolverRef = lazy { tmdbCollectionSourceResolver },
            traktPublicListSourceResolverRef = lazy { traktPublicListSourceResolver },
        )
    }

    val imdbEpisodeRatingsRepository: ImdbEpisodeRatingsRepositoryWorkflow by lazy {
        ImdbEpisodeRatingsRepositoryWorkflow(
            wallClock = clock,
            seriesGraphApi = ports.remote.ratings,
        )
    }

    val libraryDisplaySettingsRepository: LibraryDisplaySettingsRepositoryWorkflow by lazy {
        LibraryDisplaySettingsRepositoryWorkflow(
            libraryDisplaySettingsStorage = stores.libraryDisplaySettingsStore,
        )
    }

    val libraryRepository: LibraryRepositoryWorkflow by lazy {
        LibraryRepositoryWorkflow(
            wallClock = clock,
            trackingProviders = trackingProviders,
            registerProviders = ::registerTrackingProviders,
            addonEventDispatcherRef = lazy { addonEventDispatcher },
            authRepository = ports.session,
            customPosterUrlRepositoryRef = lazy { customPosterUrlRepository },
            libraryStorage = stores.libraryStore,
            profileRepositoryRef = lazy { profileRepository },
            trackingSettingsRepositoryRef = lazy { trackingSettingsRepository },
            messages = ports.messages,
            syncAdapter = ports.remote.librarySync,
        )
    }

    val localAccountDataCleaner: LocalAccountDataCleanerWorkflow by lazy {
        LocalAccountDataCleanerWorkflow(
            playerLaunchStoreRef = lazy { playerLaunchStore },
            streamContextStoreRef = lazy { streamContextStore },
            streamLaunchStoreRef = lazy { streamLaunchStore },
            trackingProviders = trackingProviders,
            registerProviders = ::registerTrackingProviders,
            addonRepositoryRef = lazy { addonRepository },
            calendarRepositoryRef = lazy { calendarRepository },
            cardDepthStyleRepositoryRef = lazy { cardDepthStyleRepository },
            catalogRepositoryRef = lazy { catalogRepository },
            collectionMobileSettingsRepositoryRef = lazy { collectionMobileSettingsRepository },
            collectionRepositoryRef = lazy { collectionRepository },
            continueWatchingEnrichmentCacheRef = lazy { continueWatchingEnrichmentCache },
            continueWatchingPreferencesRepositoryRef = lazy { continueWatchingPreferencesRepository },
            episodeReleaseNotificationsRepositoryRef = lazy { episodeReleaseNotificationsRepository },
            episodeShuffleRepositoryRef = lazy { episodeShuffleRepository },
            homeCatalogSettingsRepositoryRef = lazy { homeCatalogSettingsRepository },
            homeRepositoryRef = lazy { homeRepository },
            libraryDisplaySettingsRepositoryRef = lazy { libraryDisplaySettingsRepository },
            libraryRepositoryRef = lazy { libraryRepository },
            memberAccessRepositoryRef = lazy { memberAccessRepository },
            metaDetailsRepositoryRef = lazy { metaDetailsRepository },
            metaScreenSettingsRepositoryRef = lazy { metaScreenSettingsRepository },
            p2pSettingsRepositoryRef = lazy { p2pSettingsRepository },
            platformLocalAccountDataCleanerRef = lazy { platformLocalAccountDataCleaner },
            playerSettingsRepositoryRef = lazy { playerSettingsRepository },
            pluginRepositoryRef = lazy { pluginRepository },
            posterCardStyleRepositoryRef = lazy { posterCardStyleRepository },
            profileRepositoryRef = lazy { profileRepository },
            profileSettingsSyncRef = lazy { profileSettingsSync },
            searchRepositoryRef = lazy { searchRepository },
            serverRepositoryRef = lazy { serverRepository },
            streamBadgeSettingsRepositoryRef = lazy { streamBadgeSettingsRepository },
            streamsRepositoryRef = lazy { streamsRepository },
            subtitleRepositoryRef = lazy { subtitleRepository },
            syncManagerRef = lazy { syncManager },
            themeSettingsRepositoryRef = lazy { themeSettingsRepository },
            trackingSettingsRepositoryRef = lazy { trackingSettingsRepository },
            usenetRepositoryRef = lazy { usenetRepository },
            watchProgressRepositoryRef = lazy { watchProgressRepository },
            watchProgressSourceCoordinatorRef = lazy { watchProgressSourceCoordinator },
            watchedRepositoryRef = lazy { watchedRepository },
        )
    }

    val localDebridAvailabilityService: LocalDebridAvailabilityServiceWorkflow by lazy {
        LocalDebridAvailabilityServiceWorkflow(
            debridSettingsRepositoryRef = lazy { debridSettingsRepository },
            localDebridServiceRef = lazy { localDebridService },
        )
    }

    val localDebridService: LocalDebridServiceWorkflow by lazy {
        LocalDebridServiceWorkflow(
            premiumizeApiClientRef = lazy { premiumizeApiClient },
            torboxApiClientRef = lazy { torboxApiClient },
        )
    }

    val mdbListMetadataService: MdbListMetadataServiceWorkflow by lazy {
        MdbListMetadataServiceWorkflow(
            mdbListTrackerRef = lazy { mdbListTracker },
        )
    }

    val mdbListSettingsRepository: MdbListSettingsRepositoryWorkflow by lazy {
        MdbListSettingsRepositoryWorkflow(
            mdbListMetadataServiceRef = lazy { mdbListMetadataService },
            mdbListSettingsStorage = stores.mdbListSettingsStore,
            mdbListTrackerRef = lazy { mdbListTracker },
            profileRepositoryRef = lazy { profileRepository },
        )
    }

    val mdbListTracker: MdbListTrackerWorkflow by lazy {
        MdbListTrackerWorkflow(
            addonHttp = addonHttp,
            messages = ports.messages,
            tmdbMdbListEpisodesRef = lazy { tmdbMdbListEpisodes },
            trackingSettingsRepositoryRef = lazy { trackingSettingsRepository },
            traktEpisodeMappingServiceRef = lazy { traktEpisodeMappingService },
            trackingProviders = trackingProviders,
            platformMdbListSyncStorage = stores.platformMdbListSyncStore,
            profileRepositoryRef = lazy { profileRepository },
            mdbListPersistence = ports.mdbListPersistence,
            createHttpEngine = ports.remote::mdbList,
        )
    }

    val mediaServerSync: MediaServerSyncWorkflow by lazy {
        MediaServerSyncWorkflow(
            syncClientIdentityRef = lazy { syncClientIdentity },
            authRepository = ports.session,
            profileRepositoryRef = lazy { profileRepository },
            serverRepositoryRef = lazy { serverRepository },
            accountSync = ports.remote.accounts,
        )
    }

    val memberAccessRepository: MemberAccessRepositoryWorkflow by lazy {
        MemberAccessRepositoryWorkflow(
            wallClock = clock,
            authRepository = ports.session,
            memberAccessRemoteDataSource = ports.remote.memberAccess,
            memberAssetStorage = stores.memberAssetStore,
            profileBackgroundRepositoryRef = lazy { profileBackgroundRepository },
        )
    }

    val membershipOverviewRepository: MembershipOverviewRepositoryWorkflow by lazy {
        MembershipOverviewRepositoryWorkflow(
            authRepository = ports.session,
            membershipOverviewRemoteDataSource = ports.remote.membership,
        )
    }

    val metaDetailsParser: MetaDetailsParserWorkflow by lazy {
        MetaDetailsParserWorkflow(
            messages = ports.messages,
        )
    }

    val metaDetailsRepository: MetaDetailsRepositoryWorkflow by lazy {
        MetaDetailsRepositoryWorkflow(
            wallClock = clock,
            addonRepositoryRef = lazy { addonRepository },
            customPosterUrlRepositoryRef = lazy { customPosterUrlRepository },
            homeCatalogSettingsRepositoryRef = lazy { homeCatalogSettingsRepository },
            mdbListMetadataServiceRef = lazy { mdbListMetadataService },
            mdbListSettingsRepositoryRef = lazy { mdbListSettingsRepository },
            metaDetailsParserRef = lazy { metaDetailsParser },
            serverCatalogRef = lazy { serverCatalog },
            serverUserStateProjectionRef = lazy { serverUserStateProjection },
            simklAuthRepositoryRef = lazy { simklAuthRepository },
            simklRelatedRepositoryRef = lazy { simklRelatedRepository },
            tmdbMetadataServiceRef = lazy { tmdbMetadataService },
            tmdbServiceRef = lazy { tmdbService },
            tmdbSettingsRepositoryRef = lazy { tmdbSettingsRepository },
            trackingSettingsRepositoryRef = lazy { trackingSettingsRepository },
            traktAuthRepositoryRef = lazy { traktAuthRepository },
            traktRelatedRepositoryRef = lazy { traktRelatedRepository },
            messages = ports.messages,
            addonHttp = addonHttp,
        )
    }

    val metaScreenSettingsRepository: MetaScreenSettingsRepositoryWorkflow by lazy {
        MetaScreenSettingsRepositoryWorkflow(
            metaScreenSettingsStorage = stores.metaScreenSettingsStore,
            messages = ports.messages,
        )
    }

    val networkStatusRepository: NetworkStatusRepositoryWorkflow by lazy {
        NetworkStatusRepositoryWorkflow(
            serverConfigurationRepositoryRef = lazy { serverConfigurationRepository },
            supabaseEndpointConfigRef = lazy { supabaseEndpointConfig },
            addonHttp = addonHttp,
        )
    }

    val p2pSettingsRepository: P2pSettingsRepositoryWorkflow by lazy {
        P2pSettingsRepositoryWorkflow(
            p2pSettingsStorage = stores.p2pSettingsStore,
        )
    }

    val parentalGuideRepository: ParentalGuideRepositoryWorkflow by lazy {
        ParentalGuideRepositoryWorkflow(
            addonHttp = addonHttp,
        )
    }

    val partyChat: PartyChatWorkflow by lazy {
        PartyChatWorkflow(
            partyApi = ports.remote.party,
            partyRepositoryRef = lazy { partyRepository },
            syncClientIdentityRef = lazy { syncClientIdentity },
        )
    }

    val partyCompanion: PartyCompanionWorkflow by lazy {
        PartyCompanionWorkflow(
            authRepository = ports.session,
            partyApi = ports.remote.party,
            partyChatRef = lazy { partyChat },
            partyRepositoryRef = lazy { partyRepository },
            profileRepositoryRef = lazy { profileRepository },
            syncClientIdentityRef = lazy { syncClientIdentity },
            openChannel = ports.remote::partyChannel,
        )
    }

    val partyRepository: PartyRepositoryWorkflow by lazy {
        PartyRepositoryWorkflow(
            appForegroundMonitor = ports.visibility,
            authRepository = ports.session,
            avatarRepositoryRef = lazy { avatarRepository },
            partyApi = ports.remote.party,
            partyChatRef = lazy { partyChat },
            partyCompanionRef = lazy { partyCompanion },
            profileRepositoryRef = lazy { profileRepository },
            serverConfigurationRepositoryRef = lazy { serverConfigurationRepository },
            syncClientIdentityRef = lazy { syncClientIdentity },
            openChannel = ports.remote::partyChannel,
        )
    }

    val platformLocalAccountDataCleaner: PlatformLocalAccountDataCleanerWorkflow by lazy {
        PlatformLocalAccountDataCleanerWorkflow(
            appStorage = ports.storage,
        )
    }

    val playerSettingsRepository: PlayerSettingsRepositoryWorkflow by lazy {
        PlayerSettingsRepositoryWorkflow(
            playerSettingsStorage = stores.playerSettingsStore,
            availablePlayers = ports::availablePlayers,
        )
    }

    val playerStreamsRepository: PlayerStreamsRepositoryWorkflow by lazy {
        PlayerStreamsRepositoryWorkflow(
            streamBadgePresentationRef = lazy { streamBadgePresentation },
            localDebridAvailabilityServiceRef = lazy { localDebridAvailabilityService },
            messages = ports.messages,
            streamSearchSessionsRef = lazy { streamSearchSessions },
            addonRepositoryRef = lazy { addonRepository },
            debridSettingsRepositoryRef = lazy { debridSettingsRepository },
            directDebridStreamPreparerRef = lazy { directDebridStreamPreparer },
            metaDetailsRepositoryRef = lazy { metaDetailsRepository },
            playerSettingsRepositoryRef = lazy { playerSettingsRepository },
            pluginRepositoryRef = lazy { pluginRepository },
            profileRepositoryRef = lazy { profileRepository },
            serverStreamsRef = lazy { serverStreams },
            streamAutoPlaySelectorRef = lazy { streamAutoPlaySelector },
            streamBadgeSettingsRepositoryRef = lazy { streamBadgeSettingsRepository },
            usenetPlaybackRef = lazy { usenetPlayback },
            usenetRepositoryRef = lazy { usenetRepository },
        )
    }

    val pluginManifestParser: PluginManifestParserWorkflow by lazy {
        PluginManifestParserWorkflow(
            messages = ports.messages,
        )
    }

    val pluginRepository: PluginRepositoryWorkflow by lazy {
        PluginRepositoryWorkflow(
            wallClock = clock,
            pluginManifestParserRef = lazy { pluginManifestParser },
            pluginRuntime = ports.pluginExecutor,
            pluginStorage = ports.pluginStore,
            profileRepositoryRef = lazy { profileRepository },
            tmdbServiceRef = lazy { tmdbService },
            accountSync = ports.remote.accounts,
            messages = ports.messages,
            addonHttp = addonHttp,
        )
    }

    val posterCardStyleRepository: PosterCardStyleRepositoryWorkflow by lazy {
        PosterCardStyleRepositoryWorkflow(
            posterCardStyleStorage = stores.posterCardStyleStore,
        )
    }

    val premiumizeApiClient: PremiumizeApiClientWorkflow by lazy {
        PremiumizeApiClientWorkflow(
            addonHttp = addonHttp,
        )
    }

    val profileBackgroundRepository: ProfileBackgroundRepositoryWorkflow by lazy {
        ProfileBackgroundRepositoryWorkflow(
            memberAssetStorage = stores.memberAssetStore,
            accountSync = ports.remote.accounts,
        )
    }

    val profileRepository: ProfileRepositoryWorkflow by lazy {
        ProfileRepositoryWorkflow(
            syncClientIdentityRef = lazy { syncClientIdentity },
            trackingProviders = trackingProviders,
            registerProviders = ::registerTrackingProviders,
            addonRepositoryRef = lazy { addonRepository },
            authRepository = ports.session,
            cardDepthStyleRepositoryRef = lazy { cardDepthStyleRepository },
            collectionMobileSettingsRepositoryRef = lazy { collectionMobileSettingsRepository },
            collectionRepositoryRef = lazy { collectionRepository },
            continueWatchingEnrichmentCacheRef = lazy { continueWatchingEnrichmentCache },
            continueWatchingPreferencesRepositoryRef = lazy { continueWatchingPreferencesRepository },
            customPosterUrlRepositoryRef = lazy { customPosterUrlRepository },
            downloadsRepositoryRef = lazy { downloadsRepository },
            episodeReleaseNotificationsRepositoryRef = lazy { episodeReleaseNotificationsRepository },
            episodeShuffleRepositoryRef = lazy { episodeShuffleRepository },
            homeCatalogSettingsRepositoryRef = lazy { homeCatalogSettingsRepository },
            homeRepositoryRef = lazy { homeRepository },
            libraryDisplaySettingsRepositoryRef = lazy { libraryDisplaySettingsRepository },
            libraryRepositoryRef = lazy { libraryRepository },
            mdbListSettingsRepositoryRef = lazy { mdbListSettingsRepository },
            metaScreenSettingsRepositoryRef = lazy { metaScreenSettingsRepository },
            p2pSettingsRepositoryRef = lazy { p2pSettingsRepository },
            playerSettingsRepositoryRef = lazy { playerSettingsRepository },
            pluginRepositoryRef = lazy { pluginRepository },
            posterCardStyleRepositoryRef = lazy { posterCardStyleRepository },
            profilePinCacheStorage = stores.profilePinCacheStore,
            profileSettingsSyncRef = lazy { profileSettingsSync },
            profileStorage = stores.profileStore,
            searchRepositoryRef = lazy { searchRepository },
            serverRepositoryRef = lazy { serverRepository },
            streamBadgeSettingsRepositoryRef = lazy { streamBadgeSettingsRepository },
            themeSettingsRepositoryRef = lazy { themeSettingsRepository },
            tmdbSettingsRepositoryRef = lazy { tmdbSettingsRepository },
            trackingSettingsRepositoryRef = lazy { trackingSettingsRepository },
            usenetRepositoryRef = lazy { usenetRepository },
            watchProgressRepositoryRef = lazy { watchProgressRepository },
            watchedRepositoryRef = lazy { watchedRepository },
            accountSync = ports.remote.accounts,
            messages = ports.messages,
        )
    }

    val profileSettingsSync: ProfileSettingsSyncWorkflow by lazy {
        ProfileSettingsSyncWorkflow(
            syncClientIdentityRef = lazy { syncClientIdentity },
            authRepository = ports.session,
            cardDepthStyleRepositoryRef = lazy { cardDepthStyleRepository },
            cardDepthStyleStorage = stores.cardDepthStyleStore,
            collectionMobileSettingsRepositoryRef = lazy { collectionMobileSettingsRepository },
            collectionMobileSettingsStorage = stores.collectionMobileSettingsStore,
            continueWatchingPreferencesRepositoryRef = lazy { continueWatchingPreferencesRepository },
            continueWatchingPreferencesStorage = stores.continueWatchingPreferencesStore,
            customPosterUrlRepositoryRef = lazy { customPosterUrlRepository },
            customPosterUrlStorage = stores.customPosterUrlStore,
            debridSettingsRepositoryRef = lazy { debridSettingsRepository },
            debridSettingsStorage = stores.debridSettingsStore,
            episodeReleaseNotificationsRepositoryRef = lazy { episodeReleaseNotificationsRepository },
            homeRepositoryRef = lazy { homeRepository },
            mdbListMetadataServiceRef = lazy { mdbListMetadataService },
            mdbListSettingsRepositoryRef = lazy { mdbListSettingsRepository },
            mdbListSettingsStorage = stores.mdbListSettingsStore,
            mediaServerSyncRef = lazy { mediaServerSync },
            metaScreenSettingsRepositoryRef = lazy { metaScreenSettingsRepository },
            metaScreenSettingsStorage = stores.metaScreenSettingsStore,
            playerSettingsRepositoryRef = lazy { playerSettingsRepository },
            playerSettingsStorage = stores.playerSettingsStore,
            posterCardStyleRepositoryRef = lazy { posterCardStyleRepository },
            posterCardStyleStorage = stores.posterCardStyleStore,
            profileRepositoryRef = lazy { profileRepository },
            providerCredentialSyncRef = lazy { providerCredentialSync },
            streamBadgeSettingsRepositoryRef = lazy { streamBadgeSettingsRepository },
            streamBadgeSettingsStorage = stores.streamBadgeSettingsStore,
            themeSettingsRepositoryRef = lazy { themeSettingsRepository },
            themeSettingsStorage = stores.themeSettingsStore,
            tmdbSettingsRepositoryRef = lazy { tmdbSettingsRepository },
            tmdbSettingsStorage = stores.tmdbSettingsStore,
            trackingSettingsRepositoryRef = lazy { trackingSettingsRepository },
            commentsSettingsRef = lazy { traktCommentsSettings },
            traktCommentsStorage = stores.traktCommentsStore,
            traktSettingsStorage = stores.traktSettingsStore,
            accountSync = ports.remote.accounts,
        )
    }

    val profileSettingsWatchSourceOutbox: ProfileSettingsWatchSourceOutboxWorkflow by lazy {
        ProfileSettingsWatchSourceOutboxWorkflow(
            traktSettingsStorage = stores.traktSettingsStore,
        )
    }

    val providerCredentialSync: ProviderCredentialSyncWorkflow by lazy {
        ProviderCredentialSyncWorkflow(
            syncClientIdentityRef = lazy { syncClientIdentity },
            authRepository = ports.session,
            debridSettingsRepositoryRef = lazy { debridSettingsRepository },
            mdbListSettingsRepositoryRef = lazy { mdbListSettingsRepository },
            playerSettingsRepositoryRef = lazy { playerSettingsRepository },
            profileRepositoryRef = lazy { profileRepository },
            tmdbSettingsRepositoryRef = lazy { tmdbSettingsRepository },
            accountSync = ports.remote.accounts,
        )
    }

    val realDebridApiClient: RealDebridApiClientWorkflow by lazy {
        RealDebridApiClientWorkflow(
            addonHttp = addonHttp,
        )
    }

    val resumePromptRepository: ResumePromptRepositoryWorkflow by lazy {
        ResumePromptRepositoryWorkflow(
            wallClock = clock,
            messages = ports.messages,
            watchingStateRef = lazy { watchingState },
            episodeShuffleRepositoryRef = lazy { episodeShuffleRepository },
            metaDetailsRepositoryRef = lazy { metaDetailsRepository },
            profileRepositoryRef = lazy { profileRepository },
            resumePromptStorage = stores.resumePromptStore,
            watchProgressRepositoryRef = lazy { watchProgressRepository },
            watchedRepositoryRef = lazy { watchedRepository },
        )
    }

    val searchRepository: SearchRepositoryWorkflow by lazy {
        SearchRepositoryWorkflow(
            addonHttp = addonHttp,
            customPosterUrlRepositoryRef = lazy { customPosterUrlRepository },
            discoverSelectionStorage = stores.discoverSelectionStore,
            homeCatalogSettingsRepositoryRef = lazy { homeCatalogSettingsRepository },
            serverCatalogRef = lazy { serverCatalog },
            serverRepositoryRef = lazy { serverRepository },
            messages = ports.messages,
        )
    }

    val sentrySettingsRepository: SentrySettingsRepositoryWorkflow by lazy {
        SentrySettingsRepositoryWorkflow(
            sentrySettingsStorage = stores.sentrySettingsStore,
        )
    }

    val serverCatalog: ServerCatalogWorkflow by lazy {
        ServerCatalogWorkflow(
            addonRepositoryRef = lazy { addonRepository },
            serverRepositoryRef = lazy { serverRepository },
            messages = ports.messages,
        )
    }

    val serverConfigurationRepository: ServerConfigurationRepositoryWorkflow by lazy {
        ServerConfigurationRepositoryWorkflow(
            serverConfigurationStorage = stores.serverConfigurationStore,
        )
    }

    val serverDiscoveryService: ServerDiscoveryServiceWorkflow by lazy {
        ServerDiscoveryServiceWorkflow(
            addonHttp = addonHttp,
        )
    }

    val serverPlayback: ServerPlaybackWorkflow by lazy {
        ServerPlaybackWorkflow(
            wallClock = clock,
            serverRepositoryRef = lazy { serverRepository },
        )
    }

    val serverProviders: ServerProvidersWorkflow by lazy {
        ServerProvidersWorkflow(
            servers = ports.remote.servers(),
        )
    }

    val serverRepository: ServerRepositoryWorkflow by lazy {
        ServerRepositoryWorkflow(
            serverMatcherRef = lazy { serverMatcher },
            profileRepositoryRef = lazy { profileRepository },
            serverProvidersRef = lazy { serverProviders },
            serverStorage = stores.serverStore,
        )
    }

    val serverStreams: ServerStreamsWorkflow by lazy {
        ServerStreamsWorkflow(
            messages = ports.messages,
            serverMatcherRef = lazy { serverMatcher },
            serverRepositoryRef = lazy { serverRepository },
        )
    }

    val serverUserStateProjection: ServerUserStateProjectionWorkflow by lazy {
        ServerUserStateProjectionWorkflow(
            serverRepositoryRef = lazy { serverRepository },
            watchProgressRepositoryRef = lazy { watchProgressRepository },
            watchedRepositoryRef = lazy { watchedRepository },
        )
    }

    val serverWatched: ServerWatchedWorkflow by lazy {
        ServerWatchedWorkflow(
            wallClock = clock,
            nuvioToastControllerRef = lazy { nuvioToastController },
            serverMatcherRef = lazy { serverMatcher },
            serverCatalogRef = lazy { serverCatalog },
            serverRepositoryRef = lazy { serverRepository },
            serverUserStateProjectionRef = lazy { serverUserStateProjection },
            watchedRepositoryRef = lazy { watchedRepository },
            messages = ports.messages,
        )
    }

    val sileroVadBundle: SileroVadBundleWorkflow by lazy {
        SileroVadBundleWorkflow(
            readVoiceModel = ports::readVoiceModel,
        )
    }

    val simklAnimeWatchedFallback: SimklAnimeWatchedFallbackWorkflow by lazy {
        SimklAnimeWatchedFallbackWorkflow(
            simklSyncRepositoryRef = lazy { simklSyncRepository },
        )
    }

    val simklApi: SimklApiWorkflow by lazy {
        SimklApiWorkflow(
            wallClock = clock,
            simklAuthRepositoryRef = lazy { simklAuthRepository },
            addonHttp = addonHttp,
        )
    }

    val simklAuthRepository: SimklAuthRepositoryWorkflow by lazy {
        SimklAuthRepositoryWorkflow(
            wallClock = clock,
            trackingProviders = trackingProviders,
            simklApiRef = lazy { simklApi },
            simklAuthStorageRef = lazy { simklAuthStorage },
            simklSyncRepositoryRef = lazy { simklSyncRepository },
        )
    }

    val simklAuthStorage: SimklAuthStorageWorkflow by lazy {
        SimklAuthStorageWorkflow(
            profileScopedKey = profileScopedKey,
            appStorage = ports.storage,
        )
    }

    val simklIdResolver: SimklIdResolverWorkflow by lazy {
        SimklIdResolverWorkflow(
            addonHttp = addonHttp,
        )
    }

    val simklLibraryRepository: SimklLibraryRepositoryWorkflow by lazy {
        SimklLibraryRepositoryWorkflow(
            trackingSettingsRepositoryRef = lazy { trackingSettingsRepository },
            profileRepositoryRef = lazy { profileRepository },
            simklAuthRepositoryRef = lazy { simklAuthRepository },
            simklMutationRepositoryRef = lazy { simklMutationRepository },
            simklSyncRepositoryRef = lazy { simklSyncRepository },
        )
    }

    val simklMutationRepository: SimklMutationRepositoryWorkflow by lazy {
        SimklMutationRepositoryWorkflow(
            trackingProviders = trackingProviders,
            profileRepositoryRef = lazy { profileRepository },
            simklApiRef = lazy { simklApi },
            simklSyncRepositoryRef = lazy { simklSyncRepository },
        )
    }

    val simklProgressRepository: SimklProgressRepositoryWorkflow by lazy {
        SimklProgressRepositoryWorkflow(
            trackingSettingsRepositoryRef = lazy { trackingSettingsRepository },
            simklApiRef = lazy { simklApi },
            simklAuthRepositoryRef = lazy { simklAuthRepository },
            simklSyncRepositoryRef = lazy { simklSyncRepository },
        )
    }

    val simklRatings: SimklRatingsWorkflow by lazy {
        SimklRatingsWorkflow(
            trackingSettingsRepositoryRef = lazy { trackingSettingsRepository },
            profileRepositoryRef = lazy { profileRepository },
            simklApiRef = lazy { simklApi },
            simklSyncRepositoryRef = lazy { simklSyncRepository },
        )
    }

    val simklRelatedRepository: SimklRelatedRepositoryWorkflow by lazy {
        SimklRelatedRepositoryWorkflow(
            wallClock = clock,
            simklApiRef = lazy { simklApi },
            simklIdResolverRef = lazy { simklIdResolver },
            traktSettingsRepositoryRef = lazy { traktSettingsRepository },
        )
    }

    val simklSyncRepository: SimklSyncRepositoryWorkflow by lazy {
        SimklSyncRepositoryWorkflow(
            wallClock = clock,
            simklApiRef = lazy { simklApi },
            simklWatchDiagnosticsRef = lazy { simklWatchDiagnostics },
            trackingSettingsRepositoryRef = lazy { trackingSettingsRepository },
            trackingProviders = trackingProviders,
            profileRepositoryRef = lazy { profileRepository },
            simklAuthRepositoryRef = lazy { simklAuthRepository },
            simklSyncStorage = stores.simklSyncStore,
        )
    }

    val simklTrackingLibraryProvider: SimklTrackingLibraryProviderWorkflow by lazy {
        SimklTrackingLibraryProviderWorkflow(
            messages = ports.messages,
            trackingSettingsRepositoryRef = lazy { trackingSettingsRepository },
            simklLibraryRepositoryRef = lazy { simklLibraryRepository },
            simklSyncRepositoryRef = lazy { simklSyncRepository },
        )
    }

    val simklTrackingProgressProvider: SimklTrackingProgressProviderWorkflow by lazy {
        SimklTrackingProgressProviderWorkflow(
            trackingSettingsRepositoryRef = lazy { trackingSettingsRepository },
            simklProgressRepositoryRef = lazy { simklProgressRepository },
            simklSyncRepositoryRef = lazy { simklSyncRepository },
        )
    }

    val simklWatchedSyncAdapter: SimklWatchedSyncAdapterWorkflow by lazy {
        SimklWatchedSyncAdapterWorkflow(
            simklWatchDiagnosticsRef = lazy { simklWatchDiagnostics },
            trackingSettingsRepositoryRef = lazy { trackingSettingsRepository },
            profileRepositoryRef = lazy { profileRepository },
            simklAnimeWatchedFallbackRef = lazy { simklAnimeWatchedFallback },
            simklMutationRepositoryRef = lazy { simklMutationRepository },
            simklSyncRepositoryRef = lazy { simklSyncRepository },
        )
    }

    val skipIntroRepository: SkipIntroRepositoryWorkflow by lazy {
        SkipIntroRepositoryWorkflow(
            playerSettingsRepositoryRef = lazy { playerSettingsRepository },
            simklIdResolverRef = lazy { simklIdResolver },
            skipIntroApi = ports.remote.intros,
            tmdbServiceRef = lazy { tmdbService },
        )
    }

    val streamAutoPlaySelector: StreamAutoPlaySelectorWorkflow by lazy {
        StreamAutoPlaySelectorWorkflow(
            usenetPlaybackRef = lazy { usenetPlayback },
            usenetRepositoryRef = lazy { usenetRepository },
        )
    }

    val streamBadgeSettingsRepository: StreamBadgeSettingsRepositoryWorkflow by lazy {
        StreamBadgeSettingsRepositoryWorkflow(
            messages = ports.messages,
            streamBadgeSettingsStorage = stores.streamBadgeSettingsStore,
            addonHttp = addonHttp,
        )
    }

    val streamLinkCacheRepository: StreamLinkCacheRepositoryWorkflow by lazy {
        StreamLinkCacheRepositoryWorkflow(
            wallClock = clock,
            streamLinkCacheStorage = stores.streamLinkCacheStore,
        )
    }

    val streamsRepository: StreamsRepositoryWorkflow by lazy {
        StreamsRepositoryWorkflow(
            streamBadgePresentationRef = lazy { streamBadgePresentation },
            localDebridAvailabilityServiceRef = lazy { localDebridAvailabilityService },
            messages = ports.messages,
            streamSearchSessionsRef = lazy { streamSearchSessions },
            addonRepositoryRef = lazy { addonRepository },
            bingeGroupCacheRepositoryRef = lazy { bingeGroupCacheRepository },
            debridSettingsRepositoryRef = lazy { debridSettingsRepository },
            directDebridStreamPreparerRef = lazy { directDebridStreamPreparer },
            metaDetailsRepositoryRef = lazy { metaDetailsRepository },
            playerSettingsRepositoryRef = lazy { playerSettingsRepository },
            pluginRepositoryRef = lazy { pluginRepository },
            profileRepositoryRef = lazy { profileRepository },
            serverStreamsRef = lazy { serverStreams },
            streamAutoPlaySelectorRef = lazy { streamAutoPlaySelector },
            streamBadgeSettingsRepositoryRef = lazy { streamBadgeSettingsRepository },
            usenetPlaybackRef = lazy { usenetPlayback },
            usenetRepositoryRef = lazy { usenetRepository },
        )
    }

    val subtitleRepository: SubtitleRepositoryWorkflow by lazy {
        SubtitleRepositoryWorkflow(
            addonHttp = addonHttp,
            addonRepositoryRef = lazy { addonRepository },
            messages = ports.messages,
            videoHasher = ports.videoHasher,
        )
    }

    val supabaseEndpointConfig: SupabaseEndpointConfigWorkflow by lazy {
        SupabaseEndpointConfigWorkflow(
            serverConfigurationRepositoryRef = lazy { serverConfigurationRepository },
        )
    }

    val syncClientIdentity: SyncClientIdentityWorkflow by lazy {
        SyncClientIdentityWorkflow(
            syncClientIdentityStorage = stores.syncClientIdentityStore,
        )
    }

    val syncManager: SyncManagerWorkflow by lazy {
        SyncManagerWorkflow(
            wallClock = clock,
            trackingProviders = trackingProviders,
            addonRepositoryRef = lazy { addonRepository },
            authRepository = ports.session,
            collectionSyncServiceRef = lazy { collectionSyncService },
            homeCatalogSettingsSyncServiceRef = lazy { homeCatalogSettingsSyncService },
            libraryRepositoryRef = lazy { libraryRepository },
            mediaServerSyncRef = lazy { mediaServerSync },
            pluginRepositoryRef = lazy { pluginRepository },
            profileRepositoryRef = lazy { profileRepository },
            profileSettingsSyncRef = lazy { profileSettingsSync },
            providerCredentialSyncRef = lazy { providerCredentialSync },
            trackingSettingsRepositoryRef = lazy { trackingSettingsRepository },
            watchProgressSourceCoordinatorRef = lazy { watchProgressSourceCoordinator },
        )
    }

    val themeSettingsRepository: ThemeSettingsRepositoryWorkflow by lazy {
        ThemeSettingsRepositoryWorkflow(
            memberAccessRepositoryRef = lazy { memberAccessRepository },
            profileRepositoryRef = lazy { profileRepository },
            themeSettingsStorage = stores.themeSettingsStore,
        )
    }

    val tmdbCollectionSourceResolver: TmdbCollectionSourceResolverWorkflow by lazy {
        TmdbCollectionSourceResolverWorkflow(
            tmdbSettingsRepositoryRef = lazy { tmdbSettingsRepository },
            messages = ports.messages,
            addonHttp = addonHttp,
        )
    }

    val tmdbMdbListEpisodes: TmdbMdbListEpisodesWorkflow by lazy {
        TmdbMdbListEpisodesWorkflow(
            tmdbServiceRef = lazy { tmdbService },
            tmdbSettingsRepositoryRef = lazy { tmdbSettingsRepository },
            addonHttp = addonHttp,
        )
    }

    val tmdbMetadataService: TmdbMetadataServiceWorkflow by lazy {
        TmdbMetadataServiceWorkflow(
            tmdbServiceRef = lazy { tmdbService },
            tmdbSettingsRepositoryRef = lazy { tmdbSettingsRepository },
            trackingSettingsRepositoryRef = lazy { trackingSettingsRepository },
            messages = ports.messages,
            addonHttp = addonHttp,
        )
    }

    val tmdbService: TmdbServiceWorkflow by lazy {
        TmdbServiceWorkflow(
            tmdbSettingsRepositoryRef = lazy { tmdbSettingsRepository },
            addonHttp = addonHttp,
        )
    }

    val tmdbSettingsRepository: TmdbSettingsRepositoryWorkflow by lazy {
        TmdbSettingsRepositoryWorkflow(
            continueWatchingEnrichmentCacheRef = lazy { continueWatchingEnrichmentCache },
            metaDetailsRepositoryRef = lazy { metaDetailsRepository },
            profileRepositoryRef = lazy { profileRepository },
            tmdbSettingsStorage = stores.tmdbSettingsStore,
        )
    }

    val tmdbUsenetMetadataSource: TmdbUsenetMetadataSourceWorkflow by lazy {
        TmdbUsenetMetadataSourceWorkflow(
            usenetMetadataRef = lazy { usenetMetadata },
        )
    }

    val torboxApiClient: TorboxApiClientWorkflow by lazy {
        TorboxApiClientWorkflow(
            addonHttp = addonHttp,
        )
    }

    val trackingRatings: TrackingRatingsWorkflow by lazy {
        TrackingRatingsWorkflow(
            trackingProviders = trackingProviders,
            profileRepositoryRef = lazy { profileRepository },
            trackingSettingsRepositoryRef = lazy { trackingSettingsRepository },
        )
    }

    val trackingScrobbleCoordinator: TrackingScrobbleCoordinatorWorkflow by lazy {
        TrackingScrobbleCoordinatorWorkflow(
            trackingProviders = trackingProviders,
            profileRepositoryRef = lazy { profileRepository },
        )
    }

    val trackingSettingsRepository: TrackingSettingsRepositoryWorkflow by lazy {
        TrackingSettingsRepositoryWorkflow(
            traktSettingsRepositoryRef = lazy { traktSettingsRepository },
        )
    }

    val trailerPlaybackResolver: TrailerPlaybackResolverWorkflow by lazy {
        TrailerPlaybackResolverWorkflow(
            trailerExtraction = ports.trailers,
            trailerExtractionPlatform = ports.trailers,
        )
    }

    val traktAuthRepository: TraktAuthRepositoryWorkflow by lazy {
        TraktAuthRepositoryWorkflow(
            wallClock = clock,
            messages = ports.messages,
            trackingProviders = trackingProviders,
            watchedSnapshots = watchedSnapshots,
            profileRepositoryRef = lazy { profileRepository },
            traktAuthStorage = stores.traktAuthStore,
            addonHttp = addonHttp,
        )
    }

    val traktCommentsRepository: TraktCommentsRepositoryWorkflow by lazy {
        TraktCommentsRepositoryWorkflow(
            wallClock = clock,
            traktAuthRepositoryRef = lazy { traktAuthRepository },
            messages = ports.messages,
            addonHttp = addonHttp,
        )
    }

    val traktCommentsSettings: TraktCommentsSettingsWorkflow by lazy {
        TraktCommentsSettingsWorkflow(
            traktCommentsStorage = stores.traktCommentsStore,
        )
    }

    val traktEpisodeMappingService: TraktEpisodeMappingServiceWorkflow by lazy {
        TraktEpisodeMappingServiceWorkflow(
            metaDetailsRepositoryRef = lazy { metaDetailsRepository },
            traktAuthRepositoryRef = lazy { traktAuthRepository },
            addonHttp = addonHttp,
        )
    }

    val traktLibraryRepository: TraktLibraryRepositoryWorkflow by lazy {
        TraktLibraryRepositoryWorkflow(
            wallClock = clock,
            traktAuthRepositoryRef = lazy { traktAuthRepository },
            traktLibraryStorage = stores.traktLibraryStore,
            messages = ports.messages,
            addonHttp = addonHttp,
        )
    }

    val traktProgressRepository: TraktProgressRepositoryWorkflow by lazy {
        TraktProgressRepositoryWorkflow(
            wallClock = clock,
            watchedSnapshots = watchedSnapshots,
            continueWatchingPreferencesRepositoryRef = lazy { continueWatchingPreferencesRepository },
            metaDetailsRepositoryRef = lazy { metaDetailsRepository },
            tmdbServiceRef = lazy { tmdbService },
            traktAuthRepositoryRef = lazy { traktAuthRepository },
            traktEpisodeMappingServiceRef = lazy { traktEpisodeMappingService },
            traktSettingsRepositoryRef = lazy { traktSettingsRepository },
            messages = ports.messages,
            addonHttp = addonHttp,
        )
    }

    val traktPublicListSourceResolver: TraktPublicListSourceResolverWorkflow by lazy {
        TraktPublicListSourceResolverWorkflow(
            messages = ports.messages,
            addonHttp = addonHttp,
        )
    }

    val traktRelatedRepository: TraktRelatedRepositoryWorkflow by lazy {
        TraktRelatedRepositoryWorkflow(
            wallClock = clock,
            tmdbServiceRef = lazy { tmdbService },
            traktAuthRepositoryRef = lazy { traktAuthRepository },
            addonHttp = addonHttp,
        )
    }

    val traktScrobbleRepository: TraktScrobbleRepositoryWorkflow by lazy {
        TraktScrobbleRepositoryWorkflow(
            wallClock = clock,
            trackingProviders = trackingProviders,
            profileRepositoryRef = lazy { profileRepository },
            traktAuthRepositoryRef = lazy { traktAuthRepository },
            traktEpisodeMappingServiceRef = lazy { traktEpisodeMappingService },
            traktProgressRepositoryRef = lazy { traktProgressRepository },
            addonHttp = addonHttp,
        )
    }

    val traktSettingsRepository: TraktSettingsRepositoryWorkflow by lazy {
        TraktSettingsRepositoryWorkflow(
            authRepository = ports.session,
            profileRepositoryRef = lazy { profileRepository },
            profileSettingsWatchSourceOutboxRef = lazy { profileSettingsWatchSourceOutbox },
            simklSyncRepositoryRef = lazy { simklSyncRepository },
            traktSettingsStorage = stores.traktSettingsStore,
        )
    }

    val traktTrackingLibraryProvider: TraktTrackingLibraryProviderWorkflow by lazy {
        TraktTrackingLibraryProviderWorkflow(
            traktLibraryRepositoryRef = lazy { traktLibraryRepository },
        )
    }

    val traktTrackingProgressProvider: TraktTrackingProgressProviderWorkflow by lazy {
        TraktTrackingProgressProviderWorkflow(
            traktEpisodeMappingServiceRef = lazy { traktEpisodeMappingService },
            traktProgressRepositoryRef = lazy { traktProgressRepository },
        )
    }

    val traktWatchedSyncAdapter: TraktWatchedSyncAdapterWorkflow by lazy {
        TraktWatchedSyncAdapterWorkflow(
            watchedSnapshots = watchedSnapshots,
            tmdbServiceRef = lazy { tmdbService },
            traktAuthRepositoryRef = lazy { traktAuthRepository },
            traktEpisodeMappingServiceRef = lazy { traktEpisodeMappingService },
            addonHttp = addonHttp,
        )
    }

    val usenetMetadata: UsenetMetadataWorkflow by lazy {
        UsenetMetadataWorkflow(
            tmdbServiceRef = lazy { tmdbService },
            tmdbSettingsRepositoryRef = lazy { tmdbSettingsRepository },
            addonHttp = addonHttp,
        )
    }

    val usenetPlayback: UsenetPlaybackWorkflow by lazy {
        UsenetPlaybackWorkflow(
            profileRepositoryRef = lazy { profileRepository },
            streamLinkCacheRepositoryRef = lazy { streamLinkCacheRepository },
            usenetRepositoryRef = lazy { usenetRepository },
            messages = ports.messages,
        )
    }

    val usenetRepository: UsenetRepositoryWorkflow by lazy {
        UsenetRepositoryWorkflow(
            profileRepositoryRef = lazy { profileRepository },
        )
    }

    val watchProgressRepository: WatchProgressRepositoryWorkflow by lazy {
        WatchProgressRepositoryWorkflow(
            wallClock = clock,
            trackingProviders = trackingProviders,
            registerProviders = ::registerTrackingProviders,
            addonRepositoryRef = lazy { addonRepository },
            authRepository = ports.session,
            continueWatchingEnrichmentCacheRef = lazy { continueWatchingEnrichmentCache },
            continueWatchingPreferencesRepositoryRef = lazy { continueWatchingPreferencesRepository },
            metaDetailsRepositoryRef = lazy { metaDetailsRepository },
            profileRepositoryRef = lazy { profileRepository },
            trackingSettingsRepositoryRef = lazy { trackingSettingsRepository },
            watchProgressSourceCoordinatorRef = lazy { watchProgressSourceCoordinator },
            watchProgressStorage = stores.watchProgressStore,
            watchingActionsRef = lazy { watchingActions },
            syncAdapter = ports.remote.progressSync,
        )
    }

    val watchProgressSourceCoordinator: WatchProgressSourceCoordinatorWorkflow by lazy {
        WatchProgressSourceCoordinatorWorkflow(
            trackingProviders = trackingProviders,
            registerProviders = ::registerTrackingProviders,
            authRepository = ports.session,
            continueWatchingEnrichmentCacheRef = lazy { continueWatchingEnrichmentCache },
            profileRepositoryRef = lazy { profileRepository },
            trackingSettingsRepositoryRef = lazy { trackingSettingsRepository },
            watchProgressRepositoryRef = lazy { watchProgressRepository },
            watchedRepositoryRef = lazy { watchedRepository },
        )
    }

    val watchedRepository: WatchedRepositoryWorkflow by lazy {
        WatchedRepositoryWorkflow(
            wallClock = clock,
            trackingProviders = trackingProviders,
            registerProviders = ::registerTrackingProviders,
            addonEventDispatcherRef = lazy { addonEventDispatcher },
            authRepository = ports.session,
            continueWatchingPreferencesRepositoryRef = lazy { continueWatchingPreferencesRepository },
            profileRepositoryRef = lazy { profileRepository },
            serverWatchedRef = lazy { serverWatched },
            simklAnimeWatchedFallbackRef = lazy { simklAnimeWatchedFallback },
            trackingSettingsRepositoryRef = lazy { trackingSettingsRepository },
            watchedStorage = stores.watchedStore,
            syncAdapter = ports.remote.watchedSync,
        )
    }

    val watchingActions: WatchingActionsWorkflow by lazy {
        WatchingActionsWorkflow(
            wallClock = clock,
            metaDetailsRepositoryRef = lazy { metaDetailsRepository },
            watchProgressRepositoryRef = lazy { watchProgressRepository },
            watchedRepositoryRef = lazy { watchedRepository },
        )
    }

    val watchingState: WatchingStateWorkflow by lazy {
        WatchingStateWorkflow(
            simklAnimeWatchedFallbackRef = lazy { simklAnimeWatchedFallback },
        )
    }
}
