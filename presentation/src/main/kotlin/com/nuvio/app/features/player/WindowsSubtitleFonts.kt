package com.nuvio.app.features.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import javax.swing.SwingUtilities
import java.awt.Frame
import java.nio.file.Files
import java.nio.file.Path

internal class SubtitleFontStorage(
    private val fontFiles: SubtitleFontFiles,
) : SubtitleFontFiles by fontFiles {
    fun defaultFamily(): FontFamily = FontFamily.SansSerif

    fun lineHeightEm(id: String): Float? =
        if (id.startsWith("custom-")) read(id)?.let(::subtitleFontLineHeightEm) else null

    fun fontFamily(id: String): FontFamily? =
        read(id)?.let { FontFamily(Font(id, it)) }
}

@Composable
internal fun rememberSubtitleFontImporter(onResult: (Result<SubtitleFont>) -> Unit): () -> Unit {
    val screenDesktop = com.nuvio.app.LocalDesktop.current
    val scope = rememberCoroutineScope()
    val latestResult = rememberUpdatedState(onResult)
    return {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    var picked: Path? = null
                    SwingUtilities.invokeAndWait {
                        val dialog = FileDialog(null as Frame?, "Import font", FileDialog.LOAD).apply {
                            setFilenameFilter { _, name -> name.lowercase().let { it.endsWith(".ttf") || it.endsWith(".otf") } }
                            isVisible = true
                        }
                        picked = dialog.file?.let { Path.of(dialog.directory, it) }
                    }
                    val path = picked ?: return@runCatching null
                    val name = path.fileName.toString()
                    require(Files.size(path) <= MaxSubtitleFontBytes)
                    screenDesktop.subtitleFonts.import(name, Files.readAllBytes(path))
                }
            }
            result.getOrNull()?.let { latestResult.value(Result.success(it)) }
                ?: result.exceptionOrNull()?.let { latestResult.value(Result.failure(it)) }
        }
    }
}
