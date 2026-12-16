package com.nuvio.app.features.catalog

import com.nuvio.app.features.library.LibraryProviderOrders
import com.nuvio.app.features.library.LibrarySortOption
import com.nuvio.app.features.library.LibraryUiState
import com.nuvio.app.features.library.librarySorter
import com.nuvio.app.features.library.observeLibraryProviderOrders
import com.nuvio.app.features.library.sortLibraryItems
import com.nuvio.app.features.library.toMetaPreview
import com.nuvio.app.features.profiles.ProfileRepositoryWorkflow
import com.nuvio.app.features.tracking.TrackingProviders
import com.nuvio.app.text.MessageKey
import com.nuvio.app.text.Messages
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

fun Flow<LibraryUiState>.libraryCatalogStates(
    messages: Messages,
    target: CatalogTarget.Library,
    providerOrders: Flow<LibraryProviderOrders>? = null,
): Flow<CatalogUiState> = if (providerOrders == null) {
    map { it.libraryCatalogState(messages, target, LibraryProviderOrders()) }
} else {
    combine(providerOrders) { libraryState, orders -> libraryState.libraryCatalogState(messages, target, orders) }
}.distinctUntilChanged()

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
fun Flow<LibraryUiState>.libraryCatalogOrders(
    profileRepository: ProfileRepositoryWorkflow,
    trackingProviders: TrackingProviders,
    target: CatalogTarget.Library,
): Flow<LibraryProviderOrders> =
    combine(profileRepository.state) { library, profile ->
        library.sourceMode to (profile.activeProfile?.profileIndex ?: profileRepository.activeProfileId)
    }.distinctUntilChanged().flatMapLatest { (source, _) ->
        observeLibraryProviderOrders(source.librarySorter(trackingProviders), listOf(target.sectionType), target.sortOption)
    }

private suspend fun LibraryUiState.libraryCatalogState(
    messages: Messages,
    target: CatalogTarget.Library,
    orders: LibraryProviderOrders,
): CatalogUiState {
    val items = sections.firstOrNull { it.type == target.sectionType }?.items.orEmpty()
    return CatalogUiState(
        items = sortLibraryItems(
            items = items,
            selected = if (orders.failed) LibrarySortOption.DEFAULT else target.sortOption,
            sourceMode = sourceMode,
            listKey = target.sectionType,
            providerOrder = orders.ranks[target.sectionType],
        ).map { it.toMetaPreview() }.let(::dedupeCatalogItems),
        isLoading = isLoading,
        errorMessage = if (orders.failed) messages.resolve(MessageKey.library_error_sort_failed) else errorMessage,
    )
}
