package com.nuvio.app.features.player

fun preferredSubtitleTargets(
    preferredSubtitleLanguage: String,
    secondaryPreferredSubtitleLanguage: String?,
): List<String> =
    resolvePreferredSubtitleLanguageTargets(
        preferredSubtitleLanguage = preferredSubtitleLanguage,
        secondaryPreferredSubtitleLanguage = secondaryPreferredSubtitleLanguage,
        deviceLanguages = DeviceLanguagePreferences.preferredLanguageCodes(),
    ).filterNot { it == SubtitleLanguageOption.FORCED }

fun hasPreferredSubtitleLanguage(
    preferredSubtitleLanguage: String,
    secondaryPreferredSubtitleLanguage: String?,
): Boolean = preferredSubtitleTargets(preferredSubtitleLanguage, secondaryPreferredSubtitleLanguage).isNotEmpty()
