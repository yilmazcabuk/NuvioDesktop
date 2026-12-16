package com.nuvio.app.features.player

import java.util.Locale

object DeviceLanguagePreferences {
    fun preferredLanguageCodes(): List<String> =
        Locale.getDefault()
            .toLanguageTag()
            .takeIf { it.isNotBlank() }
            ?.let(::listOf)
            ?: emptyList()
}
