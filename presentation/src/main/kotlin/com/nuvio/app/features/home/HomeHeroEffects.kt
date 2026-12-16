package com.nuvio.app.features.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay

@Composable
internal fun HomeHeroMetaLoadEffect(items: List<MetaPreview>) {
    val graph = com.nuvio.app.LocalGraph.current
    val mdbListSettings by remember {
        graph.mdbListSettingsRepository.ensureLoaded()
        graph.mdbListSettingsRepository.uiState
    }.collectAsStateWithLifecycle()
    val tmdbSettings by remember {
        graph.tmdbSettingsRepository.ensureLoaded()
        graph.tmdbSettingsRepository.uiState
    }.collectAsStateWithLifecycle()
    val showMdbListRatings = mdbListSettings.isActive && mdbListSettings.showOnHero

    LaunchedEffect(items, mdbListSettings, tmdbSettings) {
        delay(LOAD_DEBOUNCE_MS)
        graph.homeHeroMetaRepository.load(items, mdbListSettings.takeIf { showMdbListRatings })
    }
}

@Composable
internal fun rememberHomeHeroState(items: List<MetaPreview>): HomeHeroState {
    val graph = com.nuvio.app.LocalGraph.current
    val mdbListSettings by remember {
        graph.mdbListSettingsRepository.ensureLoaded()
        graph.mdbListSettingsRepository.uiState
    }.collectAsStateWithLifecycle()
    val metaScreenSettings by remember {
        graph.metaScreenSettingsRepository.ensureLoaded()
        graph.metaScreenSettingsRepository.uiState
    }.collectAsStateWithLifecycle()
    val metas by graph.homeHeroMetaRepository.metas.collectAsStateWithLifecycle()
    val showMdbListRatings = mdbListSettings.isActive && mdbListSettings.showOnHero

    val heroItems = remember(items, metas) {
        items.map { item -> metas[item.stableKey()]?.let(item::withHeroMeta) ?: item }
    }
    return HomeHeroState(
        items = heroItems,
        showImdbRating = metaScreenSettings.showOverallRatings,
        showMdbListRatings = showMdbListRatings,
    )
}

private const val LOAD_DEBOUNCE_MS = 400L
