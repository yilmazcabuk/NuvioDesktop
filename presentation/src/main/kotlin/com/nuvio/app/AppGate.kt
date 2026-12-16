package com.nuvio.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.controller.ControllerFocusEngine
import com.nuvio.app.controller.ControllerManager
import com.nuvio.app.controller.ControllerScreenContext
import com.nuvio.app.controller.ControllerScreenType
import com.nuvio.app.core.auth.AuthState
import com.nuvio.app.core.network.NetworkCondition
import com.nuvio.app.core.sync.ProfileSettingsSyncWorkflow
import com.nuvio.app.core.ui.LocalVerticalBarPadding
import com.nuvio.app.core.ui.NuvioTokens
import com.nuvio.app.core.ui.PlatformBackHandler
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.addons.AddonRepositoryWorkflow
import com.nuvio.app.features.addons.enabledAddons
import com.nuvio.app.features.auth.AuthScreen
import com.nuvio.app.features.collection.CollectionRepositoryWorkflow
import com.nuvio.app.features.collection.CollectionSyncServiceWorkflow
import com.nuvio.app.features.downloads.DownloadsRepositoryWorkflow
import com.nuvio.app.features.home.HomeCatalogSettingsRepositoryWorkflow
import com.nuvio.app.features.library.LibraryRepositoryWorkflow
import com.nuvio.app.features.notifications.EpisodeReleaseNotificationsRepositoryWorkflow
import com.nuvio.app.features.p2p.P2pSettingsRepositoryWorkflow
import com.nuvio.app.features.player.PlayerSettingsRepositoryWorkflow
import com.nuvio.app.features.profiles.NuvioProfile
import com.nuvio.app.features.profiles.ProfileEditScreen
import com.nuvio.app.features.profiles.ProfileRepositoryWorkflow
import com.nuvio.app.features.profiles.ProfileSelectionScreen
import com.nuvio.app.features.profiles.RememberedStartup
import com.nuvio.app.features.profiles.rememberedStartup
import com.nuvio.app.features.settings.rememberPreloadedWordmark
import com.nuvio.app.features.settings.wordmarkResource
import com.nuvio.app.features.trakt.TraktAuthRepositoryWorkflow
import com.nuvio.app.features.trakt.TraktSettingsRepositoryWorkflow
import com.nuvio.app.features.watched.WatchedRepositoryWorkflow
import com.nuvio.app.features.watchprogress.ContinueWatchingEnrichmentCacheWorkflow
import com.nuvio.app.features.watchprogress.ContinueWatchingPreferencesRepositoryWorkflow
import com.nuvio.app.features.watchprogress.WatchProgressRepositoryWorkflow
import com.nuvio.app.navigation.AppRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal suspend fun warmProfileBoundRepositories(addonRepository: AddonRepositoryWorkflow, collectionRepository: CollectionRepositoryWorkflow, collectionSyncService: CollectionSyncServiceWorkflow, continueWatchingEnrichmentCache: ContinueWatchingEnrichmentCacheWorkflow, continueWatchingPreferencesRepository: ContinueWatchingPreferencesRepositoryWorkflow, downloadsRepository: DownloadsRepositoryWorkflow, episodeReleaseNotificationsRepository: EpisodeReleaseNotificationsRepositoryWorkflow, homeCatalogSettingsRepository: HomeCatalogSettingsRepositoryWorkflow, libraryRepository: LibraryRepositoryWorkflow, p2pSettingsRepository: P2pSettingsRepositoryWorkflow, playerSettingsRepository: PlayerSettingsRepositoryWorkflow, profileRepository: ProfileRepositoryWorkflow, profileSettingsSync: ProfileSettingsSyncWorkflow, traktAuthRepository: TraktAuthRepositoryWorkflow, traktSettingsRepository: TraktSettingsRepositoryWorkflow, watchProgressRepository: WatchProgressRepositoryWorkflow, watchedRepository: WatchedRepositoryWorkflow) {
    withContext(Dispatchers.Default) {
        addonRepository.initialize()
        collectionRepository.initialize()
        val enabledAddons = addonRepository.uiState.value.addons.enabledAddons()
        continueWatchingPreferencesRepository.ensureLoaded()
        downloadsRepository.ensureLoaded()
        episodeReleaseNotificationsRepository.ensureLoaded()
        homeCatalogSettingsRepository.syncCatalogs(enabledAddons)
        libraryRepository.ensureLoaded()
        p2pSettingsRepository.ensureLoaded()
        playerSettingsRepository.ensureLoaded()
        traktAuthRepository.ensureLoaded()
        traktSettingsRepository.ensureLoaded()
        watchedRepository.ensureLoaded()
        watchProgressRepository.ensureLoaded()
        continueWatchingEnrichmentCache.warm(profileRepository.activeProfileId)
        collectionSyncService.startObserving()
        profileSettingsSync.startObserving()
    }
}

