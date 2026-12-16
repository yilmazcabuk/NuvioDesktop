package com.nuvio.app.core.sync

import co.touchlab.kermit.Logger
import com.nuvio.app.core.auth.AccountSession
import com.nuvio.app.core.auth.AuthState
import com.nuvio.app.core.poster.CustomPosterUrlRepositoryWorkflow
import com.nuvio.app.core.poster.CustomPosterUrlStore
import com.nuvio.app.core.ui.CardDepthStyleRepositoryWorkflow
import com.nuvio.app.core.ui.CardDepthStyleStore
import com.nuvio.app.core.ui.PosterCardStyleRepositoryWorkflow
import com.nuvio.app.core.ui.PosterCardStyleStore
import com.nuvio.app.features.collection.CollectionMobileSettingsRepositoryWorkflow
import com.nuvio.app.features.collection.CollectionMobileSettingsStore
import com.nuvio.app.features.debrid.DebridSettingsRepositoryWorkflow
import com.nuvio.app.features.debrid.DebridSettingsStore
import com.nuvio.app.features.details.MetaScreenSettingsRepositoryWorkflow
import com.nuvio.app.features.details.MetaScreenSettingsStore
import com.nuvio.app.features.home.HomeRepositoryWorkflow
import com.nuvio.app.features.mdblist.MdbListMetadataServiceWorkflow
import com.nuvio.app.features.mdblist.MdbListSettingsRepositoryWorkflow
import com.nuvio.app.features.mdblist.MdbListSettingsStore
import com.nuvio.app.features.notifications.EpisodeReleaseNotificationsRepositoryWorkflow
import com.nuvio.app.features.player.PlayerSettingsRepositoryWorkflow
import com.nuvio.app.features.player.PlayerSettingsStore
import com.nuvio.app.features.profiles.ProfileRepositoryWorkflow
import com.nuvio.app.features.settings.ThemeSettingsRepositoryWorkflow
import com.nuvio.app.features.settings.ThemeSettingsStore
import com.nuvio.app.features.streams.StreamBadgeSettingsRepositoryWorkflow
import com.nuvio.app.features.streams.StreamBadgeSettingsStore
import com.nuvio.app.features.tmdb.TmdbSettingsRepositoryWorkflow
import com.nuvio.app.features.tmdb.TmdbSettingsStore
import com.nuvio.app.features.tracking.TrackingSettingsRepositoryWorkflow
import com.nuvio.app.features.trakt.TraktCommentsSettingsWorkflow
import com.nuvio.app.features.trakt.TraktCommentsStore
import com.nuvio.app.features.trakt.TraktSettingsStore
import com.nuvio.app.features.watchprogress.ContinueWatchingPreferencesRepositoryWorkflow
import com.nuvio.app.features.watchprogress.ContinueWatchingPreferencesStore
import kotlin.concurrent.Volatile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.put

private const val PUSH_DEBOUNCE_MS = 500L

