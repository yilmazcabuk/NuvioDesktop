package com.nuvio.app.core.sync

import co.touchlab.kermit.Logger
import com.nuvio.app.core.auth.AccountSession
import com.nuvio.app.core.auth.AuthState
import com.nuvio.app.features.debrid.DebridProviders
import com.nuvio.app.features.debrid.DebridSettings
import com.nuvio.app.features.debrid.DebridSettingsRepositoryWorkflow
import com.nuvio.app.features.mdblist.MdbListSettings
import com.nuvio.app.features.mdblist.MdbListSettingsRepositoryWorkflow
import com.nuvio.app.features.player.PlayerSettingsRepositoryWorkflow
import com.nuvio.app.features.player.PlayerSettingsUiState
import com.nuvio.app.features.profiles.ProfileRepositoryWorkflow
import com.nuvio.app.features.tmdb.TmdbSettings
import com.nuvio.app.features.tmdb.TmdbSettingsRepositoryWorkflow
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private const val PROVIDER_CREDENTIAL_PUSH_DEBOUNCE_MS = 500L

private data class ProviderCredentialScope(
    val userId: String,
    val profileId: Int,
)

class ProviderCredentialSyncWorkflow(
    private val authRepository: AccountSession,
    debridSettingsRepositoryRef: Lazy<DebridSettingsRepositoryWorkflow>,
    mdbListSettingsRepositoryRef: Lazy<MdbListSettingsRepositoryWorkflow>,
    playerSettingsRepositoryRef: Lazy<PlayerSettingsRepositoryWorkflow>,
    profileRepositoryRef: Lazy<ProfileRepositoryWorkflow>,
    tmdbSettingsRepositoryRef: Lazy<TmdbSettingsRepositoryWorkflow>,
    private val accountSync: AccountSync,
) {
    private val debridSettingsRepository by debridSettingsRepositoryRef
    private val mdbListSettingsRepository by mdbListSettingsRepositoryRef
    private val playerSettingsRepository by playerSettingsRepositoryRef
    private val profileRepository by profileRepositoryRef
    private val tmdbSettingsRepository by tmdbSettingsRepositoryRef

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val log = Logger.withTag("ProviderCredentialSync")
    private val syncMutex = Mutex()
    private val stateLock = SynchronizedObject()
    private val observedSnapshots = mutableMapOf<Int, ProviderCredentialSnapshot>()
    private val baselineSnapshots = mutableMapOf<ProviderCredentialScope, ProviderCredentialSnapshot>()
    private var observeJob: Job? = null
    private var isApplyingRemote = false

    @OptIn(FlowPreview::class)
    fun startObserving() {
        if (observeJob?.isActive == true) return
        ensureRepositoriesLoaded()
        observeJob = scope.launch {
            observeCredentialSnapshots()
                .distinctUntilChanged()
                .debounce(PROVIDER_CREDENTIAL_PUSH_DEBOUNCE_MS)
                .collect(::handleLocalSnapshot)
        }
    }

    fun clearAccountState() {
        observeJob?.cancel()
        observeJob = null
        synchronized(stateLock) {
            observedSnapshots.clear()
            baselineSnapshots.clear()
        }
    }

    internal fun onProfileChanged() {
        if (observeJob?.isActive != true) return
        ensureRepositoriesLoaded()
        val profileId = profileRepository.activeProfileId
        val snapshot = currentSnapshot(profileId)
        val credentialScope = currentScope(profileId)
        synchronized(stateLock) {
            observedSnapshots[profileId] = snapshot
            if (credentialScope != null) {
                baselineSnapshots[credentialScope] = snapshot
            }
        }
    }

    suspend fun syncFromRemote(profileId: Int): Boolean = syncMutex.withLock {
        ensureRepositoriesLoaded()
        val credentialScope = currentScope(profileId) ?: return@withLock false
        try {
            val localSnapshot = currentSnapshot(profileId)
            val rows = pullRows(profileId)
            requireCurrentScope(credentialScope)
            val remoteSnapshot = localSnapshot.mergeRemote(rows)
            val applied = remoteSnapshot != localSnapshot
            if (applied) {
                isApplyingRemote = true
                try {
                    applySnapshot(remoteSnapshot, credentialScope)
                } finally {
                    isApplyingRemote = false
                }
            }
            requireCurrentScope(credentialScope)
            synchronized(stateLock) {
                observedSnapshots[profileId] = remoteSnapshot
                baselineSnapshots[credentialScope] = remoteSnapshot
            }
            log.d { "Synchronized ${remoteSnapshot.values.size} credentials for profile $profileId applied=$applied" }
            applied
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            authRepository.signOutIfSessionInvalid(error, "Provider credential sync")
            log.e(error) { "Provider credential sync failed for profile $profileId" }
            throw error
        }
    }

    private suspend fun pushSnapshot(snapshot: ProviderCredentialSnapshot) {
        accountSync.pushProviderCredentials(
                credentialParams(snapshot),
        )
        log.d { "Pushed ${snapshot.values.size} credentials for profile ${snapshot.profileId}" }
    }

    private suspend fun pullRows(profileId: Int): List<SupabaseProviderCredential> {
        val params = buildJsonObject {
            put("p_profile_id", profileId)
        }
        return accountSync.pullProviderCredentials(params)
    }

    private fun credentialParams(snapshot: ProviderCredentialSnapshot) = buildJsonObject {
        put("p_profile_id", snapshot.profileId)
        put("p_credentials", buildJsonArray {
            snapshot.values.forEach { credential ->
                add(buildJsonObject {
                    put("provider", credential.provider)
                    put("credential_json", credential.credentialJson())
                })
            }
        })
        putSyncOriginClientId()
    }

    private fun observeCredentialSnapshots() = combine(
        profileRepository.state,
        debridSettingsRepository.uiState,
        tmdbSettingsRepository.uiState,
        mdbListSettingsRepository.uiState,
        playerSettingsRepository.uiState,
    ) { _, debrid, tmdb, mdbList, player ->
        buildSnapshot(
            profileId = profileRepository.activeProfileId,
            debrid = debrid,
            tmdb = tmdb,
            mdbList = mdbList,
            player = player,
        )
    }

    private fun currentSnapshot(profileId: Int): ProviderCredentialSnapshot {
        check(profileRepository.activeProfileId == profileId)
        val snapshot = buildSnapshot(
            profileId = profileId,
            debrid = debridSettingsRepository.snapshot(),
            tmdb = tmdbSettingsRepository.snapshot(),
            mdbList = mdbListSettingsRepository.snapshot(),
            player = playerSettingsRepository.uiState.value,
        )
        check(profileRepository.activeProfileId == profileId)
        return snapshot
    }

    internal fun buildSnapshot(
        profileId: Int,
        debrid: DebridSettings,
        tmdb: TmdbSettings,
        mdbList: MdbListSettings,
        player: PlayerSettingsUiState,
    ): ProviderCredentialSnapshot = ProviderCredentialSnapshot(
        profileId = profileId,
        values = buildList {
            DebridProviders.all().forEach { provider ->
                add(
                    ProviderCredentialValue(
                        provider = ProviderCredentialIds.debrid(provider.id),
                        field = PROVIDER_API_KEY_FIELD,
                        value = debrid.apiKeyFor(provider.id).trim(),
                    ),
                )
            }
            add(ProviderCredentialValue(ProviderCredentialIds.TMDB, PROVIDER_API_KEY_FIELD, tmdb.apiKey.trim()))
            add(ProviderCredentialValue(ProviderCredentialIds.MDBLIST, PROVIDER_API_KEY_FIELD, mdbList.apiKey.trim()))
            add(
                ProviderCredentialValue(
                    ProviderCredentialIds.ANIMESKIP,
                    PROVIDER_CLIENT_ID_FIELD,
                    player.animeSkipClientId.trim(),
                ),
            )
            add(
                ProviderCredentialValue(
                    ProviderCredentialIds.INTRODB,
                    PROVIDER_API_KEY_FIELD,
                    player.introDbApiKey.trim(),
                ),
            )
        },
    )

    private suspend fun applySnapshot(
        snapshot: ProviderCredentialSnapshot,
        expectedScope: ProviderCredentialScope,
    ) {
        snapshot.values.forEach { credential ->
            requireCurrentScope(expectedScope)
            when {
                credential.provider.startsWith("debrid:") -> {
                    debridSettingsRepository.setProviderApiKey(
                        credential.provider.substringAfter("debrid:"),
                        credential.value,
                    )
                }
                credential.provider == ProviderCredentialIds.TMDB -> {
                    tmdbSettingsRepository.setApiKey(credential.value)
                }
                credential.provider == ProviderCredentialIds.MDBLIST -> {
                    mdbListSettingsRepository.setApiKey(credential.value)
                }
                credential.provider == ProviderCredentialIds.ANIMESKIP -> {
                    playerSettingsRepository.setAnimeSkipClientId(credential.value)
                }
                credential.provider == ProviderCredentialIds.INTRODB -> {
                    playerSettingsRepository.setIntroDbApiKey(credential.value)
                }
            }
        }
    }

    private suspend fun handleLocalSnapshot(snapshot: ProviderCredentialSnapshot) {
        if (isApplyingRemote) return
        syncMutex.withLock {
            if (profileRepository.activeProfileId != snapshot.profileId) return@withLock
            if (snapshot != currentSnapshot(snapshot.profileId)) return@withLock
            val previous = synchronized(stateLock) {
                observedSnapshots.put(snapshot.profileId, snapshot)
            }
            val credentialScope = currentScope(snapshot.profileId) ?: return@withLock
            if (previous == null) {
                synchronized(stateLock) {
                    if (credentialScope !in baselineSnapshots) {
                        baselineSnapshots[credentialScope] = snapshot
                    }
                }
                return@withLock
            }
            if (previous == snapshot) return@withLock
            val baseline = synchronized(stateLock) {
                baselineSnapshots.getOrPut(credentialScope) { previous }
            }
            if (baseline == snapshot) return@withLock

            try {
                pushSnapshot(snapshot)
                synchronized(stateLock) {
                    baselineSnapshots[credentialScope] = snapshot
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                authRepository.signOutIfSessionInvalid(error, "Provider credential push")
                log.e(error) { "Failed to push provider credentials for profile ${snapshot.profileId}" }
            }
        }
    }

    private fun currentScope(profileId: Int): ProviderCredentialScope? {
        val state = authRepository.state.value as? AuthState.Authenticated ?: return null
        if (state.isAnonymous || profileRepository.activeProfileId != profileId) return null
        return ProviderCredentialScope(state.userId, profileId)
    }

    private fun requireCurrentScope(expected: ProviderCredentialScope) {
        if (currentScope(expected.profileId) != expected) {
            throw CancellationException("Provider credential sync target changed")
        }
    }

    private fun ensureRepositoriesLoaded() {
        debridSettingsRepository.ensureLoaded()
        tmdbSettingsRepository.ensureLoaded()
        mdbListSettingsRepository.ensureLoaded()
        playerSettingsRepository.ensureLoaded()
    }
}

val ProviderCredentialSync: ProviderCredentialSyncWorkflow get() = com.nuvio.app.workflows.providerCredentialSync
