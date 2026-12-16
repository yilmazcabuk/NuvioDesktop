package com.nuvio.app.features.servers.silo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * What a Silo connection keeps as its token: the token pair and the chosen profile. [signInId] names the sign-in, so
 * devices sharing it through the Nuvio account can tell it from a newer one; [syncedAtMs] is when it was last uploaded.
 */
@Serializable
data class SiloCredential(
    @SerialName("access") val access: String = "",
    @SerialName("refresh") val refresh: String,
    @SerialName("issued_at_ms") val issuedAtMs: Long = 0L,
    @SerialName("expires_at_ms") val accessExpiresAtMs: Long = 0L,
    @SerialName("profile_id") val profileId: String,
    @SerialName("profile_token") val profileToken: String? = null,
    @SerialName("sign_in_id") val signInId: String = "",
    @SerialName("synced_at_ms") val syncedAtMs: Long = 0L
) {
    override fun toString(): String = "SiloCredential(profileId=$profileId)"
}

@Serializable
data class SystemInfoWire(@SerialName("api_major") val apiMajor: Int? = null)

@Serializable
data class IdentityWire(@SerialName("server_id") val serverId: String = "")

@Serializable
data class BrandingWire(@SerialName("server_name") val serverName: String? = null)

@Serializable
data class ProvidersWire(
    val items: List<ProviderWire> = emptyList(),
    @SerialName("password_login") val passwordLogin: Boolean = false
)

@Serializable
data class ProviderWire(val mode: String = "")

@Serializable
data class DeviceCapabilityWire(
    val state: String = "",
    val cancel: Boolean = false
)

@Serializable
data class DeviceStartBody(
    @SerialName("device_name") val deviceName: String,
    @SerialName("device_platform") val devicePlatform: String = "android-tv"
)

@Serializable
data class DeviceStartWire(
    @SerialName("device_code") val deviceCode: String = "",
    @SerialName("user_code") val userCode: String = "",
    @SerialName("verification_uri") val verificationUri: String = "",
    @SerialName("verification_uri_complete") val verificationUriComplete: String = "",
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("expires_in") val expiresIn: Long = 900,
    val interval: Long = 3
)

@Serializable
data class DeviceCodeBody(@SerialName("device_code") val deviceCode: String)

@Serializable
data class DevicePollWire(
    val status: String = "",
    @SerialName("poll_after") val pollAfter: Long? = null,
    val opened: Boolean = false,
    @SerialName("expires_at") val expiresAt: String? = null,
    val tokens: TokenPairWire? = null
)

@Serializable
data class LoginBody(val username: String, val password: String)

@Serializable
data class TokenPairWire(
    @SerialName("access_token") val accessToken: String = "",
    @SerialName("refresh_token") val refreshToken: String = "",
    @SerialName("expires_in") val expiresIn: Long = 0,
    val user: AccountWire? = null
)

@Serializable
data class AccountWire(
    val id: String = "",
    val username: String = "",
    @SerialName("password_change_required") val passwordChangeRequired: Boolean = false
)

@Serializable
data class RefreshBody(@SerialName("refresh_token") val refreshToken: String)

@Serializable
data class ProfilesWire(val items: List<ProfileWire> = emptyList())

@Serializable
data class ProfileWire(
    val id: String = "",
    val name: String = "",
    @SerialName("has_pin") val hasPin: Boolean = false,
    @SerialName("is_child") val isChild: Boolean = false,
    @SerialName("is_primary") val isPrimary: Boolean = false
)

@Serializable
data class PinBody(val pin: String)

@Serializable
data class PinWire(
    val valid: Boolean = false,
    @SerialName("profile_token") val profileToken: String? = null
)

@Serializable
data class UserLibrariesWire(val items: List<UserLibraryWire> = emptyList())

@Serializable
data class UserLibraryWire(
    val id: String = "",
    val name: String = "",
    val type: String = "",
    @SerialName("sort_order") val sortOrder: Long = 0
)

