package com.nuvio.app.features.settings

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.build.AppFeaturePolicy
import com.nuvio.app.core.ui.NuvioScreen
import com.nuvio.app.core.ui.NuvioScreenHeader
import com.nuvio.app.features.addons.enabledAddons
import com.nuvio.app.features.addons.firstEnabledManifestError
import com.nuvio.app.features.addons.hasPendingEnabledManifests
import com.nuvio.app.features.addons.isWaitingForFirstEnabledManifest
import com.nuvio.app.features.addons.rememberAddonListRows
import com.nuvio.app.features.home.buildAddonCatalogRefreshSignature
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.compose_settings_page_account
import nuvio.composeapp.generated.resources.compose_settings_page_addons
import nuvio.composeapp.generated.resources.compose_settings_page_catalogs
import nuvio.composeapp.generated.resources.compose_settings_page_continue_watching
import nuvio.composeapp.generated.resources.compose_settings_page_homescreen
import nuvio.composeapp.generated.resources.compose_settings_page_meta_screen
import nuvio.composeapp.generated.resources.compose_settings_page_plugins
import org.jetbrains.compose.resources.stringResource

@Composable
fun HomescreenSettingsScreen(
    onBack: () -> Unit,
) {
    val graph = com.nuvio.app.LocalGraph.current
    SyncHomeCatalogSettings()
    val homescreenSettingsUiState by graph.homeCatalogSettingsRepository.uiState.collectAsStateWithLifecycle()

    NuvioScreen(
        modifier = Modifier.fillMaxSize(),
    ) {
        stickyHeader {
            NuvioScreenHeader(
                title = stringResource(Res.string.compose_settings_page_homescreen),
                onBack = onBack,
            )
        }
        homescreenSettingsContent(
            graph.homeCatalogSettingsRepository,
            graph.posterCardStyleRepository,
            isTablet = false,
            heroEnabled = homescreenSettingsUiState.heroEnabled,
            showCatalogType = homescreenSettingsUiState.showCatalogType,
            hideUnreleasedContent = homescreenSettingsUiState.hideUnreleasedContent,
            items = homescreenSettingsUiState.items,
        )
    }
}

@Composable
fun CatalogsSettingsScreen(
    onBack: () -> Unit,
) {
    val graph = com.nuvio.app.LocalGraph.current
    SyncHomeCatalogSettings()
    val addonsUiState by graph.addonRepository.uiState.collectAsStateWithLifecycle()
    val homescreenSettingsUiState by graph.homeCatalogSettingsRepository.uiState.collectAsStateWithLifecycle()

    NuvioScreen(
        modifier = Modifier.fillMaxSize(),
        onReorder = { from, to -> moveSettingsListRow(graph.addonRepository, graph.homeCatalogSettingsRepository, graph.usenetRepository, from, to) },
    ) {
        stickyHeader {
            NuvioScreenHeader(
                title = stringResource(Res.string.compose_settings_page_catalogs),
                onBack = onBack,
            )
        }
        catalogsSettingsContent(
            graph.addonRepository,
            graph.homeCatalogSettingsRepository,
            isTablet = false,
            followAddonsOrder = homescreenSettingsUiState.followAddonsOrder,
            items = homescreenSettingsUiState.items,
            isCatalogLoading = addonsUiState.addons.hasPendingEnabledManifests(),
            catalogErrorMessage = addonsUiState.addons.firstEnabledManifestError(),
        )
    }
}

