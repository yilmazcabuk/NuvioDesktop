package com.nuvio.app.features.settings

import com.nuvio.app.text.MessageKey


enum class NavBarStyle(
    val key: String,
    val labelRes: MessageKey,
) {
    ADAPTIVE("adaptive", MessageKey.settings_nav_bar_style_adaptive),
    EXPANDED("expanded", MessageKey.settings_nav_bar_style_expanded),
    COMPACT("compact", MessageKey.settings_nav_bar_style_compact),
    CLASSIC("classic", MessageKey.settings_nav_bar_style_classic),
    ;

    companion object {
        fun fromKey(key: String?): NavBarStyle =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: ADAPTIVE
    }
}
