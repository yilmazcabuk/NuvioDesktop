package com.nuvio.app.features.tracking

import com.nuvio.app.features.library.LibrarySourceMode
import com.nuvio.app.features.simkl.SimklAnimeIdPreference
import com.nuvio.app.features.trakt.MoreLikeThisSourcePreference
import com.nuvio.app.features.trakt.TraktSettingsRepositoryWorkflow
import com.nuvio.app.features.trakt.TraktSettingsUiState
import kotlinx.coroutines.flow.StateFlow

/**
 * Provider-neutral entry point for tracking source preferences.
 *
 * The serialized profile payload intentionally stays in the existing Trakt settings store so
 * current installations keep their choices. New application code should depend on this facade;
 * the persistence implementation can then be migrated without leaking a provider name again.
 */
typealias TrackingSettingsUiState = TraktSettingsUiState

class TrackingSettingsRepositoryWorkflow(
    traktSettingsRepositoryRef: Lazy<TraktSettingsRepositoryWorkflow>,
) {
    private val traktSettingsRepository by traktSettingsRepositoryRef

    val uiState: StateFlow<TrackingSettingsUiState>
        get() = traktSettingsRepository.uiState

    fun ensureLoaded() = traktSettingsRepository.ensureLoaded()

    fun onProfileChanged() = traktSettingsRepository.onProfileChanged()

    fun clearLocalState() = traktSettingsRepository.clearLocalState()

    fun setLibrarySourceMode(source: LibrarySourceMode) =
        traktSettingsRepository.setLibrarySourceMode(source)

    fun setWatchProgressSource(source: WatchProgressSource, profileId: Int) =
        traktSettingsRepository.setWatchProgressSource(source, profileId)

    fun setContinueWatchingDaysCap(days: Int) =
        traktSettingsRepository.setContinueWatchingDaysCap(days)

    fun setMoreLikeThisSource(source: MoreLikeThisSourcePreference) =
        traktSettingsRepository.setMoreLikeThisSource(source)

    fun setSimklAnimeIdPreference(preference: SimklAnimeIdPreference) =
        traktSettingsRepository.setSimklAnimeIdPreference(preference)

    fun setRatingSource(source: TrackingProviderId?) =
        traktSettingsRepository.setRatingSource(source)
}

val TrackingSettingsRepository: TrackingSettingsRepositoryWorkflow get() = com.nuvio.app.workflows.trackingSettingsRepository
