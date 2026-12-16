package com.nuvio.app.core.storage

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class WindowsStoresTest {
    @Test
    fun existingPayloadsStaySeparatedByProfileAndFeature() {
        val storage = object : Storage {
            override val rootDir = Files.createTempDirectory("windows-stores")
            override val cacheDir = rootDir
            override fun store(name: String) = DesktopStorage.Store(rootDir.resolve("$name.properties"))
            override fun wipe() {
                Files.deleteIfExists(rootDir.resolve("nuvio_library_display_settings.properties"))
                Files.deleteIfExists(rootDir.resolve("nuvio_library.properties"))
                Files.deleteIfExists(rootDir.resolve("nuvio_watched.properties"))
                Files.deleteIfExists(rootDir)
            }
        }
        try {
            storage.store("nuvio_library").putString("library_1", "first")
            var activeId = 1
            val stores = WindowsStores(storage, ProfileKeys { activeId })
            stores.libraryDisplaySettingsStore.savePayload("profile one")
            activeId = 2
            stores.libraryDisplaySettingsStore.savePayload("profile two")
            assertEquals("profile two", stores.libraryDisplaySettingsStore.loadPayload())
            activeId = 1
            assertEquals("profile one", stores.libraryDisplaySettingsStore.loadPayload())
            stores.libraryStore.savePayload(2, "second")
            stores.watchedStore.savePayload(1, "watched")
            val reopened = WindowsStores(storage, ProfileKeys { 1 })
            assertEquals("first", reopened.libraryStore.loadPayload(1))
            assertEquals("second", storage.store("nuvio_library").getString("library_2"))
            assertEquals("watched", storage.store("nuvio_watched").getString("watched_1"))
        } finally {
            storage.wipe()
        }
    }
}
