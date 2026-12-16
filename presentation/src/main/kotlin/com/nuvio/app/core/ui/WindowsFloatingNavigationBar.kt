package com.nuvio.app.core.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.nuvio.app.features.settings.NavBarStyle
import dev.chrisbanes.haze.HazeState

internal val floatingNavigationGlowSupported: Boolean = true

@Composable
internal fun FloatingNavigationBar(
    items: List<FloatingNavigationItem>,
    modifier: Modifier = Modifier,
    scrollState: NuvioNavBarScrollState? = null,
    hazeState: HazeState? = null,
    contentPadding: PaddingValues = floatingNavigationBarPadding(),
    compactSize: Boolean = false,
    glowEnabled: Boolean = true,
) {
    DesktopNavigationBar(
        items = items,
        modifier = modifier,
        scrollState = scrollState,
        hazeState = hazeState,
        contentPadding = contentPadding,
        navBarStyle = if (compactSize || scrollState?.labelVisibility == 0f) NavBarStyle.COMPACT else NavBarStyle.EXPANDED,
        glowEnabled = glowEnabled,
    )
}