private enum class AppGateScreen {
    Loading,
    Auth,
    ProfileSelection,
    ProfileEdit,
    Main,
}

@Composable
internal fun AppGate(
    initialTab: AppScreenTab,
    initialRoute: AppRoute,
    useNativeNavigation: Boolean,
    ownsAppRuntime: Boolean,
    bypassAppGate: Boolean,
    renderMainContent: Boolean,
    onNavigate: ((AppRoute, launchSingleTop: Boolean) -> Unit)?,
    onGoBack: (() -> Unit)?,
    onReplace: ((AppRoute) -> Unit)?,
    onActivate: ((AppScreenTab) -> Unit)?,
    onAppReady: ((Boolean) -> Unit)?,
    onMainContentMountChanged: ((Boolean) -> Unit)?,
    onMainContentVisibleChanged: ((Boolean) -> Unit)?,
    appGateController: AppGateController?,
) {
    val graph = com.nuvio.app.LocalGraph.current
    val wordmark = rememberPreloadedWordmark(launchWordmarkIcon)
    val launchIcon = LocalLaunchIcon.current
    if (bypassAppGate) {
        MainAppContent(
            initialTab = initialTab,
            initialRoute = initialRoute,
            useNativeNavigation = useNativeNavigation,
            ownsAppRuntime = ownsAppRuntime,
            onNavigate = onNavigate,
            onGoBack = onGoBack,
            onReplace = onReplace,
            onActivate = onActivate,
            appGateController = appGateController,
            onRootContentReady = appGateController?.let { controller ->
                controller::reportMainContentReady
            },
            onSwitchProfile = appGateController?.let { controller ->
                controller::requestProfileSelection
            } ?: {},
        )
        return
    }

    LaunchedEffect(Unit) {
        if (!ownsAppRuntime) return@LaunchedEffect
        graph.ports.session.initialize()
    }

    LaunchedEffect(Unit) {
        if (!ownsAppRuntime) return@LaunchedEffect
        graph.networkStatusRepository.ensureStarted()
        graph.memberAccessRepository.ensureStarted()
        graph.profileRepository.loadCachedProfiles()
        graph.avatarRepository.fetchAvatars()
    }

    val authState by graph.ports.session.state.collectAsStateWithLifecycle()
    val profileState by graph.profileRepository.state.collectAsStateWithLifecycle()
    val networkStatusUiState by remember {
        graph.networkStatusRepository.uiState
    }.collectAsStateWithLifecycle()

    LaunchedEffect(authState) {
        if (!ownsAppRuntime) return@LaunchedEffect
        graph.deviceSessionRegistration.registerIfAuthenticated(force = true)
    }

    var gateScreen by rememberSaveable { mutableStateOf(AppGateScreen.Loading.name) }
    var editingProfile by remember { mutableStateOf<NuvioProfile?>(null) }
    var startupUnlockProfileIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var autoSkipProfileSelection by rememberSaveable { mutableStateOf(false) }
    var profileSelectionLoading by rememberSaveable { mutableStateOf(false) }
    var pendingProfileIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var profilePreload by remember { mutableStateOf<Job?>(null) }
    var skipProfileSelectionEnterAnimation by remember { mutableStateOf(false) }
    var mainContentStarted by rememberSaveable { mutableStateOf(false) }
    var hoveredProfileColor by remember { mutableStateOf<Color?>(null) }
    var switchingProfile by remember { mutableStateOf<NuvioProfile?>(null) }
    var renderedContentReady by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var introPending by rememberSaveable {
        mutableStateOf(
            ownsAppRuntime && wordmark == launchIcon.wordmarkResource &&
                scope.coroutineContext[MotionDurationScale]?.scaleFactor != 0f,
        )
    }
    val externalMainContentReady = if (!renderMainContent && appGateController != null) {
        val ready by appGateController.mainContentReady.collectAsStateWithLifecycle()
        ready
    } else {
        false
    }

    fun startProfileSelection(profileIndex: Int) {
        pendingProfileIndex = profileIndex
        graph.themeSettingsRepository.applyProfileTheme(profileIndex)
        profilePreload = scope.launch { graph.profileRepository.preload(profileIndex) }
    }

    fun reportAppReady(ready: Boolean) {
        appGateController?.reportAppReady(ready)
        onAppReady?.invoke(ready)
    }

    LaunchedEffect(gateScreen, onAppReady) {
        if (gateScreen != AppGateScreen.Main.name) {
            reportAppReady(false)
        }
    }

    suspend fun selectProfile(profile: NuvioProfile, sync: Boolean) {
        if (!renderMainContent) {
            appGateController?.beginContentReload()
        }
        switchingProfile = profile
        try {
            graph.profileRepository.switchToProfile(profile.profileIndex)
            warmProfileBoundRepositories(graph.addonRepository, graph.collectionRepository, graph.collectionSyncService, graph.continueWatchingEnrichmentCache, graph.continueWatchingPreferencesRepository, graph.downloadsRepository, graph.episodeReleaseNotificationsRepository, graph.homeCatalogSettingsRepository, graph.libraryRepository, graph.p2pSettingsRepository, graph.playerSettingsRepository, graph.profileRepository, graph.profileSettingsSync, graph.traktAuthRepository, graph.traktSettingsRepository, graph.watchProgressRepository, graph.watchedRepository)
            if (sync) {
                withContext(Dispatchers.Default) {
                    graph.syncManager.pullAllForProfile(profile.profileIndex)
                }
            }
        } finally {
            switchingProfile = null
        }
    }

    LaunchedEffect(gateScreen, renderMainContent, onMainContentMountChanged) {
        if (renderMainContent) return@LaunchedEffect
        when (gateScreen) {
            AppGateScreen.Main.name -> {
                mainContentStarted = true
                onMainContentMountChanged?.invoke(true)
            }
            AppGateScreen.Loading.name,
            AppGateScreen.Auth.name,
            -> {
                mainContentStarted = false
                appGateController?.reportMainContentReady(false)
                onMainContentMountChanged?.invoke(false)
            }
            else -> onMainContentMountChanged?.invoke(mainContentStarted)
        }
    }

    LaunchedEffect(appGateController, renderMainContent) {
        if (renderMainContent) return@LaunchedEffect
        appGateController?.profileSelectionRequests?.collect {
            autoSkipProfileSelection = false
            profileSelectionLoading = false
            skipProfileSelectionEnterAnimation = true
            gateScreen = AppGateScreen.ProfileSelection.name
        }
    }

    LaunchedEffect(externalMainContentReady, renderMainContent) {
        if (!renderMainContent && externalMainContentReady) {
            profileSelectionLoading = false
        }
    }

    LaunchedEffect(
        renderMainContent,
        gateScreen,
        externalMainContentReady,
        introPending,
        onMainContentVisibleChanged,
    ) {
        if (!renderMainContent) {
            onMainContentVisibleChanged?.invoke(
                gateScreen == AppGateScreen.Main.name && externalMainContentReady && !introPending,
            )
        }
    }

    fun completeProfileSelection() {
        val profileIndex = pendingProfileIndex ?: return
        scope.launch {
            profilePreload?.join()
            if (pendingProfileIndex != profileIndex) return@launch
            pendingProfileIndex = null
            profilePreload = null
            val profile = graph.profileRepository.state.value.profiles
                .firstOrNull { it.profileIndex == profileIndex }
            if (profile == null) {
                graph.themeSettingsRepository.onProfileChanged()
                profileSelectionLoading = false
                return@launch
            }
            selectProfile(profile, sync = authState is AuthState.Authenticated)
            gateScreen = AppGateScreen.Main.name
            if (!renderMainContent) {
                onActivate?.invoke(AppScreenTab.Home)
            }
        }
    }

    suspend fun handleRememberedStartup(profiles: List<NuvioProfile>, sync: Boolean): Boolean {
        val state = graph.profileRepository.state.value
        when (val startup = rememberedStartup(
            profiles, state.rememberLastProfileEnabled, state.hasEverSelectedProfile, graph.profileRepository.activeProfileId,
        )) {
            RememberedStartup.None -> {
                startupUnlockProfileIndex = null
                return false
            }
            is RememberedStartup.Enter -> {
                startupUnlockProfileIndex = null
                selectProfile(startup.profile, sync)
                gateScreen = AppGateScreen.Main.name
                autoSkipProfileSelection = false
            }
            is RememberedStartup.Unlock -> {
                startupUnlockProfileIndex = startup.profile.profileIndex
                autoSkipProfileSelection = true
                gateScreen = AppGateScreen.ProfileSelection.name
            }
        }
        return true
    }

    suspend fun enterProfileGate(profiles: List<NuvioProfile>, syncOnEnter: Boolean) {
        profileSelectionLoading = false
        if (profiles.isEmpty()) {
            autoSkipProfileSelection = true
            gateScreen = AppGateScreen.ProfileSelection.name
            return
        }

        if (handleRememberedStartup(profiles, syncOnEnter)) return

        autoSkipProfileSelection = true
        if (profiles.size == 1) {
            val onlyProfile = profiles.first()
            if (onlyProfile.pinEnabled) {
                gateScreen = AppGateScreen.ProfileSelection.name
                return
            }
            selectProfile(onlyProfile, sync = syncOnEnter)
            gateScreen = AppGateScreen.Main.name
            autoSkipProfileSelection = false
        } else {
            gateScreen = AppGateScreen.ProfileSelection.name
        }
    }

    // Entering with the cached profiles runs outside the effect below. That effect restarts
    // whenever the network condition settles (Unknown -> Checking -> Online) or the session is
    // validated, and each restart used to cancel the profile switch and start it over, so the
    // app only showed its content after the server had answered.
    var cachedProfileEntry by remember { mutableStateOf<Job?>(null) }

    fun enterWithCachedProfiles(cachedProfiles: List<NuvioProfile>) {
        if (cachedProfileEntry?.isActive == true) return
        cachedProfileEntry = scope.launch {
            enterProfileGate(cachedProfiles, syncOnEnter = false)
        }
    }

    LaunchedEffect(authState, networkStatusUiState.condition, profileState.profiles) {
        val cachedProfiles = profileState.profiles
        val hasCachedProfileAccess =
            cachedProfiles.isNotEmpty() &&
                authState !is AuthState.Authenticated
        val allowCachedProfileAccess =
            hasCachedProfileAccess &&
                (
                    networkStatusUiState.condition != NetworkCondition.Online ||
                        gateScreen != AppGateScreen.Auth.name
                )

        when (authState) {
            is AuthState.Loading -> {
                if (hasCachedProfileAccess) {
                    enterWithCachedProfiles(cachedProfiles)
                } else {
                    gateScreen = AppGateScreen.Loading.name
                }
            }
            is AuthState.Unauthenticated -> {
                if (allowCachedProfileAccess) {
                    enterWithCachedProfiles(cachedProfiles)
                } else {
                    cachedProfileEntry?.cancel()
                    graph.profileRepository.clearInMemory()
                    profileSelectionLoading = false
                    gateScreen = AppGateScreen.Auth.name
                }
            }
            is AuthState.Authenticated -> {
                val authenticatedState = authState as AuthState.Authenticated
                graph.profileRepository.ensureLoaded(authenticatedState.userId)
                // An entry with the cached profile that is still running selects the same
                // profile; let it finish rather than switching to it again. The main content
                // pulls the profile from the server once the session is authenticated.
                cachedProfileEntry?.join()
                if (gateScreen == AppGateScreen.Loading.name || gateScreen == AppGateScreen.Auth.name) {
                    enterProfileGate(graph.profileRepository.state.value.profiles, syncOnEnter = true)
                }
            }
        }
    }

    LaunchedEffect((authState as? AuthState.Authenticated)?.userId) {
        val authenticatedState = authState as? AuthState.Authenticated ?: return@LaunchedEffect
        graph.profileRepository.ensureLoaded(authenticatedState.userId)
        graph.profileRepository.pullProfiles()
    }

    LaunchedEffect(
        gateScreen,
        autoSkipProfileSelection,
        profileState.profiles,
        profileState.hasEverSelectedProfile,
        profileState.rememberLastProfileEnabled,
        profileState.activeProfile?.profileIndex,
        profileState.activeProfile?.pinEnabled,
    ) {
        if (
            autoSkipProfileSelection &&
            gateScreen == AppGateScreen.ProfileSelection.name
        ) {
            if (handleRememberedStartup(profileState.profiles, sync = true)) return@LaunchedEffect

            if (profileState.profiles.size != 1) return@LaunchedEffect

            val onlyProfile = profileState.profiles.first()
            if (onlyProfile.pinEnabled) return@LaunchedEffect

            selectProfile(onlyProfile, sync = true)
            gateScreen = AppGateScreen.Main.name
            autoSkipProfileSelection = false
        }
    }

    val mainContentReady = if (renderMainContent) renderedContentReady else externalMainContentReady
    val launchScreenVisible = introPending || when (gateScreen) {
        AppGateScreen.Loading.name, AppGateScreen.ProfileSelection.name -> true
        AppGateScreen.Main.name -> profileSelectionLoading || !mainContentReady
        else -> false
    }
    val launchScreenState = remember {
        MutableTransitionState(launchScreenVisible)
    }
    launchScreenState.targetState = launchScreenVisible
    var launchScreenShowsProfiles by remember { mutableStateOf(false) }
    if (launchScreenVisible) {
        launchScreenShowsProfiles =
            !introPending && gateScreen == AppGateScreen.ProfileSelection.name && !profileSelectionLoading
    }

    LaunchedEffect(
        renderMainContent,
        gateScreen,
        externalMainContentReady,
        profileSelectionLoading,
        launchScreenState.currentState,
        launchScreenState.isIdle,
        onAppReady,
    ) {
        if (renderMainContent) return@LaunchedEffect
        val launchScreenHidden = launchScreenState.isIdle && !launchScreenState.currentState
        reportAppReady(
            gateScreen == AppGateScreen.Main.name &&
                externalMainContentReady &&
                !profileSelectionLoading &&
                launchScreenHidden,
        )
    }

    val showAuth = gateScreen == AppGateScreen.Auth.name
    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = if (introPending && showAuth) AppGateScreen.Loading.name else gateScreen,
            label = "app_gate",
            transitionSpec = {
                val enter = if (targetState == AppGateScreen.Main.name) {
                    EnterTransition.None
                } else {
                    fadeIn(tween(400)) + scaleIn(tween(400), initialScale = 0.94f)
                }
                enter.togetherWith(fadeOut(tween(250)))
            },
        ) { currentGate ->
            when (currentGate) {
                AppGateScreen.Loading.name,
                AppGateScreen.ProfileSelection.name,
                -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.nuvio.colors.background),
                    )
                }
                AppGateScreen.Auth.name -> {
                    AuthScreen(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.nuvio.colors.background)
                            .padding(LocalVerticalBarPadding.current),
                    )
                }
                AppGateScreen.ProfileEdit.name -> {
                    PlatformBackHandler(enabled = gateScreen == AppGateScreen.ProfileEdit.name) {
                        gateScreen = AppGateScreen.ProfileSelection.name
                    }
                    ProfileEditScreen(
                        profile = editingProfile,
                        onBack = { gateScreen = AppGateScreen.ProfileSelection.name },
                        onSaved = { gateScreen = AppGateScreen.ProfileSelection.name },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                AppGateScreen.Main.name -> {
                    if (renderMainContent) {
                        DisposableEffect(Unit) {
                            onDispose { renderedContentReady = false }
                        }
                        MainAppContent(
                            initialTab = initialTab,
                            initialRoute = initialRoute,
                            useNativeNavigation = useNativeNavigation,
                            ownsAppRuntime = ownsAppRuntime,
                            onNavigate = onNavigate,
                            onGoBack = onGoBack,
                            onReplace = onReplace,
                            onActivate = onActivate,
                            appGateController = appGateController,
                            onRootContentReady = { ready ->
                                renderedContentReady = ready
                                if (ready) {
                                    profileSelectionLoading = false
                                }
                                onAppReady?.invoke(
                                    ready && gateScreen == AppGateScreen.Main.name,
                                )
                            },
                            onSwitchProfile = {
                                autoSkipProfileSelection = false
                                profileSelectionLoading = false
                                skipProfileSelectionEnterAnimation = false
                                gateScreen = AppGateScreen.ProfileSelection.name
                            },
                        )
                    }
                }
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visibleState = launchScreenState,
            enter = if (skipProfileSelectionEnterAnimation) {
                EnterTransition.None
            } else {
                fadeIn(tween(400))
            },
            exit = fadeOut(
                tween(if (showAuth) NuvioTokens.Motion.fastMillis else NuvioTokens.Motion.slowMillis),
            ),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(NuvioTokens.Z.dialog),
        ) {
            if (gateScreen == AppGateScreen.ProfileSelection.name || profileSelectionLoading) {
                // The picker is a Compose-owned screen: keep the spatial engine out of it so its
                // selection never activates items on the main content hidden underneath the gate.
                DisposableEffect(Unit) {
                    ControllerFocusEngine.deferNavigationToCompose = true
                    ControllerFocusEngine.clearFocus()
                    val previousContext = ControllerManager.screenContext.value
                    ControllerManager.updateScreenContext(
                        ControllerScreenContext(
                            screenType = ControllerScreenType.ProfileSelection,
                            canNavigateBack = !autoSkipProfileSelection,
                            selectLabel = "Select",
                            backLabel = if (!autoSkipProfileSelection) "Back" else "Home",
                        ),
                    )
                    onDispose {
                        ControllerFocusEngine.deferNavigationToCompose = false
                        ControllerManager.updateScreenContext(previousContext)
                    }
                }
            }
            LaunchScreen(
                profile = switchingProfile
                    ?: pendingProfileIndex
                        ?.let { index -> profileState.profiles.firstOrNull { it.profileIndex == index } }
                    ?: profileState.activeProfile
                    ?: profileState.profiles.firstOrNull(),
                backdropVisible = !introPending && !showAuth && gateScreen != AppGateScreen.Loading.name,
                backdropColor = hoveredProfileColor,
                showProfiles = launchScreenShowsProfiles,
                playIntro = introPending,
                onIntroFinished = { introPending = false },
                onLoadingShown = ::completeProfileSelection,
                modifier = Modifier.fillMaxSize(),
            ) {
                val onBack: (() -> Unit)? = if (!autoSkipProfileSelection) {
                    {
                        skipProfileSelectionEnterAnimation = false
                        gateScreen = AppGateScreen.Main.name
                    }
                } else {
                    null
                }
                PlatformBackHandler(
                    enabled = gateScreen == AppGateScreen.ProfileSelection.name && !profileSelectionLoading,
                ) {
                    onBack?.invoke()
                }
                ProfileSelectionScreen(
                    onProfileSelected = { profile ->
                        if (
                            !profileSelectionLoading &&
                            (autoSkipProfileSelection || profile.profileIndex != graph.profileRepository.state.value.activeProfile?.profileIndex)
                        ) {
                            profileSelectionLoading = true
                            skipProfileSelectionEnterAnimation = false
                            startupUnlockProfileIndex = null
                            startProfileSelection(profile.profileIndex)
                        }
                    },
                    onEditProfile = { profile ->
                        editingProfile = profile
                        skipProfileSelectionEnterAnimation = false
                        gateScreen = AppGateScreen.ProfileEdit.name
                    },
                    onAddProfile = {
                        editingProfile = null
                        skipProfileSelectionEnterAnimation = false
                        gateScreen = AppGateScreen.ProfileEdit.name
                    },
                    startupUnlockProfileIndex = startupUnlockProfileIndex,
                    interactionEnabled = !profileSelectionLoading,
                    onBack = onBack,
                    activeProfileIndex = if (autoSkipProfileSelection) null else profileState.activeProfile?.profileIndex,
                    onHoverColorChange = { hoveredProfileColor = it },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}
