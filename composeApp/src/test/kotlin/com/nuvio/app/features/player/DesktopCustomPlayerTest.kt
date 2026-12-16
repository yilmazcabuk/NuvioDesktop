package com.nuvio.app.features.player

import com.nuvio.app.TestRemoteServices
import com.nuvio.app.WindowsAdapters
import com.nuvio.app.core.storage.DesktopStorage
import com.nuvio.app.features.player.desktop.DesktopHostOs
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

class DesktopCustomPlayerTest {
    private val testApp by lazy { WindowsAdapters(::TestRemoteServices) }

    private val request = ExternalPlayerPlaybackRequest(
        sourceUrl = "https://example.invalid/video%20clip?quality=hd&name=two",
        title = "A series",
        resumePositionMs = 12_500,
    )

    @Test
    fun customPlayerSurvivesReloadAndStaysOnThisDevice() = withPlayerFolder { folder ->
        val player = folder.binary("My player")
        val app = assertNotNull(testApp.desktopServices.externalPlayerPlatform.selectCustomPlayer(player))
        assertEquals("My player", app.name)
        assertFalse(app.supportsPlaybackOptions)
        testApp.graph.playerSettingsRepository.setExternalPlayerId(app.id)
        testApp.graph.playerSettingsRepository.setExternalPlayerEnabled(true)
        testApp.graph.playerSettingsRepository.setExternalPlayerForwardSubtitles(true)
        val payload = testApp.graph.stores.playerSettingsStore.exportToSyncPayload()
        assertTrue(payload.keys.none { it.startsWith("desktop_external_player") || it == "desktop_custom_player_path" })
        assertFalse(payload.toString().contains(player.path))
        testApp.graph.stores.playerSettingsStore.replaceFromSyncPayload(JsonObject(payload + mapOf(
            "desktop_custom_player_path" to JsonPrimitive(folder.resolve("other").path),
            "desktop_external_player_id" to JsonPrimitive("other"),
            "desktop_external_player_enabled" to JsonPrimitive(false),
        )))
        DesktopStorage.store("nuvio_player_settings").clearInMemory()
        testApp.graph.playerSettingsRepository.onProfileChanged()
        val state = testApp.graph.playerSettingsRepository.uiState.value
        assertTrue(state.externalPlayerEnabled)
        assertFalse(state.externalPlayerForwardSubtitles)
        assertTrue(state.canOpenExternally(emptyMap()))
        assertTrue(state.canOpenExternally(mapOf("Range" to "bytes=0-")))
        assertFalse(state.canOpenExternally(mapOf("Referer" to "https://example.invalid/")))
        assertEquals(app.id, state.externalPlayerId)
        assertEquals(player.path, testApp.graph.stores.playerSettingsStore.loadCustomPlayerPath())
        assertEquals(listOf(player.path, request.sourceUrl), command(app.id))
        assertEquals(app, testApp.desktopServices.externalPlayerPlatform.selectCustomPlayer(player))
        assertEquals(1, testApp.desktopServices.externalPlayerPlatform.availablePlayers(refresh = true).count { it.id == app.id })

        player.delete()
        assertEquals(ExternalPlayerIntentResult.NotConfigured, testApp.desktopServices.externalPlayerPlatform.buildIntent(request, app.id))
        testApp.graph.playerSettingsRepository.onProfileChanged()
        assertFalse(testApp.graph.playerSettingsRepository.uiState.value.externalPlayerEnabled)
    }

    @Test
    fun choosingABinaryOutsideSearchPathsKeepsItsOwnPlayerOptions() = withPlayerFolder { folder ->
        val mpv = folder.binary("mpv")
        val app = assertNotNull(testApp.desktopServices.externalPlayerPlatform.selectCustomPlayer(mpv))
        assertTrue(app.supportsPlaybackOptions)
        assertTrue(folder.name in app.name)
        assertEquals(mpv.path, command(app.id).first())
        assertTrue("--start=12.5" in command(app.id))
        assertNull(testApp.desktopServices.externalPlayerPlatform.selectCustomPlayer(folder))
        assertNull(testApp.desktopServices.externalPlayerPlatform.selectCustomPlayer(folder.resolve("missing")))
        assertNull(testApp.desktopServices.externalPlayerPlatform.selectCustomPlayer(File("relative")))
        assertEquals(mpv.path, testApp.graph.stores.playerSettingsStore.loadCustomPlayerPath())

        val other = folder.binary("Other & viewer")
        val replacement = assertNotNull(testApp.desktopServices.externalPlayerPlatform.selectCustomPlayer(other))
        assertEquals(listOf(other.path, request.sourceUrl), command(replacement.id))
        assertEquals(ExternalPlayerIntentResult.NotConfigured, testApp.desktopServices.externalPlayerPlatform.buildIntent(request, app.id))
    }

    private fun command(id: String): List<String> {
        val result = assertIs<ExternalPlayerIntentResult.Success>(testApp.desktopServices.externalPlayerPlatform.buildIntent(request, id))
        return assertIs<DesktopPlayerIntent>(result.intent).command
    }

    private fun File.binary(name: String): File {
        val file = resolve(if (DesktopHostOs.current == DesktopHostOs.WINDOWS) "$name.exe" else name)
        file.createNewFile()
        file.setExecutable(true)
        return file
    }

    private fun withPlayerFolder(test: (File) -> Unit) {
        val folder = createTempDirectory("Player path ").toFile()
        val store = DesktopStorage.store("nuvio_player_settings")
        val keys = listOf(
            "desktop_external_player_enabled",
            "desktop_external_player_id",
            "desktop_custom_player_path",
            "external_player_forward_subtitles",
        ).map { testApp.graph.profileScopedKey.of(it) }
        val original = keys.associateWith(store::getString)
        try {
            testApp.graph.playerSettingsRepository.onProfileChanged()
            test(folder)
        } finally {
            original.forEach { (key, value) -> store.putString(key, value) }
            testApp.graph.playerSettingsRepository.onProfileChanged()
            folder.deleteRecursively()
        }
    }
}
