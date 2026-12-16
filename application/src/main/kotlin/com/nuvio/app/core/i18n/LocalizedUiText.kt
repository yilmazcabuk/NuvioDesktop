package com.nuvio.app.core.i18n

import com.nuvio.app.text.MessageKey
import com.nuvio.app.text.messageText

import kotlinx.coroutines.runBlocking

fun localizedMediaTypeLabel(type: String): String {
    val fallback = type.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    return when (type.trim().lowercase()) {
        "movie" -> resourceString("Movies") { messageText(MessageKey.media_movies) }
        "series" -> resourceString("Series") { messageText(MessageKey.media_series) }
        "anime" -> resourceString("Anime") { messageText(MessageKey.media_anime) }
        "channel" -> resourceString("Channels") { messageText(MessageKey.media_channels) }
        "tv" -> resourceString("TV") { messageText(MessageKey.media_tv) }
        else -> fallback
    }
}

fun localizedMovieTypeLabel(): String = resourceString("Movie") { messageText(MessageKey.media_movie) }


private val genericEpisodeTitleRegex = Regex("""(?i)^Episode\s+(\d+)$""")

/** Same idea as NuvioTV localizeEpisodeTitle: "Episode 12" -> localized word + number. */
fun localizedEpisodeTitle(episodeTitle: String?, episodeNumber: Int? = null): String? {
    val title = episodeTitle?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val match = genericEpisodeTitleRegex.matchEntire(title) ?: return title
    val n = match.groupValues[1].toIntOrNull() ?: episodeNumber ?: return title
    return resourceString("Episode $n") {
        "${messageText(MessageKey.streams_episode_fallback_title)} $n"
    }
}

fun localizedSeasonEpisodeCode(seasonNumber: Int?, episodeNumber: Int?): String? =
    when {
        seasonNumber != null && episodeNumber != null ->
            resourceString("S${seasonNumber} E${episodeNumber}") {
                messageText(MessageKey.compose_player_episode_code_full, seasonNumber, episodeNumber)
            }
        episodeNumber != null ->
            resourceString("E${episodeNumber}") {
                messageText(MessageKey.compose_player_episode_code_episode_only, episodeNumber)
            }
        else -> null
    }

fun localizedPlayLabel(seasonNumber: Int?, episodeNumber: Int?): String {
    val episodeCode = localizedSeasonEpisodeCode(seasonNumber, episodeNumber)
    return if (episodeCode != null) {
        resourceString("Play $episodeCode") { messageText(MessageKey.action_play_episode, episodeCode) }
    } else {
        resourceString("Play") { messageText(MessageKey.action_play) }
    }
}

fun localizedResumeLabel(seasonNumber: Int?, episodeNumber: Int?): String {
    val episodeCode = localizedSeasonEpisodeCode(seasonNumber, episodeNumber)
    return if (episodeCode != null) {
        resourceString("Resume $episodeCode") { messageText(MessageKey.action_resume_episode, episodeCode) }
    } else {
        resourceString("Resume") { messageText(MessageKey.action_resume) }
    }
}

fun localizedUpNextLabel(seasonNumber: Int?, episodeNumber: Int?): String =
    if (seasonNumber != null && episodeNumber != null) {
        resourceString("Next Up • S${seasonNumber} E${episodeNumber}") {
            messageText(MessageKey.continue_watching_up_next_episode, seasonNumber, episodeNumber)
        }
    } else {
        resourceString("Next Up") { messageText(MessageKey.continue_watching_up_next) }
    }

fun localizedMonthName(month: Int): String =
    when (month) {
        1 -> resourceString("January") { messageText(MessageKey.date_month_january) }
        2 -> resourceString("February") { messageText(MessageKey.date_month_february) }
        3 -> resourceString("March") { messageText(MessageKey.date_month_march) }
        4 -> resourceString("April") { messageText(MessageKey.date_month_april) }
        5 -> resourceString("May") { messageText(MessageKey.date_month_may) }
        6 -> resourceString("June") { messageText(MessageKey.date_month_june) }
        7 -> resourceString("July") { messageText(MessageKey.date_month_july) }
        8 -> resourceString("August") { messageText(MessageKey.date_month_august) }
        9 -> resourceString("September") { messageText(MessageKey.date_month_september) }
        10 -> resourceString("October") { messageText(MessageKey.date_month_october) }
        11 -> resourceString("November") { messageText(MessageKey.date_month_november) }
        12 -> resourceString("December") { messageText(MessageKey.date_month_december) }
        else -> month.toString()
    }

fun localizedShortMonthName(month: Int): String =
    when (month) {
        1 -> resourceString("Jan") { messageText(MessageKey.date_month_short_jan) }
        2 -> resourceString("Feb") { messageText(MessageKey.date_month_short_feb) }
        3 -> resourceString("Mar") { messageText(MessageKey.date_month_short_mar) }
        4 -> resourceString("Apr") { messageText(MessageKey.date_month_short_apr) }
        5 -> resourceString("May") { messageText(MessageKey.date_month_short_may) }
        6 -> resourceString("Jun") { messageText(MessageKey.date_month_short_jun) }
        7 -> resourceString("Jul") { messageText(MessageKey.date_month_short_jul) }
        8 -> resourceString("Aug") { messageText(MessageKey.date_month_short_aug) }
        9 -> resourceString("Sep") { messageText(MessageKey.date_month_short_sep) }
        10 -> resourceString("Oct") { messageText(MessageKey.date_month_short_oct) }
        11 -> resourceString("Nov") { messageText(MessageKey.date_month_short_nov) }
        12 -> resourceString("Dec") { messageText(MessageKey.date_month_short_dec) }
        else -> month.toString()
    }

fun localizedNoSubtitleLinesFound(): String =
    resourceString("No subtitle lines found") { messageText(MessageKey.compose_player_no_subtitle_lines_found) }

fun localizedSubtitleLinesLoadError(): String =
    resourceString("Unable to load subtitle lines") { messageText(MessageKey.compose_player_subtitle_lines_load_error) }

fun localizedBadgeImportFailed(): String =
    resourceString("Badge import failed.") { messageText(MessageKey.settings_stream_badge_import_failed) }

fun localizedBadgeEnterUrl(): String =
    resourceString("Enter a badge JSON URL.") { messageText(MessageKey.settings_stream_badge_enter_url) }

fun localizedBadgeUrlSchemeInvalid(): String =
    resourceString("Badge URL must start with http:// or https://.") { messageText(MessageKey.settings_stream_badge_url_scheme_invalid) }

fun localizedBadgeImportLimit(limit: Int): String =
    resourceString("You can import up to $limit badge URLs.") { messageText(MessageKey.settings_stream_badge_import_limit, limit) }

fun localizedP2pUnknownTorrentError(): String =
    resourceString("Unknown torrent error") { messageText(MessageKey.p2p_error_unknown) }

fun localizedByteUnit(unit: String): String =
    when (unit) {
        "GB" -> resourceString("GB") { messageText(MessageKey.unit_bytes_gb) }
        "MB" -> resourceString("MB") { messageText(MessageKey.unit_bytes_mb) }
        "KB" -> resourceString("KB") { messageText(MessageKey.unit_bytes_kb) }
        else -> resourceString("B") { messageText(MessageKey.unit_bytes_b) }
    }

fun localizedPlayerPictureInPicture(): String =
    resourceString("Nuvio is playing in Picture in Picture mode") { messageText(MessageKey.player_picture_in_picture) }

private fun resourceString(
    fallback: String,
    provider: suspend () -> String,
): String = runCatching {
    runBlocking { provider() }
}.getOrDefault(fallback)
