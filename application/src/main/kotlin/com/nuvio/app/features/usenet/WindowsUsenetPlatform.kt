package com.nuvio.app.features.usenet

import com.nuvio.app.features.streams.AddonStreamGroup
import com.nuvio.app.features.streams.StreamItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow

object UsenetPlatform {
    private val unchanged = MutableStateFlow(0).asStateFlow()

    val isSupported: Boolean = false
    val providerToolsSupported: Boolean = false

    fun loadSources(profileId: Int): UsenetSourceConfiguration = UsenetSourceConfiguration()

    fun saveSources(profileId: Int, value: UsenetSourceConfiguration) {
        throw UnsupportedOperationException("Usenet is not available on this device")
    }

    fun removeProfile(profileId: Int) = Unit

    fun clearAll() = Unit

    fun loadEngineSettings(): UsenetConfiguration = UsenetConfiguration()

    fun saveEngineSettings(value: UsenetConfiguration) = Unit

    suspend fun testProvider(provider: UsenetProvider, allowPrivateNetwork: Boolean): UsenetProviderTestResult =
        UsenetProviderTestResult.UNREACHABLE

    suspend fun testIndexer(indexer: UsenetIndexer): Boolean = false

    suspend fun tuneProvider(
        provider: UsenetProvider,
        allowPrivateNetwork: Boolean,
        pipeline: Int,
        onProgress: (TuneProgress) -> Unit,
    ): TuneOutcome = TuneOutcome.Failed(TuneFailure.CONNECT, UsenetProviderTestResult.UNREACHABLE)

    val indexerStatusChanges: StateFlow<Int> = unchanged

    fun indexerStatus(indexer: UsenetIndexer): UsenetIndexerStatus = UsenetIndexerStatus()

    fun search(
        config: UsenetSourceConfiguration,
        type: String,
        videoId: String,
        season: Int?,
        episode: Int?,
        groupName: String,
        contentId: String?,
    ): Flow<UsenetSearchUpdate> = emptyFlow()

    val outcomeChanges: StateFlow<Int> = unchanged

    fun arrangeOutcomes(groups: List<AddonStreamGroup>, availableFirst: Boolean): List<AddonStreamGroup> = groups

    suspend fun prepare(stream: StreamItem, season: Int?, episode: Int?, profileId: Int): StreamItem =
        throw UsenetPlaybackException("Usenet is not available on this device")

    fun release(url: String?) = Unit

    fun markStartup(url: String, name: String) = Unit

    fun markStartupValue(url: String, name: String, value: Long) = Unit

    val lastStartupReport: StateFlow<String> = MutableStateFlow("").asStateFlow()

    val statsRevision: StateFlow<Int> = MutableStateFlow(0).asStateFlow()

    fun stats(indexers: List<UsenetIndexer>, providers: List<UsenetProvider>): UsenetStatsSnapshot = UsenetStatsSnapshot()

    fun setStatsPeriod(period: StatsPeriod) = Unit

    fun setStatsContent(content: StatsContent) = Unit

    fun resetStats() = Unit

    fun restoredStream(nzbUrl: String, name: String, title: String?, size: Long?, publishedAt: Long?, series: Boolean): StreamItem? = null

    fun prefetch(owner: Any, stream: StreamItem, season: Int?, episode: Int?, profileId: Int) = Unit

    fun cancelPrefetch(owner: Any) = Unit

    fun previewRanking(profile: StreamRankingProfile, samples: List<RankingSample>, mediaType: String): RankingPreview? = null

    fun isEngineUrl(url: String?): Boolean = false

    fun onFirstFrame(url: String?) = Unit

    fun onPlaybackFailure(url: String?, failure: String?) = Unit

    fun onAppForegrounded() = Unit

    fun onAppBackgrounded() = Unit

    fun dateTime(epochMs: Long): String = clockTime(epochMs)

    fun clockTime(epochMs: Long): String = ""
}
