package com.nuvio.app.features.player

import com.nuvio.app.core.storage.Storage
import com.nuvio.app.features.addons.WindowsAddonTransport
import java.nio.file.Files
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import okhttp3.Request

class WindowsSubtitleCache(
    private val windowsAddonTransportRef: Lazy<WindowsAddonTransport>,
    private val storage: Storage,
) : ExternalSubtitleCache {
    private val client by lazy { windowsAddonTransportRef.value.client.newBuilder().callTimeout(5, TimeUnit.SECONDS).build() }

    override suspend fun cacheForExternalPlayer(subtitles: List<SubtitleInput>): List<SubtitleInput>? =
        withContext(Dispatchers.IO) {
            subtitles.distinctBy { it.url }.take(3).map { subtitle ->
                async { cache(subtitle) }
            }.awaitAll().filterNotNull().ifEmpty { null }
        }

    private fun cache(subtitle: SubtitleInput): SubtitleInput? {
        if (subtitle.url.startsWith("file:", ignoreCase = true)) return subtitle
        return runCatching {
            val request = Request.Builder().url(subtitle.url).build()
            val text = client.newCall(request).execute().use { response ->
                val body = response.body ?: return null
                if (!response.isSuccessful || body.source().request(4L * 1024 * 1024)) return null
                body.string()
            }
            if (PlayerSubtitleCueParser.parse(text, subtitle.url).isEmpty()) return null
            val extension = PlayerSubtitleCueParser.fileExtension(text, subtitle.url)
            val directory = Files.createDirectories(storage.cacheDir.resolve("external-subtitles"))
            val file = Files.createTempFile(directory, "track-", ".$extension")
            file.toFile().deleteOnExit()
            Files.writeString(file, text)
            subtitle.copy(url = file.toUri().toASCIIString())
        }.getOrNull()
    }
}
