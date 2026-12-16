package com.nuvio.app.features.calendar

import com.nuvio.app.core.sync.AccountSync
import com.nuvio.app.core.sync.accountSync
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

const val CALENDAR_PUSH_BATCH_SIZE = 100

@Serializable
data class CalendarRemoteSeries(
    @SerialName("content_id") val contentId: String,
    @SerialName("content_type") val contentType: String = "series",
    val name: String = "",
    val poster: String? = null,
    val background: String? = null,
    val logo: String? = null,
    val episodes: List<CalendarEpisode> = emptyList(),
    @SerialName("fetched_at") val fetchedAt: Long,
    @SerialName("next_refresh_at") val nextRefreshAt: Long,
    @SerialName("updated_at") val updatedAt: String,
) {
    fun toCalendarSeries(): CalendarSeries = CalendarSeries(
        contentId = contentId,
        contentType = contentType,
        name = name,
        poster = poster,
        background = background,
        logo = logo,
        episodes = episodes,
        fetchedAt = fetchedAt,
        nextRefreshAt = nextRefreshAt,
    )
}

private val pushJson = Json {
    encodeDefaults = true
    explicitNulls = false
}

fun encodeCalendarPush(series: List<CalendarSeries>): JsonElement =
    pushJson.encodeToJsonElement(ListSerializer(CalendarSeries.serializer()), series)

class CalendarSyncWorkflow(
    private val accountSync: AccountSync,
) {
    suspend fun pull(profileId: Int, since: String?): List<CalendarRemoteSeries> {
        val params = buildJsonObject {
            put("p_profile_id", profileId)
            if (since != null) put("p_since", since)
        }
        return accountSync.pullCalendarSeries(params)
    }

    suspend fun push(profileId: Int, series: List<CalendarSeries>) {
        series.chunked(CALENDAR_PUSH_BATCH_SIZE).forEach { batch ->
            val params = buildJsonObject {
                put("p_series", encodeCalendarPush(batch))
                put("p_profile_id", profileId)
            }
            accountSync.pushCalendarSeries(params)
        }
    }
}
