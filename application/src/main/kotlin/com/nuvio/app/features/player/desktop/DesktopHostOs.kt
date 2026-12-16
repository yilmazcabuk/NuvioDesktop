package com.nuvio.app.features.player.desktop

import java.util.Locale

enum class DesktopHostOs {
    WINDOWS,
    UNKNOWN;

    companion object {
        val current: DesktopHostOs by lazy {
            val osName = System.getProperty("os.name").orEmpty().lowercase(Locale.ROOT)
            when {
                osName.contains("win") -> WINDOWS
                else -> UNKNOWN
            }
        }
    }
}
