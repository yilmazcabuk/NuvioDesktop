package com.nuvio.app.core.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import com.nuvio.app.controller.ControllerEvent
import com.nuvio.app.controller.ControllerFocusEngine
import com.nuvio.app.controller.RegisterControllerHandler
import com.nuvio.app.controller.XboxButton
import com.nuvio.app.setWindowContent
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule

class DesktopBackHandlerTest {
    private val testApp by lazy { com.nuvio.app.WindowsAdapters() }

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun controllerAndEscapeDismissTheTopLayerBeforeLeavingSettings() {
        var sheet by mutableStateOf(true)
        var page by mutableStateOf(true)
        val actions = mutableListOf<String>()
        compose.setWindowContent(testApp) {
            RegisterControllerHandler(onBack = { actions.add("home") })
            PlatformEscapeShortcut { actions.add("home") }
            PlatformBackHandler(page) {
                actions.add("settings")
                page = false
            }
            if (sheet) {
                PlatformBackHandler(true) {
                    actions.add("sheet")
                    sheet = false
                }
            }
        }

        compose.runOnIdle { testApp.desktopServices.controllerFocusEngine.handleEvent(ControllerEvent.ButtonPressed(XboxButton.B)) }
        compose.runOnIdle { testApp.graph.desktopEscapeShortcut.onBack?.invoke() }
        compose.runOnIdle { testApp.desktopServices.controllerFocusEngine.handleEvent(ControllerEvent.ButtonPressed(XboxButton.B)) }
        compose.runOnIdle { assertEquals(listOf("sheet", "settings", "home"), actions) }
    }
}
