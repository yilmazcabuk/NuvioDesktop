package com.nuvio.app.features.details

import com.nuvio.app.adapters
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

interface EpisodeRatingsSource {
    suspend fun getSeasonRatings(tmdbId: Int): List<SeriesGraphSeasonRatingsDto>
}

val SeriesGraphApi: EpisodeRatingsSource get() = adapters.remote.ratings

@Serializable
data class SeriesGraphEpisodeRatingDto(
    @SerialName("season_number") val seasonNumber: Int? = null,
    @SerialName("episode_number") val episodeNumber: Int? = null,
    @SerialName("vote_average") val voteAverage: Double? = null,
    val name: String? = null,
    val tconst: String? = null,
    @SerialName("air_date") val airDate: String? = null,
)

@Serializable
data class SeriesGraphSeasonRatingsDto(
    val episodes: List<SeriesGraphEpisodeRatingDto>? = null,
)
