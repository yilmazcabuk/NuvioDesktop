package com.nuvio.app.features.servers

import com.nuvio.app.TestRemoteServices
import com.nuvio.app.WindowsAdapters
import com.nuvio.app.features.details.MetaDetails
import com.nuvio.app.features.tracking.TrackingExternalIds
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ServerUserStateProjectionTest {
    private val testApp by lazy { WindowsAdapters(::TestRemoteServices) }

    private val id = ServerItemRef("cfake", "7").encode()

    @AfterTest
    fun tearDown() {
        testApp.graph.watchProgressRepository.clearProgress(id)
        testApp.removeFakeServer()
        testApp.graph.watchProgressRepository.clearLocalState()
    }

    @Test
    fun importsServerProgressOnlyWhenEnabled() {
        val connection = testApp.installFakeServer()
        val details = ServerItemDetails(
            meta = MetaDetails(id = id, type = "movie", name = "Item 7"),
            externalIds = TrackingExternalIds(),
            userStates = listOf(
                ServerUserState(id, positionMs = 30_000L, durationMs = 60_000L, played = false, lastPlayedEpochMs = 5_000L),
            ),
        )

        testApp.graph.serverUserStateProjection.apply(details)
        assertNull(testApp.graph.watchProgressRepository.progressForVideo(id))

        testApp.graph.serverRepository.setImportWatchState(connection.id, true)
        testApp.graph.serverUserStateProjection.apply(details)
        assertEquals(30_000L, testApp.graph.watchProgressRepository.progressForVideo(id)?.lastPositionMs)
    }
}
