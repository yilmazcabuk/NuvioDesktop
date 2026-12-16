package com.nuvio.app.features.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.text.font.FontFamily
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
internal data class SubtitleFont(val id: String, val name: String)

internal class SubtitleFonts(
    private val subtitleFontStorageRef: Lazy<SubtitleFontStorage>,
) {
    fun installed(): List<SubtitleFont> = runCatching {
        val bytes = subtitleFontStorageRef.value.read("fonts.json") ?: return emptyList()
        Json.decodeFromString<List<SubtitleFont>>(bytes.decodeToString()).filter {
            it.id.matches(Regex("custom-[a-f0-9-]{36}"))
        }
    }.getOrDefault(emptyList())

    @OptIn(ExperimentalUuidApi::class)
    fun import(name: String, bytes: ByteArray): SubtitleFont {
        require(isSupportedSubtitleFont(name, bytes))
        val fonts = installed()
        fonts.firstOrNull { subtitleFontStorageRef.value.read(it.id)?.contentEquals(bytes) == true }?.let { return it }
        val font = SubtitleFont("custom-${Uuid.random()}", name.substringBeforeLast('.').take(80))
        subtitleFontStorageRef.value.write(font.id, bytes)
        try {
            requireNotNull(subtitleFontStorageRef.value.fontFamily(font.id))
            subtitleFontStorageRef.value.write("fonts.json", Json.encodeToString(fonts + font).encodeToByteArray())
        } catch (error: Exception) {
            subtitleFontStorageRef.value.remove(font.id)
            throw error
        }
        return font
    }

    fun remove(id: String) {
        subtitleFontStorageRef.value.write("fonts.json", Json.encodeToString(installed().filterNot { it.id == id }).encodeToByteArray())
        subtitleFontStorageRef.value.remove(id)
    }
}

@Composable
internal fun rememberSubtitleLineHeightEm(id: String): Float? {
    val storage = com.nuvio.app.LocalDesktop.current.subtitleFontStorage
    return produceState<Float?>(null, storage, id) {
        value = withContext(Dispatchers.Default) { runCatching { storage.lineHeightEm(id) }.getOrNull() }
    }.value
}

@Composable
internal fun rememberSubtitleFontFamily(id: String): FontFamily {
    val screenDesktop = com.nuvio.app.LocalDesktop.current
    val family = produceState<FontFamily>(FontFamily.SansSerif, id) {
        value = withContext(Dispatchers.Default) {
            when (id) {
                "serif" -> FontFamily.Serif
                "mono" -> FontFamily.Monospace
                "default" -> screenDesktop.subtitleFontStorage.defaultFamily()
                "sans" -> FontFamily.SansSerif
                else -> runCatching { screenDesktop.subtitleFontStorage.fontFamily(id) }.getOrNull() ?: screenDesktop.subtitleFontStorage.defaultFamily()
            }
        }
    }
    return family.value
}
