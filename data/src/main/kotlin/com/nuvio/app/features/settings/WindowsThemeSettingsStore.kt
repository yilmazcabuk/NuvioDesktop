package com.nuvio.app.features.settings

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.sync.decodeSyncBoolean
import com.nuvio.app.core.sync.decodeSyncString
import com.nuvio.app.core.sync.encodeSyncBoolean
import com.nuvio.app.core.sync.encodeSyncString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.Locale
import com.nuvio.app.core.storage.Storage

class WindowsThemeSettingsStore(storage: Storage, private val profileKeys: ProfileKeys) : ThemeSettingsStore {
    private val selectedThemeKey = "selected_theme"
    private val customThemeColorsKey = "custom_theme_colors"
    private val amoledEnabledKey = "amoled_enabled"
    private val desktopNavigationLayoutKey = "desktop_navigation_layout"
    private val selectedAppLanguageKey = "selected_app_language"
    private val navBarStyleKey = "nav_bar_style"
    private val navBarGlowEnabledKey = "nav_bar_glow_enabled"
    private val profileScopedSyncKeys = listOf(
        selectedThemeKey,
        customThemeColorsKey,
        amoledEnabledKey,
        desktopNavigationLayoutKey,
        navBarStyleKey,
        navBarGlowEnabledKey,
    )
    private val deviceLocale = Locale.getDefault()
    private val store = storage.store("nuvio_theme_settings")

    override fun loadSelectedTheme(profileId: Int): String? =
        store.getString(profileKeys.of(selectedThemeKey, profileId))

    override fun saveSelectedTheme(themeName: String) {
        store.putString(profileKeys.of(selectedThemeKey), themeName)
    }

    override fun loadCustomThemeColors(profileId: Int): String? =
        store.getString(profileKeys.of(customThemeColorsKey, profileId))

    override fun saveCustomThemeColors(colors: String) {
        store.putString(profileKeys.of(customThemeColorsKey), colors)
    }

    override fun loadAmoledEnabled(): Boolean? =
        store.getBoolean(profileKeys.of(amoledEnabledKey))

    override fun saveAmoledEnabled(enabled: Boolean) {
        store.putBoolean(profileKeys.of(amoledEnabledKey), enabled)
    }

    override fun loadDesktopNavigationLayout(): String? =
        store.getString(profileKeys.of(desktopNavigationLayoutKey))

    override fun saveDesktopNavigationLayout(layoutName: String) {
        store.putString(profileKeys.of(desktopNavigationLayoutKey), layoutName)
    }

    override fun loadSelectedAppLanguage(): String? =
        store.getString(selectedAppLanguageKey)
            ?: Locale.getDefault().toLanguageTag().takeIf { it.isNotBlank() }

    override fun saveSelectedAppLanguage(languageCode: String) {
        store.putString(selectedAppLanguageKey, languageCode)
    }

    override fun applySelectedAppLanguage(languageCode: String) {
        Locale.setDefault(resolveDesktopAppLocale(languageCode, deviceLocale))
    }

    override fun loadNavBarStyle(): String? =
        store.getString(profileKeys.of(navBarStyleKey))

    override fun saveNavBarStyle(styleKey: String) {
        store.putString(profileKeys.of(navBarStyleKey), styleKey)
    }

    override fun loadNavBarGlowEnabled(): Boolean? =
        store.getBoolean(profileKeys.of(navBarGlowEnabledKey))

    override fun saveNavBarGlowEnabled(enabled: Boolean) {
        store.putBoolean(profileKeys.of(navBarGlowEnabledKey), enabled)
    }

    override fun exportToSyncPayload(): JsonObject = buildJsonObject {
        store.getString(profileKeys.of(selectedThemeKey))?.let { put(selectedThemeKey, encodeSyncString(it)) }
        store.getString(profileKeys.of(customThemeColorsKey))?.let { put(customThemeColorsKey, encodeSyncString(it)) }
        loadAmoledEnabled()?.let { put(amoledEnabledKey, encodeSyncBoolean(it)) }
        loadDesktopNavigationLayout()?.let { put(desktopNavigationLayoutKey, encodeSyncString(it)) }
        loadNavBarStyle()?.let { put(navBarStyleKey, encodeSyncString(it)) }
        loadNavBarGlowEnabled()?.let { put(navBarGlowEnabledKey, encodeSyncBoolean(it)) }
    }

    override fun replaceFromSyncPayload(payload: JsonObject) {
        store.removeAll(profileScopedSyncKeys.map(profileKeys::of))
        payload.decodeSyncString(selectedThemeKey)?.let(::saveSelectedTheme)
        payload.decodeSyncString(customThemeColorsKey)?.let(::saveCustomThemeColors)
        payload.decodeSyncBoolean(amoledEnabledKey)?.let(::saveAmoledEnabled)
        payload.decodeSyncString(desktopNavigationLayoutKey)?.let(::saveDesktopNavigationLayout)
        payload.decodeSyncString(navBarStyleKey)?.let(::saveNavBarStyle)
        payload.decodeSyncBoolean(navBarGlowEnabledKey)?.let(::saveNavBarGlowEnabled)
        applySelectedAppLanguage(loadSelectedAppLanguage() ?: AppLanguage.ENGLISH.code)
    }
}
