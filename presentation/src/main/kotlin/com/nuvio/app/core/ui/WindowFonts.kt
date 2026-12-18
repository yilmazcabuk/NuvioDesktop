package com.nuvio.app.core.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import java.nio.file.Files
import java.nio.file.Path

internal val LocalWindowFonts = staticCompositionLocalOf<WindowFonts?> { null }

/** Compose and the player use the same validated, profile-local font faces. */
internal class WindowFonts(directory: Path) {
    private class Face(
        val filename: String,
        val family: String,
        val weight: Int,
        val italic: Boolean,
        val bytes: ByteArray,
    )

    private val faces = buildList {
        fun load(filename: String, family: String, weight: Int, italic: Boolean = false) {
            val file = directory.resolve(filename)
            if (!Files.isRegularFile(file)) return
            val bytes = runCatching {
                require(Files.size(file) in 1..8_388_608L)
                Files.readAllBytes(file).also {
                    java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT, it.inputStream())
                }
            }.getOrNull() ?: return
            add(Face(filename, family, weight, italic, bytes))
        }

        load("SFPRODISPLAYREGULAR.OTF", DISPLAY, 400)
        load("SFPRODISPLAYMEDIUM.OTF", DISPLAY, 500)
        load("SFPRODISPLAYBOLD.OTF", DISPLAY, 700)
        for ((style, weight) in mapOf(
            "ULTRALIGHT" to 100, "THIN" to 200, "LIGHT" to 300,
            "SEMIBOLD" to 600, "HEAVY" to 800, "BLACK" to 900,
        )) {
            load("SFPRODISPLAY${style}ITALIC.OTF", DISPLAY, weight, italic = true)
        }
        for ((style, weight) in mapOf(
            "Light" to 300, "Regular" to 400, "Medium" to 500,
            "Semibold" to 600, "Bold" to 700, "Heavy" to 900,
        )) {
            load("SF-Mono-$style.otf", MONO, weight)
            load("SF-Mono-${style}Italic.otf", MONO, weight, italic = true)
        }
    }.groupBy { it.family }.filterValues { family ->
        family.any { it.weight == 400 && !it.italic }
    }

    val display = composeFamily(DISPLAY)
    val mono = composeFamily(MONO)

    private fun composeFamily(name: String): FontFamily? = faces[name]?.let { family ->
        FontFamily(family.map { face ->
            Font(
                face.filename,
                face.bytes,
                FontWeight(face.weight),
                if (face.italic) FontStyle.Italic else FontStyle.Normal,
            )
        })
    }

    fun playerAssets(): Map<String, ByteArray> =
        faces.values.flatten().associate { "fonts/${it.filename}" to it.bytes }

    fun playerCss(): String = faces.values.flatten().joinToString("\n") { face ->
        """
        @font-face {
          font-family: "${face.family}";
          src: url("fonts/${face.filename}") format("opentype");
          font-weight: ${face.weight};
          font-style: ${if (face.italic) "italic" else "normal"};
          font-display: swap;
        }
        """.trimIndent()
    }

    private companion object {
        const val DISPLAY = "Nuvio SF Pro Display"
        const val MONO = "Nuvio SF Mono"
    }
}
