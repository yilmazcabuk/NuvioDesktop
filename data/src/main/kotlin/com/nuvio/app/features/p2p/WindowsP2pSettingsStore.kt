package com.nuvio.app.features.p2p

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.storage.Storage

class WindowsP2pSettingsStore(storage: Storage, private val profileKeys: ProfileKeys) : P2pSettingsStore {
    private val p2pEnabledKey = "p2p_enabled"
    private val enableUploadKey = "enable_upload"
    private val hideTorrentStatsKey = "hide_torrent_stats"
    private val torrentProfileKey = "torrent_profile"
    private val cacheSizeKey = "cache_size"
    private val store = storage.store("torrent_settings")

    override fun loadP2pEnabled(): Boolean? = loadBoolean(p2pEnabledKey)
    override fun saveP2pEnabled(enabled: Boolean) = saveBoolean(p2pEnabledKey, enabled)
    override fun loadEnableUpload(): Boolean? = loadBoolean(enableUploadKey)
    override fun saveEnableUpload(enabled: Boolean) = saveBoolean(enableUploadKey, enabled)
    override fun loadHideTorrentStats(): Boolean? = loadBoolean(hideTorrentStatsKey)
    override fun saveHideTorrentStats(enabled: Boolean) = saveBoolean(hideTorrentStatsKey, enabled)
    override fun loadTorrentProfile(): String? = loadString(torrentProfileKey)
    override fun saveTorrentProfile(profile: String) = saveString(torrentProfileKey, profile)
    override fun loadCacheSize(): String? = loadString(cacheSizeKey)
    override fun saveCacheSize(size: String) = saveString(cacheSizeKey, size)

    private fun loadBoolean(key: String): Boolean? = store.getBoolean(profileKeys.of(key))
    private fun saveBoolean(key: String, value: Boolean) = store.putBoolean(profileKeys.of(key), value)
    private fun loadString(key: String): String? = store.getString(profileKeys.of(key))
    private fun saveString(key: String, value: String) = store.putString(profileKeys.of(key), value)
}
