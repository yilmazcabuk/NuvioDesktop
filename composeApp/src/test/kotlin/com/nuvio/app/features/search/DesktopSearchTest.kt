package com.nuvio.app.features.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performTextInput
import com.nuvio.app.AppScreenTab
import com.nuvio.app.RootTabHost
import com.nuvio.app.controller.ControllerEvent
import com.nuvio.app.controller.ControllerFocusEngine
import com.nuvio.app.controller.XboxButton
import com.nuvio.app.core.ui.NuvioTheme
import com.nuvio.app.setWindowContent
import kotlin.test.Test
import kotlin.test.assertTrue
import org.junit.Rule

class DesktopSearchTest {
    private val testApp by lazy { com.nuvio.app.WindowsAdapters() }

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun openingSearchAcceptsTypingImmediately() {
        var tab by mutableStateOf(AppScreenTab.Home)
        compose.setWindowContent(testApp) {
            NuvioTheme {
                RootTabHost(selectedTab = tab) {
                    if (it == AppScreenTab.Search) SearchScreen()
                }
            }
        }
        compose.runOnIdle { tab = AppScreenTab.Search }
        compose.onNode(hasSetTextAction()).assertIsFocused()
    }

    @Test
    fun controllerCanFocusAndClearSearch() {
        compose.setWindowContent(testApp) { NuvioTheme { SearchScreen() } }
        compose.runOnIdle { assertTrue(testApp.desktopServices.controllerFocusEngine.handleEvent(ControllerEvent.ButtonPressed(XboxButton.Y))) }
        val field = compose.onNode(hasSetTextAction())
        field.performTextInput("Test")
        compose.runOnIdle { assertTrue(testApp.desktopServices.controllerFocusEngine.handleEvent(ControllerEvent.ButtonPressed(XboxButton.X))) }
        field.assertTextContains("")
    }

    @Test
    fun typingDoesNotTrapTabFocus() {
        lateinit var focus: FocusManager
        compose.setWindowContent(testApp) {
            NuvioTheme {
                focus = LocalFocusManager.current
                SearchScreen(searchFocusRequestCount = 1)
            }
        }
        val field = compose.onNode(hasSetTextAction())
        field.performTextInput("Test")
        compose.runOnIdle { assertTrue(focus.moveFocus(FocusDirection.Next)) }
        field.assertIsNotFocused()
    }
}
