package com.nuvio.app.features.player

import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

private const val CHAPTER_RETRIES = 8

/**
 * Reads the chapters once per source, when it has loaded: libmpv lists them itself, ExoPlayer
 * reads them from the file (when allowed), so a rebuffer must not read them again. They always
 * feed skip intro, and reach the chapter UI only while "Show Chapters" is on, on either engine.
 */
internal suspend fun PlayerScreenRuntime.loadChaptersIfNeeded() {
    val controller = playerController ?: return
    val sourceUrl = playerControllerSourceUrl ?: return
    if (chaptersLoadedForSourceUrl == sourceUrl) return
    var loaded = PlayerChapters.normalize(controller.getChapters())
    var attempts = 0
    while (loaded.isEmpty() && attempts < CHAPTER_RETRIES) {
        delay(1_000)
        if (playerControllerSourceUrl != sourceUrl || playerController !== controller) return
        loaded = PlayerChapters.normalize(controller.getChapters())
        attempts++
    }
    if (playerControllerSourceUrl != sourceUrl || playerController !== controller) return
    if (loaded.isEmpty() && playbackSnapshot.durationMs <= 0) return
    val fallback = if (loaded.isEmpty() && !isNetworkOffline(services.networkStatusRepository)) {
        loadChaptersDb()
    } else emptyList()
    if (playerControllerSourceUrl != sourceUrl || playerController !== controller) return
    if (loaded.isEmpty()) loaded = PlayerChapters.normalize(controller.getChapters())
    chaptersLoadedForSourceUrl = sourceUrl
    chapters = loaded.ifEmpty { fallback }
    // Community timestamps are for navigation only. Never auto-skip based on another release.
    onChaptersLoaded(loaded)
}

private suspend fun PlayerScreenRuntime.loadChaptersDb(): List<PlayerChapter> {
    val meta = (metaUiState.meta ?: playerMeta)?.takeIf { it.id == parentMetaId }
    val movie = (contentType ?: parentMetaType).equals("movie", ignoreCase = true)
    if (!movie && !isSeries) return emptyList()
    return try {
        withTimeoutOrNull(10_000) {
            ChaptersDb(services.addonHttp::httpGetText).lookup(
                imdbId = resolvePlaybackImdbId(),
                title = meta?.name,
                year = meta?.releaseInfo?.let { Regex("[0-9]{4}").find(it)?.value },
                movie = movie,
                season = activeSeasonNumber,
                episode = activeEpisodeNumber,
                durationMs = playbackSnapshot.durationMs,
            )
        }.orEmpty()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        emptyList()
    }
}

internal fun PlayerScreenRuntime.openChaptersPanel() {
    if (chapters.isEmpty()) return
    showChaptersPanel = true
    showSourcesPanel = false
    showEpisodesPanel = false
    controlsVisible = false
}

internal fun PlayerScreenRuntime.selectChapter(index: Int) {
    val chapter = chapters.getOrNull(index) ?: return
    showChaptersPanel = false
    lastManualSkipSeekPositions = playbackSnapshot.positionMs to chapter.startMs
    playerController?.seekTo(chapter.startMs)
    scheduleProgressSyncAfterSeek()
    controlsVisible = true
}

/**
 * Store raw chapters for skip detection (independent of UI list) and compute intervals.
 */
private fun PlayerScreenRuntime.onChaptersLoaded(chapters: List<PlayerChapter>) {
    skipDetectionChapters = chapters
    skipChaptersComputedForDuration = 0L
    if (playerSettingsUiState.skipIntroEnabled) {
        tryComputeChapterSkipIntervals()
    }
}

private fun PlayerScreenRuntime.tryComputeChapterSkipIntervals(): Boolean {
    val chapters = skipDetectionChapters.takeIf { it.size >= 2 } ?: return false
    val durationMs = playbackSnapshot.durationMs.takeIf { it > 0L } ?: return false
    if (skipChaptersComputedForDuration == durationMs) return false
    skipChaptersComputedForDuration = durationMs
    chapterSkipIntervals = ChapterSkipIntervals.fromChapters(chapters, durationMs)
    recomputeMergedSkipIntervals()
    return true
}

/**
 * Called from the playback tick. Retries once duration is known, then stops.
 */
internal fun PlayerScreenRuntime.recomputeChapterSkipIntervalsIfNeeded() {
    if (!playerSettingsUiState.skipIntroEnabled) return
    if (skipChaptersComputedForDuration > 0L) return
    tryComputeChapterSkipIntervals()
}

internal fun PlayerScreenRuntime.clearChapterSkipState() {
    skipDetectionChapters = emptyList()
    chapterSkipIntervals = emptyList()
    skipChaptersComputedForDuration = 0L
}

/** Recompute the merged skipIntervals from chapters (priority) + API (gap-fill). */
internal fun PlayerScreenRuntime.recomputeMergedSkipIntervals() {
    val isMovie = (contentType ?: parentMetaType).equals("movie", ignoreCase = true)
    skipIntervals = mergeSkipIntervals(apiSkipIntervals, chapterSkipIntervals, isMovie = isMovie)
}
