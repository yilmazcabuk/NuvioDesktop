package com.nuvio.app

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotSame
import kotlin.test.assertSame

class WindowsAdaptersTest {
    private val testApp by lazy { WindowsAdapters() }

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
    fun windowsKeepTheirOwnServicesAndPlayerCallbacks() {
        val clock = java.time.Clock.fixed(java.time.Instant.EPOCH, java.time.ZoneOffset.UTC)
        val first = WindowsAdapters(wallClock = clock)
        val other = WindowsAdapters()
        assertSame(clock, first.graph.clock)
        assertSame(first, first.graph.ports)
        assertSame(first.dataServices, first.remote)
        assertSame(first.graph.playerLaunchStore, first.desktopServices.player.playerLaunchStore)
        assertSame(first.graph.ports.messages, first.desktopServices.player.messages)
        assertNotSame(first.remote, other.remote)
        assertNotSame(first.session, other.session)
        assertNotSame(first.graph.audioSyncSettings, other.graph.audioSyncSettings)
        assertNotSame(first.graph.subtitleSyncStatus, other.graph.subtitleSyncStatus)
        assertNotSame(first.graph.controllerInput, other.graph.controllerInput)
        assertNotSame(first.desktopServices.controllerManager, other.desktopServices.controllerManager)
        assertNotSame(first.desktopServices.player, other.desktopServices.player)
        assertNotSame(first.graph.playerLaunchStore, other.graph.playerLaunchStore)
        assertNotSame(first.graph.streamLaunchStore, other.graph.streamLaunchStore)
        assertNotSame(first.graph.playerControllerBridge, other.graph.playerControllerBridge)
        assertNotSame(first.graph.appDeepLinkRepository, other.graph.appDeepLinkRepository)
    }

    @Test
    fun executableSuppliesTheSameStoresToEveryCaller() {
        assertIs<WindowsAdapters>(testApp.graph.ports)
        assertIs<com.nuvio.app.features.library.WindowsLibraryStore>(testApp.graph.stores.libraryStore)
        assertIs<com.nuvio.app.features.watched.WindowsWatchedStore>(testApp.graph.stores.watchedStore)
    }
}
