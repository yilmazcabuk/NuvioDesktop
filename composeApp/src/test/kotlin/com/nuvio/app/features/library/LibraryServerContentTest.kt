package com.nuvio.app.features.library

import com.nuvio.app.TestRemoteServices
import com.nuvio.app.WindowsAdapters
import com.nuvio.app.features.servers.FakeServerProvider
import com.nuvio.app.features.servers.ServerFailure
import com.nuvio.app.features.servers.installFakeServer
import com.nuvio.app.features.servers.removeFakeServer
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class LibraryServerContentTest {
    private val testApp by lazy { WindowsAdapters(::TestRemoteServices) }

    @AfterTest
    fun tearDown() = testApp.removeFakeServer()

    @Test
    fun loadsAShelfForEverySelectedLibrary() = runTest {
        testApp.installFakeServer(FakeServerProvider(movieCount = 5))

        val shelves = loadServerShelves(testApp.graph.serverCatalog)

        assertEquals(listOf("Box · Movies", "Box · Shows"), shelves.map { it.ref.title })
        assertTrue(shelves.all { it.failure == null && it.section?.items?.size == 5 && it.section?.hasMore == false })
    }

    @Test
    fun reportsAFailingLibraryWithoutHidingTheOthers() = runTest {
        testApp.installFakeServer(FakeServerProvider(movieCount = 5).apply { failingLibraries += "20" })

        val (movies, shows) = loadServerShelves(testApp.graph.serverCatalog)

        assertEquals(5, movies.section?.items?.size)
        assertNull(shows.section)
        assertEquals(ServerFailure.UNREACHABLE, shows.failure)
    }

    @Test
    fun skipsDisabledServers() = runTest {
        val connection = testApp.installFakeServer()
        testApp.graph.serverRepository.setEnabled(connection.id, false)

        assertTrue(loadServerShelves(testApp.graph.serverCatalog).isEmpty())
    }
}
