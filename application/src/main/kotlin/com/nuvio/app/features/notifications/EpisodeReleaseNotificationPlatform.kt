package com.nuvio.app.features.notifications

object EpisodeReleaseNotificationPlatform {
    suspend fun notificationsAuthorized(): Boolean = false

    suspend fun requestAuthorization(): Boolean = false

    suspend fun scheduleEpisodeReleaseNotifications(
        requests: List<EpisodeReleaseNotificationRequest>,
    ) = Unit

    suspend fun clearScheduledEpisodeReleaseNotifications() = Unit
}
