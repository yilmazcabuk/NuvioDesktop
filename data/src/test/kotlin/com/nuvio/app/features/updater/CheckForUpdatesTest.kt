package com.nuvio.app.features.updater

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class CheckForUpdatesTest {
    private val source = AppUpdateReleaseSource("owner", "repo", userAgent = "Nuvio")
    private val selector = AppUpdateAssetSelector(listOf(".msi"))

    @Test
    fun distinguishesMissingReleasesFromHttpErrors() = runBlocking {
        suspend fun failure(status: Int): Throwable? {
            val repository = GitHubReleaseRepository(source) { url, headers ->
                assertEquals("https://api.github.com/repos/owner/repo/releases/latest", url)
                assertEquals("Nuvio", headers["User-Agent"])
                ReleaseResponse(status, "{}")
            }
            return CheckForUpdates(repository, selector)(UpdateChannel.STABLE).exceptionOrNull()
        }
        assertIs<NoChannelReleaseException>(failure(404))
        assertIs<NoChannelReleaseException>(failure(200))
        assertEquals(503, assertIs<ReleaseHttpException>(failure(503)).status)
    }

    @Test
    fun cancellationPropagatesToCaller() {
        val check = CheckForUpdates(ReleaseRepository { throw CancellationException() }, selector)
        assertFailsWith<CancellationException> { runBlocking { check(UpdateChannel.BETA) } }
    }
}
