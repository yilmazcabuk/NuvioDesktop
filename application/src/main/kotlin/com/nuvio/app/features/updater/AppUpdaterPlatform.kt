package com.nuvio.app.features.updater

import com.nuvio.app.adapters

interface UpdateInstaller {
    val isDebugBuild: Boolean
    val hasSingleUpdateChannel: Boolean
    val isSupported: Boolean
    val releaseSource: AppUpdateReleaseSource
    val assetSelector: AppUpdateAssetSelector
    val currentVersionName: String
    fun getIgnoredTag(): String?
    fun setIgnoredTag(tag: String?)
    fun getUpdateChannel(): String?
    fun setUpdateChannel(channel: String)
    fun deleteDownloadedUpdate(path: String)
    suspend fun downloadUpdateAsset(
        assetUrl: String,
        assetName: String,
        onProgress: (downloadedBytes: Long, totalBytes: Long?) -> Unit,
    ): Result<String>
    fun canInstallDownloadedUpdate(): Boolean
    fun openInstallPermissionSettings()
    fun installDownloadedUpdate(path: String): Result<Unit>
}

val AppUpdaterPlatform: UpdateInstaller get() = adapters.installer
