package com.nuvio.app.features.streams

/** A badge filter's compiled pattern. */
fun interface BadgeRegex {
    fun containsMatchIn(input: String): Boolean
}

fun kotlinBadgeRegex(pattern: String): BadgeRegex? {
    val regex = runCatching { Regex(pattern) }.getOrNull() ?: return null
    return BadgeRegex { input -> regex.containsMatchIn(input) }
}
