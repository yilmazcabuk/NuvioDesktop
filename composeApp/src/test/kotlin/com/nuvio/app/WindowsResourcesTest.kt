package com.nuvio.app

import com.nuvio.app.core.ui.WindowFonts
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.rules.TemporaryFolder

class WindowsResourcesTest {
    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun incompleteLocalFontsKeepComposeAndPlayerFallbacks() {
        val folder = temp.newFolder().toPath()
        Files.writeString(folder.resolve("SFPRODISPLAYREGULAR.OTF"), "invalid")
        val bundled = requireNotNull(javaClass.getResourceAsStream(
            "/composeResources/nuvio.composeapp.generated.resources/font/jetbrains_sans_bold.ttf",
        ))
        bundled.use { Files.copy(it, folder.resolve("SF-Mono-Bold.otf")) }
        val fonts = WindowFonts(folder)
        assertNull(fonts.display)
        assertNull(fonts.mono)
        assertTrue(fonts.playerAssets().isEmpty())
        assertTrue(fonts.playerCss().isEmpty())
    }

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
