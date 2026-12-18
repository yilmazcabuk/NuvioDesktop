package com.nuvio.app.features.library.sync

import com.nuvio.app.core.network.NuvioApiClient
import com.nuvio.app.features.library.LibraryItem
import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class ApiSyncOverviewDto(
    val profiles: List<ApiProfileCursorDto> = emptyList(),
)

@Serializable
private data class ApiProfileCursorDto(
    @SerialName("profile_index") val profileIndex: Int,
    @SerialName("library_event_id") val libraryEventId: Long = 0L,
)

@Serializable
private data class ApiLibrarySnapshotDto(
    val items: List<LibrarySyncItem> = emptyList(),
    val cursor: Long = 0L,
)

@Serializable
private data class ApiLibraryDeltaItemDto(
    @SerialName("event_id") val eventId: Long,
    val operation: String,
    val item: LibrarySyncItem,
)

@Serializable
private data class ApiLibraryDeltaPageDto(
    val events: List<ApiLibraryDeltaItemDto> = emptyList(),
    @SerialName("next_cursor") val nextCursor: Long = 0L,
    @SerialName("has_more") val hasMore: Boolean = false,
)

@Serializable
private data class ApiPushLibraryRequestDto(
    val items: List<LibrarySyncItem>,
)

/**
 * Native `LibrarySyncAdapter` backed by `nuvio-api` `/v1/sync/profiles/{i}/library*`.
 */
class NuvioApiLibrarySyncAdapter(
    private val apiClientRef: Lazy<NuvioApiClient>,
) : LibrarySyncAdapter {
    private val client get() = apiClientRef.value

    override suspend fun pullSnapshot(
        profileId: Int,
        pageSize: Int,
    ): List<LibraryItem> {
        val raw = client.getText("/v1/sync/profiles/$profileId/library")
        val snapshot = client.json.decodeFromString(ApiLibrarySnapshotDto.serializer(), raw)
        return snapshot.items.map(LibrarySyncItem::toLibraryItem)
    }

    override suspend fun getDeltaCursor(profileId: Int): Long {
        val raw = client.getText("/v1/sync/overview")
        val overview = client.json.decodeFromString(ApiSyncOverviewDto.serializer(), raw)
        return overview.profiles.firstOrNull { it.profileIndex == profileId }?.libraryEventId ?: 0L
    }

    override suspend fun pullDelta(
        profileId: Int,
        sinceEventId: Long,
        limit: Int,
    ): List<LibraryDeltaEvent> {
        val raw = client.getText(
            "/v1/sync/profiles/$profileId/library/deltas?since_event_id=$sinceEventId&limit=$limit",
        )
        val page = client.json.decodeFromString(ApiLibraryDeltaPageDto.serializer(), raw)
        return page.events.map { ev ->
            LibraryDeltaEvent(
                eventId = ev.eventId,
                operation = ev.operation,
                item = ev.item.toLibraryItem(),
            )
        }
    }

    override suspend fun pushItems(
        profileId: Int,
        items: Collection<LibraryItem>,
    ) {
        forEachMutationBatch(items, libraryMutationBatchSize) { batch ->
            val req = ApiPushLibraryRequestDto(items = batch.map(LibraryItem::toSyncItem))
            client.putJsonText(
                path = "/v1/sync/profiles/$profileId/library",
                bodyJson = client.json.encodeToString(ApiPushLibraryRequestDto.serializer(), req),
            )
        }
    }

    override suspend fun deleteItems(
        profileId: Int,
        keys: Collection<LibrarySyncKey>,
    ) {
        for (key in keys) {
            client.deleteRequest(
                "/v1/sync/profiles/$profileId/library/${key.contentId.encodeURLPathPart()}",
            )
        }
    }
}
