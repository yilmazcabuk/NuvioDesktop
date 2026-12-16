package com.nuvio.app.features.notifications

import com.nuvio.app.text.MessageKey
import com.nuvio.app.text.messageText

import com.nuvio.app.core.time.parseEpisodeReleaseLocalDate
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlin.math.abs

data class EpisodeReleaseNotificationsUiState(
    val isEnabled: Boolean = false,
    val isLoading: Boolean = false,
    val permissionGranted: Boolean = false,
    val errorMessage: String? = null,
)

@Serializable
data class StoredEpisodeReleaseNotificationsPayload(
    val enabled: Boolean = false,
)

data class EpisodeReleaseNotificationRequest(
    val requestId: String,
    val notificationTitle: String,
    val notificationBody: String,
    val releaseDateIso: String,
    val deepLinkUrl: String,
    val backdropUrl: String? = null,
)

const val EpisodeReleaseNotificationHour = 9
const val EpisodeReleaseNotificationMinute = 0

fun buildTrackedShowKey(
    type: String,
    id: String,
): String = "${normalizeSeriesType(type)}:${id.trim()}"

fun normalizeSeriesType(type: String): String = when (type.trim().lowercase()) {
    "tv", "show", "series", "tvshow" -> "series"
    else -> type.trim().lowercase()
}

fun isSeriesLibraryType(type: String): Boolean = normalizeSeriesType(type) == "series"

fun releaseDateIso(rawValue: String?): String? {
    return parseEpisodeReleaseLocalDate(rawValue)
}

fun buildEpisodeReleaseNotificationId(
    profileId: Int,
    contentType: String,
    contentId: String,
    episodeId: String,
    releaseDateIso: String,
): String {
    val contentHash = abs(buildTrackedShowKey(contentType, contentId).hashCode())
    val episodeHash = abs(episodeId.trim().ifBlank { releaseDateIso }.hashCode())
    return "episode-release-$profileId-$contentHash-$episodeHash-$releaseDateIso"
}

fun buildEpisodeReleaseNotificationBody(
    seasonNumber: Int?,
    episodeNumber: Int?,
    episodeTitle: String?,
): String = runBlocking {
    val code = when {
        seasonNumber != null && episodeNumber != null ->
            messageText(MessageKey.compose_player_episode_code_full, seasonNumber, episodeNumber)
        episodeNumber != null ->
            messageText(MessageKey.compose_player_episode_code_episode_only, episodeNumber)
        else -> ""
    }
    val title = episodeTitle?.trim().takeUnless { it.isNullOrBlank() }

    when {
        code.isNotBlank() && title != null ->
            messageText(MessageKey.notifications_episode_release_body_code_title, code, title)
        code.isNotBlank() ->
            messageText(MessageKey.notifications_episode_release_body_code, code)
        title != null ->
            messageText(MessageKey.notifications_episode_release_body_title, title)
        else ->
            messageText(MessageKey.notifications_episode_release_body_generic)
    }
}
