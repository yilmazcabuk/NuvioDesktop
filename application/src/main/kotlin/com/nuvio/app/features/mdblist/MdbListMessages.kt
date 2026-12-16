package com.nuvio.app.features.mdblist

import com.nuvio.app.text.MessageKey
import com.nuvio.app.text.messageText

import kotlinx.coroutines.runBlocking

fun MdbListAuthError.messageResource(): MessageKey = when (this) {
    MdbListAuthError.MISSING_CLIENT_ID -> MessageKey.settings_mdblist_missing_credentials
    MdbListAuthError.INVALID_RESPONSE -> MessageKey.settings_mdblist_invalid_response
    MdbListAuthError.INSUFFICIENT_SCOPE -> MessageKey.settings_mdblist_write_required
    MdbListAuthError.CODE_EXPIRED -> MessageKey.settings_mdblist_auth_expired
    MdbListAuthError.ACCESS_DENIED -> MessageKey.settings_mdblist_auth_denied
    MdbListAuthError.AUTHORIZATION_REVOKED -> MessageKey.settings_mdblist_auth_revoked
}

fun MdbListSyncError.messageResource(): MessageKey = when (this) {
    MdbListSyncError.RATE_LIMIT -> MessageKey.settings_mdblist_rate_limited
    MdbListSyncError.AUTHORIZATION_REVOKED -> MessageKey.settings_mdblist_auth_revoked
    MdbListSyncError.INVALID_RESPONSE -> MessageKey.settings_mdblist_invalid_response
    MdbListSyncError.UNAVAILABLE -> MessageKey.settings_mdblist_unavailable
}

fun Throwable.mdbListMessageResource(): MessageKey =
    (this as? MdbListAuthException)?.error?.messageResource() ?: toMdbListSyncError().messageResource()

fun Throwable.localizedMdbListMessage(): String = mdbListMessageResource().localizedMdbListMessage()

fun MdbListSyncError.localizedMdbListMessage(): String = messageResource().localizedMdbListMessage()

private fun MessageKey.localizedMdbListMessage(): String =
    runCatching { runBlocking { messageText(this@localizedMdbListMessage) } }
        .getOrDefault("Could not sync with MDBList. Please try again.")
