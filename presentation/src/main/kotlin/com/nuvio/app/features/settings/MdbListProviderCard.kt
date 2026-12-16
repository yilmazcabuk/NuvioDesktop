package com.nuvio.app.features.settings

import com.nuvio.app.text.resource

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.format.formatLocalDateTime
import com.nuvio.app.features.mdblist.messageResource
import com.nuvio.app.features.mdblist.MdbListAuthError
import com.nuvio.app.features.mdblist.MdbListSyncError
import com.nuvio.app.features.tracking.TrackingProviderId
import com.nuvio.app.features.tracking.TrackingRefreshIntent
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun MdbListProviderCard(modifier: Modifier = Modifier) {
    val graph = com.nuvio.app.LocalGraph.current
    val auth by remember { graph.mdbListTracker.ensureLoaded(); graph.mdbListTracker.auth.state }.collectAsStateWithLifecycle()
    val accountStatus by graph.mdbListTracker.account.status.collectAsStateWithLifecycle()
    val sync by graph.mdbListTracker.sync.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val status = accountStatus.takeIf { it.scope == auth.scope }
    val syncStatus = sync.takeIf { it.scope == auth.scope }
    val checkedAt = syncStatus?.snapshot?.checkedAtEpochMs
    LaunchedEffect(auth.scope) {
        if (auth.session != null) graph.mdbListTracker.account.resumePolling(auth.scope)
    }
    TrackingProviderCard(
        brand = TrackingBrand.MDBLIST,
        mode = when {
            auth.isAuthenticated -> TrackingConnectionCardMode.CONNECTED
            auth.session != null -> TrackingConnectionCardMode.AWAITING_APPROVAL
            else -> TrackingConnectionCardMode.DISCONNECTED
        },
        credentialsConfigured = graph.mdbListTracker.auth.hasRequiredCredentials(),
        isLoading = status?.isBusy == true,
        connectedLabel = stringResource(Res.string.settings_mdblist_connected_as, auth.user?.username ?: stringResource(Res.string.settings_mdblist_account_fallback)),
        connectedDescription = stringResource(Res.string.settings_mdblist_connected_description),
        signInDescription = stringResource(Res.string.settings_mdblist_sign_in_description),
        finishSignInLabel = stringResource(Res.string.settings_mdblist_finish_sign_in),
        approvalDescription = stringResource(Res.string.settings_mdblist_approval_description),
        authorizationCode = auth.session?.userCode,
        connectLabel = stringResource(Res.string.settings_mdblist_connect),
        openLoginLabel = stringResource(Res.string.settings_mdblist_open_login),
        disconnectLabel = stringResource(Res.string.settings_mdblist_disconnect),
        missingCredentialsMessage = stringResource(Res.string.settings_mdblist_missing_credentials),
        syncLabel = stringResource(Res.string.settings_mdblist_sync_now),
        isSyncing = syncStatus?.isLoading == true,
        statusMessage = when {
            syncStatus?.isLoading == true -> stringResource(Res.string.settings_mdblist_syncing)
            auth.isAuthenticated && checkedAt != null -> stringResource(
                Res.string.settings_mdblist_last_synced, formatLocalDateTime(checkedAt))
            else -> null
        },
        errorMessage = if (status?.revokeFailed == true) stringResource(Res.string.settings_mdblist_revoke_failed)
            else mdbListAccountError(auth.error ?: status?.authError, status?.error ?: syncStatus?.error),
        websiteLabel = stringResource(Res.string.settings_mdblist_visit),
        websiteUrl = "https://mdblist.com",
        onConnectRequested = { graph.mdbListTracker.account.connect(auth.scope) },
        onResumeAuthorization = { graph.mdbListTracker.account.resumePolling(auth.scope) },
        onCancelAuthorization = { graph.mdbListTracker.account.cancel(auth.scope) },
        onDisconnect = { scope.launch { graph.mdbListTracker.account.disconnect(auth.scope) } },
        onSyncRequested = {
            scope.launch {
                graph.watchProgressSourceCoordinator.refreshProviderAndActiveSource(
                    profileId = auth.scope.profileId,
                    providerId = TrackingProviderId.MDBLIST,
                    refreshProvider = {
                        graph.mdbListTracker.store.checkScope(auth.scope)
                        graph.mdbListTracker.sync.refresh(TrackingRefreshIntent.USER_INITIATED)
                        graph.mdbListTracker.sync.state.value.let { it.scope == auth.scope && it.hasLoaded && it.error == null }
                    },
                )
            }
        },
        modifier = modifier,
    )
}

@Composable
private fun mdbListAccountError(auth: MdbListAuthError?, sync: MdbListSyncError?): String? =
    (auth?.messageResource() ?: sync?.messageResource())?.let { stringResource(it.resource) }