@Composable
private fun SyncHomeCatalogSettings() {
    val graph = com.nuvio.app.LocalGraph.current
    val addonsUiState by graph.addonRepository.uiState.collectAsStateWithLifecycle()
    val homescreenCatalogRefreshKey = remember(addonsUiState.addons) {
        buildAddonCatalogRefreshSignature(addonsUiState.addons)
    }
    remember { graph.homeCatalogSettingsRepository.snapshot() }
    val collections by graph.collectionRepository.collections.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        graph.addonRepository.initialize()
        graph.collectionRepository.initialize()
    }

    LaunchedEffect(homescreenCatalogRefreshKey) {
        val enabledAddons = addonsUiState.addons.enabledAddons()
        if (!enabledAddons.isWaitingForFirstEnabledManifest()) {
            graph.homeCatalogSettingsRepository.syncCatalogs(enabledAddons)
        }
    }

    LaunchedEffect(collections) {
        graph.homeCatalogSettingsRepository.syncCollections(collections)
    }
}

@Composable
fun MetaScreenSettingsScreen(
    onBack: () -> Unit,
) {
    val graph = com.nuvio.app.LocalGraph.current
    val metaScreenSettingsUiState by remember {
        graph.metaScreenSettingsRepository.ensureLoaded()
        graph.metaScreenSettingsRepository.uiState
    }.collectAsStateWithLifecycle()

    NuvioScreen(
        modifier = Modifier.fillMaxSize(),
    ) {
        stickyHeader {
            NuvioScreenHeader(
                title = stringResource(Res.string.compose_settings_page_meta_screen),
                onBack = onBack,
            )
        }
        metaScreenSettingsContent(
            graph.nuvioToastController,
            graph.episodeShuffleRepository,
            graph.metaScreenSettingsRepository,
            isTablet = false,
            uiState = metaScreenSettingsUiState,
        )
    }
}

@Composable
fun ContinueWatchingSettingsScreen(
    onBack: () -> Unit,
) {
    val graph = com.nuvio.app.LocalGraph.current
    val continueWatchingPreferencesUiState by remember {
        graph.continueWatchingPreferencesRepository.ensureLoaded()
        graph.continueWatchingPreferencesRepository.uiState
    }.collectAsStateWithLifecycle()

    NuvioScreen(
        modifier = Modifier.fillMaxSize(),
    ) {
        stickyHeader {
            NuvioScreenHeader(
                title = stringResource(Res.string.compose_settings_page_continue_watching),
                onBack = onBack,
            )
        }
        continueWatchingSettingsContent(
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
    }
}

@Composable
fun AddonsSettingsScreen(
    onBack: () -> Unit,
) {
    val screenGraph = com.nuvio.app.LocalGraph.current
    val addonListRows = rememberAddonListRows()

    NuvioScreen(
        modifier = Modifier.fillMaxSize(),
        onReorder = { from, to -> moveSettingsListRow(
            screenGraph.addonRepository,
            screenGraph.homeCatalogSettingsRepository,
            screenGraph.usenetRepository,
            from,
            to,
        ) },
    ) {
        stickyHeader {
            NuvioScreenHeader(
                title = stringResource(Res.string.compose_settings_page_addons),
                onBack = onBack,
            )
        }
        addonsSettingsContent(addonListRows)
    }
}

@Composable
fun PluginsSettingsScreen(
    onBack: () -> Unit,
) {
    val graph = com.nuvio.app.LocalGraph.current
    if (!AppFeaturePolicy.pluginsEnabled) {
        AddonsSettingsScreen(onBack = onBack)
        return
    }

    LaunchedEffect(Unit) {
        graph.pluginRepository.initialize()
    }

    NuvioScreen(
        modifier = Modifier.fillMaxSize(),
    ) {
        stickyHeader {
            NuvioScreenHeader(
                title = stringResource(Res.string.compose_settings_page_plugins),
                onBack = onBack,
            )
        }
        pluginsSettingsContent()
    }
}

@Composable
fun AccountSettingsScreen(
    onBack: () -> Unit,
) {
    NuvioScreen(
        modifier = Modifier.fillMaxSize(),
    ) {
        stickyHeader {
            NuvioScreenHeader(
                title = stringResource(Res.string.compose_settings_page_account),
                onBack = onBack,
            )
        }
        accountSettingsContent(
            isTablet = false,
        )
    }
}
