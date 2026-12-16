package com.nuvio.app

import kotlin.test.assertEquals
import kotlin.test.assertFalse

import kotlin.test.assertNotSame

import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertSame

class WindowsAdaptersTest {
    private val testApp by lazy { WindowsAdapters(::TestRemoteServices) }

    @Test
    fun customInstallationHasItsOwnProfileAndCache() {
        val storage = testApp.graph.ports.storage
        assertEquals("Nuvio Custom", storage.rootDir.fileName.toString())
        assertEquals("Nuvio Custom", storage.cacheDir.parent.fileName.toString())
        assertFalse(testApp.graph.ports.installer.isSupported)
    }

    @Test
    fun graphsDoNotShareMutableWorkflowsOrTrackingRegistrations() {
        val first = WindowsAdapters().graph
        val second = WindowsAdapters().graph
        assertSame(first.libraryDisplaySettingsRepository, first.libraryDisplaySettingsRepository)
        assertNotSame(first.libraryDisplaySettingsRepository, second.libraryDisplaySettingsRepository)
        assertNotSame(first.trackingProviders, second.trackingProviders)
        assertNotSame(first.watchedSnapshots, second.watchedSnapshots)
        assertNotSame(first.stores, second.stores)
    }

    @Test
    fun executableSuppliesTheSameStoresToEveryCaller() {
        assertIs<WindowsAdapters>(testApp.graph.ports)
        assertIs<com.nuvio.app.features.library.WindowsLibraryStore>(testApp.graph.stores.libraryStore)
        assertIs<com.nuvio.app.features.watched.WindowsWatchedStore>(testApp.graph.stores.watchedStore)
    }
}
