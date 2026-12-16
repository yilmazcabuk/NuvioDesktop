package com.nuvio.app.core.i18n

import com.nuvio.app.text.MessageKey
import com.nuvio.app.text.Messages
import kotlinx.coroutines.runBlocking

fun localizedMediaTypeLabel(messages: Messages, type: String): String {
    val fallback = type.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    return when (type.trim().lowercase()) {
        "movie" -> resourceString("Movies") { messages.resolve(MessageKey.media_movies) }
        "series" -> resourceString("Series") { messages.resolve(MessageKey.media_series) }
        "anime" -> resourceString("Anime") { messages.resolve(MessageKey.media_anime) }
        "channel" -> resourceString("Channels") { messages.resolve(MessageKey.media_channels) }
        "tv" -> resourceString("TV") { messages.resolve(MessageKey.media_tv) }
        else -> fallback
    }
}

fun localizedMovieTypeLabel(messages: Messages): String = resourceString("Movie") { messages.resolve(MessageKey.media_movie) }

private val genericEpisodeTitleRegex = Regex("""(?i)^Episode\s+(\d+)$""")

/** Same idea as NuvioTV localizeEpisodeTitle: "Episode 12" -> localized word + number. */
fun localizedEpisodeTitle(messages: Messages, episodeTitle: String?, episodeNumber: Int? = null): String? {
    val title = episodeTitle?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val match = genericEpisodeTitleRegex.matchEntire(title) ?: return title
    val n = match.groupValues[1].toIntOrNull() ?: episodeNumber ?: return title
    return resourceString("Episode $n") {
        "${messages.resolve(MessageKey.streams_episode_fallback_title)} $n"
    }
}

fun localizedSeasonEpisodeCode(messages: Messages, seasonNumber: Int?, episodeNumber: Int?): String? =
    when {
        seasonNumber != null && episodeNumber != null ->
            resourceString("S${seasonNumber} E${episodeNumber}") {
                messages.resolve(MessageKey.compose_player_episode_code_full, seasonNumber, episodeNumber)
            }
        episodeNumber != null ->
            resourceString("E${episodeNumber}") {
                messages.resolve(MessageKey.compose_player_episode_code_episode_only, episodeNumber)
            }
        else -> null
    }

fun localizedPlayLabel(messages: Messages, seasonNumber: Int?, episodeNumber: Int?): String {
    val episodeCode = localizedSeasonEpisodeCode(messages, seasonNumber, episodeNumber)
    return if (episodeCode != null) {
        resourceString("Play $episodeCode") { messages.resolve(MessageKey.action_play_episode, episodeCode) }
    } else {
        resourceString("Play") { messages.resolve(MessageKey.action_play) }
    }
}

fun localizedResumeLabel(messages: Messages, seasonNumber: Int?, episodeNumber: Int?): String {
    val episodeCode = localizedSeasonEpisodeCode(messages, seasonNumber, episodeNumber)
    return if (episodeCode != null) {
        resourceString("Resume $episodeCode") { messages.resolve(MessageKey.action_resume_episode, episodeCode) }
    } else {
        resourceString("Resume") { messages.resolve(MessageKey.action_resume) }
    }
}

fun localizedUpNextLabel(messages: Messages, seasonNumber: Int?, episodeNumber: Int?): String =
    if (seasonNumber != null && episodeNumber != null) {
        resourceString("Next Up • S${seasonNumber} E${episodeNumber}") {
            messages.resolve(MessageKey.continue_watching_up_next_episode, seasonNumber, episodeNumber)
        }
    } else {
        resourceString("Next Up") { messages.resolve(MessageKey.continue_watching_up_next) }
    }

