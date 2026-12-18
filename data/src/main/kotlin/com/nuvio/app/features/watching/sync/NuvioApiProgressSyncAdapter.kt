package com.nuvio.app.features.watching.sync

import com.nuvio.app.core.network.NuvioApiClient
import com.nuvio.app.features.watchprogress.WatchProgressEntry
import com.nuvio.app.features.watchprogress.resolvedProgressKey
import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class ApiWpSyncOverviewDto(
    val profiles: List<ApiWpProfileCursorDto> = emptyList(),
)

@Serializable
private data class ApiWpProfileCursorDto(
    @SerialName("profile_index") val profileIndex: Int,
    @SerialName("watch_progress_event_id") val watchProgressEventId: Long = 0L,
)

@Serializable
private data class ApiWpEntryDto(
    @SerialName("progress_key") val progressKey: String = "",
    @SerialName("content_id") val contentId: String,
    @SerialName("content_type") val contentType: String,
    @SerialName("video_id") val videoId: String,
    val season: Int? = null,
    val episode: Int? = null,
    val position: Long = 0L,
    val duration: Long = 0L,
    @SerialName("last_watched") val lastWatched: Long = 0L,
)

@Serializable
private data class ApiWpSnapshotDto(
    val entries: List<ApiWpEntryDto> = emptyList(),
    val cursor: Long = 0L,
)

@Serializable
private data class ApiWpDeltaDto(
    @SerialName("event_id") val eventId: Long,
    val operation: String,
    val entry: ApiWpEntryDto,
)

@Serializable
private data class ApiWpDeltaPageDto(
    val events: List<ApiWpDeltaDto> = emptyList(),
    @SerialName("next_cursor") val nextCursor: Long = 0L,
    @SerialName("has_more") val hasMore: Boolean = false,
)

@Serializable
private data class ApiPushWpRequestDto(
    val entries: List<ApiWpEntryDto>,
)

/**
 * Native `ProgressSyncAdapter` backed by `nuvio-api` `/v1/sync/profiles/{i}/watch-progress*`.
 */
class NuvioApiProgressSyncAdapter(
    private val apiClientRef: Lazy<NuvioApiClient>,
) : ProgressSyncAdapter {
    private val client get() = apiClientRef.value

    override suspend fun getDeltaCursor(profileId: Int): Long {
        val raw = client.getText("/v1/sync/overview")
        val overview = client.json.decodeFromString(ApiWpSyncOverviewDto.serializer(), raw)
        return overview.profiles.firstOrNull { it.profileIndex == profileId }?.watchProgressEventId ?: 0L
    }

    override suspend fun pullDelta(
        profileId: Int,
        sinceEventId: Long,
        limit: Int,
    ): List<ProgressDeltaEvent> {
        val raw = client.getText(
            "/v1/sync/profiles/$profileId/watch-progress/deltas?since_event_id=$sinceEventId&limit=$limit",
        )
        val page = client.json.decodeFromString(ApiWpDeltaPageDto.serializer(), raw)
        return page.events.map { ev ->
            ProgressDeltaEvent(
                eventId = ev.eventId,
                operation = ev.operation,
                progressKey = ev.entry.progressKey,
                contentId = ev.entry.contentId,
                contentType = ev.entry.contentType,
                videoId = ev.entry.videoId,
                season = ev.entry.season,
                episode = ev.entry.episode,
                position = ev.entry.position,
                duration = ev.entry.duration,
                lastWatched = ev.entry.lastWatched,
            )
        }
    }

    override suspend fun pull(
        profileId: Int,
        sinceLastWatched: Long?,
        limit: Int?,
    ): List<ProgressSyncRecord> {
        val raw = client.getText("/v1/sync/profiles/$profileId/watch-progress")
        val snapshot = client.json.decodeFromString(ApiWpSnapshotDto.serializer(), raw)
        return snapshot.entries
            .asSequence()
            .filter { sinceLastWatched == null || it.lastWatched >= sinceLastWatched }
            .let { seq -> if (limit != null) seq.take(limit) else seq }
            .map { entry ->
                ProgressSyncRecord(
                    progressKey = entry.progressKey,
                    contentId = entry.contentId,
                    contentType = entry.contentType,
                    videoId = entry.videoId,
                    season = entry.season,
                    episode = entry.episode,
                    position = entry.position,
                    duration = entry.duration,
                    lastWatched = entry.lastWatched,
                )
            }
            .toList()
    }

    override suspend fun push(
        profileId: Int,
        entries: Collection<WatchProgressEntry>,
    ) {
        if (entries.isEmpty()) return
        val dtoEntries = entries.map { entry ->
            ApiWpEntryDto(
                progressKey = entry.resolvedProgressKey(),
                contentId = entry.parentMetaId,
                contentType = entry.contentType,
                videoId = entry.videoId,
                season = entry.seasonNumber,
                episode = entry.episodeNumber,
                position = entry.lastPositionMs,
                duration = entry.durationMs,
                lastWatched = entry.lastUpdatedEpochMs,
            )
        }
        val req = ApiPushWpRequestDto(entries = dtoEntries)
        client.putJsonText(
            path = "/v1/sync/profiles/$profileId/watch-progress",
            bodyJson = client.json.encodeToString(ApiPushWpRequestDto.serializer(), req),
        )
    }

    override suspend fun delete(
        profileId: Int,
        entries: Collection<WatchProgressEntry>,
    ) {
        for (entry in entries) {
            val key = entry.resolvedProgressKey()
            client.deleteRequest(
                "/v1/sync/profiles/$profileId/watch-progress/${key.encodeURLPathPart()}",
            )
        }
    }
}
