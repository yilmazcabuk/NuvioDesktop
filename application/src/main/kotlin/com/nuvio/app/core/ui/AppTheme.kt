package com.nuvio.app.core.ui

import com.nuvio.app.text.MessageKey


enum class AppTheme {
    GOLD,
    JADE,
    ROSE_GOLD,
    ARCTIC_BLUE,
    GRAPHITE,
    CUSTOM,
    CRIMSON,
    OCEAN,
    VIOLET,
    EMERALD,
    AMBER,
    ROSE,
    WHITE,
}

val AppTheme.labelRes: MessageKey
    get() = when (this) {
        AppTheme.GOLD -> MessageKey.theme_gold
        AppTheme.JADE -> MessageKey.theme_jade
        AppTheme.ROSE_GOLD -> MessageKey.theme_rose_gold
        AppTheme.ARCTIC_BLUE -> MessageKey.theme_arctic_blue
        AppTheme.GRAPHITE -> MessageKey.theme_graphite
        AppTheme.CUSTOM -> MessageKey.theme_custom
        AppTheme.CRIMSON -> MessageKey.theme_crimson
        AppTheme.OCEAN -> MessageKey.theme_ocean
        AppTheme.VIOLET -> MessageKey.theme_violet
        AppTheme.EMERALD -> MessageKey.theme_emerald
        AppTheme.AMBER -> MessageKey.theme_amber
        AppTheme.ROSE -> MessageKey.theme_rose
        AppTheme.WHITE -> MessageKey.theme_white
    }