fun localizedMonthName(messages: Messages, month: Int): String =
    when (month) {
        1 -> resourceString("January") { messages.resolve(MessageKey.date_month_january) }
        2 -> resourceString("February") { messages.resolve(MessageKey.date_month_february) }
        3 -> resourceString("March") { messages.resolve(MessageKey.date_month_march) }
        4 -> resourceString("April") { messages.resolve(MessageKey.date_month_april) }
        5 -> resourceString("May") { messages.resolve(MessageKey.date_month_may) }
        6 -> resourceString("June") { messages.resolve(MessageKey.date_month_june) }
        7 -> resourceString("July") { messages.resolve(MessageKey.date_month_july) }
        8 -> resourceString("August") { messages.resolve(MessageKey.date_month_august) }
        9 -> resourceString("September") { messages.resolve(MessageKey.date_month_september) }
        10 -> resourceString("October") { messages.resolve(MessageKey.date_month_october) }
        11 -> resourceString("November") { messages.resolve(MessageKey.date_month_november) }
        12 -> resourceString("December") { messages.resolve(MessageKey.date_month_december) }
        else -> month.toString()
    }

fun localizedShortMonthName(messages: Messages, month: Int): String =
    when (month) {
        1 -> resourceString("Jan") { messages.resolve(MessageKey.date_month_short_jan) }
        2 -> resourceString("Feb") { messages.resolve(MessageKey.date_month_short_feb) }
        3 -> resourceString("Mar") { messages.resolve(MessageKey.date_month_short_mar) }
        4 -> resourceString("Apr") { messages.resolve(MessageKey.date_month_short_apr) }
        5 -> resourceString("May") { messages.resolve(MessageKey.date_month_short_may) }
        6 -> resourceString("Jun") { messages.resolve(MessageKey.date_month_short_jun) }
        7 -> resourceString("Jul") { messages.resolve(MessageKey.date_month_short_jul) }
        8 -> resourceString("Aug") { messages.resolve(MessageKey.date_month_short_aug) }
        9 -> resourceString("Sep") { messages.resolve(MessageKey.date_month_short_sep) }
        10 -> resourceString("Oct") { messages.resolve(MessageKey.date_month_short_oct) }
        11 -> resourceString("Nov") { messages.resolve(MessageKey.date_month_short_nov) }
        12 -> resourceString("Dec") { messages.resolve(MessageKey.date_month_short_dec) }
        else -> month.toString()
    }

fun localizedNoSubtitleLinesFound(messages: Messages): String =
    resourceString("No subtitle lines found") { messages.resolve(MessageKey.compose_player_no_subtitle_lines_found) }

fun localizedSubtitleLinesLoadError(messages: Messages): String =
    resourceString("Unable to load subtitle lines") { messages.resolve(MessageKey.compose_player_subtitle_lines_load_error) }

fun localizedBadgeImportFailed(messages: Messages): String =
    resourceString("Badge import failed.") { messages.resolve(MessageKey.settings_stream_badge_import_failed) }

fun localizedBadgeEnterUrl(messages: Messages): String =
    resourceString("Enter a badge JSON URL.") { messages.resolve(MessageKey.settings_stream_badge_enter_url) }

fun localizedBadgeUrlSchemeInvalid(messages: Messages): String =
    resourceString("Badge URL must start with http:// or https://.") { messages.resolve(MessageKey.settings_stream_badge_url_scheme_invalid) }

fun localizedBadgeImportLimit(messages: Messages, limit: Int): String =
    resourceString("You can import up to $limit badge URLs.") { messages.resolve(MessageKey.settings_stream_badge_import_limit, limit) }

fun localizedP2pUnknownTorrentError(messages: Messages): String =
    resourceString("Unknown torrent error") { messages.resolve(MessageKey.p2p_error_unknown) }

fun localizedByteUnit(messages: Messages, unit: String): String =
    when (unit) {
        "GB" -> resourceString("GB") { messages.resolve(MessageKey.unit_bytes_gb) }
        "MB" -> resourceString("MB") { messages.resolve(MessageKey.unit_bytes_mb) }
        "KB" -> resourceString("KB") { messages.resolve(MessageKey.unit_bytes_kb) }
        else -> resourceString("B") { messages.resolve(MessageKey.unit_bytes_b) }
    }

fun localizedPlayerPictureInPicture(messages: Messages): String =
    resourceString("Nuvio is playing in Picture in Picture mode") { messages.resolve(MessageKey.player_picture_in_picture) }

private fun resourceString(
    fallback: String,
    provider: suspend () -> String,
): String = runCatching {
    runBlocking { provider() }
}.getOrDefault(fallback)
