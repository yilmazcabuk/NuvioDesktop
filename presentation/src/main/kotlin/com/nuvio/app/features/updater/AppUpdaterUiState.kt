package com.nuvio.app.features.updater

data class AppUpdaterUiState(
    val updateChannel: UpdateChannel = UpdateChannel.STABLE,
    val isChecking: Boolean = false,
    val update: AppUpdate? = null,
    val isUpdateAvailable: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Float? = null,
    val downloadedUpdatePath: String? = null,
    val showDialog: Boolean = false,
    val showInstallPermissionDialog: Boolean = false,
    val errorMessage: String? = null,
    val isDebugTest: Boolean = false,
) {
    fun checked(result: AppUpdate, currentVersion: String, ignoredTag: String?, force: Boolean): AppUpdaterUiState {
        val newer = if (updateChannel == UpdateChannel.ALL_RELEASES) {
            VersionUtils.isRemoteNewerLegacy(result.tag, currentVersion)
        } else {
            VersionUtils.isRemoteNewer(result.tag, currentVersion)
        }
        return copy(
            isChecking = false,
            update = result.takeIf { newer },
            isUpdateAvailable = newer,
            isDownloading = false,
            downloadProgress = null,
            downloadedUpdatePath = downloadedUpdatePath.takeIf { newer && update?.tag == result.tag },
            showDialog = newer && (force || ignoredTag != result.tag),
            showInstallPermissionDialog = false,
            errorMessage = null,
        )
    }
}
