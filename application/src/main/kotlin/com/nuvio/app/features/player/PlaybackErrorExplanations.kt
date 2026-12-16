package com.nuvio.app.features.player

import com.nuvio.app.text.MessageKey
import com.nuvio.app.text.Messages

/** A plain-language reason for an HTTP status, shown with the technical error. */
fun httpStatusExplanation(code: Int): MessageKey? = when (code) {
    401, 410 -> MessageKey.player_error_stream_expired
    404 -> MessageKey.player_error_stream_removed
    429 -> MessageKey.player_error_stream_rate_limited
    in 500..599 -> MessageKey.player_error_stream_unavailable
    in 400..499 -> MessageKey.player_error_stream_blocked
    else -> null
}

suspend fun httpStatusExplanationText(messages: Messages, code: Int): String =
    httpStatusExplanation(code)?.let { messages.resolve(it) }.orEmpty()

/** The reason shown above an mpv error that carries no HTTP status. */
suspend fun mpvNonHttpExplanationText(messages: Messages, fileError: String?, logLine: String?): String {
    val raw = when (mpvNonHttpExplanationKind(fileError, logLine)) {
        MpvNonHttpExplanationKind.InvalidContent ->
            messages.resolve(MessageKey.player_error_source_invalid_content, "")
        MpvNonHttpExplanationKind.UnsupportedFormat ->
            messages.resolve(MessageKey.player_error_unsupported_format, "")
        MpvNonHttpExplanationKind.OpenFailed ->
            messages.resolve(MessageKey.player_error_stream_unavailable)
    }
    return raw.trim().removeSuffix("[]").trim()
}
