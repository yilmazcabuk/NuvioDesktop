package com.nuvio.app.core.sync

import kotlinx.coroutines.flow.Flow

enum class AppVisibility {
    Foreground,
    Background,
}

fun interface VisibilityEvents {
    fun events(): Flow<AppVisibility>
}
