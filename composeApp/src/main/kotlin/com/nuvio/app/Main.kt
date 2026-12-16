package com.nuvio.app

import com.nuvio.app.core.ui.DesktopImageNetworkClient
import com.nuvio.app.features.servers.plex.PlexArtworkInterceptor
import com.nuvio.app.features.servers.silo.SiloArtworkInterceptor

fun main(args: Array<String>) {
    val runtime = WindowsAdapters()
    val servers = lazy { runtime.graph.serverRepository }
    val images = ImageServices(DesktopImageNetworkClient(), listOf(PlexArtworkInterceptor(servers), SiloArtworkInterceptor(servers)))
    launchWindowsApplication(args, runtime.graph, images, runtime.desktopServices)
}
