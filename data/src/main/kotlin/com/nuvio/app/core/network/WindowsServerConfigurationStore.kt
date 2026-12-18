package com.nuvio.app.core.network

import com.nuvio.app.core.storage.Storage

class WindowsServerConfigurationStore(storage: Storage) : ServerConfigurationStore {
    private val store = storage.store("server_configuration")
    private val customEnabledKey = "custom_enabled"
    private val backendUrlKey = "backend_url"
    private val publishableKey = "publishable_key"
    private val emailPasswordAuthKey = "email_password_auth"
    private val tvLoginKey = "tv_login"
    private val watchPartyKey = "watch_party"
    private val discoveryUrlKey = "discovery_url"
    private val apiVersionKey = "api_version"

    override fun loadCustom(): ServerConfiguration? {
        if (store.getBoolean(customEnabledKey) != true) return null
        val backendUrl = store.getString(backendUrlKey)?.trim().orEmpty()
        val key = store.getString(publishableKey)?.trim().orEmpty()
        val apiVersion = store.getString(apiVersionKey)?.trim()?.takeIf { it.isNotBlank() }
        val emailPasswordAuth = store.getBoolean(emailPasswordAuthKey) ?: false
        val tvLogin = store.getBoolean(tvLoginKey) ?: false
        val isNativeApi = apiVersion.equals("v1", ignoreCase = true)
        if (backendUrl.isBlank() || (!isNativeApi && key.isBlank()) || !emailPasswordAuth) return null
        return ServerConfiguration(
            backendUrl = backendUrl,
            publishableKey = key,
            capabilities = ServerCapabilities(
                emailPasswordAuth = emailPasswordAuth,
                tvLogin = tvLogin,
                watchParty = store.getBoolean(watchPartyKey) ?: false,
            ),
            isCustom = true,
            discoveryUrl = store.getString(discoveryUrlKey),
            apiVersion = apiVersion,
        )
    }

    override fun saveCustom(configuration: ServerConfiguration): Boolean {
        store.putBoolean(customEnabledKey, true)
        store.putString(backendUrlKey, configuration.backendUrl)
        store.putString(publishableKey, configuration.publishableKey)
        store.putBoolean(emailPasswordAuthKey, configuration.capabilities.emailPasswordAuth)
        store.putBoolean(tvLoginKey, configuration.capabilities.tvLogin)
        store.putBoolean(watchPartyKey, configuration.capabilities.watchParty)
        store.putString(discoveryUrlKey, configuration.discoveryUrl)
        store.putString(apiVersionKey, configuration.apiVersion)
        return true
    }

    override fun useOfficial(): Boolean {
        store.removeAll(
            listOf(
                customEnabledKey,
                backendUrlKey,
                publishableKey,
                emailPasswordAuthKey,
                tvLoginKey,
                watchPartyKey,
                discoveryUrlKey,
                apiVersionKey,
            ),
        )
        return true
    }
}
