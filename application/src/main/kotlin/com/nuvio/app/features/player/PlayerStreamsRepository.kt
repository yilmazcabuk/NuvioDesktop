package com.nuvio.app.features.player

import co.touchlab.kermit.Logger
import com.nuvio.app.core.build.AppFeaturePolicy
import com.nuvio.app.features.addons.AddonRepositoryWorkflow
import com.nuvio.app.features.addons.enabledAddons
import com.nuvio.app.features.debrid.DebridSettingsRepositoryWorkflow
import com.nuvio.app.features.debrid.DebridStreamPresentation
import com.nuvio.app.features.debrid.DirectDebridStreamPreparerWorkflow
import com.nuvio.app.features.debrid.LocalDebridAvailabilityServiceWorkflow
import com.nuvio.app.features.details.MetaDetailsRepositoryWorkflow
import com.nuvio.app.features.plugins.PluginRepositoryWorkflow
import com.nuvio.app.features.plugins.PluginsUiState
import com.nuvio.app.features.profiles.ProfileRepositoryWorkflow
import com.nuvio.app.features.servers.ServerStreamsWorkflow
import com.nuvio.app.features.streams.AddonStreamGroup
import com.nuvio.app.features.streams.DeferredStreamBadges
import com.nuvio.app.features.streams.InstalledStreamAddonTarget
import com.nuvio.app.features.streams.StreamAutoPlaySelectorWorkflow
import com.nuvio.app.features.streams.StreamBadgePresentation
import com.nuvio.app.features.streams.StreamBadgeSettingsRepositoryWorkflow
import com.nuvio.app.features.streams.StreamLoadCompletion
import com.nuvio.app.features.streams.StreamSearchSessions
import com.nuvio.app.features.streams.StreamSearchTargets
import com.nuvio.app.features.streams.StreamsUiState
import com.nuvio.app.features.streams.sortedForGroupedDisplay
import com.nuvio.app.features.streams.streamAddonInstanceId
import com.nuvio.app.features.streams.supportsStream
import com.nuvio.app.features.streams.toEmptyStateReason
import com.nuvio.app.features.streams.toPluginProviderGroups
import com.nuvio.app.features.streams.withoutPendingGroups
import com.nuvio.app.features.usenet.BuiltInUsenetOrder
import com.nuvio.app.features.usenet.UsenetPlaybackWorkflow
import com.nuvio.app.features.usenet.UsenetRepositoryWorkflow
import com.nuvio.app.features.usenet.UsenetStreamSource
import com.nuvio.app.text.Messages
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Dedicated stream fetcher for use inside the player (sources & episodes panels).
 * Uses its own state so it doesn't interfere with the main [StreamsRepository].
 */
