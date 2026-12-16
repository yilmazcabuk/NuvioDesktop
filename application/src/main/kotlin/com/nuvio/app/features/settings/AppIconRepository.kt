package com.nuvio.app.features.settings

import com.nuvio.app.core.sync.AppVisibility
import com.nuvio.app.core.sync.VisibilityEvents
import com.nuvio.app.features.membership.MemberAccess
import com.nuvio.app.features.membership.MemberAccessRepositoryWorkflow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class AppIconSettingsState(
    val selected: AppIconOption = AppIconOption.ORIGINAL,
    val pending: AppIconOption? = null,
    val changeFailed: Boolean = false,
)

class AppIconRepositoryWorkflow(
    private val appForegroundMonitor: VisibilityEvents,
    private val appIconPlatform: AppIcons,
    memberAccessRepositoryRef: Lazy<MemberAccessRepositoryWorkflow>,
) {
    private val memberAccessRepository by memberAccessRepositoryRef

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val _state = MutableStateFlow(AppIconSettingsState())
    val state: StateFlow<AppIconSettingsState> = _state.asStateFlow()

    private var hasLoaded = false

    fun ensureLoaded() {
        if (hasLoaded) return
        hasLoaded = true
        val savedKey = appIconPlatform.loadSelectedIconKey()
        val savedIcon = AppIconOption.entries.firstOrNull { it.key == savedKey }
        val selected = savedIcon ?: AppIconOption.fromPlatformName(appIconPlatform.currentIconName())
        if (savedIcon == null && selected != AppIconOption.ORIGINAL) {
            appIconPlatform.saveSelectedIconKey(selected.key)
        }
        _state.value = AppIconSettingsState(selected = selected)
        scope.launch { revertWhenEntitlementLost() }
    }

    suspend fun select(icon: AppIconOption) {
        ensureLoaded()
        val current = _state.value
        if (current.pending != null || current.selected == icon) return

        _state.value = current.copy(
            pending = icon,
            changeFailed = false,
        )

        val changed = runCatching {
            appIconPlatform.activateIcon(icon.platformName)
        }.getOrDefault(false)
        _state.value = if (changed) {
            appIconPlatform.saveSelectedIconKey(icon.key)
            AppIconSettingsState(selected = icon)
        } else {
            current.copy(changeFailed = true)
        }
    }

    fun clearFailure() {
        val current = _state.value
        if (!current.changeFailed) return
        _state.value = current.copy(changeFailed = false)
    }

    private suspend fun revertWhenEntitlementLost() {
        memberAccessRepository.verifiedAccess.filterNotNull().collect { access ->
            if (isEntitled(access)) return@collect
            if (appIconPlatform.requiresCloseConfirmation) {
                appForegroundMonitor.events().first { it == AppVisibility.Background }
            }
            if (!isEntitled(memberAccessRepository.verifiedAccess.value ?: access)) {
                select(AppIconOption.ORIGINAL)
            }
        }
    }

    private fun isEntitled(access: MemberAccess): Boolean =
        _state.value.selected.entitlement?.let(access.entitlements::includes) ?: true
}

val AppIconRepository: AppIconRepositoryWorkflow get() = com.nuvio.app.workflows.appIconRepository
