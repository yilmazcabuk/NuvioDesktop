package com.nuvio.app.features.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle

internal val LocalSearchHistory = compositionLocalOf<SearchHistoryPresenter?> { null }

@Composable
internal fun rememberSearchHistory(): SearchHistoryPresenter {
    LocalSearchHistory.current?.let { return it }
    val graph = com.nuvio.app.LocalGraph.current
    val profile by graph.profileRepository.state.collectAsStateWithLifecycle()
    val profileId = profile.activeProfile?.profileIndex ?: 1
    return remember(graph, profileId) {
        SearchHistoryPresenter(graph.ports.searchHistory, profileId)
    }
}
