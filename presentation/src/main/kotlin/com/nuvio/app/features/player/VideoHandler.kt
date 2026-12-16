package com.nuvio.app.features.player

import com.nuvio.app.features.player.desktop.DesktopHostOs
import java.io.File
import java.util.UUID

data class VideoHandler(
    val executable: File,
    val name: String,
    val arguments: List<String> = emptyList(),
)

fun registeredVideoPlayers(): List<VideoHandler> = when (DesktopHostOs.current) {
    DesktopHostOs.WINDOWS -> windowsVideoPlayers()
    DesktopHostOs.UNKNOWN -> emptyList()
}

fun installedPlayers(
    os: DesktopHostOs,
    environment: Map<String, String> = System.getenv(),
    home: File = File(System.getProperty("user.home")),
    handlers: List<VideoHandler> = emptyList(),
): List<InstalledPlayer> {
    val searchPath = environment["PATH"].orEmpty().split(File.pathSeparatorChar)
        .map(::File).filter(File::isAbsolute)
    val players = buildList {
        add(ExternalPlayerApp("mpv", "mpv"))
        add(ExternalPlayerApp("vlc", "VLC"))
    }
    val known = players.mapNotNull { app ->
        val binary = app.id
        val candidates = buildList {
            when (os) {
                DesktopHostOs.WINDOWS -> {
                    val path = if (app.id == "vlc") "VideoLAN/VLC/vlc.exe" else "mpv/mpv.exe"
                    listOf("ProgramFiles", "ProgramFiles(x86)", "ProgramW6432").forEach { key ->
                        environment[key]?.let { add(File(it, path)) }
                    }
                    environment["LOCALAPPDATA"]?.let { add(File(it, "Programs/$path")) }
                    add(File(home, "scoop/apps/${app.id}/current/${app.id}.exe"))
                }
                DesktopHostOs.UNKNOWN -> Unit
            }
            val name = if (os == DesktopHostOs.WINDOWS) "$binary.exe" else binary
            searchPath.forEach { add(File(it, name)) }
        }
        candidates.firstOrNull { it.isAbsolute && it.isFile && it.canExecute() }
            ?.let { InstalledPlayer(app, it, os) }
    }
    val discovered = handlers.mapNotNull { it.toPlayer(os) }.sortedBy { it.app.name.lowercase() }
    return (known + discovered).distinctBy { it.app.id }
}

fun VideoHandler.toPlayer(os: DesktopHostOs, custom: Boolean = false): InstalledPlayer? {
    if (!executable.isAbsolute) return null
    if (os == DesktopHostOs.WINDOWS && !executable.extension.equals("exe", true)) return null
    val file = executable.takeIf { it.isFile && it.canExecute() } ?: return null
    val protocol = when (file.name.lowercase().removeSuffix(".exe")) {
        "mpv" -> "mpv"
        "vlc" -> "vlc"
        else -> null
    }
    val key = (listOf(file.absolutePath) + arguments).joinToString("\u0000")
    val keyId = UUID.nameUUIDFromBytes(key.encodeToByteArray())
    val id = if (custom) "custom-$keyId" else protocol ?: "app-$keyId"
    val label = when (protocol) {
        "mpv" -> "mpv"
        "vlc" -> "VLC"
        else -> name
    }
    val displayName = if (custom && protocol != null) "$label (${executable.parentFile.name})" else label
    val app = ExternalPlayerApp(id, displayName)
    return InstalledPlayer(app, file, os, arguments, protocol)
}
