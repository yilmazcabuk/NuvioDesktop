package com.nuvio.app.features.shuffle

import com.nuvio.app.features.details.MetaDetails
import com.nuvio.app.features.details.MetaVideo
import com.nuvio.app.features.details.SeriesPrimaryAction
import com.nuvio.app.features.details.playLabel
import com.nuvio.app.features.details.resumeLabel
import com.nuvio.app.features.watching.application.WatchingStateWorkflow
import com.nuvio.app.features.watchprogress.WatchProgressEntry
import com.nuvio.app.text.Messages

fun watchedShuffleEpisodes(
    watchingState: WatchingStateWorkflow,
    contentId: String,
    contentType: String,
    videos: List<MetaVideo>,
    watchedKeys: Set<String>,
): Set<Pair<Int, Int>> = videos.mapNotNull { video ->
    val season = video.season ?: return@mapNotNull null
    val episode = video.episode ?: return@mapNotNull null
    (season to episode).takeIf {
        watchingState.isEpisodeWatched(watchedKeys, contentType, contentId, video)
    }
}.toSet()

fun shuffleEpisodeProgress(
    contentId: String,
    entries: Collection<WatchProgressEntry>,
): Map<Pair<Int, Int>, WatchProgressEntry> = entries
    .filter { it.parentMetaId == contentId && it.seasonNumber != null && it.episodeNumber != null }
    .groupBy { it.seasonNumber!! to it.episodeNumber!! }
    .mapValues { (_, progress) -> progress.maxBy { it.lastUpdatedEpochMs } }

fun MetaDetails.shufflePrimaryAction(
    episodeShuffleRepository: EpisodeShuffleRepositoryWorkflow,
    messages: Messages,
    watchingState: WatchingStateWorkflow,
    profileId: Int,
    settings: EpisodeShuffleSettings,
    entries: List<WatchProgressEntry>,
    watchedKeys: Set<String>,
    visit: Long,
    shuffle: EpisodeShuffle = episodeShuffleRepository.shuffle,
    surface: ShuffleSurface = ShuffleSurface.DETAIL,
): SeriesPrimaryAction? {
    val resume = entries.filter {
        it.parentMetaId == id && it.seasonNumber != null && it.episodeNumber != null &&
            it.videoId.isNotBlank() && !it.isEffectivelyCompleted &&
            (it.lastPositionMs > 0 || it.progressFraction > 0)
    }.maxByOrNull { it.lastUpdatedEpochMs }
    if (resume != null) return SeriesPrimaryAction(
        label = resume.resumeLabel(messages), videoId = resume.videoId,
        seasonNumber = resume.seasonNumber, episodeNumber = resume.episodeNumber,
        episodeTitle = resume.episodeTitle, episodeThumbnail = resume.episodeThumbnail,
        resumePositionMs = resume.lastPositionMs,
    )
    val selected = shuffle.select(
        profileId, id, videos, settings.includeWatched,
        watchedShuffleEpisodes(watchingState, id, type, videos, watchedKeys), shuffleEpisodeProgress(id, entries),
        surface, visit = visit,
    ) ?: return null
    return SeriesPrimaryAction(
        label = selected.playLabel(messages), videoId = selected.id,
        seasonNumber = selected.season, episodeNumber = selected.episode,
        episodeTitle = selected.title, episodeThumbnail = selected.thumbnail,
        resumePositionMs = null,
    )
}
