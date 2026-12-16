package com.nuvio.app

import com.nuvio.app.features.watched.WatchedItem
import com.nuvio.app.features.watchprogress.WatchProgressEntry
import com.nuvio.app.features.watching.sync.ProgressSyncAdapter
import com.nuvio.app.features.watching.sync.WatchedSyncAdapter

import org.junit.platform.launcher.LauncherSession
import org.junit.platform.launcher.LauncherSessionListener

class WindowsTestSession : LauncherSessionListener {
    override fun launcherSessionOpened(session: LauncherSession) {
        installDesktopGraph(ApplicationGraph(WindowsAdapters(TestRemoteServices)))
    }
}

internal object TestRemoteServices : RemoteServices by WindowsRemoteServices {
    @Volatile var onProgress: ((Collection<WatchProgressEntry>) -> Unit)? = null
    @Volatile var onWatched: ((Collection<WatchedItem>) -> Unit)? = null

    override val progressSync = object : ProgressSyncAdapter by WindowsRemoteServices.progressSync {
        override suspend fun push(profileId: Int, entries: Collection<WatchProgressEntry>) {
            onProgress?.invoke(entries) ?: WindowsRemoteServices.progressSync.push(profileId, entries)
        }
    }

    override val watchedSync = object : WatchedSyncAdapter by WindowsRemoteServices.watchedSync {
        override suspend fun push(profileId: Int, items: Collection<WatchedItem>) {
            onWatched?.invoke(items) ?: WindowsRemoteServices.watchedSync.push(profileId, items)
        }
    }
}
