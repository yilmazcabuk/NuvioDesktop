package com.nuvio.app.features.servers

import com.nuvio.app.TestRemoteServices
import com.nuvio.app.WindowsAdapters
import com.nuvio.app.features.streams.AddonStreamGroup
import com.nuvio.app.features.streams.StreamAutoPlayMode
import com.nuvio.app.features.streams.StreamAutoPlaySource
import com.nuvio.app.features.streams.isSelectableForPlayback
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

class ServerPlaybackTest {
    private val testApp by lazy { WindowsAdapters(::TestRemoteServices) }

    @AfterTest
    fun tearDown() = testApp.removeFakeServer()

    @Test
    fun nativeRequestsProduceOneAttributedGroup() = runTest {
        val connection = testApp.installFakeServer()
        val videoId = ServerItemRef(connection.id, "42").encode()

        val sources = testApp.graph.serverStreams.sources(type = "movie", videoId = videoId, season = null, episode = null)
        val group = sources.single().load()

        assertEquals("Fake · Box", group.addonName)
        assertTrue(testApp.graph.serverStreams.isServerSourceId(group.addonId))
        val stream = group.streams.single()
        assertEquals(ServerPlaybackTarget(ServerItemRef(connection.id, "42"), "src-42"), stream.serverTarget)
        assertNull(stream.playableDirectUrl)
        assertTrue(stream.hasPlayableSource)
        assertTrue(stream.needsServerPreparation)
        assertFalse(stream.isTorrentStream)
        assertTrue(stream.isSelectableForPlayback(testApp.graph.usenetRepository, debridEnabled = false))
    }

    @Test
    fun serverItemsAndMatchableCatalogTitlesArePlayable() {
        val connection = testApp.installFakeServer()
        assertTrue(testApp.graph.serverStreams.canServe("movie", ServerItemRef(connection.id, "42").encode()))
        assertTrue(testApp.graph.serverStreams.canServe("movie", "tt0111161"))
        assertTrue(testApp.graph.serverStreams.canServe("series", "tt0944947:1:1"))
        assertFalse(testApp.graph.serverStreams.canServe("movie", "someaddon:1"))
        assertFalse(testApp.graph.serverStreams.canServe("movie", ServerItemRef("cmissing", "42").encode()))

        testApp.graph.serverRepository.setEnabled(connection.id, false)
        assertFalse(testApp.graph.serverStreams.canServe("movie", ServerItemRef(connection.id, "42").encode()))
        assertFalse(testApp.graph.serverStreams.canServe("movie", "tt0111161"))
    }

    @Test
    fun catalogDetailsSettingListsServerFilesFirst() = runTest {
        val connection = testApp.installFakeServer()
        assertFalse(testApp.graph.serverStreams.sources("movie", "tt0111161", null, null).single().preferred)

        testApp.graph.serverRepository.setCatalogMetadata(connection.id, true)
        val source = testApp.graph.serverStreams.sources("movie", "tt0111161", null, null).single()
        assertTrue(source.preferred)

        val addon = AddonStreamGroup(addonName = "Addon", addonId = "addon:a", streams = emptyList())
        val ordered = testApp.graph.streamAutoPlaySelector.orderAddonStreams(
            groups = listOf(addon, source.loadingGroup()),
            installedOrder = listOf("Addon"),
            preferredGroupIds = setOf(source.addonId),
        )
        assertEquals(listOf(source.addonId, "addon:a"), ordered.map { it.addonId })
    }

    @Test
    fun autoplayCanChooseServerCandidates() = runTest {
        val connection = testApp.installFakeServer()
        val stream = testApp.graph.serverStreams.candidates(ServerItemRef(connection.id, "42")).single()

        val selected = testApp.graph.streamAutoPlaySelector.selectAutoPlayStream(
            streams = listOf(stream),
            mode = StreamAutoPlayMode.FIRST_STREAM,
            regexPattern = "",
            source = StreamAutoPlaySource.INSTALLED_ADDONS_ONLY,
            installedAddonNames = emptySet(),
            selectedAddons = emptySet(),
            selectedPlugins = setOf("Some plugin"),
        )
        assertEquals(stream, selected)
    }

    @Test
    fun reportsLifecycleInOrderAndStopsOnce() = runTest {
        val provider = FakeServerProvider()
        val connection = testApp.installFakeServer(provider)
        val stream = testApp.graph.serverStreams.candidates(ServerItemRef(connection.id, "42")).single()

        val prepared = testApp.graph.serverPlayback.prepare(stream)
        val url = assertNotNull(prepared.playableDirectUrl)
        assertTrue(testApp.graph.serverPlayback.isServerSource(url))

        testApp.graph.serverPlayback.onPlaybackSnapshot(url, 0L, isPlaying = false, isLoading = true, isEnded = false)
        testApp.graph.serverPlayback.onPlaybackSnapshot(url, 0L, isPlaying = true, isLoading = false, isEnded = false)
        testApp.graph.serverPlayback.onPlaybackSnapshot(url, 1_000L, isPlaying = false, isLoading = false, isEnded = false)
        testApp.graph.serverPlayback.onPlaybackSnapshot(url, 1_000L, isPlaying = true, isLoading = false, isEnded = false)
        testApp.graph.serverPlayback.onPlaybackSnapshot(url, 2_000L, isPlaying = false, isLoading = false, isEnded = true)
        testApp.graph.serverPlayback.stop(url)

        val expected = listOf(
            ServerPlaybackEventType.START,
            ServerPlaybackEventType.PAUSE,
            ServerPlaybackEventType.RESUME,
            ServerPlaybackEventType.STOP,
        )
        withContext(Dispatchers.Default) {
            withTimeout(5_000L) { while (provider.reported.size < expected.size) delay(10) }
        }
        assertEquals(expected, provider.reported.toList())
        assertFalse(testApp.graph.serverPlayback.isServerSource(url))
    }

