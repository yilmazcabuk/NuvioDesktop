package com.nuvio.app

import com.nuvio.app.core.ui.DesktopImageNetworkClient
import com.nuvio.app.features.servers.plex.PlexArtworkInterceptor
import com.nuvio.app.features.servers.silo.SiloArtworkInterceptor

fun main(args: Array<String>) {
    val graph = ApplicationGraph(WindowsAdapters())
    installDesktopGraph(graph)
    val images = ImageServices(DesktopImageNetworkClient, listOf(PlexArtworkInterceptor(), SiloArtworkInterceptor()))
    launchWindowsApplication(args, graph, images)
}
