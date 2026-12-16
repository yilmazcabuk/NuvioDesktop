package com.nuvio.app.features.settings

import com.nuvio.app.setWindowContent

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.nuvio.app.TestRemoteServices
import com.nuvio.app.WindowsAdapters
import com.nuvio.app.core.storage.DesktopStorage
import com.nuvio.app.core.ui.NuvioTheme
import com.nuvio.app.features.details.MetaScreenBackgroundMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.settings_meta_background_mode_cinematic
import nuvio.composeapp.generated.resources.settings_meta_background_mode_dominant
import nuvio.composeapp.generated.resources.settings_meta_background_mode_normal
import org.jetbrains.compose.resources.getString
import org.junit.Rule

class HomeBackgroundSettingsTest {
    private val testApp by lazy { WindowsAdapters(::TestRemoteServices) }

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun heroBackgroundDefaultsToNormalAndRestoresSavedModes() {
        val store = DesktopStorage.store("nuvio_poster_card_style")
        val key = testApp.graph.profileScopedKey.of("poster_card_style")
        val original = store.getString(key)
        val repository = testApp.graph.posterCardStyleRepository
        val cinematic = runBlocking { getString(Res.string.settings_meta_background_mode_cinematic) }
        val dominant = runBlocking { getString(Res.string.settings_meta_background_mode_dominant) }
        val normal = runBlocking { getString(Res.string.settings_meta_background_mode_normal) }
        var heroEnabled by mutableStateOf(false)
        try {
            store.remove(key)
            repository.onProfileChanged()
            assertEquals(MetaScreenBackgroundMode.Normal, repository.uiState.value.homeBackgroundMode)
            store.putString(key, "{}")
            repository.onProfileChanged()
            compose.setWindowContent(testApp) {
                NuvioTheme {
                    LazyColumn {
                        homescreenSettingsContent(
                            testApp.graph.homeCatalogSettingsRepository,
                            testApp.graph.posterCardStyleRepository,
                            isTablet = true,
                            heroEnabled = heroEnabled,
                            showCatalogType = false,
                            hideUnreleasedContent = false,
                            items = emptyList(),
                        )
                    }
                }
            }
            compose.onNodeWithText(cinematic).assertDoesNotExist()
            compose.runOnIdle { heroEnabled = true }
            compose.onNodeWithText(normal).assertIsSelected()
            for ((label, mode) in listOf(
                dominant to MetaScreenBackgroundMode.DominantColor,
                cinematic to MetaScreenBackgroundMode.Cinematic,
            )) {
                compose.onNodeWithText(label).performClick().assertIsSelected()
                compose.runOnIdle {
                    store.clearInMemory()
                    repository.onProfileChanged()
                    assertEquals(mode, repository.uiState.value.homeBackgroundMode)
                }
            }
        } finally {
            store.putString(key, original)
            repository.onProfileChanged()
        }
    }
}
