package com.nuvio.app.core.build

enum class TrailerPlaybackMode {
    IN_APP,
    EXTERNAL,
}

object AppFeaturePolicy {
    val pluginsEnabled: Boolean = true
    val downloadsEnabled: Boolean = true
    val notificationsEnabled: Boolean = false
    val supportersContributorsPageEnabled: Boolean = true
    val donationActionsEnabled: Boolean = true
    val donationProgressEnabled: Boolean = false
    val accountDeletionEnabled: Boolean = false
    val personalMediaAddonCopyEnabled: Boolean = false
    val p2pEnabled: Boolean = true
    val usenetEnabled: Boolean = false
    val externalPlayerSupported: Boolean = true
    val trailerPlaybackMode: TrailerPlaybackMode = TrailerPlaybackMode.IN_APP
    val youTubeTrailerPlaybackEnabled: Boolean = true
    val heroTrailerPlaybackSupported: Boolean = true
    // The upstream release feed contains installers for the original Windows product.
    val inAppUpdaterEnabled: Boolean = false
    val imdbRatingLogoEnabled: Boolean = true
    val mediaPlaybackForegroundServiceEnabled: Boolean = false
    val downloadForegroundServiceEnabled: Boolean = false
    val customServerConnectionsEnabled: Boolean = true
}
