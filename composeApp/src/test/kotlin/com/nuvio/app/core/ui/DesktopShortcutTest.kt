package com.nuvio.app.core.ui

import com.nuvio.app.controller.XboxButton
import java.awt.Component
import java.awt.event.KeyEvent
import javax.swing.JPanel
import javax.swing.JTextField
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DesktopShortcutTest {
    private val testApp by lazy { com.nuvio.app.WindowsAdapters() }

    private fun Component.key(code: Int, modifiers: Int = 0) =
        KeyEvent(this, KeyEvent.KEY_PRESSED, 0, modifiers, code, KeyEvent.CHAR_UNDEFINED)

    @Test
    fun editorContextMenuDoesNotRunTheControllerAction() {
        val editor = JTextField()
        assertNull(editor.key(KeyEvent.VK_CONTEXT_MENU).navigationShortcut(testApp.desktopServices.controllerFocusEngine))
        assertNull(editor.key(KeyEvent.VK_F10, KeyEvent.SHIFT_DOWN_MASK).navigationShortcut(testApp.desktopServices.controllerFocusEngine))
        assertEquals(XboxButton.X, JPanel().key(KeyEvent.VK_CONTEXT_MENU).navigationShortcut(testApp.desktopServices.controllerFocusEngine))
    }

    @Test
    fun searchAndNavigationUseControlShortcuts() {
        val target = JPanel()
        val metaK = target.key(KeyEvent.VK_K, KeyEvent.META_DOWN_MASK)
        assertNull(metaK.navigationShortcut(testApp.desktopServices.controllerFocusEngine))
        assertEquals(XboxButton.Y, target.key(KeyEvent.VK_K, KeyEvent.CTRL_DOWN_MASK).navigationShortcut(testApp.desktopServices.controllerFocusEngine))
        assertNull(target.key(KeyEvent.VK_K, KeyEvent.ALT_DOWN_MASK or KeyEvent.CTRL_DOWN_MASK).navigationShortcut(testApp.desktopServices.controllerFocusEngine))
        assertEquals(XboxButton.LB, target.key(KeyEvent.VK_TAB, KeyEvent.SHIFT_DOWN_MASK or KeyEvent.CTRL_DOWN_MASK).navigationShortcut(testApp.desktopServices.controllerFocusEngine))
    }
}
