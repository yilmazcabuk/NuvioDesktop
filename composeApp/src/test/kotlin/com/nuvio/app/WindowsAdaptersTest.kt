package com.nuvio.app

import kotlin.test.assertEquals
import kotlin.test.assertFalse

import kotlin.test.assertNotSame

import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertSame

class WindowsAdaptersTest {
    @Test
    fun customInstallationHasItsOwnProfileAndCache() {
        val storage = workflows.ports.storage
        assertEquals("Nuvio Custom", storage.rootDir.fileName.toString())
        assertEquals("Nuvio Custom", storage.cacheDir.parent.fileName.toString())
        assertFalse(workflows.ports.installer.isSupported)
    }

    @Test
    fun graphsDoNotShareMutableWorkflowsOrTrackingRegistrations() {
        val first = ApplicationGraph(WindowsAdapters())
        val second = ApplicationGraph(WindowsAdapters())
        assertSame(first.libraryDisplaySettingsRepository, first.libraryDisplaySettingsRepository)
        assertNotSame(first.libraryDisplaySettingsRepository, second.libraryDisplaySettingsRepository)
        assertNotSame(first.trackingProviders, second.trackingProviders)
        assertNotSame(first.watchedSnapshots, second.watchedSnapshots)
        assertNotSame(first.stores, second.stores)
    }

    @Test
    fun executableSuppliesTheSameStoresToEveryCaller() {
        assertIs<WindowsAdapters>(adapters)
        assertIs<com.nuvio.app.features.library.WindowsLibraryStore>(workflows.stores.libraryStore)
        assertIs<com.nuvio.app.features.watched.WindowsWatchedStore>(workflows.stores.watchedStore)
    }
}
