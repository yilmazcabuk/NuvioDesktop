package com.nuvio.app.features.search

import com.nuvio.app.core.storage.DesktopStorage
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StoredSearchHistoryRepositoryTest {
    @Test
    fun readsExistingKeysAndKeepsProfilesSeparateAcrossReloads() {
        val directory = Files.createTempDirectory("search-history")
        val file = directory.resolve("history.properties")
        try {
            val store = DesktopStorage.Store(file)
            store.putString("search_history_1", """[" test ", "test", "a", "two"]""")
            store.putString("search_history_2", "invalid")
            val repository = StoredSearchHistoryRepository(store)
            assertEquals(listOf("test", "two"), repository.load(1).entries)
            assertEquals(emptyList(), repository.load(2).entries)
            repository.saveEnabled(1, false)
            repository.saveEntries(2, listOf("second"))
            val reopened = StoredSearchHistoryRepository(DesktopStorage.Store(file))
            assertFalse(reopened.load(1).enabled)
            assertTrue(reopened.load(2).enabled)
            assertEquals(listOf("second"), reopened.load(2).visibleEntries)
            assertEquals(listOf("test", "two"), reopened.load(1).entries)
        } finally {
            Files.deleteIfExists(file)
            Files.deleteIfExists(directory)
        }
    }
}
