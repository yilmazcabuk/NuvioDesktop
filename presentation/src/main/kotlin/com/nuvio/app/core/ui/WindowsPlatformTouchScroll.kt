package com.nuvio.app.core.ui

import androidx.compose.ui.Modifier
import com.nuvio.app.windowsTouchScroll

internal fun Modifier.platformTouchScroll(platformTouchScrollState: PlatformTouchScrollState): Modifier = windowsTouchScroll(platformTouchScrollState)
