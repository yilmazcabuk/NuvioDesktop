package com.nuvio.app.features.settings

import com.nuvio.app.text.MessageKey

import com.nuvio.app.features.player.DeviceLanguagePreferences

enum class AppLanguage(
    val code: String,
    val labelRes: MessageKey,
) {
    DEVICE("device", MessageKey.settings_appearance_app_language_device),
    ARABIC("ar", MessageKey.lang_arabic),
    BENGALI("bn", MessageKey.lang_bengali),
    BULGARIAN("bg", MessageKey.lang_bulgarian),
    CROATIAN("hr", MessageKey.lang_croatian),
    CZECH("cs", MessageKey.lang_czech),
    DUTCH("nl", MessageKey.lang_dutch),
    ENGLISH("en", MessageKey.lang_english),
    FRENCH("fr", MessageKey.lang_french),
    GERMAN("de", MessageKey.lang_german),
    GREEK("el", MessageKey.lang_greek),
    HEBREW("he", MessageKey.lang_hebrew),
    HUNGARIAN("hu", MessageKey.lang_hungarian),
    INDONESIAN("id", MessageKey.lang_indonesian),
    ITALIAN("it", MessageKey.lang_italian),
    POLISH("pl", MessageKey.lang_polish),
    PORTUGUESE_BRAZIL("pt-BR", MessageKey.lang_portuguese_brazil),
    PORTUGUESE("pt", MessageKey.lang_portuguese_portugal),
    ROMANIAN("ro", MessageKey.lang_romanian),
    RUSSIAN("ru", MessageKey.lang_russian),
    SLOVAK("sk", MessageKey.lang_slovak),
    SPANISH("es", MessageKey.lang_spanish),
    TAMIL("ta", MessageKey.lang_tamil),
    TURKISH("tr", MessageKey.lang_turkish),
    UKRAINIAN("uk", MessageKey.lang_ukrainian),
    URDU("ur", MessageKey.lang_urdu),
    NORWEGIAN("nb", MessageKey.lang_norwegian),
    JAPANESE("ja", MessageKey.lang_japanese),
    VIETNAMESE("vi", MessageKey.lang_vietnamese),
    CHINESE("zh", MessageKey.lang_chinese),
    CHINESE_TRADITIONAL("zh-Hant", MessageKey.lang_chinese_traditional),
    ;

    fun isRightToLeft(): Boolean {
        val languageCode = if (this == DEVICE) DeviceLanguagePreferences.preferredLanguageCodes().firstOrNull() else code
        return languageCode?.substringBefore('-') in setOf(ARABIC.code, HEBREW.code, URDU.code)
    }

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: DEVICE
    }
}