@Serializable
data class CatalogPageWire(
    val items: List<CatalogItemWire> = emptyList(),
    val page: PageWire? = null,
    val total: Int? = null,
    @SerialName("total_exact") val totalExact: Boolean = false,
    @SerialName("window_cursor") val windowCursor: String? = null
)

@Serializable
data class PageWire(
    @SerialName("has_more") val hasMore: Boolean = false,
    @SerialName("next_cursor") val nextCursor: String? = null
)

@Serializable
data class CatalogItemWire(
    @SerialName("content_id") val contentId: String = "",
    val type: String = "",
    val title: String = "",
    val year: Int? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("last_air_date") val lastAirDate: String? = null,
    @SerialName("show_status") val showStatus: String? = null,
    val runtime: Int? = null,
    @SerialName("duration_seconds") val durationSeconds: Double? = null,
    val overview: String? = null,
    @SerialName("content_rating") val contentRating: String? = null,
    @SerialName("rating_imdb") val ratingImdb: Double? = null,
    @SerialName("poster_url") val posterUrl: String? = null,
    @SerialName("backdrop_url") val backdropUrl: String? = null,
    @SerialName("logo_url") val logoUrl: String? = null,
    @SerialName("series_poster_url") val seriesPosterUrl: String? = null,
    @SerialName("series_backdrop_url") val seriesBackdropUrl: String? = null,
    val genres: List<String> = emptyList(),
    val countries: List<String> = emptyList(),
    @SerialName("user_state") val userState: UserStateWire? = null,
    @SerialName("user_data") val userData: UserDataWire? = null,
    @SerialName("position_seconds") val positionSeconds: Double? = null,
    @SerialName("progress_updated_at") val progressUpdatedAt: String? = null,
    @SerialName("item_source") val itemSource: String? = null,
    @SerialName("series_id") val seriesId: String? = null,
    @SerialName("series_title") val seriesTitle: String? = null,
    @SerialName("season_number") val seasonNumber: Int? = null,
    @SerialName("episode_number") val episodeNumber: Int? = null,
    @SerialName("air_date") val airDate: String? = null,
    @SerialName("imdb_id") val imdbId: String? = null,
    @SerialName("tmdb_id") val tmdbId: String? = null,
    @SerialName("tvdb_id") val tvdbId: String? = null,
    val cast: List<PersonWire> = emptyList(),
    val crew: List<PersonWire> = emptyList()
)

@Serializable
data class UserStateWire(val played: Boolean = false)

@Serializable
data class UserDataWire(
    val played: Boolean = false,
    @SerialName("position_seconds") val positionSeconds: Double? = null,
    @SerialName("duration_seconds") val durationSeconds: Double? = null
)

@Serializable
data class PersonWire(
    val name: String = "",
    val character: String? = null,
    val job: String? = null,
    @SerialName("photo_url") val photoUrl: String? = null
)

@Serializable
data class SeasonsWire(val items: List<SeasonWire> = emptyList())

@Serializable
data class SeasonWire(@SerialName("season_number") val seasonNumber: Int = 0)

@Serializable
data class EpisodesWire(val items: List<EpisodeWire> = emptyList())

@Serializable
data class EpisodeWire(
    @SerialName("content_id") val contentId: String = "",
    @SerialName("season_number") val seasonNumber: Int = 0,
    @SerialName("episode_number") val episodeNumber: Int = 0,
    val title: String = "",
    val runtime: Int? = null,
    @SerialName("air_date") val airDate: String? = null,
    val overview: String? = null,
    @SerialName("still_url") val stillUrl: String? = null,
    @SerialName("user_data") val userData: UserDataWire? = null
)

@Serializable
data class HomeLayoutWire(val sections: List<HomeSectionWire> = emptyList())

@Serializable
data class HomeSectionWire(
    val id: String = "",
    @SerialName("section_type") val sectionType: String = "",
    val items: List<CatalogItemWire> = emptyList()
)
