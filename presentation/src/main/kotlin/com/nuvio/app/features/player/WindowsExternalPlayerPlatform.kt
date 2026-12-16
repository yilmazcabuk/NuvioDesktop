package com.nuvio.app.features.player

import com.nuvio.app.features.addons.AddonEventDispatcherWorkflow
import com.nuvio.app.features.player.desktop.DesktopHostOs
import com.nuvio.app.features.player.desktop.DesktopPlaybackUserAgent
import com.nuvio.app.features.profiles.ProfileRepositoryWorkflow
import com.nuvio.app.features.tracking.TrackingScrobbleCoordinatorWorkflow
import com.nuvio.app.features.watchprogress.WatchProgressRepositoryWorkflow
import java.awt.FileDialog
import java.awt.Frame
import java.awt.KeyboardFocusManager
import java.io.File
import java.net.URI

class ExternalPlayerPlatform(
    private val addonEventDispatcherRef: Lazy<AddonEventDispatcherWorkflow>,
    private val profileRepositoryRef: Lazy<ProfileRepositoryWorkflow>,
    private val playerSettingsStore: PlayerSettingsStore,
    private val trackingScrobbleCoordinatorRef: Lazy<TrackingScrobbleCoordinatorWorkflow>,
    private val watchProgressRepositoryRef: Lazy<WatchProgressRepositoryWorkflow>,
) {
    fun defaultPlayerId(): String? = null

    @Volatile
    private var handlers: List<VideoHandler>? = null

    private fun players(refresh: Boolean = false): List<InstalledPlayer> {
        val registered = if (refresh) null else handlers
        val current = registered ?: registeredVideoPlayers().also { handlers = it }
        val installed = installedPlayers(DesktopHostOs.current, handlers = current)
        val custom = playerSettingsStore.loadCustomPlayerPath()?.let { customPlayer(File(it)) } ?: return installed
        return installed.filterNot { it.executable == custom.executable } + custom
    }

    private fun customPlayer(file: File): InstalledPlayer? {
        val name = if (file.extension.lowercase() in setOf("app", "exe")) file.nameWithoutExtension else file.name
        return VideoHandler(file, name).toPlayer(DesktopHostOs.current, custom = true)
    }

    internal fun selectCustomPlayer(file: File): ExternalPlayerApp? {
        val player = customPlayer(file) ?: return null
        players().firstOrNull { it.executable == player.executable }?.let { return it.app }
        playerSettingsStore.saveCustomPlayerPath(file.absolutePath)
        return player.app
    }

    fun chooseCustomPlayer(title: String): ExternalPlayerApp? {
        val owner = KeyboardFocusManager.getCurrentKeyboardFocusManager().activeWindow as? Frame
        val dialog = FileDialog(owner, title, FileDialog.LOAD)
        try {
                dialog.setFilenameFilter { _, name -> name.endsWith(".exe", ignoreCase = true) }
            dialog.isVisible = true
            val file = dialog.files.firstOrNull() ?: return null
            return requireNotNull(selectCustomPlayer(file))
        } finally {
            dialog.dispose()
        }
    }

    fun availablePlayers(refresh: Boolean = false): List<ExternalPlayerApp> =
        players(refresh).map { it.app }

    fun open(
        request: ExternalPlayerPlaybackRequest,
        playerId: String?,
    ): ExternalPlayerOpenResult = when (val intent = buildIntent(request, playerId)) {
        ExternalPlayerIntentResult.NotConfigured -> ExternalPlayerOpenResult.NotConfigured
        ExternalPlayerIntentResult.Failed -> ExternalPlayerOpenResult.Failed
        is ExternalPlayerIntentResult.Success -> {
            val process = launchExternalPlayer(
                addonEventDispatcherRef.value,
                profileRepositoryRef.value,
                trackingScrobbleCoordinatorRef.value,
                watchProgressRepositoryRef.value,
                intent.intent,
            ) { result ->
                result?.let { recordExternalPlaybackProgress(
                    addonEventDispatcherRef.value,
                    profileRepositoryRef.value,
                    trackingScrobbleCoordinatorRef.value,
                    watchProgressRepositoryRef.value,
                    it,
                    null,
                ) }
            }
            if (process != null) ExternalPlayerOpenResult.Opened else ExternalPlayerOpenResult.Failed
        }
    }

    fun buildIntent(
        request: ExternalPlayerPlaybackRequest,
        playerId: String?,
    ): ExternalPlayerIntentResult {
        val player = players().firstOrNull { playerId == null || it.app.id == playerId }
            ?: return ExternalPlayerIntentResult.NotConfigured
        val command = player.command(request) ?: return ExternalPlayerIntentResult.Failed
        return ExternalPlayerIntentResult.Success(DesktopPlayerIntent(command, player.protocol, request))
    }
}

class InstalledPlayer(
    app: ExternalPlayerApp,
    val executable: File,
    private val os: DesktopHostOs,
    private val arguments: List<String> = emptyList(),
    val protocol: String? = app.id,
) {
    val app = app.copy(
        supportedHeaders = when (protocol) {
            "mpv" -> setOf("user-agent", "referer", "referrer", "origin")
            "vlc" -> setOf("user-agent", "referer", "referrer")
            else -> emptySet()
        },
    )

    fun command(request: ExternalPlayerPlaybackRequest): List<String>? {
        val source = request.sourceUrl.trim()
        val uri = runCatching { URI(source) }.getOrNull() ?: return null
        val media = when (uri.scheme?.lowercase()) {
            "http", "https" -> source.takeIf { uri.host != null }
            "file" -> localPath(source)
            else -> null
        } ?: return null
        if (!app.acceptsHeaders(request.sourceHeaders)) return null
        if (!app.supportsPlaybackOptions) {
            return listOf(executable.absolutePath) + arguments + media
        }
        val headers = sanitizePlaybackHeaders(request.sourceHeaders).mapKeys { it.key.lowercase() }
        val userAgent = DesktopPlaybackUserAgent.userAgent(headers)
        val referrer = headers["referer"] ?: headers["referrer"]
        val isMpv = protocol == "mpv"
        val start = request.resumePositionMs.takeIf { it > 0 }?.div(1000.0)
        val title = request.buildPlayerTitle(includeEpisodeTitle = true).filterNot(Char::isISOControl)
        val subtitles = request.subtitles.orEmpty().mapNotNull { localPath(it.url) }.distinct()
        return buildList {
            add(executable.absolutePath)
            if (isMpv) {
                add("--no-terminal")
                if (title.isNotBlank()) add("--force-media-title=$title")
                if (start != null) add("--start=$start")
                if (userAgent != null) add("--user-agent=$userAgent")
                if (referrer != null) add("--referrer=$referrer")
                headers["origin"]?.let { add("--http-header-fields-append=Origin: $it") }
                subtitles.forEach { add("--sub-file=$it") }
            } else {
                add("--no-one-instance")
                add("--play-and-exit")
                if (title.isNotBlank()) add("--meta-title=$title")
                if (start != null) add("--start-time=$start")
                if (referrer != null) add("--http-referrer=$referrer")
                subtitles.firstOrNull()?.let { add("--sub-file=$it") }
            }
            add("--")
            add(media)
            if (!isMpv && userAgent != null) add(":http-user-agent=$userAgent")
        }
    }

    private fun localPath(url: String): String? =
        runCatching { File(URI(url)) }.getOrNull()?.takeIf(File::isFile)?.absolutePath
}
