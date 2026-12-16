package com.nuvio.app.features.settings

import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.nuvio.app.features.player.desktop.DesktopHostOs

internal fun windowsIconPreview(icon: AppIconOption): Painter? {
    if (DesktopHostOs.current != DesktopHostOs.WINDOWS) return null
    return icon.windowIcons().maxByOrNull { it.width }?.let { BitmapPainter(it.toComposeImageBitmap()) }
}
