package com.nuvio.app

import com.nuvio.app.features.watched.WatchedItem
import com.nuvio.app.features.watchprogress.WatchProgressEntry
import com.nuvio.app.features.watching.sync.ProgressSyncAdapter
import com.nuvio.app.features.watching.sync.WatchedSyncAdapter

internal class TestRemoteServices(private val delegate: RemoteServices) : RemoteServices by delegate {
    @Volatile var onProgress: ((Collection<WatchProgressEntry>) -> Unit)? = null
    @Volatile var onWatched: ((Collection<WatchedItem>) -> Unit)? = null

    override val progressSync = object : ProgressSyncAdapter by delegate.progressSync {
        override suspend fun push(profileId: Int, entries: Collection<WatchProgressEntry>) {
            onProgress?.invoke(entries) ?: delegate.progressSync.push(profileId, entries)
        }
    }

    override val watchedSync = object : WatchedSyncAdapter by delegate.watchedSync {
        override suspend fun push(profileId: Int, items: Collection<WatchedItem>) {
            onWatched?.invoke(items) ?: delegate.watchedSync.push(profileId, items)
        }
    }
}

internal fun androidx.compose.ui.test.junit4.ComposeContentTestRule.setWindowContent(
    runtime: WindowsAdapters = WindowsAdapters(),
    content: @androidx.compose.runtime.Composable () -> Unit,
) {
    setContent {
        androidx.compose.runtime.CompositionLocalProvider(
            LocalGraph provides runtime.graph,
            LocalDesktop provides runtime.desktopServices,
            content = content,
        )
    }
}