class ProfileSettingsSyncWorkflow(
    private val authRepository: AccountSession,
    cardDepthStyleRepositoryRef: Lazy<CardDepthStyleRepositoryWorkflow>,
    private val cardDepthStyleStorage: CardDepthStyleStore,
    collectionMobileSettingsRepositoryRef: Lazy<CollectionMobileSettingsRepositoryWorkflow>,
    private val collectionMobileSettingsStorage: CollectionMobileSettingsStore,
    continueWatchingPreferencesRepositoryRef: Lazy<ContinueWatchingPreferencesRepositoryWorkflow>,
    private val continueWatchingPreferencesStorage: ContinueWatchingPreferencesStore,
    customPosterUrlRepositoryRef: Lazy<CustomPosterUrlRepositoryWorkflow>,
    private val customPosterUrlStorage: CustomPosterUrlStore,
    debridSettingsRepositoryRef: Lazy<DebridSettingsRepositoryWorkflow>,
    private val debridSettingsStorage: DebridSettingsStore,
    episodeReleaseNotificationsRepositoryRef: Lazy<EpisodeReleaseNotificationsRepositoryWorkflow>,
    homeRepositoryRef: Lazy<HomeRepositoryWorkflow>,
    mdbListMetadataServiceRef: Lazy<MdbListMetadataServiceWorkflow>,
    mdbListSettingsRepositoryRef: Lazy<MdbListSettingsRepositoryWorkflow>,
    private val mdbListSettingsStorage: MdbListSettingsStore,
    mediaServerSyncRef: Lazy<MediaServerSyncWorkflow>,
    metaScreenSettingsRepositoryRef: Lazy<MetaScreenSettingsRepositoryWorkflow>,
    private val metaScreenSettingsStorage: MetaScreenSettingsStore,
    playerSettingsRepositoryRef: Lazy<PlayerSettingsRepositoryWorkflow>,
    private val playerSettingsStorage: PlayerSettingsStore,
    posterCardStyleRepositoryRef: Lazy<PosterCardStyleRepositoryWorkflow>,
    private val posterCardStyleStorage: PosterCardStyleStore,
    profileRepositoryRef: Lazy<ProfileRepositoryWorkflow>,
    providerCredentialSyncRef: Lazy<ProviderCredentialSyncWorkflow>,
    streamBadgeSettingsRepositoryRef: Lazy<StreamBadgeSettingsRepositoryWorkflow>,
    private val streamBadgeSettingsStorage: StreamBadgeSettingsStore,
    themeSettingsRepositoryRef: Lazy<ThemeSettingsRepositoryWorkflow>,
    private val themeSettingsStorage: ThemeSettingsStore,
    tmdbSettingsRepositoryRef: Lazy<TmdbSettingsRepositoryWorkflow>,
    private val tmdbSettingsStorage: TmdbSettingsStore,
    trackingSettingsRepositoryRef: Lazy<TrackingSettingsRepositoryWorkflow>,
    commentsSettingsRef: Lazy<TraktCommentsSettingsWorkflow>,
    private val traktCommentsStorage: TraktCommentsStore,
    private val traktSettingsStorage: TraktSettingsStore,
    private val accountSync: AccountSync,
) {
    private val cardDepthStyleRepository by cardDepthStyleRepositoryRef
    private val collectionMobileSettingsRepository by collectionMobileSettingsRepositoryRef
    private val continueWatchingPreferencesRepository by continueWatchingPreferencesRepositoryRef
    private val customPosterUrlRepository by customPosterUrlRepositoryRef
    private val debridSettingsRepository by debridSettingsRepositoryRef
    private val episodeReleaseNotificationsRepository by episodeReleaseNotificationsRepositoryRef
    private val homeRepository by homeRepositoryRef
    private val mdbListMetadataService by mdbListMetadataServiceRef
    private val mdbListSettingsRepository by mdbListSettingsRepositoryRef
    private val mediaServerSync by mediaServerSyncRef
    private val metaScreenSettingsRepository by metaScreenSettingsRepositoryRef
    private val playerSettingsRepository by playerSettingsRepositoryRef
    private val posterCardStyleRepository by posterCardStyleRepositoryRef
    private val profileRepository by profileRepositoryRef
    private val providerCredentialSync by providerCredentialSyncRef
    private val streamBadgeSettingsRepository by streamBadgeSettingsRepositoryRef
    private val themeSettingsRepository by themeSettingsRepositoryRef
    private val tmdbSettingsRepository by tmdbSettingsRepositoryRef
    private val trackingSettingsRepository by trackingSettingsRepositoryRef
    private val commentsSettings by commentsSettingsRef

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val log = Logger.withTag("ProfileSettingsSync")
    private val syncMutex = Mutex()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Volatile
    private var isApplyingRemoteBlob: Boolean = false

    @Volatile
    private var isServerSyncInFlight: Boolean = false

    @Volatile
    private var skipNextPushSignature: String? = null

    private var observeJob: Job? = null

    private val profileSettingsPlatform: String
        get() = DESKTOP_SYNC_PLATFORM

    fun startObserving() {
        if (observeJob?.isActive == true) return
        ensureRepositoriesLoaded()
        providerCredentialSync.startObserving()
        mediaServerSync.startObserving()
        observeLocalChangesAndPush()
    }

    fun clearAccountState() {
        observeJob?.cancel()
        observeJob = null
        skipNextPushSignature = null
        providerCredentialSync.clearAccountState()
        mediaServerSync.clearAccountState()
    }

    fun onProfileChanged() {
        if (observeJob?.isActive != true) return
        skipNextPushSignature = currentObservedStateSignature()
        providerCredentialSync.onProfileChanged()
    }

    suspend fun pull(profileId: Int): Boolean {
        ensureRepositoriesLoaded()
        return syncMutex.withLock {
            if (profileRepository.activeProfileId != profileId) {
                log.d { "pull(profileId=$profileId) — skipped because profile is no longer active" }
                return@withLock false
            }
            isServerSyncInFlight = true
            try {
                val localBlob = exportSettingsBlob()
                if (profileRepository.activeProfileId != profileId) return@withLock false
                val localSignature = buildSignature(localBlob)

                val params = buildJsonObject {
                    put("p_profile_id", profileId)
                    put("p_platform", profileSettingsPlatform)
                }
                val result = accountSync.pullProfileSettingsBlob(params)
                if (profileRepository.activeProfileId != profileId) return@withLock false
                val response = result.firstOrNull()
                val remoteJson = response?.settingsJson

                if (remoteJson == null) {
                    log.i { "pull(profileId=$profileId) — no remote settings blob found" }
                    return@withLock false
                }

                isApplyingRemoteBlob = true
                try {
                    val remoteBlob = runCatching {
                        json.decodeFromJsonElement(MobileProfileSettingsBlob.serializer(), remoteJson)
                    }.getOrElse { error ->
                        log.e(error) { "pull(profileId=$profileId) — failed to decode remote settings blob" }
                        return@withLock false
                    }
                    val remoteSignature = buildSignature(remoteBlob)
                    if (remoteSignature == localSignature) {
                        log.d { "pull(profileId=$profileId) — remote matches local" }
                        return@withLock false
                    }

                    if (profileRepository.activeProfileId != profileId) return@withLock false
                    applyRemoteBlob(remoteBlob)
                    skipNextPushSignature = currentObservedStateSignature()
                } finally {
                    isApplyingRemoteBlob = false
                }

                log.i { "pull(profileId=$profileId) — applied remote settings blob" }
                true
            } catch (error: Exception) {
                log.e(error) { "pull(profileId=$profileId) — FAILED" }
                false
            } finally {
                isServerSyncInFlight = false
            }
        }
    }

    suspend fun pushCurrentProfileToRemote(): Boolean {
        ensureRepositoriesLoaded()
        return syncMutex.withLock {
            runCatching {
                val profileId = profileRepository.activeProfileId
                val blob = exportSettingsBlob()
                if (profileRepository.activeProfileId != profileId) return@runCatching false
                pushToRemoteLocked(profileId, blob)
                true
            }.onFailure { error ->
                log.e(error) { "pushCurrentProfileToRemote() — FAILED" }
            }.getOrDefault(false)
        }
    }

    @OptIn(FlowPreview::class)
    private fun observeLocalChangesAndPush() {
        val signatureFlows = listOf(
            themeSettingsRepository.selectedThemePreference.map { "theme" },
            themeSettingsRepository.customThemePreference.map { "custom_theme_colors" },
            themeSettingsRepository.amoledEnabled.map { "amoled" },
            themeSettingsRepository.desktopNavigationLayout.map { "desktop_navigation_layout" },
            themeSettingsRepository.navBarGlowEnabled.map { "nav_bar_glow_enabled" },
            themeSettingsRepository.navBarStyle.map { "nav_bar_style" },
            posterCardStyleRepository.uiState.map { "poster_card_style" },
            customPosterUrlRepository.pattern.map { "custom_poster_url" },
            customPosterUrlRepository.enabledScreens.map { "custom_poster_screens" },
            cardDepthStyleRepository.uiState.map { "card_depth_style" },
            playerSettingsRepository.uiState.map { "player" },
            streamBadgeSettingsRepository.uiState.map { "stream_badges" },
            debridSettingsRepository.uiState.map { "debrid" },
            tmdbSettingsRepository.uiState.map { "tmdb" },
            mdbListSettingsRepository.uiState.map { "mdblist" },
            metaScreenSettingsRepository.uiState.map { "meta" },
            collectionMobileSettingsRepository.uiState.map { "collection_mobile_settings" },
            continueWatchingPreferencesRepository.uiState.map { "continue_watching" },
            trackingSettingsRepository.uiState.map { "trakt_settings" },
            commentsSettings.enabled.map { "trakt_comments" },
            episodeReleaseNotificationsRepository.uiState.map { "episode_release_alerts" },
        )

        observeJob = scope.launch {
            var lastSyncedSignature = currentObservedStateSignature()
            combine(signatureFlows) { }
                .drop(1)
                .debounce(PUSH_DEBOUNCE_MS)
                .collect {
                    val signature = currentObservedStateSignature()
                    if (signature == lastSyncedSignature) return@collect
                    if (signature == skipNextPushSignature) {
                        skipNextPushSignature = null
                        lastSyncedSignature = signature
                        return@collect
                    }
                    val authState = authRepository.state.value
                    if (authState !is AuthState.Authenticated || authState.isAnonymous) return@collect
                    if (isApplyingRemoteBlob || isServerSyncInFlight) return@collect
                    if (pushCurrentProfileToRemote()) lastSyncedSignature = signature
                }
        }
    }

    private suspend fun pushToRemoteLocked(profileId: Int, blob: MobileProfileSettingsBlob) {
        val params = buildJsonObject {
            put("p_profile_id", profileId)
            put("p_platform", profileSettingsPlatform)
            put("p_settings_json", json.encodeToJsonElement(MobileProfileSettingsBlob.serializer(), blob))
            putSyncOriginClientId()
        }
        accountSync.pushProfileSettingsBlob(params)
        log.d { "pushToRemoteLocked(profileId=$profileId) — success" }
    }

    private fun exportSettingsBlob(): MobileProfileSettingsBlob {
        ensureRepositoriesLoaded()
        return MobileProfileSettingsBlob(
            features = MobileProfileSettingsFeatures(
                themeSettings = themeSettingsStorage.exportToSyncPayload(),
                posterCardStyleSettingsPayload = posterCardStyleStorage.loadPayload().orEmpty().trim(),
                customPosterUrlPattern = customPosterUrlStorage.loadPattern().orEmpty().trim(),
                customPosterEnabledScreens = customPosterUrlStorage.loadEnabledScreens()
                    ?.joinToString(",").orEmpty(),
                cardDepthStyleSettingsPayload = cardDepthStyleStorage.loadPayload().orEmpty().trim(),
                playerSettings = withoutProfileCredentials(
                    PROFILE_PLAYER_SETTINGS_FEATURE,
                    playerSettingsStorage.exportToSyncPayload(),
                ),
                streamBadgeSettings = streamBadgeSettingsStorage.exportToSyncPayload(),
                debridSettings = withoutProfileCredentials(
                    PROFILE_DEBRID_SETTINGS_FEATURE,
                    debridSettingsStorage.exportToSyncPayload(),
                ),
                tmdbSettings = withoutProfileCredentials(
                    PROFILE_TMDB_SETTINGS_FEATURE,
                    tmdbSettingsStorage.exportToSyncPayload(),
                ),
                mdbListSettings = withoutProfileCredentials(
                    PROFILE_MDBLIST_SETTINGS_FEATURE,
                    mdbListSettingsStorage.exportToSyncPayload(),
                ),
                metaScreenSettingsPayload = metaScreenSettingsStorage.loadPayload().orEmpty().trim(),
                collectionMobileSettingsPayload = collectionMobileSettingsStorage.loadPayload().orEmpty().trim(),
                continueWatchingSettingsPayload = continueWatchingPreferencesStorage.loadPayload().orEmpty().trim(),
                traktSettingsPayload = traktSettingsStorage.loadPayload().orEmpty().trim(),
                traktCommentsSettings = traktCommentsStorage.exportToSyncPayload(),
                notificationsSettings = NotificationsSettingsPayload(
                    episodeReleaseAlertsEnabled = episodeReleaseNotificationsRepository.uiState.value.isEnabled,
                ),
            ),
        )
    }

    private fun applyRemoteBlob(blob: MobileProfileSettingsBlob) {
        themeSettingsStorage.replaceFromSyncPayload(blob.features.themeSettings)
        themeSettingsRepository.onProfileChanged()

        posterCardStyleStorage.savePayload(blob.features.posterCardStyleSettingsPayload)
        posterCardStyleRepository.onProfileChanged()

        customPosterUrlStorage.savePattern(blob.features.customPosterUrlPattern.ifBlank { null })
        val remoteScreenKeys = blob.features.customPosterEnabledScreens
            .takeIf { it.isNotBlank() }
            ?.split(",")
            ?.toSet()
        customPosterUrlStorage.saveEnabledScreens(remoteScreenKeys)
        customPosterUrlRepository.onProfileChanged()
        homeRepository.applyCurrentSettings()

        cardDepthStyleStorage.savePayload(blob.features.cardDepthStyleSettingsPayload)
        cardDepthStyleRepository.onProfileChanged()

        val localPlayerSettings = playerSettingsStorage.exportToSyncPayload()
        val localIntroDbApiKey = playerSettingsStorage.loadIntroDbApiKey()
        playerSettingsStorage.replaceFromSyncPayload(
            preservingLocalProfileCredentials(
                PROFILE_PLAYER_SETTINGS_FEATURE,
                blob.features.playerSettings,
                localPlayerSettings,
            ),
        )
        localIntroDbApiKey?.let(playerSettingsStorage::saveIntroDbApiKey)
        playerSettingsRepository.onProfileChanged()

        streamBadgeSettingsStorage.replaceFromSyncPayload(blob.features.streamBadgeSettings)
        streamBadgeSettingsRepository.onProfileChanged()

        debridSettingsStorage.replaceFromSyncPayload(
            preservingLocalProfileCredentials(
                PROFILE_DEBRID_SETTINGS_FEATURE,
                blob.features.debridSettings,
                debridSettingsStorage.exportToSyncPayload(),
            ),
        )
        debridSettingsRepository.onProfileChanged()

        tmdbSettingsStorage.replaceFromSyncPayload(
            preservingLocalProfileCredentials(
                PROFILE_TMDB_SETTINGS_FEATURE,
                blob.features.tmdbSettings,
                tmdbSettingsStorage.exportToSyncPayload(),
            ),
        )
        tmdbSettingsRepository.onProfileChanged()

        mdbListSettingsStorage.replaceFromSyncPayload(
            preservingLocalProfileCredentials(
                PROFILE_MDBLIST_SETTINGS_FEATURE,
                blob.features.mdbListSettings,
                mdbListSettingsStorage.exportToSyncPayload(),
            ),
        )
        mdbListMetadataService.clearCache()
        mdbListSettingsRepository.onProfileChanged()

        metaScreenSettingsStorage.savePayload(blob.features.metaScreenSettingsPayload)
        metaScreenSettingsRepository.onProfileChanged()

        collectionMobileSettingsStorage.savePayload(blob.features.collectionMobileSettingsPayload)
        collectionMobileSettingsRepository.onProfileChanged()

        continueWatchingPreferencesStorage.savePayload(blob.features.continueWatchingSettingsPayload)
        continueWatchingPreferencesRepository.onProfileChanged()

        traktSettingsStorage.savePayload(blob.features.traktSettingsPayload)
        trackingSettingsRepository.onProfileChanged()

        traktCommentsStorage.replaceFromSyncPayload(blob.features.traktCommentsSettings)
        commentsSettings.onProfileChanged()

        episodeReleaseNotificationsRepository.applyFromSyncEnabled(blob.features.notificationsSettings.episodeReleaseAlertsEnabled)
    }

    private fun ensureRepositoriesLoaded() {
        themeSettingsRepository.ensureLoaded()
        posterCardStyleRepository.ensureLoaded()
        customPosterUrlRepository.ensureLoaded()
        cardDepthStyleRepository.ensureLoaded()
        playerSettingsRepository.ensureLoaded()
        streamBadgeSettingsRepository.ensureLoaded()
        debridSettingsRepository.ensureLoaded()
        tmdbSettingsRepository.ensureLoaded()
        mdbListSettingsRepository.ensureLoaded()
        metaScreenSettingsRepository.ensureLoaded()
        collectionMobileSettingsRepository.ensureLoaded()
        continueWatchingPreferencesRepository.ensureLoaded()
        trackingSettingsRepository.ensureLoaded()
        commentsSettings.ensureLoaded()
        episodeReleaseNotificationsRepository.ensureLoaded()
    }

    private fun buildSignature(blob: MobileProfileSettingsBlob): String =
        json.encodeToString(MobileProfileSettingsBlob.serializer(), blob)

    private fun currentObservedStateSignature(): String = listOf(
        "theme=${themeSettingsRepository.selectedThemePreference.value?.name}",
        "custom_theme_colors=${themeSettingsRepository.customThemePreference.value}",
        "amoled=${themeSettingsRepository.amoledEnabled.value}",
        "desktop_navigation_layout=${themeSettingsRepository.desktopNavigationLayout.value.name}",
        "nav_bar_glow_enabled=${themeSettingsRepository.navBarGlowEnabled.value}",
        "nav_bar_style=${themeSettingsRepository.navBarStyle.value.key}",
        "poster_card_style=${posterCardStyleRepository.uiState.value}",
        "custom_poster_url=${customPosterUrlRepository.pattern.value}",
        "card_depth_style=${cardDepthStyleRepository.uiState.value}",
        "player=${playerSettingsRepository.uiState.value}",
        "stream_badges=${streamBadgeSettingsRepository.uiState.value}",
        "debrid=${debridSettingsRepository.uiState.value}",
        "tmdb=${tmdbSettingsRepository.uiState.value}",
        "mdblist=${mdbListSettingsRepository.uiState.value}",
        "meta=${metaScreenSettingsRepository.uiState.value}",
        "collection_mobile_settings=${collectionMobileSettingsRepository.uiState.value}",
        "continue=${continueWatchingPreferencesRepository.uiState.value}",
        "trakt_settings=${trackingSettingsRepository.uiState.value}",
        "trakt_comments=${commentsSettings.enabled.value}",
        "episode_release_alerts=${episodeReleaseNotificationsRepository.uiState.value.isEnabled}",
    ).joinToString(separator = "||")

}

