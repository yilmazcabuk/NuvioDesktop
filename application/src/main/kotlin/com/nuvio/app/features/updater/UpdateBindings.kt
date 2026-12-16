package com.nuvio.app.features.updater

fun createUpdateCheck(updateInstaller: UpdateInstaller, releaseFactory: (AppUpdateReleaseSource) -> ReleaseRepository) = CheckForUpdates(
    releaseFactory(updateInstaller.releaseSource),
    updateInstaller.assetSelector,
)
