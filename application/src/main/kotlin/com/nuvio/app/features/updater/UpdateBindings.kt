package com.nuvio.app.features.updater

import com.nuvio.app.adapters

fun createUpdateCheck() = CheckForUpdates(
    adapters.releases(AppUpdaterPlatform.releaseSource),
    AppUpdaterPlatform.assetSelector,
)
