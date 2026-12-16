package com.nuvio.app.features.settings

import com.nuvio.app.core.diagnostics.SentryConfig

object SentrySettingsPlatform {
    val crashReportsSupported: Boolean = SentryConfig.DESKTOP_DSN.isNotBlank()
    val usesDesktopCopy: Boolean = true
}

interface SentrySettingsStore {
    fun loadEnabled(): Boolean?
    fun saveEnabled(enabled: Boolean)
}
