package com.nuvio.app.features.watchprogress

import com.nuvio.app.features.details.MetaDetailsRepositoryWorkflow
import com.nuvio.app.features.details.nextReleasedEpisodeAfter
import com.nuvio.app.features.profiles.ProfileRepositoryWorkflow
import com.nuvio.app.features.shuffle.EpisodeShuffleRepositoryWorkflow
import com.nuvio.app.features.shuffle.ShuffleSurface
import com.nuvio.app.features.shuffle.shuffleEpisodeProgress
import com.nuvio.app.features.shuffle.watchedShuffleEpisodes
import com.nuvio.app.features.watched.WatchedRepositoryWorkflow

class ResumePromptRepositoryWorkflow(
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
            return entry.toContinueWatchingItem()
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
                watchedShuffleEpisodes(meta.id, meta.type, meta.videos, watchedRepository.uiState.value.watchedKeys),
                shuffleEpisodeProgress(meta.id, watchProgressRepository.uiState.value.entries),
                ShuffleSurface.PLAYBACK, current = entry.seasonNumber!! to entry.episodeNumber!!,
            )
        } else meta.nextReleasedEpisodeAfter(
            seasonNumber = entry.seasonNumber,
            episodeNumber = entry.episodeNumber,
            todayIsoDate = CurrentDateProvider.todayIsoDate(),
        )
        if (nextEpisode == null) return null

        return entry.toUpNextContinueWatchingItem(nextEpisode).let { item ->
            if (settings.enabled) item.copy(shufflePlayback = true, isReleaseAlert = false, isNewSeasonRelease = false)
            else item
        }
    }
}

val ResumePromptRepository: ResumePromptRepositoryWorkflow get() = com.nuvio.app.workflows.resumePromptRepository
