package com.nuvio.app.controller.audio

import com.nuvio.app.TestRemoteServices
import com.nuvio.app.WindowsAdapters
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ControllerSoundSettingsTest {
    private val testApp by lazy { WindowsAdapters(::TestRemoteServices) }

    private var previousValue: Boolean = true

    @AfterTest
    fun restore() {
        testApp.graph.controllerSoundSettings.setEnabled(previousValue)
    }

    @Test
    fun desktopToggleUpdatesAndPersistsPreference() {
        assertTrue(testApp.graph.controllerSoundSettings.isSupported)
        previousValue = testApp.graph.controllerSoundSettings.isEnabled()

        testApp.graph.controllerSoundSettings.setEnabled(false)
        assertFalse(testApp.graph.controllerSoundSettings.isEnabled())
        assertFalse(testApp.graph.controllerSoundSettings.enabled.value)
        assertEquals(false, testApp.graph.stores.controllerSoundSettingsStore.loadEnabled())

        testApp.graph.controllerSoundSettings.setEnabled(true)
        assertTrue(testApp.graph.controllerSoundSettings.isEnabled())
        assertTrue(testApp.graph.controllerSoundSettings.enabled.value)
        assertEquals(true, testApp.graph.stores.controllerSoundSettingsStore.loadEnabled())
    }
}
