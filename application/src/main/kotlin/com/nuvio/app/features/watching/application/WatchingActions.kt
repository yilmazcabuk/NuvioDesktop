package com.nuvio.app.features.watching.application

import com.nuvio.app.core.media.isEpisodicType
import com.nuvio.app.features.cloud.CloudLibraryContentType
import com.nuvio.app.features.details.MetaDetails
import com.nuvio.app.features.details.MetaDetailsRepositoryWorkflow
import com.nuvio.app.features.details.MetaVideo
import com.nuvio.app.features.home.MetaPreview
import com.nuvio.app.features.watched.WatchedItem
import com.nuvio.app.features.watched.WatchedRepositoryWorkflow
import com.nuvio.app.features.watched.episodePlaybackId
import com.nuvio.app.features.watched.releasedMainSeasonEpisodes
import com.nuvio.app.features.watched.toEpisodeWatchedItem
import com.nuvio.app.features.watched.toSeriesWatchedItem
import com.nuvio.app.features.watched.toWatchedItem
import com.nuvio.app.features.watching.domain.isReleasedBy
import com.nuvio.app.features.watchprogress.ContinueWatchingItem
import com.nuvio.app.features.watchprogress.CurrentDateProvider
import com.nuvio.app.features.watchprogress.WatchProgressEntry
import com.nuvio.app.features.watchprogress.WatchProgressRepositoryWorkflow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class WatchingActionsWorkflow(
    metaDetailsRepositoryRef: Lazy<MetaDetailsRepositoryWorkflow>,
    watchProgressRepositoryRef: Lazy<WatchProgressRepositoryWorkflow>,
    watchedRepositoryRef: Lazy<WatchedRepositoryWorkflow>,
) {
    private val metaDetailsRepository by metaDetailsRepositoryRef
    private val watchProgressRepository by watchProgressRepositoryRef
    private val watchedRepository by watchedRepositoryRef

    private val actionScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    suspend fun togglePosterWatched(preview: MetaPreview) {
        if (!preview.type.isEpisodicType()) {
            watchedRepository.toggleWatched(preview.toWatchedItem(markedAtEpochMs = 0L))
            return
        }

        val isCurrentlyWatched = watchedRepository.isWatched(
            id = preview.id,
            type = preview.type,
        ) || watchedRepository.isFullyWatchedSeries(id = preview.id, type = preview.type)
        val meta = metaDetailsRepository.fetch(type = preview.type, id = preview.id)
        if (meta == null) {
            if (isCurrentlyWatched) {
                watchedRepository.unmarkWatched(preview.toWatchedItem(markedAtEpochMs = 0L))
                watchedRepository.updateFullyWatchedSeries(
                    id = preview.id,
                    type = preview.type,
                    isFullyWatched = false,
                )
            }
            return
        }

        val todayIsoDate = CurrentDateProvider.todayIsoDate()
        val releasedMainEpisodes = meta.releasedMainSeasonEpisodes(todayIsoDate)
        if (releasedMainEpisodes.isEmpty()) {
            if (isCurrentlyWatched) {
                watchedRepository.unmarkWatched(meta.toSeriesWatchedItem())
                watchedRepository.updateFullyWatchedSeries(
                    id = meta.id,
                    type = meta.type,
                    isFullyWatched = false,
                )
            }
            return
        }
        val seriesItems = buildList {
            add(meta.toSeriesWatchedItem())
            addAll(releasedMainEpisodes.map(meta::toEpisodeWatchedItem))
        }

        if (isCurrentlyWatched) {
            watchedRepository.unmarkWatched(seriesItems)
            watchProgressRepository.clearProgress(
                videoIds = releasedMainEpisodes.map(meta::episodePlaybackId),
                parentMetaId = meta.id,
            )
            watchedRepository.updateFullyWatchedSeries(
                id = meta.id,
                type = meta.type,
                isFullyWatched = false,
            )
        } else {
            watchedRepository.markWatched(seriesItems)
            watchedRepository.updateFullyWatchedSeries(
                id = meta.id,
                type = meta.type,
                isFullyWatched = true,
            )
            watchProgressRepository.clearProgress(
                videoIds = releasedMainEpisodes.map(meta::episodePlaybackId),
                parentMetaId = meta.id,
            )
        }
    }

    fun toggleEpisodeWatched(
        meta: MetaDetails,
        episode: MetaVideo,
        isCurrentlyWatched: Boolean,
    ) {
        val watchedItem = meta.toEpisodeWatchedItem(episode)
        if (isCurrentlyWatched) {
            watchedRepository.unmarkWatched(watchedItem)
            watchProgressRepository.clearProgress(
                videoId = meta.episodePlaybackId(episode),
                parentMetaId = meta.id,
            )
        } else {
            watchedRepository.markWatched(watchedItem)
            watchProgressRepository.clearProgress(
                videoId = meta.episodePlaybackId(episode),
                parentMetaId = meta.id,
            )
        }
        reconcileSeriesWatchedState(meta)
    }

    fun togglePreviousEpisodesWatched(
        meta: MetaDetails,
        episodes: Collection<MetaVideo>,
        areCurrentlyWatched: Boolean,
    ) {
        toggleEpisodesWatched(
            meta = meta,
            episodes = episodes,
            areCurrentlyWatched = areCurrentlyWatched,
        )
    }

    fun toggleSeasonWatched(
        meta: MetaDetails,
        episodes: Collection<MetaVideo>,
        areCurrentlyWatched: Boolean,
    ) {
        toggleEpisodesWatched(
            meta = meta,
            episodes = episodes,
            areCurrentlyWatched = areCurrentlyWatched,
        )
    }

    fun reconcileSeriesWatchedState(
        meta: MetaDetails,
        todayIsoDate: String = CurrentDateProvider.todayIsoDate(),
    ) {
        if (!meta.type.isEpisodicType()) return

        watchedRepository.reconcileSeriesWatchedState(
            meta = meta,
            todayIsoDate = todayIsoDate,
            isEpisodeCompleted = { episode ->
                watchProgressRepository.progressForVideo(
                    videoId = meta.episodePlaybackId(episode),
                    parentMetaId = meta.id,
                    seasonNumber = episode.season,
                    episodeNumber = episode.episode,
                )?.isCompleted == true
            },
        )
    }

    fun onProgressEntryUpdated(entry: WatchProgressEntry, syncRemote: Boolean = true) {
        if (!entry.isCompleted) return

        val watchedItem = WatchedItem(
            id = entry.parentMetaId,
            type = entry.parentMetaType,
            name = entry.title,
            poster = entry.poster,
            season = entry.seasonNumber,
            episode = entry.episodeNumber,
            markedAtEpochMs = entry.lastUpdatedEpochMs,
        )
        watchedRepository.markWatchedFromPlaybackCompletion(watchedItem, syncRemote = syncRemote)

        if (!syncRemote || !entry.isEpisode) return
        actionScope.launch {
            val meta = runCatching {
                metaDetailsRepository.fetch(
                    type = entry.parentMetaType,
                    id = entry.parentMetaId,
                )
            }.getOrNull() ?: return@launch

            reconcileSeriesWatchedState(meta = meta)
        }
    }

    fun markContinueWatchingWatched(item: ContinueWatchingItem) {
        if (!item.canMarkWatched()) return
        watchedRepository.markWatched(item.toWatchedItem())
        watchProgressRepository.clearProgress(
            videoId = item.videoId,
            parentMetaId = item.parentMetaId,
        )
        if (!item.parentMetaType.isEpisodicType()) return
        actionScope.launch {
            metaDetailsRepository.fetch(type = item.parentMetaType, id = item.parentMetaId)
                ?.let { meta -> reconcileSeriesWatchedState(meta) }
        }
    }

    private fun toggleEpisodesWatched(
        meta: MetaDetails,
        episodes: Collection<MetaVideo>,
        areCurrentlyWatched: Boolean,
    ) {
        if (episodes.isEmpty()) return
        val watchedItems = episodes.map(meta::toEpisodeWatchedItem)
        if (areCurrentlyWatched) {
            watchedRepository.unmarkWatched(watchedItems)
            watchProgressRepository.clearProgress(
                videoIds = episodes.map(meta::episodePlaybackId),
                parentMetaId = meta.id,
            )
        } else {
            watchedRepository.markWatched(watchedItems)
            watchProgressRepository.clearProgress(
                videoIds = episodes.map(meta::episodePlaybackId),
                parentMetaId = meta.id,
            )
        }
        reconcileSeriesWatchedState(meta)
    }
}

/** Cloud files have no catalog entry to track, and unreleased episodes cannot be watched yet. */
fun ContinueWatchingItem.canMarkWatched(
    todayIsoDate: String = CurrentDateProvider.todayIsoDate(),
): Boolean =
    !parentMetaType.equals(CloudLibraryContentType, ignoreCase = true) &&
        (!isNextUp || isReleasedBy(todayIsoDate, released))

/** Same shape as the details screen builds, so tracker sync takes the same path. */
fun ContinueWatchingItem.toWatchedItem(markedAtEpochMs: Long = 0L): WatchedItem =
    WatchedItem(
        id = parentMetaId,
        type = parentMetaType,
        name = episodeTitle?.takeIf { it.isNotBlank() } ?: title,
        poster = episodeThumbnail ?: background ?: poster,
        season = seasonNumber,
        episode = episodeNumber,
        videoId = videoId,
        markedAtEpochMs = markedAtEpochMs,
    )

val WatchingActions: WatchingActionsWorkflow get() = com.nuvio.app.workflows.watchingActions
