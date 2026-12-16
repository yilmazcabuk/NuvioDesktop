package com.nuvio.app.features.settings

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.LocalTitleBarSearch
import com.nuvio.app.controller.ControllerFocusEngine
import com.nuvio.app.controller.ControllerManager
import com.nuvio.app.core.build.AppFeaturePolicy
import com.nuvio.app.core.ui.AppTheme
import com.nuvio.app.core.ui.ContentEntry
import com.nuvio.app.core.ui.LocalNuvioBottomNavigationOverlayPadding
import com.nuvio.app.core.ui.LocalScreenActive
import com.nuvio.app.core.ui.NuvioDesktopVerticalScrollbar
import com.nuvio.app.core.ui.NuvioReorderableLazyColumn
import com.nuvio.app.core.ui.NuvioScreen
import com.nuvio.app.core.ui.NuvioScreenHeader
import com.nuvio.app.core.ui.PlatformBackHandler
import com.nuvio.app.core.ui.PosterCardStyleUiState
import com.nuvio.app.core.ui.ScreenActivityEffect
import com.nuvio.app.core.ui.nuvioContentEntry
import com.nuvio.app.core.ui.nuvioDesktopDragScroll
import com.nuvio.app.features.addons.AddonListRow
import com.nuvio.app.features.addons.enabledAddons
import com.nuvio.app.features.addons.firstEnabledManifestError
import com.nuvio.app.features.addons.hasPendingEnabledManifests
import com.nuvio.app.features.addons.isWaitingForFirstEnabledManifest
import com.nuvio.app.features.addons.rememberAddonListRows
import com.nuvio.app.features.debrid.DebridSettings
import com.nuvio.app.features.details.MetaScreenSettingsUiState
import com.nuvio.app.features.home.HomeCatalogSettingsItem
import com.nuvio.app.features.home.buildAddonCatalogRefreshSignature
import com.nuvio.app.features.mdblist.MdbListSettings
import com.nuvio.app.features.notifications.EpisodeReleaseNotificationsUiState
import com.nuvio.app.features.p2p.P2pSettingsRepositoryWorkflow
import com.nuvio.app.features.simkl.SimklAuthUiState
import com.nuvio.app.features.tmdb.TmdbSettings
import com.nuvio.app.features.tracking.TrackingSettingsUiState
import com.nuvio.app.features.trakt.TraktAuthUiState
import com.nuvio.app.features.usenet.UsenetRepositoryWorkflow
import com.nuvio.app.features.watchprogress.ContinueWatchingPreferencesUiState
import com.nuvio.app.isDesktop
import com.nuvio.app.navigation.LocalUseNativeNavigation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.compose_settings_page_root
import org.jetbrains.compose.resources.stringResource

private val SettingsSearchRevealThreshold = 28.dp
private const val SettingsSearchRevealAnimationMillis = 240L
private const val SettingsSearchRevealHapticDelayMillis = 90L

@Composable
private fun watchPartyRow(onClick: () -> Unit): (() -> Unit)? {
    val graph = com.nuvio.app.LocalGraph.current
    val available by graph.partyRepository.available.collectAsStateWithLifecycle()
    return onClick.takeIf { available }
}

private fun SettingsPage.isEnabledByPolicy(p2pSettingsRepository: P2pSettingsRepositoryWorkflow, usenetRepository: UsenetRepositoryWorkflow): Boolean =
    when (this) {
        SettingsPage.SupportersContributors -> AppFeaturePolicy.supportersContributorsPageEnabled
        SettingsPage.PlaybackP2p -> p2pSettingsRepository.isVisible
        SettingsPage.Usenet, SettingsPage.UsenetSorting, SettingsPage.UsenetDiagnostics, SettingsPage.UsenetStats ->
            usenetRepository.isSupported
        SettingsPage.PlaybackPlayer -> playerSelectionAvailable
        SettingsPage.PlaybackBuffer -> false
        SettingsPage.Notifications -> AppFeaturePolicy.notificationsEnabled
        else -> true
    }

