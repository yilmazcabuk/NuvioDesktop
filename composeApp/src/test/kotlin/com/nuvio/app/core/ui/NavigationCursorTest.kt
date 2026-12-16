package com.nuvio.app.core.ui

import com.nuvio.app.controller.ControllerEvent
import com.nuvio.app.controller.ControllerManager
import com.nuvio.app.controller.XboxButton
import java.awt.Canvas
import java.awt.Cursor
import java.awt.Panel
import java.awt.Point
import java.awt.event.MouseEvent
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class NavigationCursorTest {
    private val testApp by lazy { com.nuvio.app.WindowsAdapters() }

    @AfterTest
    fun resetController() {
        testApp.desktopServices.controllerManager.forceDeactivateController()
        testApp.desktopServices.controllerManager.updateConnectedCount(0)
    }

    @Test
    fun restoresTheOriginalTargetsWhenFocusChanges() {
        val window = Panel()
        val content = Canvas()
        window.add(content)
        content.cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        val hidden = Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR)
        val restore = hideNavigationCursor(listOf(window, content), hidden)

        assertSame(hidden, content.cursor)
        window.remove(content)
        restore()

        assertFalse(content.isCursorSet)
        assertFalse(window.isCursorSet)
        assertSame(Cursor.getDefaultCursor(), content.cursor)
    }

    @Test
    fun leavesCursorsSetByOtherComponentsAlone() {
        val input = Canvas()
        val text = Cursor.getPredefinedCursor(Cursor.TEXT_CURSOR)
        val hidden = Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR)
        input.cursor = text
        val restore = hideNavigationCursor(listOf(input), hidden)
        restore()
        assertSame(text, input.cursor)

        val restoreAgain = hideNavigationCursor(listOf(input), hidden)
        input.cursor = Cursor.getDefaultCursor()
        restoreAgain()
        assertSame(Cursor.getDefaultCursor(), input.cursor)
    }

    @Test
    fun acceptsMouseInputImmediatelyAndIgnoresLayoutEventsAtTheSamePosition() {
        val origin = Point(20, 40)
        fun event(id: Int, x: Int = 20) = MouseEvent(Canvas(), id, 0L, 0, 0, 0, x, 40, 0, false, 0)

        assertFalse(event(MouseEvent.MOUSE_EXITED).isPointerInput(origin))
        assertFalse(event(MouseEvent.MOUSE_MOVED).isPointerInput(origin))
        assertTrue(event(MouseEvent.MOUSE_MOVED, 21).isPointerInput(origin))
        assertTrue(event(MouseEvent.MOUSE_PRESSED).isPointerInput(origin))
        assertTrue(event(MouseEvent.MOUSE_WHEEL).isPointerInput(origin))
        assertTrue(event(MouseEvent.MOUSE_DRAGGED).isPointerInput(origin))
    }

    @Test
    fun lastPadDisconnectEndsControllerNavigationButLeavesKeyboardNavigationAlone() {
        testApp.desktopServices.controllerManager.updateConnectedCount(2)
        testApp.desktopServices.controllerManager.notifyControllerInput()
        testApp.desktopServices.controllerManager.updateConnectedCount(1)
        assertTrue(testApp.desktopServices.controllerManager.isNavigationActive.value)
        testApp.desktopServices.controllerManager.updateConnectedCount(0)
        assertFalse(testApp.desktopServices.controllerManager.isNavigationActive.value)
        assertFalse(testApp.desktopServices.controllerManager.isControllerActive.value)

        testApp.desktopServices.controllerManager.updateConnectedCount(1)
        testApp.desktopServices.controllerManager.notifyNavigationInput()
        testApp.desktopServices.controllerManager.updateConnectedCount(0)
        assertTrue(testApp.desktopServices.controllerManager.isNavigationActive.value)
    }

    @Test
    fun controllerReleaseEventsDoNotHideThePointerAgain() {
        testApp.desktopServices.controllerManager.notifyControllerInput()
        testApp.desktopServices.controllerManager.forceDeactivateController()
        testApp.desktopServices.controllerManager.dispatchEvent(ControllerEvent.ButtonReleased(XboxButton.A))
        testApp.desktopServices.controllerManager.dispatchEvent(ControllerEvent.AnalogScroll(0f, 0f))
        assertFalse(testApp.desktopServices.controllerManager.isNavigationActive.value)
    }
}
