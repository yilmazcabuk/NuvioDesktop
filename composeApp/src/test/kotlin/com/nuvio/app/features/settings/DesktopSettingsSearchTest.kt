package com.nuvio.app.features.settings

import com.nuvio.app.setWindowContent

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.nuvio.app.TestRemoteServices
import com.nuvio.app.WindowsAdapters
import com.nuvio.app.core.storage.DesktopStorage
import com.nuvio.app.core.ui.DesktopEscapeShortcut
import com.nuvio.app.core.ui.NuvioTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.settings_advanced_controller_input
import nuvio.composeapp.generated.resources.settings_playback_decoder_priority
import org.jetbrains.compose.resources.stringResource
import org.junit.Rule

class DesktopSettingsSearchTest {
    private val testApp by lazy { WindowsAdapters(::TestRemoteServices) }

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun searchFindsTheControllerSwitchAndSavesChanges() {
        val original = testApp.graph.controllerInput.enabled
        lateinit var title: String
        compose.setWindowContent(testApp) {
            NuvioTheme {
                title = stringResource(Res.string.settings_advanced_controller_input)
                SettingsScreen()
            }
        }
        try {
            compose.onNode(hasSetTextAction()).performTextInput(title)
            val row = compose.onNode(hasText(title) and !hasSetTextAction())
            row.performClick()
            row.performScrollTo().performClick()
            compose.runOnIdle {
                assertEquals(!original, testApp.graph.controllerInput.enabled)
                assertEquals(!original, DesktopStorage.store("nuvio_controller_input").getBoolean("enabled"))
            }
        } finally {
            testApp.graph.controllerInput.enabled = original
        }
    }

    @Test
    fun searchSurvivesResizeAndBackReturnsToResultsBeforeClearingThem() {
        var width by mutableStateOf(650.dp)
        lateinit var query: String
        compose.setWindowContent(testApp) {
            NuvioTheme {
                query = stringResource(Res.string.settings_playback_decoder_priority)
                Box(Modifier.width(width)) {
                    SettingsScreen()
                }
            }
        }
        val field = compose.onNode(hasSetTextAction())
        field.performTextInput(query)
        compose.runOnIdle { width = 1000.dp }
        field.assertTextContains(query)
        compose.onNode(hasText(query) and !hasSetTextAction()).performClick()
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        compose.runOnIdle { assertNotNull(DesktopEscapeShortcut.onBack).invoke() }
        field.assertTextContains(query)
        compose.runOnIdle { assertNotNull(DesktopEscapeShortcut.onBack).invoke() }
        field.assertTextContains("")
        compose.runOnIdle { assertNull(DesktopEscapeShortcut.onBack) }
    }
}
