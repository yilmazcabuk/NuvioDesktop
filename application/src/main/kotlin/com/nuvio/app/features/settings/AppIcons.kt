package com.nuvio.app.features.settings

interface AppIcons {
    val isSupported: Boolean
    val requiresCloseConfirmation: Boolean
    fun loadSelectedIconKey(): String?
    fun saveSelectedIconKey(key: String)
    fun currentIconName(): String?
    suspend fun activateIcon(name: String?): Boolean
}

val AppIconPlatform: AppIcons get() = com.nuvio.app.adapters.icons
