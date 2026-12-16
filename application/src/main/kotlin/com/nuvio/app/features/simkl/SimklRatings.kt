package com.nuvio.app.features.simkl

import com.nuvio.app.features.profiles.ProfileRepositoryWorkflow
import com.nuvio.app.features.tracking.TrackingMediaKind
import com.nuvio.app.features.tracking.TrackingMediaReference
import com.nuvio.app.features.tracking.TrackingMutationResult
import com.nuvio.app.features.tracking.TrackingProviderId
import com.nuvio.app.features.tracking.TrackingRatingProvider
import com.nuvio.app.features.tracking.TrackingSettingsRepositoryWorkflow
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

class SimklRatingsWorkflow(
    private val trackingSettingsRepositoryRef: Lazy<TrackingSettingsRepositoryWorkflow>,
    profileRepositoryRef: Lazy<ProfileRepositoryWorkflow>,
    simklApiRef: Lazy<SimklApiWorkflow>,
    simklSyncRepositoryRef: Lazy<SimklSyncRepositoryWorkflow>,
) : TrackingRatingProvider {
    private val profileRepository by profileRepositoryRef
    private val simklApi by simklApiRef
    private val simklSyncRepository by simklSyncRepositoryRef

    override val providerId = TrackingProviderId.SIMKL
    override val changes: Flow<Any?>
        get() = simklSyncRepository.state

    override fun supports(media: TrackingMediaReference): Boolean =
        media.episode == null && media.hasResolvableIdentity

    override fun rating(media: TrackingMediaReference): Double? {
        simklSyncRepository.ensureLoaded()
        return simklSyncRepository.state.value.snapshot.ratingEntry(trackingSettingsRepositoryRef.value, media)?.userRating?.toDouble()
    }

    override suspend fun rate(profileId: Int, media: TrackingMediaReference, rating: Int?): TrackingMutationResult {
        if (profileId != profileRepository.activeProfileId) return TrackingMutationResult(attemptedCount = 1, notFoundCount = 1)
        simklSyncRepository.ensureLoaded()
        val snapshot = simklSyncRepository.state.value.snapshot
        val response = simklApi.client.execute(
            SimklApiRequest(
                method = SimklHttpMethod.POST,
                path = if (rating == null) "/sync/ratings/remove" else "/sync/ratings",
                body = buildSimklRatingBody(
                    media = snapshot.enrichMediaReference(media),
                    entry = snapshot.ratingEntry(trackingSettingsRepositoryRef.value, media),
                    rating = rating,
                ),
                retryPolicy = SimklRetryPolicy.SYNC_WRITE,
            ),
        )
        val notFound = simklNotFoundCount(response.body)
        if (notFound == 0) simklSyncRepository.commitRating(media, rating)
        return TrackingMutationResult(attemptedCount = 1, notFoundCount = notFound.coerceAtMost(1))
    }
}

fun SimklSyncSnapshot.ratingEntry(trackingSettingsRepository: TrackingSettingsRepositoryWorkflow, media: TrackingMediaReference): SimklLibraryEntry? {
    val movie = media.kind == TrackingMediaKind.MOVIE ||
        media.catalog?.contentType?.lowercase() in setOf("movie", "film")
    val target = media.toSimklMedia()
    return entries.firstOrNull { entry ->
        entry.isMovieEntry() == movie && (
            media.catalog?.contentId?.let({ entry.matchesContentId(trackingSettingsRepository, it) }) == true ||
                entry.media?.matchesTarget(target) == true
            )
    }
}

fun SimklSyncSnapshot.withRating(
    trackingSettingsRepository: TrackingSettingsRepositoryWorkflow,
    media: TrackingMediaReference,
    rating: Int?,
    ratedAt: String?,
): SimklSyncSnapshot? {
    val entry = ratingEntry(trackingSettingsRepository, media) ?: return null
    return copy(
        entries = entries.map { candidate ->
            if (candidate === entry) {
                candidate.copy(userRating = rating, userRatedAt = ratedAt.takeIf { rating != null })
            } else {
                candidate
            }
        },
    )
}

fun buildSimklRatingBody(
    media: TrackingMediaReference,
    entry: SimklLibraryEntry?,
    rating: Int?,
): String {
    val anime = entry?.mediaType == SimklMediaType.ANIME ||
        entry == null && media.kind == TrackingMediaKind.ANIME
    val bucket = when {
        anime -> if (rating == null) "shows" else "anime"
        entry?.mediaType == SimklMediaType.MOVIES || entry == null && media.kind == TrackingMediaKind.MOVIE -> "movies"
        else -> "shows"
    }
    val item = buildJsonObject {
        rating?.let { put("rating", it) }
        media.title?.takeIf(String::isNotBlank)?.let { put("title", it) }
        media.year?.let { put("year", it) }
        media.ids.toSimklJsonObjectOrNull()?.let { put("ids", it) }
    }
    return buildJsonObject { put(bucket, JsonArray(listOf(item))) }.toString()
}

fun simklNotFoundCount(body: String): Int {
    val payload = runCatching { Json.parseToJsonElement(body).jsonObject }.getOrNull() ?: return 0
    val notFound = runCatching { payload["not_found"]?.jsonObject }.getOrNull() ?: return 0
    return notFound.values.sumOf { value -> (value as? JsonArray)?.size ?: 0 }
}
