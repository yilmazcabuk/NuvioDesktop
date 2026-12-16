package com.nuvio.app.features.trakt

import com.nuvio.app.features.library.LibraryItem
import com.nuvio.app.features.library.LibrarySection
import com.nuvio.app.features.tracking.TrackingLibraryProvider
import com.nuvio.app.features.tracking.TrackingLibrarySnapshot
import com.nuvio.app.features.tracking.TrackingLibraryTab
import com.nuvio.app.features.tracking.TrackingLibraryTabKind
import com.nuvio.app.features.tracking.TrackingMembershipResolution
import com.nuvio.app.features.tracking.TrackingProviderId
import com.nuvio.app.features.tracking.TrackingRefreshIntent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TraktTrackingLibraryProviderWorkflow(
    traktLibraryRepositoryRef: Lazy<TraktLibraryRepositoryWorkflow>,
) : TrackingLibraryProvider {
    private val traktLibraryRepository by traktLibraryRepositoryRef

    override val providerId: TrackingProviderId = TrackingProviderId.TRAKT
    override val changes: Flow<Unit> = traktLibraryRepository.uiState.map { Unit }
    override val connectionRefreshIntent: TrackingRefreshIntent = TrackingRefreshIntent.INVALIDATED

    override fun ensureLoaded() = traktLibraryRepository.ensureLoaded()

    override fun prepare() = traktLibraryRepository.preloadListTabsAsync()

    override fun onProfileChanged() = traktLibraryRepository.onProfileChanged()

    override fun clearLocalState() = traktLibraryRepository.clearLocalState()

    override suspend fun refresh(intent: TrackingRefreshIntent) = when (intent) {
        TrackingRefreshIntent.AUTOMATIC -> traktLibraryRepository.ensureFresh()
        TrackingRefreshIntent.USER_INITIATED,
        TrackingRefreshIntent.INVALIDATED,
        -> traktLibraryRepository.refreshNow()
    }

    override fun snapshot(): TrackingLibrarySnapshot {
        val state = traktLibraryRepository.uiState.value
        return TrackingLibrarySnapshot(
            items = state.allItems,
            sections = state.listTabs.mapNotNull { tab ->
                state.entriesByList[tab.key]
                    .orEmpty()
                    .takeIf(List<LibraryItem>::isNotEmpty)
                    ?.let { items ->
                        LibrarySection(
                            type = tab.key,
                            displayTitle = tab.title,
                            items = items,
                        )
                    }
            },
            tabs = state.listTabs.map(TraktListTab::toTrackingLibraryTab),
            hasLoaded = state.hasLoaded,
            isLoading = state.isLoading,
            errorMessage = state.errorMessage,
        )
    }

    override fun contains(contentId: String, contentType: String?): Boolean {
        if (contentType != null) return traktLibraryRepository.isInAnyList(contentId, contentType)
        val item = find(contentId) ?: return false
        return traktLibraryRepository.isInAnyList(item.id, item.type)
    }

    override fun find(contentId: String): LibraryItem? =
        traktLibraryRepository.uiState.value.allItems.firstOrNull { item -> item.id == contentId }

    override suspend fun membership(item: LibraryItem): Map<String, Boolean> =
        traktLibraryRepository.getMembershipSnapshot(item).listMembership

    override fun toggledDefaultMembership(
        currentMembership: Map<String, Boolean>,
    ): Map<String, Boolean> {
        val watchlistKey = snapshot().tabs
            .firstOrNull { tab -> tab.kind == TrackingLibraryTabKind.WATCHLIST }
            ?.key
            ?: return currentMembership
        return toggledTraktWatchlistMembership(currentMembership, watchlistKey)
    }

    override suspend fun applyMembership(
        profileId: Int,
        item: LibraryItem,
        desiredMembership: Map<String, Boolean>,
        destructiveRemovalConfirmed: Boolean,
    ): TrackingMembershipResolution? {
        traktLibraryRepository.applyMembershipChanges(
            item = item,
            changes = TraktMembershipChanges(desiredMembership = desiredMembership),
        )
        return null
    }
}

fun toggledTraktWatchlistMembership(
    currentMembership: Map<String, Boolean>,
    watchlistKey: String,
): Map<String, Boolean> = currentMembership.toMutableMap().apply {
    this[watchlistKey] = currentMembership[watchlistKey] != true
}

private fun TraktListTab.toTrackingLibraryTab(): TrackingLibraryTab =
    TrackingLibraryTab(
        key = key,
        title = title,
        providerId = TrackingProviderId.TRAKT,
        kind = when (type) {
            TraktListType.WATCHLIST -> TrackingLibraryTabKind.WATCHLIST
            TraktListType.PERSONAL -> TrackingLibraryTabKind.PERSONAL
        },
    )
