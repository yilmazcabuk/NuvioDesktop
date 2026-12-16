package com.nuvio.app.features.home

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.NuvioReorderableLazyColumn
import java.util.concurrent.ConcurrentHashMap
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HomePrefetchTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun preparesTheNextRowWithoutMeasuringTheWholeList() {
        val state = LazyListState()
        val measured = ConcurrentHashMap.newKeySet<Int>()
        compose.setContent {
            // Use Compose's test clock for the same frame budget used in production.
            ProvideHomePrefetch(nanoTime = { compose.mainClock.currentTime * 1_000_000L }) {
                NuvioReorderableLazyColumn(
                    state = state,
                    onReorder = null,
                    itemSpacing = 0.dp,
                    modifier = Modifier.size(600.dp, 500.dp),
                ) {
                    items(32) { index ->
                        Spacer(Modifier.size(600.dp, 350.dp).onSizeChanged { measured += index })
                    }
                }
            }
        }
        compose.waitUntil(timeoutMillis = 5_000) { 2 in measured }
        compose.runOnIdle {
            assertEquals(listOf(0, 1), state.layoutInfo.visibleItemsInfo.map { it.index })
            assertTrue(2 in measured, "Measured rows: $measured")
            assertTrue(measured.none { it > 2 })
        }
    }
}