@Serializable
private data class MobileProfileSettingsBlob(
    val version: Int = 4,
    val features: MobileProfileSettingsFeatures = MobileProfileSettingsFeatures(),
)

@Serializable
private data class MobileProfileSettingsFeatures(
    @SerialName("theme_settings") val themeSettings: JsonObject = JsonObject(emptyMap()),
    @SerialName("poster_card_style_settings_payload") val posterCardStyleSettingsPayload: String = "",
    @SerialName("custom_poster_url_pattern") val customPosterUrlPattern: String = "",
    @SerialName("custom_poster_enabled_screens") val customPosterEnabledScreens: String = "",
    @SerialName("card_depth_style_settings_payload") val cardDepthStyleSettingsPayload: String = "",
    @SerialName("player_settings") val playerSettings: JsonObject = JsonObject(emptyMap()),
    @SerialName("stream_badge_settings") val streamBadgeSettings: JsonObject = JsonObject(emptyMap()),
    @SerialName("debrid_settings") val debridSettings: JsonObject = JsonObject(emptyMap()),
    @SerialName("tmdb_settings") val tmdbSettings: JsonObject = JsonObject(emptyMap()),
    @SerialName("mdblist_settings") val mdbListSettings: JsonObject = JsonObject(emptyMap()),
    @SerialName("meta_screen_settings_payload") val metaScreenSettingsPayload: String = "",
    @SerialName("collection_mobile_settings_payload") val collectionMobileSettingsPayload: String = "",
    @SerialName("continue_watching_settings_payload") val continueWatchingSettingsPayload: String = "",
    @SerialName("trakt_settings_payload") val traktSettingsPayload: String = "",
    @SerialName("trakt_comments_settings") val traktCommentsSettings: JsonObject = JsonObject(emptyMap()),
    @SerialName("notifications_settings") val notificationsSettings: NotificationsSettingsPayload = NotificationsSettingsPayload(),
)

@Serializable
private data class NotificationsSettingsPayload(
    @SerialName("episode_release_alerts_enabled") val episodeReleaseAlertsEnabled: Boolean = false,
)

@Serializable
data class SettingsBlobResponse(
    @SerialName("profile_id") val profileId: Int = 0,
    @SerialName("settings_json") val settingsJson: JsonObject? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

val ProfileSettingsSync: ProfileSettingsSyncWorkflow get() = com.nuvio.app.workflows.profileSettingsSync
