package com.nuvio.app.features.autosync

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EmbeddedSubtitleTimelineLoaderTest {
    @Test
    fun legacyMatroskaAssCodecIdsAreTreatedAsAss() {
        listOf("S_TEXT/ASS", "S_TEXT/SSA", "S_ASS", "S_SSA", "s_ass").forEach { codecId ->
            assertTrue(isMatroskaAssCodec(codecId), codecId)
        }
        assertFalse(isMatroskaAssCodec("S_TEXT/UTF8"))
        assertFalse(isMatroskaAssCodec(null))
    }
}