@Composable
private fun settingsPageTitles(): Map<SettingsPage, String> {
    val titles = mutableMapOf<SettingsPage, String>()
    for (page in SettingsPage.entries) {
        titles[page] = stringResource(page.titleRes)
    }
    return titles
}

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    topChromePadding: Dp? = null,
    rootActionRequests: Flow<Unit> = emptyFlow(),
    initialPageName: String = SettingsPage.Root.name,
    requestedPageName: String? = null,
    onRequestedPageConsumed: () -> Unit = {},
    rootActionsEnabled: Boolean = true,
    isSelectedTab: Boolean = true,
    onNavigatePage: ((pageName: String, title: String) -> Unit)? = null,
    onExternalBack: (() -> Unit)? = null,
    showInternalHeader: Boolean = true,
    onSwitchProfile: (() -> Unit)? = null,
    onHomescreenClick: () -> Unit = {},
    onCatalogsClick: () -> Unit = {},
    onMetaScreenClick: () -> Unit = {},
    onContinueWatchingClick: () -> Unit = {},
    onAddonsClick: () -> Unit = {},
    onPluginsClick: () -> Unit = {},
    onAccountClick: () -> Unit = {},
    onSupportersContributorsClick: () -> Unit = {},
    onLicensesAttributionsClick: () -> Unit = {},
    onCheckForUpdatesClick: (() -> Unit)? = null,
    onTestUpdateBannerClick: (() -> Unit)? = null,
    onCollectionsClick: () -> Unit = {},
    onWatchPartyClick: () -> Unit = {},
) {
    val screenDesktop = com.nuvio.app.LocalDesktop.current
    val graph = com.nuvio.app.LocalGraph.current
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
    ) {
        val screenActive = LocalScreenActive.current
        val pageStateHolder = rememberSaveableStateHolder()

        val selectedTheme by remember {
            graph.themeSettingsRepository.ensureLoaded()
            graph.themeSettingsRepository.selectedTheme
        }.collectAsStateWithLifecycle()
        val amoledEnabled by remember { graph.themeSettingsRepository.amoledEnabled }.collectAsStateWithLifecycle()
        val useNativeNavigation = LocalUseNativeNavigation.current
        val selectedAppLanguage by remember { graph.themeSettingsRepository.selectedAppLanguage }.collectAsStateWithLifecycle()
        val appIconState by remember {
            graph.appIconRepository.ensureLoaded()
            graph.appIconRepository.state
        }.collectAsStateWithLifecycle()
        val appIconScope = rememberCoroutineScope()
        val onAppIconSelected: (AppIconOption) -> Unit = { icon ->
            appIconScope.launch { graph.appIconRepository.select(icon) }
        }
        val tmdbSettings by remember {
            graph.tmdbSettingsRepository.ensureLoaded()
            graph.tmdbSettingsRepository.uiState
        }.collectAsStateWithLifecycle()
        val mdbListSettings by remember {
            graph.mdbListSettingsRepository.ensureLoaded()
            graph.mdbListSettingsRepository.uiState
        }.collectAsStateWithLifecycle()
        val debridSettings by remember {
            graph.debridSettingsRepository.ensureLoaded()
            graph.debridSettingsRepository.uiState
        }.collectAsStateWithLifecycle()
        val traktAuthUiState by remember {
            graph.traktAuthRepository.ensureLoaded()
            graph.traktAuthRepository.uiState
        }.collectAsStateWithLifecycle()
        val simklAuthUiState by remember {
            graph.simklAuthRepository.ensureLoaded()
            graph.simklAuthRepository.uiState
        }.collectAsStateWithLifecycle()
        val traktCommentsEnabled by remember {
            graph.traktCommentsSettings.ensureLoaded()
            graph.traktCommentsSettings.enabled
        }.collectAsStateWithLifecycle()
        val mdbListConnected by remember {
            graph.mdbListTracker.ensureLoaded()
            graph.mdbListTracker.isAuthenticated
        }.collectAsStateWithLifecycle()
        val trackingSettingsUiState by remember {
            graph.trackingSettingsRepository.ensureLoaded()
            graph.trackingSettingsRepository.uiState
        }.collectAsStateWithLifecycle()
        val addonsUiState by remember {
            graph.addonRepository.initialize()
            graph.addonRepository.uiState
        }.collectAsStateWithLifecycle()
        val homescreenCatalogRefreshKey = remember(addonsUiState.addons) {
            buildAddonCatalogRefreshSignature(addonsUiState.addons)
        }
        val addonManifestsLoading = addonsUiState.addons.hasPendingEnabledManifests()
        val addonManifestErrorMessage = addonsUiState.addons.firstEnabledManifestError()
        val homescreenSettingsUiState by remember {
            graph.homeCatalogSettingsRepository.snapshot()
            graph.homeCatalogSettingsRepository.uiState
        }.collectAsStateWithLifecycle()
        val collections by graph.collectionRepository.collections.collectAsStateWithLifecycle()
        val addonListRows = rememberAddonListRows()
        val metaScreenSettingsUiState by remember {
            graph.metaScreenSettingsRepository.ensureLoaded()
            graph.metaScreenSettingsRepository.uiState
        }.collectAsStateWithLifecycle()
        val continueWatchingPreferencesUiState by remember {
            graph.continueWatchingPreferencesRepository.ensureLoaded()
            graph.continueWatchingPreferencesRepository.uiState
        }.collectAsStateWithLifecycle()
        val posterCardStyleUiState by remember {
            graph.posterCardStyleRepository.ensureLoaded()
            graph.posterCardStyleRepository.uiState
        }.collectAsStateWithLifecycle()
        val episodeReleaseNotificationsUiState by remember {
            graph.episodeReleaseNotificationsRepository.ensureLoaded()
            graph.episodeReleaseNotificationsRepository.uiState
        }.collectAsStateWithLifecycle()
        val profileSettingsState by remember {
            graph.profileRepository.state
        }.collectAsStateWithLifecycle()

        LaunchedEffect(homescreenCatalogRefreshKey) {
            val enabledAddons = addonsUiState.addons.enabledAddons()
            if (!enabledAddons.isWaitingForFirstEnabledManifest()) {
                graph.homeCatalogSettingsRepository.syncCatalogs(enabledAddons)
            }
        }

        LaunchedEffect(Unit) {
            graph.collectionRepository.initialize()
        }

        LaunchedEffect(collections) {
            graph.homeCatalogSettingsRepository.syncCollections(collections)
        }

        val initialPage = remember(initialPageName) {
            runCatching { SettingsPage.valueOf(initialPageName) }
                .getOrDefault(SettingsPage.Root)
                .takeIf { it.isEnabledByPolicy(graph.p2pSettingsRepository, graph.usenetRepository) }
                ?: SettingsPage.Root
        }
        var currentPage by rememberSaveable(initialPageName) { mutableStateOf(initialPage.name) }
        val scrollToTopRequests = remember { MutableSharedFlow<Unit>(extraBufferCapacity = 1) }
        val pageTitles = if (onNavigatePage != null) settingsPageTitles() else emptyMap()
        val page = remember(currentPage) {
            runCatching { SettingsPage.valueOf(currentPage) }
                .getOrDefault(SettingsPage.Root)
                .takeIf { it.isEnabledByPolicy(graph.p2pSettingsRepository, graph.usenetRepository) }
                ?: SettingsPage.Root
        }
        val titleSearch = LocalTitleBarSearch.current
        val queryState = titleSearch?.settingsQuery ?: rememberSaveable { mutableStateOf("") }
        var searchQuery by queryState
        if (titleSearch != null && isSelectedTab) {
            DisposableEffect(titleSearch) {
                titleSearch.openSettingsSearch = { currentPage = SettingsPage.Root.name }
                onDispose { titleSearch.openSettingsSearch = null }
            }
        }
        var searchResultPage by rememberSaveable { mutableStateOf<String?>(null) }
        val searching = isDesktop && page == SettingsPage.Root && searchQuery.isNotEmpty()
        val previousPage = if (isDesktop && searchQuery.isNotEmpty() && page.name == searchResultPage) {
            SettingsPage.Root
        } else {
            page.previousPage()
        }

        // Settings sub-pages are Compose-driven; seed a focus target so arrows/Return work right
        // after opening a page (previously there was no ring and Return did nothing).
        val focusManager = LocalFocusManager.current
        LaunchedEffect(page) {
            if (screenDesktop.controllerFocusEngine.hasInteractiveContent) return@LaunchedEffect
            if (!screenDesktop.controllerManager.isNavigationActive.value) return@LaunchedEffect
            delay(200)
            // Seed the new page's content even if the sidebar still holds focus, so Return works.
            focusManager.clearFocus(force = true)
            if (!screenDesktop.contentEntry.request()) focusManager.moveFocus(FocusDirection.Next)
        }

        fun openPage(targetPage: SettingsPage) {
            if (!targetPage.isEnabledByPolicy(graph.p2pSettingsRepository, graph.usenetRepository)) return
            val externalNavigator = onNavigatePage
            if (externalNavigator == null) {
                if (searching && targetPage != SettingsPage.Root) searchResultPage = targetPage.name
                currentPage = targetPage.name
                return
            }
            if (targetPage == SettingsPage.Root && onExternalBack != null) {
                onExternalBack()
                return
            }
            externalNavigator(
                targetPage.name,
                pageTitles.getValue(targetPage),
            )
        }

        fun navigateBack() {
            if (searching) {
                searchQuery = ""
                return
            }
            val parentPage = previousPage ?: return
            if (onNavigatePage != null && onExternalBack != null) {
                onExternalBack()
            } else {
                currentPage = parentPage.name
            }
        }

        val openHomescreen = if (onNavigatePage != null) {
            { openPage(SettingsPage.Homescreen) }
        } else {
            onHomescreenClick
        }
        val openCatalogs = if (onNavigatePage != null) {
            { openPage(SettingsPage.Catalogs) }
        } else {
            onCatalogsClick
        }
        val openMetaScreen = if (onNavigatePage != null) {
            { openPage(SettingsPage.MetaScreen) }
        } else {
            onMetaScreenClick
        }
        val openContinueWatching = if (onNavigatePage != null) {
            { openPage(SettingsPage.ContinueWatching) }
        } else {
            onContinueWatchingClick
        }
        val openAddons = if (onNavigatePage != null) {
            { openPage(SettingsPage.Addons) }
        } else {
            onAddonsClick
        }
        val openPlugins = if (onNavigatePage != null) {
            { openPage(SettingsPage.Plugins) }
        } else {
            onPluginsClick
        }
        val openAccount = if (onNavigatePage != null) {
            { openPage(SettingsPage.Account) }
        } else {
            onAccountClick
        }
        val openSupportersContributors = if (onNavigatePage != null) {
            { openPage(SettingsPage.SupportersContributors) }
        } else {
            onSupportersContributorsClick
        }
        val openLicensesAttributions = if (onNavigatePage != null) {
            { openPage(SettingsPage.LicensesAttributions) }
        } else {
            onLicensesAttributionsClick
        }

        LaunchedEffect(page, currentPage) {
            if (page.name != currentPage) {
                currentPage = page.name
            }
        }

        ScreenActivityEffect(rootActionRequests, rootActionsEnabled, page, searching) { active ->
            if (!active || !rootActionsEnabled) return@ScreenActivityEffect
            rootActionRequests.collect {
                if (previousPage != null || searching) {
                    navigateBack()
                } else {
                    scrollToTopRequests.tryEmit(Unit)
                }
            }
        }

        ScreenActivityEffect(requestedPageName, rootActionsEnabled) { active ->
            if (!active || !rootActionsEnabled) return@ScreenActivityEffect
            val requestedPage = requestedPageName ?: return@ScreenActivityEffect
            val targetPage = runCatching { SettingsPage.valueOf(requestedPage) }.getOrNull()
            if (targetPage == null || !targetPage.isEnabledByPolicy(graph.p2pSettingsRepository, graph.usenetRepository)) {
                onRequestedPageConsumed()
                return@ScreenActivityEffect
            }
            openPage(targetPage)
            onRequestedPageConsumed()
        }

        // Re-register on every page change so the active page's handler is on top of the Escape
        // stack (the row focus otherwise kept an older registration active).
        key(page) {
            PlatformBackHandler(
                enabled = screenActive && isSelectedTab && (previousPage != null || searching) &&
                    (rootActionsEnabled || onExternalBack != null),
                onBack = ::navigateBack,
            )
        }

        if (isSelectedTab || page == SettingsPage.Root) {
            pageStateHolder.SaveableStateProvider("content") {
                if (maxWidth >= 960.dp) {
                    TabletSettingsScreen(
                        page = page,
                        topChromePadding = topChromePadding,
                        scrollToTopRequests = scrollToTopRequests,
                        settingsSearchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        onPageChange = ::openPage,
                        onNavigateBack = ::navigateBack,
                        showInternalHeader = showInternalHeader,
                        rememberLastProfileEnabled = profileSettingsState.rememberLastProfileEnabled,
                        selectedTheme = selectedTheme,
                        onThemeSelected = graph.themeSettingsRepository::setTheme,
                        amoledEnabled = amoledEnabled,
                        onAmoledToggle = graph.themeSettingsRepository::setAmoled,
                        appIconState = appIconState,
                        onAppIconSelected = onAppIconSelected,
                        onAppIconFailureDismissed = graph.appIconRepository::clearFailure,
                        selectedAppLanguage = selectedAppLanguage,
                        onAppLanguageSelected = graph.themeSettingsRepository::setAppLanguage,
                        episodeReleaseNotificationsUiState = episodeReleaseNotificationsUiState,
                        tmdbSettings = tmdbSettings,
                        mdbListSettings = mdbListSettings,
                        debridSettings = debridSettings,
                        traktAuthUiState = traktAuthUiState,
                        simklAuthUiState = simklAuthUiState,
                        traktCommentsEnabled = traktCommentsEnabled,
                        mdbListConnected = mdbListConnected,
                        trackingSettingsUiState = trackingSettingsUiState,
                        homescreenHeroEnabled = homescreenSettingsUiState.heroEnabled,
                        homescreenShowCatalogType = homescreenSettingsUiState.showCatalogType,
                        homescreenHideUnreleasedContent = homescreenSettingsUiState.hideUnreleasedContent,
                        homescreenFollowAddonsOrder = homescreenSettingsUiState.followAddonsOrder,
                        homescreenItems = homescreenSettingsUiState.items,
                        homescreenCatalogLoading = addonManifestsLoading,
                        homescreenCatalogErrorMessage = addonManifestErrorMessage,
                        addonListRows = addonListRows,
                        metaScreenSettingsUiState = metaScreenSettingsUiState,
                        continueWatchingPreferencesUiState = continueWatchingPreferencesUiState,
                        posterCardStyleUiState = posterCardStyleUiState,
                        onSwitchProfile = onSwitchProfile,
                        onSupportersContributorsClick = openSupportersContributors,
                        onLicensesAttributionsClick = openLicensesAttributions,
                        onCheckForUpdatesClick = onCheckForUpdatesClick,
                        onTestUpdateBannerClick = onTestUpdateBannerClick,
                        onCollectionsClick = onCollectionsClick,
                        onWatchPartyClick = onWatchPartyClick,
                    )
                } else {
                    MobileSettingsScreen(
                        page = page,
                        isTabletLayout = maxWidth >= 768.dp,
                        topChromePadding = topChromePadding,
                        scrollToTopRequests = scrollToTopRequests,
                        settingsSearchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        onPageChange = ::openPage,
                        onNavigateBack = ::navigateBack,
                        showInternalHeader = showInternalHeader,
                        rememberLastProfileEnabled = profileSettingsState.rememberLastProfileEnabled,
                        selectedTheme = selectedTheme,
                        onThemeSelected = graph.themeSettingsRepository::setTheme,
                        amoledEnabled = amoledEnabled,
                        onAmoledToggle = graph.themeSettingsRepository::setAmoled,
                        appIconState = appIconState,
                        onAppIconSelected = onAppIconSelected,
                        onAppIconFailureDismissed = graph.appIconRepository::clearFailure,
                        selectedAppLanguage = selectedAppLanguage,
                        onAppLanguageSelected = graph.themeSettingsRepository::setAppLanguage,
                        episodeReleaseNotificationsUiState = episodeReleaseNotificationsUiState,
                        tmdbSettings = tmdbSettings,
                        mdbListSettings = mdbListSettings,
                        debridSettings = debridSettings,
                        traktAuthUiState = traktAuthUiState,
                        simklAuthUiState = simklAuthUiState,
                        traktCommentsEnabled = traktCommentsEnabled,
                        mdbListConnected = mdbListConnected,
                        trackingSettingsUiState = trackingSettingsUiState,
                        homescreenHeroEnabled = homescreenSettingsUiState.heroEnabled,
                        homescreenShowCatalogType = homescreenSettingsUiState.showCatalogType,
                        homescreenHideUnreleasedContent = homescreenSettingsUiState.hideUnreleasedContent,
                        homescreenFollowAddonsOrder = homescreenSettingsUiState.followAddonsOrder,
                        homescreenItems = homescreenSettingsUiState.items,
                        homescreenCatalogLoading = addonManifestsLoading,
                        homescreenCatalogErrorMessage = addonManifestErrorMessage,
                        addonListRows = addonListRows,
                        metaScreenSettingsUiState = metaScreenSettingsUiState,
                        continueWatchingPreferencesUiState = continueWatchingPreferencesUiState,
                        posterCardStyleUiState = posterCardStyleUiState,
                        onSwitchProfile = onSwitchProfile,
                        onHomescreenClick = openHomescreen,
                        onCatalogsClick = openCatalogs,
                        onMetaScreenClick = openMetaScreen,
                        onContinueWatchingClick = openContinueWatching,
                        onAddonsClick = openAddons,
                        onPluginsClick = openPlugins,
                        onAccountClick = openAccount,
                        onSupportersContributorsClick = openSupportersContributors,
                        onLicensesAttributionsClick = openLicensesAttributions,
                        onCheckForUpdatesClick = onCheckForUpdatesClick,
                        onTestUpdateBannerClick = onTestUpdateBannerClick,
                        onCollectionsClick = onCollectionsClick,
                        onWatchPartyClick = onWatchPartyClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun MobileSettingsScreen(
    page: SettingsPage,
    isTabletLayout: Boolean = false,
    topChromePadding: Dp? = null,
    scrollToTopRequests: Flow<Unit>,
    settingsSearchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onPageChange: (SettingsPage) -> Unit,
    onNavigateBack: () -> Unit,
    showInternalHeader: Boolean,
    rememberLastProfileEnabled: Boolean,
    selectedTheme: AppTheme,
    onThemeSelected: (AppTheme) -> Unit,
    amoledEnabled: Boolean,
    onAmoledToggle: (Boolean) -> Unit,
    appIconState: AppIconSettingsState,
    onAppIconSelected: (AppIconOption) -> Unit,
    onAppIconFailureDismissed: () -> Unit,
    selectedAppLanguage: AppLanguage,
    onAppLanguageSelected: (AppLanguage) -> Unit,
    episodeReleaseNotificationsUiState: EpisodeReleaseNotificationsUiState,
    tmdbSettings: TmdbSettings,
    mdbListSettings: MdbListSettings,
    debridSettings: DebridSettings,
    traktAuthUiState: TraktAuthUiState,
    simklAuthUiState: SimklAuthUiState,
    traktCommentsEnabled: Boolean,
    mdbListConnected: Boolean,
    trackingSettingsUiState: TrackingSettingsUiState,
    homescreenHeroEnabled: Boolean,
    homescreenShowCatalogType: Boolean,
    homescreenHideUnreleasedContent: Boolean,
    homescreenFollowAddonsOrder: Boolean,
    homescreenItems: List<HomeCatalogSettingsItem>,
    homescreenCatalogLoading: Boolean,
    homescreenCatalogErrorMessage: String?,
    addonListRows: List<AddonListRow>,
    metaScreenSettingsUiState: MetaScreenSettingsUiState,
    continueWatchingPreferencesUiState: ContinueWatchingPreferencesUiState,
    posterCardStyleUiState: PosterCardStyleUiState,
    onSwitchProfile: (() -> Unit)? = null,
    onHomescreenClick: () -> Unit = {},
    onCatalogsClick: () -> Unit = {},
    onMetaScreenClick: () -> Unit = {},
    onContinueWatchingClick: () -> Unit = {},
    onAddonsClick: () -> Unit = {},
    onPluginsClick: () -> Unit = {},
    onAccountClick: () -> Unit = {},
    onSupportersContributorsClick: () -> Unit = {},
    onLicensesAttributionsClick: () -> Unit = {},
    onCheckForUpdatesClick: (() -> Unit)? = null,
    onTestUpdateBannerClick: (() -> Unit)? = null,
    onCollectionsClick: () -> Unit = {},
    onWatchPartyClick: () -> Unit = {},
) {
    val screenDesktop = com.nuvio.app.LocalDesktop.current
    val graph = com.nuvio.app.LocalGraph.current
    val saveableStateHolder = rememberSaveableStateHolder()
    saveableStateHolder.SaveableStateProvider(page.name) {
        var rootSearchVisible by rememberSaveable { mutableStateOf(isDesktop) }
        var rootSearchRevealAnimating by rememberSaveable { mutableStateOf(false) }
        val listState = rememberLazyListState()
        val titleSearchAttached = LocalTitleBarSearch.current?.attached == true
        LaunchedEffect(settingsSearchQuery, titleSearchAttached) {
            if (titleSearchAttached && settingsSearchQuery.isNotBlank()) listState.requestScrollToItem(0)
        }
        ScreenActivityEffect(listState) { screenActive ->
            if (!screenActive) listState.stopScroll()
        }
        val hapticFeedback = LocalHapticFeedback.current
        val hapticScope = rememberCoroutineScope()
        val rootSearchRevealConnection = rememberSettingsRootSearchRevealConnection(
            page = page,
            listState = listState,
            query = settingsSearchQuery,
            searchVisible = rootSearchVisible,
        ) {
            rootSearchVisible = true
            rootSearchRevealAnimating = true
            hapticScope.launch {
                delay(SettingsSearchRevealHapticDelayMillis)
                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
        fun openSearchTarget(target: SettingsSearchTarget) {
            when (target) {
                is SettingsSearchTarget.Page -> when (target.page) {
                    SettingsPage.Account -> onAccountClick()
                    SettingsPage.SupportersContributors -> {
                        if (AppFeaturePolicy.supportersContributorsPageEnabled) {
                            onSupportersContributorsClick()
                        }
                    }
                    SettingsPage.LicensesAttributions -> onLicensesAttributionsClick()
                    SettingsPage.ContinueWatching -> onContinueWatchingClick()
                    SettingsPage.Addons -> onAddonsClick()
                    SettingsPage.Plugins -> {
                        if (AppFeaturePolicy.pluginsEnabled) {
                            onPluginsClick()
                        }
                    }
                    SettingsPage.Homescreen -> onHomescreenClick()
                    SettingsPage.Catalogs -> onCatalogsClick()
                    SettingsPage.MetaScreen -> onMetaScreenClick()
                    else -> onPageChange(target.page)
                }
                SettingsSearchTarget.Collections -> onCollectionsClick()
                SettingsSearchTarget.SwitchProfile -> onSwitchProfile?.invoke()
                SettingsSearchTarget.CheckForUpdates -> onCheckForUpdatesClick?.invoke()
            }
        }

        LaunchedEffect(rootSearchRevealAnimating) {
            if (rootSearchRevealAnimating) {
                delay(SettingsSearchRevealAnimationMillis)
                rootSearchRevealAnimating = false
            }
        }

        LaunchedEffect(scrollToTopRequests) {
            scrollToTopRequests.collect {
                listState.animateScrollToItem(0)
            }
        }

        val watchPartyRowClick = watchPartyRow(onWatchPartyClick)
        NuvioScreen(
            modifier = Modifier.nestedScroll(rootSearchRevealConnection),
            topPadding = if (topChromePadding != null) 0.dp else null,
            listState = listState,
            onReorder = { from, to -> moveSettingsListRow(graph.addonRepository, graph.homeCatalogSettingsRepository, graph.usenetRepository, from, to) },
        ) {
            if (showInternalHeader) {
                stickyHeader {
                    val previousPage = page.previousPage()
                    NuvioScreenHeader(
                        title = stringResource(page.titleRes),
                        topPadding = topChromePadding,
                        onBack = previousPage?.let { { onNavigateBack() } },
                    )
                }
            } else {
                item { Spacer(modifier = Modifier.height(44.dp)) }
            }

            when (page) {
                SettingsPage.Root -> {
                    settingsSearchRootContent(
                        query = settingsSearchQuery,
                        entries = {
                            settingsSearchEntries(
                                isTablet = false,
                                pluginsEnabled = AppFeaturePolicy.pluginsEnabled,
                                notificationsEnabled = AppFeaturePolicy.notificationsEnabled,
                                externalPlayerSupported = AppFeaturePolicy.externalPlayerSupported,
                                supportersContributorsPageEnabled = AppFeaturePolicy.supportersContributorsPageEnabled,
                                accountDeletionEnabled = AppFeaturePolicy.accountDeletionEnabled,
                                personalMediaAddonCopyEnabled = AppFeaturePolicy.personalMediaAddonCopyEnabled,
                                switchProfileAvailable = onSwitchProfile != null,
                                checkForUpdatesAvailable = onCheckForUpdatesClick != null,
                            )
                        },
                        isTablet = false,
                        showSearchField = !titleSearchAttached && (rootSearchVisible || settingsSearchQuery.isNotBlank()),
                        animateSearchField = rootSearchRevealAnimating,
                        onQueryChange = onSearchQueryChange,
                        onTargetClick = { openSearchTarget(it) },
                    )
                    if (settingsSearchQuery.isBlank()) {
                        settingsRootContent(
                            isTablet = false,
                            onPageClick = { openSearchTarget(SettingsSearchTarget.Page(it)) },
                            onSwitchProfileClick = onSwitchProfile,
                            onWatchPartyClick = watchPartyRowClick,
                            showNotificationsEntry = AppFeaturePolicy.notificationsEnabled,
                        )
                    }
                }
                SettingsPage.Account -> accountSettingsContent(
                    isTablet = false,
                )
                SettingsPage.SupportersContributors -> {
                    if (AppFeaturePolicy.supportersContributorsPageEnabled) {
                        supportersContributorsContent(isTablet = false)
                    }
                }
                SettingsPage.LicensesAttributions -> licensesAttributionsContent(
                    isTablet = false,
                )
                SettingsPage.Playback,
                SettingsPage.PlaybackPlayer,
                SettingsPage.PlaybackStreamSelection,
                SettingsPage.PlaybackUpNext,
                SettingsPage.PlaybackSkipSegments,
                SettingsPage.PlaybackInterface,
                SettingsPage.PlaybackAudio,
                SettingsPage.PlaybackSubtitles,
                SettingsPage.PlaybackVideo,
                SettingsPage.PlaybackBuffer,
                SettingsPage.PlaybackP2p -> playbackSettingsContent(
                    graph.p2pSettingsRepository,
                    graph.playerSettingsRepository,
                    isTablet = false,
                    page = page,
                    onPageChange = onPageChange,
                )
                SettingsPage.Streams -> streamsSettingsContent(
                    graph.streamBadgeSettingsRepository,
                    isTablet = false,
                )
                SettingsPage.Appearance -> appearanceSettingsContent(
                    graph.ports.icons,
                    isTablet = isTabletLayout,
                    selectedTheme = selectedTheme,
                    onThemeSelected = onThemeSelected,
                    amoledEnabled = amoledEnabled,
                    onAmoledToggle = onAmoledToggle,
                    appIconState = appIconState,
                    onAppIconSelected = onAppIconSelected,
                    onAppIconFailureDismissed = onAppIconFailureDismissed,
                    selectedAppLanguage = selectedAppLanguage,
                    onAppLanguageSelected = onAppLanguageSelected,
                )
                SettingsPage.Layout -> layoutSettingsContent(
                    graph.themeSettingsRepository,
                    isTablet = isTabletLayout,
                    onHomescreenClick = onHomescreenClick,
                    onMetaScreenClick = onMetaScreenClick,
                    onStreamsClick = { onPageChange(SettingsPage.Streams) },
                    onContinueWatchingClick = onContinueWatchingClick,
                    onPosterCustomizationClick = { onPageChange(SettingsPage.PosterCustomization) },
                    onHoverPreviewClick = { onPageChange(SettingsPage.HoverPreview) },
                )
                SettingsPage.HoverPreview -> hoverPreviewSettingsContent(
                    graph.posterCardStyleRepository,
                    isTablet = isTabletLayout,
                    uiState = posterCardStyleUiState,
                )
                SettingsPage.About -> aboutSettingsContent(
                    isTablet = false,
                    onSupportersContributorsClick = onSupportersContributorsClick,
                    onLicensesAttributionsClick = onLicensesAttributionsClick,
                    onCheckForUpdatesClick = onCheckForUpdatesClick,
                    onTestUpdateBannerClick = onTestUpdateBannerClick,
                    showSupportersContributorsPage = AppFeaturePolicy.supportersContributorsPageEnabled,
                )
                SettingsPage.Advanced -> advancedSettingsContent(
                    graph.calendarRepository,
                    graph.continueWatchingEnrichmentCache,
                    graph.controllerInput,
                    graph.controllerSoundSettings,
                    graph.desktopRendererSettings,
                    graph.discordRichPresenceRepository,
                    graph.profileRepository,
                    graph.sentrySettingsRepository,
                    graph.watchProgressRepository,
                    isTablet = false,
                    rememberLastProfileEnabled = rememberLastProfileEnabled,
                )
                SettingsPage.Notifications -> notificationsSettingsContent(
                    graph.episodeReleaseNotificationsRepository,
                    isTablet = false,
                    uiState = episodeReleaseNotificationsUiState,
                )
                SettingsPage.ContinueWatching -> continueWatchingSettingsContent(
                    graph.continueWatchingPreferencesRepository,
                    isTablet = false,
                    isVisible = continueWatchingPreferencesUiState.isVisible,
                    style = continueWatchingPreferencesUiState.style,
                    upNextFromFurthestEpisode = continueWatchingPreferencesUiState.upNextFromFurthestEpisode,
                    useEpisodeThumbnails = continueWatchingPreferencesUiState.useEpisodeThumbnails,
                    showUnairedNextUp = continueWatchingPreferencesUiState.showUnairedNextUp,
                    showPremieresInCw = continueWatchingPreferencesUiState.showPremieresInCw,
                    blurNextUp = continueWatchingPreferencesUiState.blurNextUp,
                    showResumePromptOnLaunch = continueWatchingPreferencesUiState.showResumePromptOnLaunch,
                    sortMode = continueWatchingPreferencesUiState.sortMode,
                    clickAction = continueWatchingPreferencesUiState.clickAction,
                )
                SettingsPage.PosterCustomization -> posterCustomizationSettingsContent(
                    graph.cardDepthStyleRepository,
                    graph.customPosterUrlRepository,
                    graph.posterCardStyleRepository,
                    isTablet = false,
                    uiState = posterCardStyleUiState,
                )
                SettingsPage.ContentDiscovery -> contentDiscoveryContent(
                    isTablet = false,
                    showPluginsEntry = AppFeaturePolicy.pluginsEnabled,
                    onAddonsClick = onAddonsClick,
                    onPluginsClick = onPluginsClick,
                    onMediaServersClick = { onPageChange(SettingsPage.MediaServers) },
                    onCatalogsClick = onCatalogsClick,
                    onCollectionsClick = onCollectionsClick,
                )
                SettingsPage.Usenet -> usenetSettingsContent(
                    graph.usenetPlayback,
                    graph.usenetRepository,
                    isTablet = false,
                    onSortingClick = { onPageChange(SettingsPage.UsenetSorting) },
                    onDiagnosticsClick = { onPageChange(SettingsPage.UsenetDiagnostics) },
                    onStatsClick = { onPageChange(SettingsPage.UsenetStats) },
                )
                SettingsPage.UsenetSorting -> usenetSortingContent(graph.nuvioToastController, graph.usenetRepository, isTablet = false)
                SettingsPage.UsenetDiagnostics -> usenetDiagnosticsContent(graph.usenetPlayback, isTablet = false)
                SettingsPage.UsenetStats -> usenetStatsContent(graph.usenetRepository, isTablet = false)
                SettingsPage.Addons -> addonsSettingsContent(addonListRows)
                SettingsPage.MediaServers -> mediaServersSettingsContent(
                    screenDesktop.mediaServerSelection,
                    graph.serverProviders,
                    graph.serverRepository,
                    isTablet = false,
                    onServerClick = { onPageChange(SettingsPage.MediaServer) },
                )
                SettingsPage.MediaServer -> mediaServerSettingsContent(
                    screenDesktop.mediaServerSelection,
                    graph.serverRepository,
                    isTablet = false,
                    onBack = onNavigateBack,
                )
                SettingsPage.Plugins -> if (AppFeaturePolicy.pluginsEnabled) pluginsSettingsContent() else addonsSettingsContent(addonListRows)
                SettingsPage.Homescreen -> homescreenSettingsContent(
                    graph.homeCatalogSettingsRepository,
                    graph.posterCardStyleRepository,
                    isTablet = false,
                    heroEnabled = homescreenHeroEnabled,
                    showCatalogType = homescreenShowCatalogType,
                    hideUnreleasedContent = homescreenHideUnreleasedContent,
                    items = homescreenItems,
                )
                SettingsPage.Catalogs -> catalogsSettingsContent(
                    graph.addonRepository,
                    graph.homeCatalogSettingsRepository,
                    isTablet = false,
                    followAddonsOrder = homescreenFollowAddonsOrder,
                    items = homescreenItems,
                    isCatalogLoading = homescreenCatalogLoading,
                    catalogErrorMessage = homescreenCatalogErrorMessage,
                )
                SettingsPage.MetaScreen -> metaScreenSettingsContent(
                    graph.nuvioToastController,
                    graph.episodeShuffleRepository,
                    graph.metaScreenSettingsRepository,
                    isTablet = false,
                    uiState = metaScreenSettingsUiState,
                )
                SettingsPage.Integrations -> integrationsContent(
                    graph.usenetRepository,
                    isTablet = false,
                    onTmdbClick = { onPageChange(SettingsPage.TmdbEnrichment) },
                    onMdbListClick = { onPageChange(SettingsPage.MdbListRatings) },
                    onDebridClick = { onPageChange(SettingsPage.Debrid) },
                    onUsenetClick = { onPageChange(SettingsPage.Usenet) },
                )
                SettingsPage.TmdbEnrichment -> tmdbSettingsContent(
                    graph.tmdbSettingsRepository,
                    isTablet = false,
                    settings = tmdbSettings,
                )
                SettingsPage.MdbListRatings -> mdbListSettingsContent(
                    graph.mdbListSettingsRepository,
                    isTablet = false,
                    settings = mdbListSettings,
                )
                SettingsPage.Debrid -> debridSettingsContent(
                    graph.debridSettingsRepository,
                    isTablet = false,
                    settings = debridSettings,
                )
                SettingsPage.TraktAuthentication -> trackingSettingsContent(
                    isTablet = false,
                    traktUiState = traktAuthUiState,
                    simklUiState = simklAuthUiState,
                    settingsUiState = trackingSettingsUiState,
                    commentsEnabled = traktCommentsEnabled,
                    mdbListConnected = mdbListConnected,
                    onCommentsEnabledChange = graph.traktCommentsSettings::setEnabled,
                )
            }
        }
    }
}

@Composable
private fun rememberSettingsRootSearchRevealConnection(
    page: SettingsPage,
    listState: LazyListState,
    query: String,
    searchVisible: Boolean,
    onReveal: () -> Unit,
): NestedScrollConnection {
    val revealThresholdPx = with(LocalDensity.current) { SettingsSearchRevealThreshold.toPx() }
    val currentOnReveal by rememberUpdatedState(onReveal)
    var pullDistancePx by remember(page) { mutableStateOf(0f) }
    var revealTriggered by remember(page) { mutableStateOf(false) }

    return remember(page, listState, query, searchVisible, revealThresholdPx) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val isRootAtTop = page == SettingsPage.Root &&
                    listState.firstVisibleItemIndex == 0 &&
                    listState.firstVisibleItemScrollOffset == 0
                val canRevealSearch = isRootAtTop && !searchVisible && !revealTriggered && query.isBlank()

                if (canRevealSearch && available.y > 0f) {
                    pullDistancePx += available.y
                    if (pullDistancePx >= revealThresholdPx) {
                        pullDistancePx = 0f
                        revealTriggered = true
                        currentOnReveal()
                    }
                } else if (!isRootAtTop || available.y < 0f) {
                    pullDistancePx = 0f
                }

                return Offset.Zero
            }
        }
    }
}

@Composable
private fun TabletSettingsScreen(
    page: SettingsPage,
    topChromePadding: Dp? = null,
    scrollToTopRequests: Flow<Unit>,
    settingsSearchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onPageChange: (SettingsPage) -> Unit,
    onNavigateBack: () -> Unit,
    showInternalHeader: Boolean,
    rememberLastProfileEnabled: Boolean,
    selectedTheme: AppTheme,
    onThemeSelected: (AppTheme) -> Unit,
    amoledEnabled: Boolean,
    onAmoledToggle: (Boolean) -> Unit,
    appIconState: AppIconSettingsState,
    onAppIconSelected: (AppIconOption) -> Unit,
    onAppIconFailureDismissed: () -> Unit,
    selectedAppLanguage: AppLanguage,
    onAppLanguageSelected: (AppLanguage) -> Unit,
    episodeReleaseNotificationsUiState: EpisodeReleaseNotificationsUiState,
    tmdbSettings: TmdbSettings,
    mdbListSettings: MdbListSettings,
    debridSettings: DebridSettings,
    traktAuthUiState: TraktAuthUiState,
    simklAuthUiState: SimklAuthUiState,
    traktCommentsEnabled: Boolean,
    mdbListConnected: Boolean,
    trackingSettingsUiState: TrackingSettingsUiState,
    homescreenHeroEnabled: Boolean,
    homescreenShowCatalogType: Boolean,
    homescreenHideUnreleasedContent: Boolean,
    homescreenFollowAddonsOrder: Boolean,
    homescreenItems: List<HomeCatalogSettingsItem>,
    homescreenCatalogLoading: Boolean,
    homescreenCatalogErrorMessage: String?,
    addonListRows: List<AddonListRow>,
    metaScreenSettingsUiState: MetaScreenSettingsUiState,
    continueWatchingPreferencesUiState: ContinueWatchingPreferencesUiState,
    posterCardStyleUiState: PosterCardStyleUiState,
    onSwitchProfile: (() -> Unit)? = null,
    onSupportersContributorsClick: () -> Unit = {},
    onLicensesAttributionsClick: () -> Unit = {},
    onCheckForUpdatesClick: (() -> Unit)? = null,
    onTestUpdateBannerClick: (() -> Unit)? = null,
    onCollectionsClick: () -> Unit = {},
    onWatchPartyClick: () -> Unit = {},
) {
    val screenDesktop = com.nuvio.app.LocalDesktop.current
    val graph = com.nuvio.app.LocalGraph.current
    var selectedCategory by rememberSaveable { mutableStateOf(SettingsCategory.Look.name) }
    val activeCategory = settingsCategoryForName(selectedCategory)
    val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topOffset = topChromePadding ?: (max(statusBarPadding + 24.dp, 48.dp) + 64.dp)

    LaunchedEffect(page) {
        if (page.opensInlineOnTablet) {
            selectedCategory = page.category.name
        }
    }

    fun openInlinePage(page: SettingsPage) {
        selectedCategory = page.category.name
        onPageChange(page)
    }

    val saveableStateHolder = rememberSaveableStateHolder()
    val categoryEntryRequester = remember { FocusRequester() }

    Row(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .width(280.dp)
                .fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topOffset),
            ) {
                Text(
                    text = stringResource(Res.string.compose_settings_page_root),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 20.dp),
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Spacer(modifier = Modifier.height(10.dp))
                SettingsCategory.entries.forEach { category ->
                    SettingsSidebarItem(
                        label = stringResource(category.labelRes),
                        icon = category.icon,
                        selected = category == activeCategory,
                        onClick = {
                            if (isDesktop) onSearchQueryChange("")
                            selectedCategory = category.name
                            if (page != SettingsPage.Root) {
                                onPageChange(SettingsPage.Root)
                            }
                        },
                        modifier = Modifier
                            .focusProperties {
                                if (category == SettingsCategory.entries.first()) {
                                    up = FocusRequester.Cancel
                                }
                                if (category == SettingsCategory.entries.last()) {
                                    down = FocusRequester.Cancel
                                }
                                right = screenDesktop.contentEntry.requester
                            }
                            .then(
                                if (category == activeCategory) {
                                    Modifier.focusRequester(categoryEntryRequester)
                                } else {
                                    Modifier
                                },
                            ),
                    )
                }
            }
        }

        saveableStateHolder.SaveableStateProvider(page.name) {
            var rootSearchVisible by rememberSaveable { mutableStateOf(isDesktop) }
            var rootSearchRevealAnimating by rememberSaveable { mutableStateOf(false) }
            val hapticFeedback = LocalHapticFeedback.current
            val hapticScope = rememberCoroutineScope()
            fun openSearchTarget(target: SettingsSearchTarget) {
                when (target) {
                    is SettingsSearchTarget.Page -> {
                        if (target.page.isEnabledByPolicy(graph.p2pSettingsRepository, graph.usenetRepository)) {
                            openInlinePage(target.page)
                        }
                    }
                    SettingsSearchTarget.Collections -> onCollectionsClick()
                    SettingsSearchTarget.SwitchProfile -> onSwitchProfile?.invoke()
                    SettingsSearchTarget.CheckForUpdates -> onCheckForUpdatesClick?.invoke()
                }
            }

            val listState = rememberLazyListState()
            val titleSearchAttached = LocalTitleBarSearch.current?.attached == true
            LaunchedEffect(settingsSearchQuery, titleSearchAttached) {
                if (titleSearchAttached && settingsSearchQuery.isNotBlank()) listState.requestScrollToItem(0)
            }
            ScreenActivityEffect(listState) { screenActive ->
                if (!screenActive) listState.stopScroll()
            }
            val bottomOverlayPadding = LocalNuvioBottomNavigationOverlayPadding.current
            val rootSearchRevealConnection = rememberSettingsRootSearchRevealConnection(
                page = page,
                listState = listState,
                query = settingsSearchQuery,
                searchVisible = rootSearchVisible,
            ) {
                rootSearchVisible = true
                rootSearchRevealAnimating = true
                hapticScope.launch {
                    delay(SettingsSearchRevealHapticDelayMillis)
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }
            LaunchedEffect(rootSearchRevealAnimating) {
                if (rootSearchRevealAnimating) {
                    delay(SettingsSearchRevealAnimationMillis)
                    rootSearchRevealAnimating = false
                }
            }
            LaunchedEffect(scrollToTopRequests) {
                scrollToTopRequests.collect {
                    listState.animateScrollToItem(0)
                }
            }
            val watchPartyRowClick = watchPartyRow(onWatchPartyClick)
            Box(modifier = Modifier.fillMaxSize().nuvioContentEntry(screenDesktop.contentEntry, screenDesktop.firstPosterEntry)) {
                NuvioReorderableLazyColumn(
                    state = listState,
                    onReorder = { from, to -> moveSettingsListRow(graph.addonRepository, graph.homeCatalogSettingsRepository, graph.usenetRepository, from, to) },
                    itemSpacing = 18.dp,
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(rootSearchRevealConnection)
                        .nuvioDesktopDragScroll(listState, Orientation.Vertical),
                    contentPadding = PaddingValues(
                        start = 40.dp,
                        top = topOffset,
                        end = 40.dp,
                        bottom = 40.dp + bottomOverlayPadding,
                    ),
                    scrollThresholdPadding = PaddingValues(top = topOffset, bottom = bottomOverlayPadding),
                ) {
                    if (showInternalHeader) {
                        item {
                            val previousPage = page.previousPage()
                            TabletPageHeader(
                                title = if (page == SettingsPage.Root) {
                                    if (settingsSearchQuery.isBlank()) {
                                        stringResource(activeCategory.labelRes)
                                    } else {
                                        stringResource(Res.string.compose_settings_page_root)
                                    }
                                } else {
                                    stringResource(page.titleRes)
                                },
                                showBack = previousPage != null,
                                onBack = onNavigateBack,
                            )
                        }
                    }
                    when (page) {
                        SettingsPage.Root -> {
                            settingsSearchRootContent(
                                query = settingsSearchQuery,
                                entries = {
                                    settingsSearchEntries(
                                        isTablet = true,
                                        pluginsEnabled = AppFeaturePolicy.pluginsEnabled,
                                        notificationsEnabled = AppFeaturePolicy.notificationsEnabled,
                                        externalPlayerSupported = AppFeaturePolicy.externalPlayerSupported,
                                        supportersContributorsPageEnabled = AppFeaturePolicy.supportersContributorsPageEnabled,
                                        accountDeletionEnabled = AppFeaturePolicy.accountDeletionEnabled,
                                        personalMediaAddonCopyEnabled = AppFeaturePolicy.personalMediaAddonCopyEnabled,
                                        switchProfileAvailable = onSwitchProfile != null,
                                        checkForUpdatesAvailable = onCheckForUpdatesClick != null,
                                    )
                                },
                                isTablet = true,
                                showSearchField = !titleSearchAttached && (rootSearchVisible || settingsSearchQuery.isNotBlank()),
                                animateSearchField = rootSearchRevealAnimating,
                                onQueryChange = onSearchQueryChange,
                                onTargetClick = { openSearchTarget(it) },
                            )
                            if (settingsSearchQuery.isBlank()) {
                                settingsRootContent(
                                    isTablet = true,
                                    onPageClick = ::openInlinePage,
                                    onSwitchProfileClick = onSwitchProfile,
                                    onWatchPartyClick = watchPartyRowClick,
                                    showNotificationsEntry = AppFeaturePolicy.notificationsEnabled,
                                    category = activeCategory,
                                )
                            }
                        }
                        SettingsPage.Account -> accountSettingsContent(
                            isTablet = true,
                        )
                        SettingsPage.SupportersContributors -> {
                            if (AppFeaturePolicy.supportersContributorsPageEnabled) {
                                supportersContributorsContent(isTablet = true)
                            }
                        }
                        SettingsPage.LicensesAttributions -> licensesAttributionsContent(
                            isTablet = true,
                        )
                        SettingsPage.Playback,
                        SettingsPage.PlaybackPlayer,
                        SettingsPage.PlaybackStreamSelection,
                        SettingsPage.PlaybackUpNext,
                        SettingsPage.PlaybackSkipSegments,
                        SettingsPage.PlaybackInterface,
                        SettingsPage.PlaybackAudio,
                        SettingsPage.PlaybackSubtitles,
                        SettingsPage.PlaybackVideo,
                        SettingsPage.PlaybackBuffer,
                        SettingsPage.PlaybackP2p -> playbackSettingsContent(
                            graph.p2pSettingsRepository,
                            graph.playerSettingsRepository,
                            isTablet = true,
                            page = page,
                            onPageChange = ::openInlinePage,
                        )
                        SettingsPage.Streams -> streamsSettingsContent(
                            graph.streamBadgeSettingsRepository,
                            isTablet = true,
                        )
                        SettingsPage.Appearance -> appearanceSettingsContent(
                            graph.ports.icons,
                            isTablet = true,
                            selectedTheme = selectedTheme,
                            onThemeSelected = onThemeSelected,
                            amoledEnabled = amoledEnabled,
                            onAmoledToggle = onAmoledToggle,
                            appIconState = appIconState,
                            onAppIconSelected = onAppIconSelected,
                            onAppIconFailureDismissed = onAppIconFailureDismissed,
                            selectedAppLanguage = selectedAppLanguage,
                            onAppLanguageSelected = onAppLanguageSelected,
                        )
                        SettingsPage.Layout -> layoutSettingsContent(
                            graph.themeSettingsRepository,
                            isTablet = true,
                            onHomescreenClick = { openInlinePage(SettingsPage.Homescreen) },
                            onMetaScreenClick = { openInlinePage(SettingsPage.MetaScreen) },
                            onStreamsClick = { openInlinePage(SettingsPage.Streams) },
                            onContinueWatchingClick = { openInlinePage(SettingsPage.ContinueWatching) },
                            onPosterCustomizationClick = { openInlinePage(SettingsPage.PosterCustomization) },
                            onHoverPreviewClick = { openInlinePage(SettingsPage.HoverPreview) },
                        )
                        SettingsPage.HoverPreview -> hoverPreviewSettingsContent(
                            graph.posterCardStyleRepository,
                            isTablet = true,
                            uiState = posterCardStyleUiState,
                        )
                        SettingsPage.About -> aboutSettingsContent(
                            isTablet = true,
                            onSupportersContributorsClick = { openInlinePage(SettingsPage.SupportersContributors) },
                            onLicensesAttributionsClick = { openInlinePage(SettingsPage.LicensesAttributions) },
                            onCheckForUpdatesClick = onCheckForUpdatesClick,
                            onTestUpdateBannerClick = onTestUpdateBannerClick,
                            showSupportersContributorsPage = AppFeaturePolicy.supportersContributorsPageEnabled,
                        )
                        SettingsPage.Advanced -> advancedSettingsContent(
                            graph.calendarRepository,
                            graph.continueWatchingEnrichmentCache,
                            graph.controllerInput,
                            graph.controllerSoundSettings,
                            graph.desktopRendererSettings,
                            graph.discordRichPresenceRepository,
                            graph.profileRepository,
                            graph.sentrySettingsRepository,
                            graph.watchProgressRepository,
                            isTablet = true,
                            rememberLastProfileEnabled = rememberLastProfileEnabled,
                        )
                        SettingsPage.Notifications -> notificationsSettingsContent(
                            graph.episodeReleaseNotificationsRepository,
                            isTablet = true,
                            uiState = episodeReleaseNotificationsUiState,
                        )
                        SettingsPage.ContinueWatching -> continueWatchingSettingsContent(
                            graph.continueWatchingPreferencesRepository,
                            isTablet = true,
                            isVisible = continueWatchingPreferencesUiState.isVisible,
                            style = continueWatchingPreferencesUiState.style,
                            upNextFromFurthestEpisode = continueWatchingPreferencesUiState.upNextFromFurthestEpisode,
                            useEpisodeThumbnails = continueWatchingPreferencesUiState.useEpisodeThumbnails,
                            showUnairedNextUp = continueWatchingPreferencesUiState.showUnairedNextUp,
                            showPremieresInCw = continueWatchingPreferencesUiState.showPremieresInCw,
                            blurNextUp = continueWatchingPreferencesUiState.blurNextUp,
                            showResumePromptOnLaunch = continueWatchingPreferencesUiState.showResumePromptOnLaunch,
                            sortMode = continueWatchingPreferencesUiState.sortMode,
                            clickAction = continueWatchingPreferencesUiState.clickAction,
                        )
                        SettingsPage.PosterCustomization -> posterCustomizationSettingsContent(
                            graph.cardDepthStyleRepository,
                            graph.customPosterUrlRepository,
                            graph.posterCardStyleRepository,
                            isTablet = true,
                            uiState = posterCardStyleUiState,
                        )
                        SettingsPage.ContentDiscovery -> contentDiscoveryContent(
                            isTablet = true,
                            showPluginsEntry = AppFeaturePolicy.pluginsEnabled,
                            onAddonsClick = { openInlinePage(SettingsPage.Addons) },
                            onPluginsClick = { openInlinePage(SettingsPage.Plugins) },
                            onMediaServersClick = { openInlinePage(SettingsPage.MediaServers) },
                            onCatalogsClick = { openInlinePage(SettingsPage.Catalogs) },
                            onCollectionsClick = onCollectionsClick,
                        )
                        SettingsPage.Usenet -> usenetSettingsContent(
                            graph.usenetPlayback,
                            graph.usenetRepository,
                            isTablet = true,
                            onSortingClick = { openInlinePage(SettingsPage.UsenetSorting) },
                            onDiagnosticsClick = { openInlinePage(SettingsPage.UsenetDiagnostics) },
                            onStatsClick = { openInlinePage(SettingsPage.UsenetStats) },
                        )
                        SettingsPage.UsenetSorting -> usenetSortingContent(graph.nuvioToastController, graph.usenetRepository, isTablet = true)
                        SettingsPage.UsenetDiagnostics -> usenetDiagnosticsContent(graph.usenetPlayback, isTablet = true)
                        SettingsPage.UsenetStats -> usenetStatsContent(graph.usenetRepository, isTablet = true)
                        SettingsPage.Addons -> addonsSettingsContent(addonListRows)
                        SettingsPage.MediaServers -> mediaServersSettingsContent(
                            screenDesktop.mediaServerSelection,
                            graph.serverProviders,
                            graph.serverRepository,
                            isTablet = true,
                            onServerClick = { openInlinePage(SettingsPage.MediaServer) },
                        )
                        SettingsPage.MediaServer -> mediaServerSettingsContent(
                            screenDesktop.mediaServerSelection,
                            graph.serverRepository,
                            isTablet = true,
                            onBack = onNavigateBack,
                        )
                        SettingsPage.Plugins -> if (AppFeaturePolicy.pluginsEnabled) pluginsSettingsContent() else addonsSettingsContent(addonListRows)
                        SettingsPage.Homescreen -> homescreenSettingsContent(
                            graph.homeCatalogSettingsRepository,
                            graph.posterCardStyleRepository,
                            isTablet = true,
                            heroEnabled = homescreenHeroEnabled,
                            showCatalogType = homescreenShowCatalogType,
                            hideUnreleasedContent = homescreenHideUnreleasedContent,
                            items = homescreenItems,
                        )
                        SettingsPage.Catalogs -> catalogsSettingsContent(
                            graph.addonRepository,
                            graph.homeCatalogSettingsRepository,
                            isTablet = true,
                            followAddonsOrder = homescreenFollowAddonsOrder,
                            items = homescreenItems,
                            isCatalogLoading = homescreenCatalogLoading,
                            catalogErrorMessage = homescreenCatalogErrorMessage,
                        )
                        SettingsPage.MetaScreen -> metaScreenSettingsContent(
                            graph.nuvioToastController,
                            graph.episodeShuffleRepository,
                            graph.metaScreenSettingsRepository,
                            isTablet = true,
                            uiState = metaScreenSettingsUiState,
                        )
                        SettingsPage.Integrations -> integrationsContent(
                            graph.usenetRepository,
                            isTablet = true,
                            onTmdbClick = { onPageChange(SettingsPage.TmdbEnrichment) },
                            onMdbListClick = { onPageChange(SettingsPage.MdbListRatings) },
                            onDebridClick = { onPageChange(SettingsPage.Debrid) },
                            onUsenetClick = { onPageChange(SettingsPage.Usenet) },
                        )
                        SettingsPage.TmdbEnrichment -> tmdbSettingsContent(
                            graph.tmdbSettingsRepository,
                            isTablet = true,
                            settings = tmdbSettings,
                        )
                        SettingsPage.MdbListRatings -> mdbListSettingsContent(
                            graph.mdbListSettingsRepository,
                            isTablet = true,
                            settings = mdbListSettings,
                        )
                        SettingsPage.Debrid -> debridSettingsContent(
                            graph.debridSettingsRepository,
                            isTablet = true,
                            settings = debridSettings,
                        )
                        SettingsPage.TraktAuthentication -> trackingSettingsContent(
                            isTablet = true,
                            traktUiState = traktAuthUiState,
                            simklUiState = simklAuthUiState,
                            settingsUiState = trackingSettingsUiState,
                            commentsEnabled = traktCommentsEnabled,
                            mdbListConnected = mdbListConnected,
                            onCommentsEnabledChange = graph.traktCommentsSettings::setEnabled,
                        )
                    }
                }
                if (isDesktop) {
                    NuvioDesktopVerticalScrollbar(
                        state = listState,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .padding(top = topOffset, bottom = 8.dp, end = 4.dp),
                    )
                }
            }
        }
    }
}
