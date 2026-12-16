package com.nuvio.app.features.search

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class SearchHistoryPresenter(
    private val repository: SearchHistoryRepository,
    private val profileId: Int,
) {
    private val history = MutableStateFlow(repository.load(profileId))
    val state = history.asStateFlow()

    fun onResults(query: String, requestedQuery: String?, loading: Boolean, hasResults: Boolean) {
        if (loading || !hasResults || query.trim() != requestedQuery) return
        update { it.record(query) }
    }

    fun removeSearch(query: String) = update { it.remove(query) }
    fun setEnabled(enabled: Boolean) = update { it.withEnabled(enabled) }

    @Synchronized
    private fun update(change: (SearchHistory) -> SearchHistory) {
        val current = history.value
        val next = change(current)
        if (current.entries != next.entries) repository.saveEntries(profileId, next.entries)
        if (current.enabled != next.enabled) repository.saveEnabled(profileId, next.enabled)
        history.value = next
    }
}
