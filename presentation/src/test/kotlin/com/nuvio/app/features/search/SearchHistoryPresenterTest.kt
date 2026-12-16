package com.nuvio.app.features.search

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class SearchHistoryPresenterTest {
    private class MemoryHistory : SearchHistoryRepository {
        var history = SearchHistory.restore(listOf("first"), true)
        var writes = 0
        override fun load(profileId: Int) = history
        override fun saveEntries(profileId: Int, entries: List<String>) {
            assertEquals(7, profileId)
            history = SearchHistory.restore(entries, history.enabled)
            writes++
        }
        override fun saveEnabled(profileId: Int, enabled: Boolean) {
            assertEquals(7, profileId)
            history = history.withEnabled(enabled)
        }
    }

    @Test
    fun recordsOnlyMatchingCompletedSearchesWithResults() {
        val repository = MemoryHistory()
        val presenter = SearchHistoryPresenter(repository, 7)
        presenter.onResults("next", "old", false, true)
        presenter.onResults("next", "next", true, true)
        presenter.onResults("next", "next", false, false)
        presenter.onResults("x", "x", false, true)
        assertEquals(0, repository.writes)
        repeat(2) { presenter.onResults(" next ", "next", false, true) }
        assertEquals(1, repository.writes)
        assertEquals(listOf("next", "first"), presenter.state.value.visibleEntries)
    }

    @Test
    fun disablingHidesAndPreservesHistoryWithoutRecording() {
        val repository = MemoryHistory()
        val presenter = SearchHistoryPresenter(repository, 7)
        presenter.setEnabled(false)
        assertFalse(repository.history.enabled)
        presenter.onResults("next", "next", false, true)
        assertEquals(emptyList(), presenter.state.value.visibleEntries)
        presenter.setEnabled(true)
        assertEquals(listOf("first"), presenter.state.value.visibleEntries)
        presenter.removeSearch("first")
        assertEquals(emptyList(), repository.history.entries)
    }
}
