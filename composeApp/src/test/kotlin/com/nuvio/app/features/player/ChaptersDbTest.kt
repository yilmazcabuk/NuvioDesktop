package com.nuvio.app.features.player

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChaptersDbTest {
    private val markers = """[{"time":"00:01:05.5","name":"Second"},{"time":"00:00:00.000","name":"First"}]"""

    @Test
    fun movieRejectsMismatchedReleaseAndSortsEntries() = runBlocking {
        val db = ChaptersDb { url ->
            assertTrue(url.endsWith("/show/tt1234567"))
            """{"type":"movie","imdbId":"tt1234567","chapters":[
              {"upvotes":12,"entries":[{"time":"00:00:00"},{"time":"02:30:00"}]},
              {"upvotes":4,"entries":$markers}]}"""
        }
        val chapters = db.lookup("tt1234567", null, null, true, null, null, 7200000)
        assertEquals(listOf(PlayerChapter(0, "First"), PlayerChapter(65500, "Second")), chapters)
    }

    @Test
    fun missingImdbUsesUniqueTitleYearAndExactEpisode() = runBlocking {
        val db = ChaptersDb { url ->
            when (url.substringAfter("/v1/")) {
                "show/tt1234567" -> error("404")
                "search?q=The+Show&type=tv" -> """{"results":[{"id":"show1","type":"tv","title":"The Show","year":"2014","imdbId":null}]}"""
                "show/show1" -> """{"id":"show1","type":"tv","episodes":[{"id":"wrong","title":"S01E11"},{"id":"right","slug":"the-show-s01e01-title"}]}"""
                "chapters/right" -> """{"episodeId":"right","chapters":[{"entries":$markers}]}"""
                else -> error("Unexpected request")
            }
        }
        assertEquals(2, db.lookup("tt1234567", "The Show", "2014", false, 1, 1, 90000).size)
        assertTrue(db.lookup("tt1234567", "The Show", "2013", false, 1, 1, 90000).isEmpty())
        assertTrue(db.lookup("tt1234567", "The Show", "2014", false, 1, 2, 90000).isEmpty())
    }

    @Test
    fun invalidOrUnavailableResultsLeaveTimelineUnsegmented() = runBlocking {
        for (bad in listOf("", "{}", "<html>", """{"type":"movie","imdbId":"tt1234567","chapters":[{"entries":$markers}]}""")) {
            assertTrue(ChaptersDb { bad }.lookup("tt1234567", null, null, true, null, null, 1000).isEmpty())
        }
    }
}