class PlayerStreamsRepositoryWorkflow(
    private val streamBadgePresentationRef: Lazy<StreamBadgePresentation>,
    private val localDebridAvailabilityServiceRef: Lazy<LocalDebridAvailabilityServiceWorkflow>,
    private val messages: Messages,
    private val streamSearchSessionsRef: Lazy<StreamSearchSessions>,
    addonRepositoryRef: Lazy<AddonRepositoryWorkflow>,
    debridSettingsRepositoryRef: Lazy<DebridSettingsRepositoryWorkflow>,
    directDebridStreamPreparerRef: Lazy<DirectDebridStreamPreparerWorkflow>,
    metaDetailsRepositoryRef: Lazy<MetaDetailsRepositoryWorkflow>,
    playerSettingsRepositoryRef: Lazy<PlayerSettingsRepositoryWorkflow>,
    pluginRepositoryRef: Lazy<PluginRepositoryWorkflow>,
    profileRepositoryRef: Lazy<ProfileRepositoryWorkflow>,
    serverStreamsRef: Lazy<ServerStreamsWorkflow>,
    streamAutoPlaySelectorRef: Lazy<StreamAutoPlaySelectorWorkflow>,
    streamBadgeSettingsRepositoryRef: Lazy<StreamBadgeSettingsRepositoryWorkflow>,
    usenetPlaybackRef: Lazy<UsenetPlaybackWorkflow>,
    usenetRepositoryRef: Lazy<UsenetRepositoryWorkflow>,
) {
    private val addonRepository by addonRepositoryRef
    private val debridSettingsRepository by debridSettingsRepositoryRef
    private val directDebridStreamPreparer by directDebridStreamPreparerRef
    private val metaDetailsRepository by metaDetailsRepositoryRef
    private val playerSettingsRepository by playerSettingsRepositoryRef
    private val pluginRepository by pluginRepositoryRef
    private val profileRepository by profileRepositoryRef
    private val serverStreams by serverStreamsRef
    private val streamAutoPlaySelector by streamAutoPlaySelectorRef
    private val streamBadgeSettingsRepository by streamBadgeSettingsRepositoryRef
    private val usenetPlayback by usenetPlaybackRef
    private val usenetRepository by usenetRepositoryRef

    private val log = Logger.withTag("PlayerStreamsRepo")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // source panel
    private val _sourceState = MutableStateFlow(StreamsUiState())
    val sourceState: StateFlow<StreamsUiState> = _sourceState.asStateFlow()
    private var sourceJob: Job? = null
    private var sourceRequestKey: String? = null
    private var sourceBadges: DeferredStreamBadges? = null

    // episode streams panel
    private val _episodeStreamsState = MutableStateFlow(StreamsUiState())
    val episodeStreamsState: StateFlow<StreamsUiState> = _episodeStreamsState.asStateFlow()
    private var episodeStreamsJob: Job? = null
    private var episodeStreamsRequestKey: String? = null
    private var episodeStreamsBadges: DeferredStreamBadges? = null

    init {
        // A release that just failed for good, or played, is relabelled and moved in both panels.
        scope.launch {
            usenetPlayback.outcomeChanges.drop(1).collect {
                for (state in listOf(_sourceState, _episodeStreamsState)) {
                    state.update { current ->
                        val groups = usenetPlayback.arrangeOutcomes(current.groups)
                        if (groups === current.groups) current else current.copy(groups = groups)
                    }
                }
            }
        }
    }

    /** [parentMetaId] is the title's own id, which built-in Usenet maps an anime catalog's episode by. */
    fun loadSources(
        type: String,
        videoId: String,
        season: Int? = null,
        episode: Int? = null,
        forceRefresh: Boolean = false,
        parentMetaId: String? = null,
    ) {
        fetchStreams(
            panelName = "sources",
            type = type,
            videoId = videoId,
            season = season,
            episode = episode,
            forceRefresh = forceRefresh,
            parentMetaId = parentMetaId,
            stateFlow = _sourceState,
            requestKeyHolder = { sourceRequestKey },
            setRequestKey = { sourceRequestKey = it },
            jobHolder = { sourceJob },
            setJob = { sourceJob = it },
            badgesHolder = { sourceBadges },
            setBadges = { sourceBadges = it },
        )
    }

    fun loadEpisodeStreams(
        type: String,
        videoId: String,
        season: Int? = null,
        episode: Int? = null,
        forceRefresh: Boolean = false,
        parentMetaId: String? = null,
    ) {
        fetchStreams(
            panelName = "episodeStreams",
            type = type,
            videoId = videoId,
            season = season,
            episode = episode,
            forceRefresh = forceRefresh,
            parentMetaId = parentMetaId,
            stateFlow = _episodeStreamsState,
            requestKeyHolder = { episodeStreamsRequestKey },
            setRequestKey = { episodeStreamsRequestKey = it },
            jobHolder = { episodeStreamsJob },
            setJob = { episodeStreamsJob = it },
            badgesHolder = { episodeStreamsBadges },
            setBadges = { episodeStreamsBadges = it },
        )
    }

    fun stopSourcesLoading() {
        pluginRepository.setLocalPluginSearchPaused(true)
        cancelSourceJob()
        sourceBadges?.pause()
    }

    fun pauseSearchForPlayback() {
        pluginRepository.setLocalPluginSearchPaused(true)
        cancelSourceJob()
        cancelEpisodeStreamsJob()
        // Badges don't compete with playback; opening a panel again carries on with them.
        sourceBadges?.pause()
        episodeStreamsBadges?.pause()
    }

    private fun cancelSourceJob() {
        val job = sourceJob ?: return
        job.cancel()
        sourceJob = null
        sourceRequestKey = null
        _sourceState.update { current ->
            current.copy(
                isAnyLoading = false,
                groups = current.groups.map { group ->
                    if (group.isLoading) group.copy(isLoading = false) else group
                },
            )
        }
    }

    private fun cancelEpisodeStreamsJob() {
        val job = episodeStreamsJob ?: return
        job.cancel()
        episodeStreamsJob = null
        // Keep requestKey and loaded results intact so that a preloaded next
        // episode cache hit is not discarded when the current episode starts
        // playback (pauseSearchForPlayback). Only clear if still loading.
        val current = _episodeStreamsState.value
        if (current.isAnyLoading) {
            episodeStreamsRequestKey = null
            _episodeStreamsState.update {
                it.copy(
                    isAnyLoading = false,
                    groups = it.groups.map { group ->
                        if (group.isLoading) group.copy(isLoading = false) else group
                    },
                )
            }
        }
    }

    fun selectSourceFilter(addonId: String?) {
        _sourceState.update { it.copy(selectedFilter = addonId) }
    }

    fun selectEpisodeStreamsFilter(addonId: String?) {
        _episodeStreamsState.update { it.copy(selectedFilter = addonId) }
    }

    fun clearEpisodeStreams() {
        pluginRepository.setLocalPluginSearchPaused(true)
        episodeStreamsJob?.cancel()
        episodeStreamsBadges?.cancel()
        episodeStreamsBadges = null
        episodeStreamsRequestKey = null
        _episodeStreamsState.value = StreamsUiState()
    }

    fun clearAll() {
        pluginRepository.setLocalPluginSearchPaused(true)
        sourceJob?.cancel()
        sourceBadges?.cancel()
        sourceBadges = null
        sourceRequestKey = null
        _sourceState.value = StreamsUiState()
        clearEpisodeStreams()
    }

    private fun fetchStreams(
        panelName: String,
        type: String,
        videoId: String,
        season: Int?,
        episode: Int?,
        forceRefresh: Boolean,
        parentMetaId: String?,
        stateFlow: MutableStateFlow<StreamsUiState>,
        requestKeyHolder: () -> String?,
        setRequestKey: (String?) -> Unit,
        jobHolder: () -> Job?,
        setJob: (Job) -> Unit,
        badgesHolder: () -> DeferredStreamBadges?,
        setBadges: (DeferredStreamBadges?) -> Unit,
    ) {
        val pluginUiState = if (AppFeaturePolicy.pluginsEnabled) {
            pluginRepository.initialize()
            pluginRepository.uiState.value
        } else {
            PluginsUiState(pluginsEnabled = false)
        }
        val requestKey = "$type::$videoId::$season::$episode::pluginsGrouped=${pluginUiState.groupStreamsByRepository}"
        pluginRepository.setLocalPluginSearchPaused(false)
        val current = stateFlow.value
        val cachedKey = requestKeyHolder()
        if (
            !forceRefresh &&
            cachedKey == requestKey &&
            (current.groups.isNotEmpty() || current.emptyStateReason != null || current.isAnyLoading)
        ) {
            log.d { "skip $panelName request=$requestKey reason=already-active ${current.streamDiagnostics()}" }
            badgesHolder()?.resume()
            return
        }

        log.d { "start $panelName request=$requestKey force=$forceRefresh previous=${current.streamDiagnostics()}" }
        setRequestKey(requestKey)
        jobHolder()?.cancel()
        badgesHolder()?.cancel()
        setBadges(null)
        stateFlow.value = StreamsUiState()

        val streamBadgeRules = streamBadgeSettingsRepository.snapshot()
        val embeddedStreams = metaDetailsRepository.findEmbeddedStreams(videoId)
        if (embeddedStreams.isNotEmpty()) {
            log.d { "using embedded $panelName request=$requestKey streams=${embeddedStreams.size}" }
            val group = AddonStreamGroup(
                addonName = embeddedStreams.first().addonName,
                addonId = "embedded",
                streams = embeddedStreams,
                isLoading = false,
            )
            val presentedGroup = streamBadgePresentationRef.value.apply(
                groups = listOf(group),
                rules = streamBadgeRules,
            ).firstOrNull() ?: group
            stateFlow.value = StreamsUiState(
                groups = listOf(presentedGroup),
                activeAddonIds = setOf("embedded"),
                isAnyLoading = false,
            )
            log.d { "finish $panelName request=$requestKey reason=embedded ${stateFlow.value.streamDiagnostics()}" }
            return
        }

        val isNativeServerRequest = serverStreams.isNativeRequest(videoId)
        val serverSources = serverStreams.sources(type, videoId, season, episode, forceRefresh)
        val preferredGroupIds = serverSources.filter { it.preferred }.mapTo(mutableSetOf()) { it.addonId }
        val installedAddons = if (isNativeServerRequest) emptyList() else addonRepository.uiState.value.addons.enabledAddons()
        playerSettingsRepository.ensureLoaded()
        val playerSettings = playerSettingsRepository.uiState.value
        val debridSettings = debridSettingsRepository.snapshot()
        val pluginScrapers = if (AppFeaturePolicy.pluginsEnabled && !isNativeServerRequest) {
            pluginRepository.getEnabledScrapersForType(type)
        } else {
            emptyList()
        }
        val pluginProviderGroups = pluginScrapers.toPluginProviderGroups(
            messages,
            repositories = pluginUiState.repositories,
            groupByRepository = pluginUiState.groupStreamsByRepository,
        )
        // The same targets as the stream screen, so both share one search.
        val usenetSource = if (isNativeServerRequest) null else UsenetStreamSource.create(usenetRepository, type, videoId, season, episode, parentMetaId)

        if (installedAddons.isEmpty() && pluginProviderGroups.isEmpty() && serverSources.isEmpty() && usenetSource == null) {
            stateFlow.value = StreamsUiState(
                isAnyLoading = false,
                emptyStateReason = com.nuvio.app.features.streams.StreamsEmptyStateReason.NoAddonsInstalled,
            )
            log.d { "finish $panelName request=$requestKey reason=no-addons ${stateFlow.value.streamDiagnostics()}" }
            return
        }

        val streamAddons = installedAddons
            .mapNotNull { addon ->
                val manifest = addon.manifest ?: return@mapNotNull null
                if (!manifest.supportsStream(type, videoId)) return@mapNotNull null

                InstalledStreamAddonTarget(
                    addonName = addon.displayTitle(messages).ifBlank { manifest.name },
                    addonId = addon.streamAddonInstanceId(manifest.id),
                    manifest = manifest,
                    manifestUrl = addon.manifestUrl,
                )
            }

        if (streamAddons.isEmpty() && pluginProviderGroups.isEmpty() && serverSources.isEmpty() && usenetSource == null) {
            stateFlow.value = StreamsUiState(
                isAnyLoading = false,
                emptyStateReason = com.nuvio.app.features.streams.StreamsEmptyStateReason.NoCompatibleAddons,
            )
            log.d {
                "finish $panelName request=$requestKey reason=no-compatible-addons " +
                    "installed=${installedAddons.size} ${stateFlow.value.streamDiagnostics()}"
            }
            return
        }

        val searchTargets = StreamSearchTargets(
            lazy { localDebridAvailabilityServiceRef.value },
            type = type,
            videoId = videoId,
            season = season,
            episode = episode,
            streamAddons = streamAddons,
            serverSources = serverSources,
            pluginProviderGroups = pluginProviderGroups,
            usenetSource = usenetSource,
        )
        val installedAddonOrder = BuiltInUsenetOrder.sourceOrder(
            addonNames = streamAddons.map { it.addonName },
            addonUrls = streamAddons.map { it.manifestUrl },
            usenetName = usenetSource?.addonName,
            addonsAbove = usenetRepository.sources().addonsAbove,
        )
        log.d {
            "targets $panelName request=$requestKey installed=${installedAddons.size} " +
                "compatible=${streamAddons.size} plugins=${pluginProviderGroups.size}"
        }
        val initialGroups = streamAutoPlaySelector.orderAddonStreams(streamAddons.map { addon ->
            AddonStreamGroup(
                addonName = addon.addonName,
                addonId = addon.addonId,
                streams = emptyList(),
                isLoading = true,
            )
        } + pluginProviderGroups.map { providerGroup ->
            AddonStreamGroup(
                addonName = providerGroup.addonName,
                addonId = providerGroup.addonId,
                streams = emptyList(),
                isLoading = true,
            )
        } + serverSources.map { it.loadingGroup() } + listOfNotNull(usenetSource?.loadingGroup()),
            installedAddonOrder, preferredGroupIds)
        val isInitiallyLoading = initialGroups.any { it.isLoading }
        stateFlow.value = StreamsUiState(
            groups = initialGroups,
            activeAddonIds = initialGroups.map { it.addonId }.toSet(),
            isAnyLoading = isInitiallyLoading,
        )
        log.d { "state $panelName request=$requestKey stage=initial ${stateFlow.value.streamDiagnostics()}" }

        val badges = DeferredStreamBadges(lazy { streamBadgePresentationRef.value }, scope, streamBadgeRules) { matched ->
            stateFlow.update { current ->
                val groups = streamBadgePresentationRef.value.merge(current.groups, matched)
                if (groups === current.groups) current else current.copy(groups = groups)
            }
        }
        setBadges(badges)

        val job = scope.launch {
            val installedAddonIds = streamAddons.map { it.addonId }.toSet()
            val installedAddonNames = installedAddonOrder.toSet()
            val pluginRemainingByAddonId = pluginProviderGroups
                .associate { it.addonId to it.scrapers.size }
                .toMutableMap()
            val pluginFirstErrorByAddonId = mutableMapOf<String, String>()

            fun presentStreamGroup(group: AddonStreamGroup): AddonStreamGroup {
                val arrangedGroup = usenetPlayback.arrangeOutcomes(group)
                val badgeGroup = badges.present(arrangedGroup) { stream ->
                    DebridStreamPresentation.rendersBadges(stream, debridSettings)
                }
                return DebridStreamPresentation.apply(
                    groups = listOf(badgeGroup),
                    settings = debridSettings,
                ).firstOrNull() ?: badgeGroup
            }

            fun publishStreamGroup(group: AddonStreamGroup) {
                var nextState: StreamsUiState? = null
                stateFlow.update { current ->
                    val updated = streamAutoPlaySelector.orderAddonStreams(
                        groups = current.groups.map { currentGroup ->
                            if (currentGroup.addonId == group.addonId) group else currentGroup
                        },
                        installedOrder = installedAddonOrder,
                        preferredGroupIds = preferredGroupIds,
                    )
                    val anyLoading = updated.any { it.isLoading }
                    current.copy(
                        groups = updated,
                        isAnyLoading = anyLoading,
                        emptyStateReason = updated.toEmptyStateReason(anyLoading),
                    ).also { nextState = it }
                }
                nextState?.let { state ->
                    log.d {
                        "state $panelName request=$requestKey stage=publish addon=${group.addonName} " +
                            "streams=${group.streams.size} loading=${group.isLoading} " +
                            "error=${!group.error.isNullOrBlank()} ${state.streamDiagnostics()}"
                    }
                }
            }

            streamSearchSessionsRef.value.search(
                profileId = profileRepository.activeProfileId,
                targets = searchTargets,
                forceRefresh = forceRefresh,
            ).collect { completion ->
                when (completion) {
                    is StreamLoadCompletion.Addon -> {
                        publishStreamGroup(presentStreamGroup(completion.group))
                    }

                    is StreamLoadCompletion.PluginScraper -> {
                        val remaining = (pluginRemainingByAddonId[completion.addonId] ?: 1) - 1
                        pluginRemainingByAddonId[completion.addonId] = remaining.coerceAtLeast(0)
                        if (!completion.error.isNullOrBlank() && pluginFirstErrorByAddonId[completion.addonId].isNullOrBlank()) {
                            pluginFirstErrorByAddonId[completion.addonId] = completion.error
                        }

                        stateFlow.update { current ->
                            val updated = streamAutoPlaySelector.orderAddonStreams(
                                groups = current.groups.map { group ->
                                    if (group.addonId != completion.addonId) {
                                        group
                                    } else {
                                        val mergedStreams = if (completion.streams.isEmpty()) {
                                            group.streams
                                        } else {
                                            (group.streams + completion.streams).sortedForGroupedDisplay()
                                        }
                                        val stillLoading = remaining > 0
                                        val finalError = if (mergedStreams.isEmpty() && !stillLoading) {
                                            pluginFirstErrorByAddonId[completion.addonId]
                                        } else {
                                            null
                                        }
                                        presentStreamGroup(
                                            group.copy(
                                                streams = mergedStreams,
                                                isLoading = stillLoading,
                                                error = finalError,
                                            ),
                                        )
                                    }
                                },
                                installedOrder = installedAddonOrder,
                                preferredGroupIds = preferredGroupIds,
                            )
                            val anyLoading = updated.any { it.isLoading }
                            current.copy(
                                groups = updated,
                                isAnyLoading = anyLoading,
                                emptyStateReason = updated.toEmptyStateReason(anyLoading),
                            )
                        }
                    }
                }
            }

            // A search dropped before it finished leaves its remaining sources without a result.
            stateFlow.update { it.withoutPendingGroups() }

            launch {
                directDebridStreamPreparer.prepare(
                    streams = stateFlow.value.groups
                        .filter { it.addonId in installedAddonIds }
                        .flatMap { it.streams },
                    season = season,
                    episode = episode,
                    playerSettings = playerSettings,
                    installedAddonNames = installedAddonNames,
                ) { original, prepared ->
                    stateFlow.update { current ->
                        current.copy(
                            groups = directDebridStreamPreparer.replacePreparedStream(
                                groups = current.groups,
                                original = original,
                                prepared = prepared,
                                eligibleGroupIds = installedAddonIds,
                            ),
                        )
                    }
                }
            }
        }
        setJob(job)
    }
}

private fun StreamsUiState.streamDiagnostics(): String {
    val streamCount = groups.sumOf { it.streams.size }
    val loadingCount = groups.count { it.isLoading }
    val errorCount = groups.count { !it.error.isNullOrBlank() }
    val sampleGroups = groups.take(4).joinToString(prefix = "[", postfix = "]") { group ->
        buildString {
            append(group.addonName)
            append(':')
            append(group.streams.size)
            if (group.isLoading) append(":loading")
            if (!group.error.isNullOrBlank()) append(":error")
        }
    }
    val suffix = if (groups.size > 4) "+${groups.size - 4}" else ""
    return "groups=${groups.size} streams=$streamCount isAnyLoading=$isAnyLoading " +
        "loadingGroups=$loadingCount errorGroups=$errorCount empty=${emptyStateReason ?: "none"} " +
        "sample=$sampleGroups$suffix"
}

private fun com.nuvio.app.features.addons.ManagedAddon.streamAddonInstanceId(manifestId: String): String =
    "addon:$manifestId:$manifestUrl"
