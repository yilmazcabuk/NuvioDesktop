package com.nuvio.app

import kotlin.test.Test
import kotlin.test.assertNotNull

class WindowsResourcesTest {
    @Test
    fun playerCanLoadControlsAndComposeFontsFromClasspath() {
        val resources = listOf(
            "/player-ui/controls.html",
            "/player-ui/controls.js",
            "/composeResources/nuvio.composeapp.generated.resources/font/jetbrains_sans_regular.ttf",
        )
        resources.forEach { path -> assertNotNull(javaClass.getResource(path), path) }
    }
}
