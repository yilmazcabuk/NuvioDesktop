package com.nuvio.app.features.settings

import com.nuvio.app.text.MessageKey


enum class DesktopNavigationLayout(
    val labelRes: MessageKey,
) {
    Sidebar(MessageKey.settings_appearance_desktop_navigation_sidebar),
    TopBar(MessageKey.settings_appearance_desktop_navigation_top_bar),
    ;

    companion object {
        val Default = Sidebar

        fun fromName(name: String?): DesktopNavigationLayout =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: Default
    }
}
