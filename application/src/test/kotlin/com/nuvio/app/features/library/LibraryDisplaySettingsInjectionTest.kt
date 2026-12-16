package com.nuvio.app.features.library

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LibraryDisplaySettingsInjectionTest {
    private class MemoryStore : LibraryDisplaySettingsStore {
        var saved: String? = null
        override fun loadPayload(): String? = saved
        override fun savePayload(payload: String) { saved = payload }
    }

    @Test
    fun independentWorkflowsOnlyReadAndWriteTheirOwnStore() {
        val first = MemoryStore()
        val second = MemoryStore()
        val library = LibraryDisplaySettingsRepositoryWorkflow(first)
        val other = LibraryDisplaySettingsRepositoryWorkflow(second)
        library.setSortOption(LibrarySortOption.TITLE_DESC)
        other.ensureLoaded()
        assertEquals(LibrarySortOption.DEFAULT, other.uiState.value.sortOption)
        assertNull(second.saved)
        val reopened = LibraryDisplaySettingsRepositoryWorkflow(first)
        reopened.ensureLoaded()
        assertEquals(LibrarySortOption.TITLE_DESC, reopened.uiState.value.sortOption)
    }
}
