package com.nuvio.app.features.watchprogress

import com.nuvio.app.features.details.MetaDetailsRepositoryWorkflow
import com.nuvio.app.features.details.nextReleasedEpisodeAfter
import com.nuvio.app.features.profiles.ProfileRepositoryWorkflow
import com.nuvio.app.features.shuffle.EpisodeShuffleRepositoryWorkflow
import com.nuvio.app.features.shuffle.ShuffleSurface
import com.nuvio.app.features.shuffle.shuffleEpisodeProgress
import com.nuvio.app.features.shuffle.watchedShuffleEpisodes
import com.nuvio.app.features.watched.WatchedRepositoryWorkflow
import com.nuvio.app.features.watching.application.WatchingStateWorkflow
import com.nuvio.app.text.Messages

class ResumePromptRepositoryWorkflow(
    private val wallClock: java.time.Clock,
    private val messages: Messages,
    private val watchingStateRef: Lazy<WatchingStateWorkflow>,
    episodeShuffleRepositoryRef: Lazy<EpisodeShuffleRepositoryWorkflow>,
    metaDetailsRepositoryRef: Lazy<MetaDetailsRepositoryWorkflow>,
    profileRepositoryRef: Lazy<ProfileRepositoryWorkflow>,
    private val resumePromptStorage: ResumePromptStore,
    watchProgressRepositoryRef: Lazy<WatchProgressRepositoryWorkflow>,
    watchedRepositoryRef: Lazy<WatchedRepositoryWorkflow>,
) {
    private val episodeShuffleRepository by episodeShuffleRepositoryRef
    private val metaDetailsRepository by metaDetailsRepositoryRef
    private val profileRepository by profileRepositoryRef
    private val watchProgressRepository by watchProgressRepositoryRef
    private val watchedRepository by watchedRepositoryRef

    fun markPlayerEntered(videoId: String) {
        resumePromptStorage.saveWasInPlayer(true)
        resumePromptStorage.saveLastPlayerVideoId(videoId)
    }

    fun markPlayerExitedNormally() {
        resumePromptStorage.saveWasInPlayer(false)
        resumePromptStorage.saveLastPlayerVideoId(null)
    }

    suspend fun consumeResumePrompt(): ContinueWatchingItem? {
        val wasInPlayer = resumePromptStorage.loadWasInPlayer()
        if (!wasInPlayer) return null

        val videoId = resumePromptStorage.loadLastPlayerVideoId()
        resumePromptStorage.saveWasInPlayer(false)
        resumePromptStorage.saveLastPlayerVideoId(null)

        if (videoId.isNullOrBlank()) return null

        watchProgressRepository.ensureLoaded()
        val entry = watchProgressRepository.progressForVideo(videoId) ?: return null

        if (entry.isResumable) {
            return entry.toContinueWatchingItem(messages)
        }

        if (!entry.isEpisode) return null

        val meta = metaDetailsRepository.fetch(
            type = entry.parentMetaType,
            id = entry.parentMetaId,
        ) ?: return null

        episodeShuffleRepository.ensureLoaded()
        val settings = episodeShuffleRepository.uiState.value.settings(meta.id, meta.type)
        val nextEpisode = if (settings.enabled) {
            watchedRepository.ensureLoaded()
            episodeShuffleRepository.shuffle.select(
                profileRepository.activeProfileId, meta.id, meta.videos, settings.includeWatched,
                watchedShuffleEpisodes(watchingStateRef.value, meta.id, meta.type, meta.videos, watchedRepository.uiState.value.watchedKeys),
                shuffleEpisodeProgress(meta.id, watchProgressRepository.uiState.value.entries),
                ShuffleSurface.PLAYBACK, current = entry.seasonNumber!! to entry.episodeNumber!!,
            )
        } else meta.nextReleasedEpisodeAfter(
            seasonNumber = entry.seasonNumber,
            episodeNumber = entry.episodeNumber,
            todayIsoDate = java.time.LocalDate.now(wallClock).toString(),
        )
        if (nextEpisode == null) return null

        return entry.toUpNextContinueWatchingItem(messages, nextEpisode).let { item ->
            if (settings.enabled) item.copy(shufflePlayback = true, isReleaseAlert = false, isNewSeasonRelease = false)
            else item
        }
    }
}
