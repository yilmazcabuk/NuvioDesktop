package com.nuvio.app.features.player

import co.touchlab.kermit.Logger
import com.nuvio.app.features.addons.AddonEventDispatcherWorkflow
import com.nuvio.app.features.profiles.ProfileRepositoryWorkflow
import com.nuvio.app.features.tracking.TrackingScrobbleCoordinatorWorkflow
import com.nuvio.app.features.watchprogress.WatchProgressRepositoryWorkflow
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus

class DesktopPlayerIntent(
    val command: List<String>,
    val protocol: String?,
    val request: ExternalPlayerPlaybackRequest,
) {
    fun monitor(): PlaybackMonitor? = when (protocol) {
        "mpv" -> MpvPlaybackMonitor(request)
        "vlc" -> VlcPlaybackMonitor(request)
        else -> null
    }
}

fun launchExternalPlayer(
    addonEventDispatcher: AddonEventDispatcherWorkflow,
    profileRepository: ProfileRepositoryWorkflow,
    trackingScrobbleCoordinator: TrackingScrobbleCoordinatorWorkflow,
    watchProgressRepository: WatchProgressRepositoryWorkflow,
    intent: Any,
    onResult: suspend (ExternalPlaybackResult?) -> Unit,
): Process? {
    if (intent !is DesktopPlayerIntent) return null
    val scope = watchProgressRepository.accountScopeSnapshot() + Dispatchers.Main
    val session = intent.request.playbackSession
    val monitor = session?.let { intent.monitor() }
    val builder = ProcessBuilder(intent.command)
        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
        .redirectError(ProcessBuilder.Redirect.DISCARD)
    val process = try {
        monitor?.configure(builder)
        builder.start()
    } catch (_: Exception) {
        monitor?.close()
        return null
    }
    if (session == null || monitor == null) {
        process.onExit().thenRun { scope.launch { onResult(null) } }
        return process
    }
    scope.launch(start = CoroutineStart.UNDISPATCHED) {
        val tracker = ExternalPlaybackTracker(
            lazy { addonEventDispatcher },
            lazy { profileRepository },
            lazy { trackingScrobbleCoordinator },
            lazy { watchProgressRepository },
            session,
            this,
        )
        monitor.use {
            monitor.samples(process).collect { tracker.update(it) }
        }
        onResult(tracker.finish())
    }
    return process
}

private fun PlaybackMonitor.samples(process: Process) = channelFlow {
    observe(process) { trySend(it) }
}.flowOn(Dispatchers.IO).catch { failure ->
    if (failure !is Exception) throw failure
    Logger.withTag("ExternalPlayer").w { "Progress tracking stopped: ${failure.javaClass.simpleName}" }
}