    @Test
    fun providerWithoutTranscodingHasNoFallback() = runTest {
        val connection = testApp.installFakeServer()
        val prepared = testApp.graph.serverPlayback.prepare(testApp.graph.serverStreams.candidates(ServerItemRef(connection.id, "7")).single())
        val url = assertNotNull(prepared.playableDirectUrl)

        assertNull(testApp.graph.serverPlayback.fallback(url))
        testApp.graph.serverPlayback.stop(url)
    }

    @Test
    fun switchesTranscodeAudioByRestartingTheSession() = runTest {
        val provider = FakeServerProvider(transcodes = true)
        val connection = testApp.installFakeServer(provider)
        val prepared = testApp.graph.serverPlayback.prepare(testApp.graph.serverStreams.candidates(ServerItemRef(connection.id, "42")).single())
        val url = assertNotNull(prepared.playableDirectUrl)
        assertEquals(listOf(1 to true, 2 to false), testApp.graph.serverPlayback.audioTracks(url).map { it.index to it.selected })

        val switched = assertNotNull(testApp.graph.serverPlayback.switchAudio(url, 2))

        val request = provider.playbackRequests.last()
        assertEquals(2, request.audioStreamIndex)
        assertFalse(request.capabilities.allowDirectPlay)
        assertFalse(testApp.graph.serverPlayback.isServerSource(url))
        assertTrue(testApp.graph.serverPlayback.isServerSource(switched.url))
        assertEquals(listOf(1 to false, 2 to true), testApp.graph.serverPlayback.audioTracks(switched.url).map { it.index to it.selected })
        withContext(Dispatchers.Default) {
            withTimeout(5_000L) { while (ServerPlaybackEventType.STOP !in provider.reported) delay(10) }
        }
        testApp.graph.serverPlayback.stop(switched.url)
    }

    @Test
    fun burnsInSubtitlesByRestartingTheTranscode() = runTest {
        val provider = FakeServerProvider(transcodes = true)
        val connection = testApp.installFakeServer(provider)
        val url = assertNotNull(testApp.graph.serverPlayback.prepare(testApp.graph.serverStreams.candidates(ServerItemRef(connection.id, "42")).single()).playableDirectUrl)
        val japanese = assertNotNull(testApp.graph.serverPlayback.switchAudio(url, 2))

        val burnedIn = assertNotNull(testApp.graph.serverPlayback.switchSubtitle(japanese.url, 3))

        val request = provider.playbackRequests.last()
        assertEquals(3, request.subtitleStreamIndex)
        assertEquals(2, request.audioStreamIndex)
        assertFalse(request.capabilities.allowDirectPlay)
        assertEquals(listOf(3), testApp.graph.serverPlayback.burnInSubtitles(burnedIn.url).filter { it.selected }.map { it.index })

        val english = assertNotNull(testApp.graph.serverPlayback.switchAudio(burnedIn.url, 1))
        assertEquals(3, provider.playbackRequests.last().subtitleStreamIndex)

        val cleared = assertNotNull(testApp.graph.serverPlayback.switchSubtitle(english.url, null))
        assertNull(provider.playbackRequests.last().subtitleStreamIndex)
        assertTrue(testApp.graph.serverPlayback.burnInSubtitles(cleared.url).none { it.selected })
        testApp.graph.serverPlayback.stop(cleared.url)
    }

    @Test
    fun resumesFromTheServerOnlyWhenItWatchedMoreRecently() = runTest {
        val provider = FakeServerProvider().apply {
            userStates["7"] = listOf(ServerUserState("v7", positionMs = 30_000L, durationMs = 60_000L, played = false, lastPlayedEpochMs = 5_000L))
        }
        val connection = testApp.installFakeServer(provider)
        val url = assertNotNull(testApp.graph.serverPlayback.prepare(testApp.graph.serverStreams.candidates(ServerItemRef(connection.id, "7")).single()).playableDirectUrl)

        assertEquals(30_000L, testApp.graph.serverPlayback.newerResumePositionMs(url, savedAtEpochMs = null))
        assertEquals(30_000L, testApp.graph.serverPlayback.newerResumePositionMs(url, savedAtEpochMs = 4_000L))
        assertNull(testApp.graph.serverPlayback.newerResumePositionMs(url, savedAtEpochMs = 5_000L))
        assertNull(testApp.graph.serverPlayback.newerResumePositionMs("https://other.example/7", savedAtEpochMs = null))
        testApp.graph.serverPlayback.stop(url)
    }

    @Test
    fun directPlayLeavesTracksToThePlayer() = runTest {
        val connection = testApp.installFakeServer()
        val url = assertNotNull(testApp.graph.serverPlayback.prepare(testApp.graph.serverStreams.candidates(ServerItemRef(connection.id, "7")).single()).playableDirectUrl)

        assertTrue(testApp.graph.serverPlayback.audioTracks(url).isEmpty())
        assertTrue(testApp.graph.serverPlayback.burnInSubtitles(url).isEmpty())
        assertNull(testApp.graph.serverPlayback.switchAudio(url, 2))
        assertNull(testApp.graph.serverPlayback.switchSubtitle(url, 3))
        assertTrue(testApp.graph.serverPlayback.isServerSource(url))
        testApp.graph.serverPlayback.stop(url)
    }
}
