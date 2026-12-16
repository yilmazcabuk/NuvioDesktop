package com.nuvio.app.features.settings

import com.nuvio.app.features.player.desktop.DesktopHostOs
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import javax.imageio.ImageIO

private val windowsIcons = ConcurrentHashMap<AppIconOption, List<BufferedImage>>()

val AppIconOption.desktopIconPath: String
    get() = "icons/app-icon-$key-transparent"

fun AppIconOption.windowIcons(os: DesktopHostOs = DesktopHostOs.current): List<BufferedImage> =
    runCatching {
        if (os == DesktopHostOs.WINDOWS) {
            windowsIcons.computeIfAbsent(this) { readWindowsIcons(it) }
        } else {
            val stream = AppIconOption::class.java.getResourceAsStream("/$desktopIconPath.png")
            listOfNotNull(stream?.use { ImageIO.read(it) })
        }
    }.getOrDefault(emptyList())

private fun readWindowsIcons(icon: AppIconOption): List<BufferedImage> {
    val stream = AppIconOption::class.java.getResourceAsStream("/${icon.desktopIconPath}.ico") ?: return emptyList()
    val bytes = stream.use { it.readBytes() }
    val directory = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    val count = directory.getShort(4).toInt()
    return List(count) { index ->
        val entry = 6 + 16 * index
        val length = directory.getInt(entry + 8)
        val offset = directory.getInt(entry + 12)
        requireNotNull(ImageIO.read(ByteArrayInputStream(bytes, offset, length)))
    }
}
