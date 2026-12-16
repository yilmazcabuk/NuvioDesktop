package com.nuvio.app.features.p2p


interface P2pSettingsStore {
    fun loadP2pEnabled(): Boolean?
    fun saveP2pEnabled(enabled: Boolean)
    fun loadEnableUpload(): Boolean?
    fun saveEnableUpload(enabled: Boolean)
    fun loadHideTorrentStats(): Boolean?
    fun saveHideTorrentStats(enabled: Boolean)
    fun loadTorrentProfile(): String?
    fun saveTorrentProfile(profile: String)
    fun loadCacheSize(): String?
    fun saveCacheSize(size: String)
}
