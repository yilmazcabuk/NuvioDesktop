package com.nuvio.app.text

import kotlin.test.Test
import kotlin.test.assertEquals

class ComposeMessagesTest {
    @Test
    fun everyApplicationMessageHasAResource() {
        val resources = MessageKey.entries.map { it.resource }
        assertEquals(MessageKey.entries.size, resources.distinct().size)
    }
}
