package com.nuvio.app.features.servers

import com.nuvio.app.text.MessageKey
import com.nuvio.app.text.Messages

fun Throwable.serverFailure(): ServerFailure = (this as? ServerException)?.failure ?: ServerFailure.FAILED

suspend fun Throwable.serverMessage(messages: Messages): String? = (this as? ServerException)?.let { messages.resolve(it.failure.message()) }

suspend fun Throwable.serverPlaybackMessage(messages: Messages): String = messages.resolve(
    serverFailure().takeUnless { it == ServerFailure.FAILED }?.message() ?: MessageKey.servers_playback_failed,
)

suspend fun Throwable.serverDownloadMessage(messages: Messages): String = messages.resolve(serverFailure().message())

fun ServerFailure.message(): MessageKey = when (this) {
    ServerFailure.AUTH_REQUIRED -> MessageKey.servers_failure_auth
    ServerFailure.UNREACHABLE -> MessageKey.servers_failure_unreachable
    ServerFailure.NOT_FOUND -> MessageKey.servers_failure_not_found
    ServerFailure.INCOMPLETE -> MessageKey.servers_failure_incomplete
    ServerFailure.FORBIDDEN -> MessageKey.servers_error_forbidden
    ServerFailure.UNSUPPORTED -> MessageKey.servers_failure_unsupported
    ServerFailure.REMOTE_PLAYBACK_BLOCKED -> MessageKey.servers_failure_remote_playback
    ServerFailure.FAILED -> MessageKey.servers_error_failed
}

fun ServerPlayMethod.label(): MessageKey = when (this) {
    ServerPlayMethod.DIRECT_PLAY -> MessageKey.servers_play_method_direct_play
    ServerPlayMethod.DIRECT_STREAM -> MessageKey.servers_play_method_direct_stream
    ServerPlayMethod.TRANSCODE -> MessageKey.servers_play_method_transcode
}

fun readableTranscodeReason(reason: String): String =
    reason.replace(WORD_BOUNDARY, " ").lowercase().replaceFirstChar(Char::uppercase)

private val WORD_BOUNDARY = Regex("(?<=[a-z])(?=[A-Z])")
