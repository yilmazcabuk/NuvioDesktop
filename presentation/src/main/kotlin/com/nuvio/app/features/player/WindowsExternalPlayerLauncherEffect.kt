package com.nuvio.app.features.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import com.nuvio.app.core.ui.NuvioToastController
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.external_player_failed
import org.jetbrains.compose.resources.getString

@Composable
fun rememberExternalPlayerLauncher(
    onResult: (ExternalPlaybackResult?) -> Unit,
): (ExternalPlayerIntentResult.Success) -> Boolean {
    val screenGraph = com.nuvio.app.LocalGraph.current
    val scope = rememberCoroutineScope()
    val currentResult by rememberUpdatedState(onResult)
    return { intentResult ->
        val process = launchExternalPlayer(
            screenGraph.addonEventDispatcher,
            screenGraph.profileRepository,
            screenGraph.trackingScrobbleCoordinator,
            screenGraph.watchProgressRepository,
            intentResult.intent,
        ) { result ->
            if (scope.isActive) {
                currentResult(result)
            } else if (result != null) {
                recordExternalPlaybackProgress(
                    screenGraph.addonEventDispatcher,
                    screenGraph.profileRepository,
                    screenGraph.trackingScrobbleCoordinator,
                    screenGraph.watchProgressRepository,
                    result,
                    null,
                )
            }
        }
        process?.onExit()?.thenAccept { finished ->
            scope.launch {
                if (finished.exitValue() in 1..4) {
                    screenGraph.nuvioToastController.show(getString(Res.string.external_player_failed))
                }
            }
        }
        process != null
    }
}
