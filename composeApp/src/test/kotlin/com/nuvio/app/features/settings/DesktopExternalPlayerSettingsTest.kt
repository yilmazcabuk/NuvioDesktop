package com.nuvio.app.features.settings

import com.nuvio.app.setWindowContent

import androidx.compose.runtime.collectAsState
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import com.nuvio.app.TestRemoteServices
import com.nuvio.app.WindowsAdapters
import com.nuvio.app.core.storage.DesktopStorage
import com.nuvio.app.core.ui.NuvioTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.settings_playback_external_player_app
import nuvio.composeapp.generated.resources.settings_playback_player_preference_external
import nuvio.composeapp.generated.resources.settings_playback_player_preference_internal
import org.jetbrains.compose.resources.stringResource
import org.junit.Rule

class DesktopExternalPlayerSettingsTest {
    private val testApp by lazy { WindowsAdapters(::TestRemoteServices) }

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun playerChoiceRequiresAnInstalledAppAndSurvivesReload() {
        val store = DesktopStorage.store("nuvio_player_settings")
        val keys = listOf("desktop_external_player_enabled", "desktop_external_player_id").map { testApp.graph.profileScopedKey.of(it) }
        val original = keys.associateWith(store::getString)
        try {
            testApp.graph.stores.playerSettingsStore.saveExternalPlayerEnabled(true)
            testApp.graph.stores.playerSettingsStore.saveExternalPlayerId("uninstalled")
            testApp.graph.playerSettingsRepository.onProfileChanged()
            assertFalse(testApp.graph.playerSettingsRepository.uiState.value.externalPlayerEnabled)

            lateinit var internal: String
            lateinit var external: String
            lateinit var appLabel: String
            compose.setWindowContent(testApp) {
                NuvioTheme {
                    internal = stringResource(Res.string.settings_playback_player_preference_internal)
                    external = stringResource(Res.string.settings_playback_player_preference_external)
                    appLabel = stringResource(Res.string.settings_playback_external_player_app)
                    PlaybackPlayerSettings(false, testApp.graph.playerSettingsRepository.uiState.collectAsState().value)
                }
            }
            compose.onNode(hasText(internal)).performClick()
            val player = testApp.desktopServices.externalPlayerPlatform.availablePlayers().lastOrNull()
            if (player == null) {
                compose.onNode(hasText(external)).assertIsNotEnabled()
                return
            }
            compose.onNode(hasText(external)).performClick()
            compose.onNode(hasText(appLabel)).performClick()
            compose.onNode(hasText(player.name) and isSelectable()).performClick()
            compose.runOnIdle {
                store.clearInMemory()
                testApp.graph.playerSettingsRepository.onProfileChanged()
                assertTrue(testApp.graph.playerSettingsRepository.uiState.value.externalPlayerEnabled)
                assertEquals(player.id, testApp.graph.playerSettingsRepository.uiState.value.externalPlayerId)
            }
        } finally {
            original.forEach { (key, value) -> store.putString(key, value) }
            testApp.graph.playerSettingsRepository.onProfileChanged()
        }
    }
}
