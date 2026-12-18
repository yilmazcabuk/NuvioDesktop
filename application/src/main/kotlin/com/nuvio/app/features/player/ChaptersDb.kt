package com.nuvio.app.features.player

import java.net.URLEncoder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*

/** ChaptersDB v1. Only public catalogue identifiers and metadata are sent to the service. */
class ChaptersDb(private val get: suspend (String) -> String) {
    private val idPattern = Regex("[a-zA-Z0-9_-]+")
    private val episodeCode = Regex("""(?i)\bS(\d+)E(\d+)\b""")
    private val timestamp = Regex("""(\d{1,3}):([0-5]\d):([0-5]\d)(?:[.,](\d{1,3}))?""")

    private suspend fun fetch(path: String): JsonObject? = try {
        Json.parseToJsonElement(get("https://chaptersdb.com/api/v1/$path")) as? JsonObject
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }

    private fun JsonObject.text(key: String) = (get(key) as? JsonPrimitive)?.contentOrNull?.trim()
    private fun JsonObject.rows(key: String) = (get(key) as? JsonArray).orEmpty().filterIsInstance<JsonObject>()

    suspend fun lookup(
        imdbId: String?, title: String?, year: String?, movie: Boolean,
        season: Int?, episode: Int?, durationMs: Long,
    ): List<PlayerChapter> = withContext(Dispatchers.Default) {
        if (durationMs <= 0 || (!movie && (season == null || episode == null))) return@withContext emptyList()
        val type = if (movie) "movie" else "tv"
        val imdb = imdbId?.takeIf { it.matches(Regex("tt[0-9]+")) }
        val direct = imdb?.let { fetch("show/$it") }?.takeIf { it.text("type") == type && it.text("imdbId") == imdb }
        val show = direct ?: run {
            if (title.isNullOrBlank() || year.isNullOrBlank()) return@withContext emptyList()
            val query = URLEncoder.encode(title.trim(), Charsets.UTF_8)
            val match = fetch("search?q=$query&type=$type")?.rows("results")?.singleOrNull {
                it.text("type") == type && it.text("title").equals(title.trim(), ignoreCase = true) &&
                    it.text("year") == year && (imdb == null || it.text("imdbId") in listOf(null, imdb))
            }
            val id = match?.text("id")?.takeIf(idPattern::matches) ?: return@withContext emptyList()
            fetch("show/$id")?.takeIf { it.text("type") == type && it.text("id") == id }
                ?: return@withContext emptyList()
        }
        val response = if (movie) show else {
            val row = show.rows("episodes").singleOrNull {
                val code = episodeCode.find(it.text("title").orEmpty()) ?: episodeCode.find(it.text("slug").orEmpty())
                code != null && code.groupValues[1].toIntOrNull() == season && code.groupValues[2].toIntOrNull() == episode
            }
            val id = row?.text("id")?.takeIf(idPattern::matches) ?: return@withContext emptyList()
            fetch("chapters/$id")?.takeIf { it.text("episodeId") == id } ?: return@withContext emptyList()
        }
        response.rows("chapters").sortedByDescending {
            (it.text("upvotes")?.toIntOrNull() ?: 0) - (it.text("downvotes")?.toIntOrNull() ?: 0)
        }.firstNotNullOfOrNull { version ->
            val entries = version.rows("entries")
            if (entries.size !in 2..500) return@firstNotNullOfOrNull null
            val chapters = entries.map { entry ->
                val parts = timestamp.matchEntire(entry.text("time").orEmpty())?.groupValues
                    ?: return@firstNotNullOfOrNull null
                val ms = parts[1].toLong() * 3600000 + parts[2].toLong() * 60000 +
                    parts[3].toLong() * 1000 + parts[4].padEnd(3, '0').toLong()
                if (ms >= durationMs) return@firstNotNullOfOrNull null
                PlayerChapter(ms, entry.text("name")?.take(160)?.ifBlank { null })
            }
            PlayerChapters.normalize(chapters).takeIf { it.isNotEmpty() }
        }.orEmpty()
    }
}
