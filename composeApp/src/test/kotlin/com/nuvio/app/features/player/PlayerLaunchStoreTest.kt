package com.nuvio.app.features.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlayerLaunchStoreTest {
    private val testApp by lazy { com.nuvio.app.WindowsAdapters() }

    @Test
    fun storesAndRemovesLaunchesById() {
        val launch = testLaunch()

        val launchId = testApp.graph.playerLaunchStore.put(launch)

        assertEquals(launch, testApp.graph.playerLaunchStore.get(launchId))

        testApp.graph.playerLaunchStore.remove(launchId)

        assertNull(testApp.graph.playerLaunchStore.get(launchId))
    }

    @Test
    fun updatesOnlyStoredLaunches() {
        val launchId = testApp.graph.playerLaunchStore.put(testLaunch())

        testApp.graph.playerLaunchStore.update(launchId) { it.copy(initialPositionMs = 442_000L) }

        assertEquals(442_000L, testApp.graph.playerLaunchStore.get(launchId)?.initialPositionMs)

        testApp.graph.playerLaunchStore.remove(launchId)
        testApp.graph.playerLaunchStore.update(launchId) { it.copy(initialPositionMs = 1L) }

        assertNull(testApp.graph.playerLaunchStore.get(launchId))
    }

    private fun testLaunch() = PlayerLaunch(
        profileId = 1,
        title = "Title",
        sourceUrl = "https://example.com/video.m3u8?token=a/b:c",
        externalSubtitles = emptyList(),
        streamTitle = "Source",
        providerName = "Provider",
        parentMetaId = "tt1234567",
        parentMetaType = "movie",
    )
}
