package com.nuvio.app.features.mdblist

import com.nuvio.app.features.profiles.ProfileRepositoryWorkflow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class MdbListSettingsRepositoryWorkflow(
    mdbListMetadataServiceRef: Lazy<MdbListMetadataServiceWorkflow>,
    private val mdbListSettingsStorage: MdbListSettingsStore,
    mdbListTrackerRef: Lazy<MdbListTrackerWorkflow>,
    profileRepositoryRef: Lazy<ProfileRepositoryWorkflow>,
) {
    private val mdbListMetadataService by mdbListMetadataServiceRef
    private val mdbListTracker by mdbListTrackerRef
    private val profileRepository by profileRepositoryRef

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _uiState = MutableStateFlow(MdbListSettings())
    val uiState: StateFlow<MdbListSettings> = combine(_uiState, mdbListTracker.auth.state) { settings, auth ->
        settings.withAccount(auth, profileRepository.activeProfileId)
    }.stateIn(scope, SharingStarted.Eagerly, MdbListSettings())

    private var hasLoaded = false

    private var enabled = false
    private var apiKey = ""
    private var useImdb = true
    private var useTmdb = true
    private var useTomatoes = true
    private var useMetacritic = true
    private var useTrakt = true
    private var useLetterboxd = true
    private var useAudience = true
    private var useMal = true
    private var showOnHero = false

    fun ensureLoaded() {
        mdbListTracker.ensureLoaded()
        if (hasLoaded) return
        loadFromDisk()
    }

    fun onProfileChanged() {
        loadFromDisk()
    }

    fun snapshot(): MdbListSettings {
        ensureLoaded()
        return _uiState.value.withAccount(mdbListTracker.auth.state.value, profileRepository.activeProfileId)
    }

    fun setEnabled(value: Boolean) {
        ensureLoaded()
        if (enabled == value) return
        enabled = value
        publish()
        mdbListSettingsStorage.saveEnabled(value)
    }

    fun setApiKey(value: String) {
        ensureLoaded()
        val normalized = value.trim()
        if (apiKey == normalized) return
        apiKey = normalized
        publish()
        mdbListSettingsStorage.saveApiKey(normalized)
        mdbListMetadataService.clearCache()
    }

    fun setShowOnHero(value: Boolean) {
        ensureLoaded()
        if (showOnHero == value) return
        showOnHero = value
        publish()
        mdbListSettingsStorage.saveShowOnHero(value)
    }

    fun setProviderEnabled(providerId: String, value: Boolean) {
        ensureLoaded()
        when (providerId) {
            RatingProviders.PROVIDER_IMDB -> if (useImdb != value) {
                useImdb = value
                mdbListSettingsStorage.saveUseImdb(value)
            } else return
            RatingProviders.PROVIDER_TMDB -> if (useTmdb != value) {
                useTmdb = value
                mdbListSettingsStorage.saveUseTmdb(value)
            } else return
            RatingProviders.PROVIDER_TOMATOES -> if (useTomatoes != value) {
                useTomatoes = value
                mdbListSettingsStorage.saveUseTomatoes(value)
            } else return
            RatingProviders.PROVIDER_METACRITIC -> if (useMetacritic != value) {
                useMetacritic = value
                mdbListSettingsStorage.saveUseMetacritic(value)
            } else return
            RatingProviders.PROVIDER_TRAKT -> if (useTrakt != value) {
                useTrakt = value
                mdbListSettingsStorage.saveUseTrakt(value)
            } else return
            RatingProviders.PROVIDER_LETTERBOXD -> if (useLetterboxd != value) {
                useLetterboxd = value
                mdbListSettingsStorage.saveUseLetterboxd(value)
            } else return
            RatingProviders.PROVIDER_AUDIENCE -> if (useAudience != value) {
                useAudience = value
                mdbListSettingsStorage.saveUseAudience(value)
            } else return
            RatingProviders.PROVIDER_MAL -> if (useMal != value) {
                useMal = value
                mdbListSettingsStorage.saveUseMal(value)
            } else return
            else -> return
        }
        publish()
    }

    private fun loadFromDisk() {
        hasLoaded = true
        apiKey = mdbListSettingsStorage.loadApiKey().orEmpty().trim()
        enabled = mdbListSettingsStorage.loadEnabled() ?: false
        useImdb = mdbListSettingsStorage.loadUseImdb() ?: true
        useTmdb = mdbListSettingsStorage.loadUseTmdb() ?: true
        useTomatoes = mdbListSettingsStorage.loadUseTomatoes() ?: true
        useMetacritic = mdbListSettingsStorage.loadUseMetacritic() ?: true
        useTrakt = mdbListSettingsStorage.loadUseTrakt() ?: true
        useLetterboxd = mdbListSettingsStorage.loadUseLetterboxd() ?: true
        useAudience = mdbListSettingsStorage.loadUseAudience() ?: true
        useMal = mdbListSettingsStorage.loadUseMal() ?: true
        showOnHero = mdbListSettingsStorage.loadShowOnHero() ?: false
        publish()
    }

    private fun publish() {
        _uiState.value = MdbListSettings(
            enabled = enabled,
            apiKey = apiKey,
            useImdb = useImdb,
            useTmdb = useTmdb,
            useTomatoes = useTomatoes,
            useMetacritic = useMetacritic,
            useTrakt = useTrakt,
            useLetterboxd = useLetterboxd,
            useAudience = useAudience,
            useMal = useMal,
            showOnHero = showOnHero,
        )
    }
}

val MdbListSettingsRepository: MdbListSettingsRepositoryWorkflow get() = com.nuvio.app.workflows.mdbListSettingsRepository
