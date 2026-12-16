package com.nuvio.app.features.player.desktop

import java.awt.Window

private const val NuvioWindowBackgroundRgb = 0x0D0D0D
private const val NuvioWindowTextRgb = 0xF5F7F8

/** Returns the HWND only when the Compose caption can replace the system caption. */
fun applyNativeDesktopWindowChrome(nativePlayerBridge: NativePlayerBridge, window: Window, extendTitleBar: Boolean): Long? {
    if (DesktopHostOs.current != DesktopHostOs.WINDOWS || !window.isDisplayable) return null
    return runCatching {
        val hwnd = AwtNativeViewResolver.resolveNativeViewPointer(window)
        nativePlayerBridge.applyWindowChrome(
            windowHwnd = hwnd,
            darkMode = true,
            captionColorRgb = NuvioWindowBackgroundRgb,
            borderColorRgb = NuvioWindowBackgroundRgb,
            textColorRgb = NuvioWindowTextRgb,
        )
        hwnd.takeIf { extendTitleBar && nativePlayerBridge.extendContentIntoTitleBar(it) }
    }.getOrNull()
}
