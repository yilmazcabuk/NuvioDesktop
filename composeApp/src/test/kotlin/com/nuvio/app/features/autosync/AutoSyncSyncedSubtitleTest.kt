package com.nuvio.app.features.autosync

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class AutoSyncSyncedSubtitleTest {
    private val testApp by lazy { com.nuvio.app.WindowsAdapters() }

    @AfterTest
    fun reset() {
        testApp.desktopServices.autoSyncSyncedSubtitle.clear()
    }

    @Test
    fun `a run that ends late leaves the run that replaced it in progress`() {
        val first = testApp.desktopServices.autoSyncSyncedSubtitle.start("https://subs/a.srt")
        val second = testApp.desktopServices.autoSyncSyncedSubtitle.start("https://subs/a.srt")

        testApp.desktopServices.autoSyncSyncedSubtitle.end(first)
        assertSame(second, testApp.desktopServices.autoSyncSyncedSubtitle.status.value)

        testApp.desktopServices.autoSyncSyncedSubtitle.end(second)
        assertNull(testApp.desktopServices.autoSyncSyncedSubtitle.status.value)
    }

    @Test
    fun `ending a run keeps the result it reached`() {
        val run = testApp.desktopServices.autoSyncSyncedSubtitle.start("https://subs/b.srt")
        testApp.desktopServices.autoSyncSyncedSubtitle.mark("https://subs/b.srt", AutoSyncState.NOT_NEEDED)

        testApp.desktopServices.autoSyncSyncedSubtitle.end(run)

        val status = testApp.desktopServices.autoSyncSyncedSubtitle.status.value
        assertEquals("https://subs/b.srt", status?.url)
        assertEquals(AutoSyncState.NOT_NEEDED, status?.state)
    }

    @Test
    fun `a stale run cannot fail the subtitle that replaced it`() {
        val stale = testApp.desktopServices.autoSyncSyncedSubtitle.start("https://subs/c.srt")
        val current = testApp.desktopServices.autoSyncSyncedSubtitle.start("https://subs/d.srt")

        testApp.desktopServices.autoSyncSyncedSubtitle.fail(stale)
        assertSame(current, testApp.desktopServices.autoSyncSyncedSubtitle.status.value)

        testApp.desktopServices.autoSyncSyncedSubtitle.fail(current)
        val status = testApp.desktopServices.autoSyncSyncedSubtitle.status.value
        assertEquals("https://subs/d.srt", status?.url)
        assertEquals(AutoSyncState.FAILED, status?.state)
    }

    @Test
    fun `a cleared run stays cleared`() {
        val run = testApp.desktopServices.autoSyncSyncedSubtitle.start("https://subs/e.srt")
        testApp.desktopServices.autoSyncSyncedSubtitle.clear()

        testApp.desktopServices.autoSyncSyncedSubtitle.fail(run)

        assertNull(testApp.desktopServices.autoSyncSyncedSubtitle.status.value)
    }
}
