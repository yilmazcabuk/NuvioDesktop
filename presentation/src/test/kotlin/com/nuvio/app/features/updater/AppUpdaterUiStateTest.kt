package com.nuvio.app.features.updater

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppUpdaterUiStateTest {
    private val release = AppUpdate("2.0.0", "Release", "", null, "app.msi", "https://example.com/app.msi", null)

    @Test
    fun ignoredUpdateIsAvailableButOnlyShownOnManualCheck() {
        val state = AppUpdaterUiState(isChecking = true)
        val checked = state.checked(release, "1.0.0", release.tag, force = false)
        assertTrue(checked.isUpdateAvailable)
        assertFalse(checked.isChecking)
        assertFalse(checked.showDialog)
        assertTrue(checked.checked(release, "1.0.0", release.tag, force = true).showDialog)
    }

    @Test
    fun onlyKeepsDownloadsForTheSamePendingRelease() {
        val state = AppUpdaterUiState(update = release, downloadedUpdatePath = "app.msi")
        assertEquals("app.msi", state.checked(release, "1.0.0", null, false).downloadedUpdatePath)
        assertNull(state.checked(release.copy(tag = "3.0.0"), "1.0.0", null, false).downloadedUpdatePath)
        assertNull(state.checked(release, "2.0.0", null, true).downloadedUpdatePath)
    }
}
