package com.nuvio.app.features.trakt

import java.time.Instant
import java.time.format.DateTimeParseException

object TraktPlatformClock {
    fun nowEpochMs(): Long = System.currentTimeMillis()

    fun parseIsoDateTimeToEpochMs(value: String): Long? =
        try {
            Instant.parse(value).toEpochMilli()
        } catch (_: DateTimeParseException) {
            null
        }

    fun availableProcessors(): Int =
        Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
}
