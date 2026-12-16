package com.nuvio.app.features.downloads

import com.nuvio.app.features.p2p.P2pStreamRequest
import com.nuvio.app.features.p2p.StreamingEngine
import com.nuvio.app.features.p2p.canonicalP2pInfoHash
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val torrentLocksGuard = Mutex()
private val torrentLocks = mutableMapOf<String, Mutex>()

private suspend fun torrentLock(infoHash: String): Mutex = torrentLocksGuard.withLock {
    torrentLocks.getOrPut(canonicalP2pInfoHash(infoHash)) { Mutex() }
}

suspend fun <T> transferFromTorrentStream(
    downloadTorrentStatsStore: DownloadTorrentStatsStore,
    streamingEngine: StreamingEngine,
    item: DownloadItem,
    source: DownloadTorrentSource,
    partialBytes: () -> Long,
    transfer: suspend (streamUrl: String) -> T,
): T {
    val request = P2pStreamRequest(
        infoHash = source.infoHash,
        fileIdx = source.fileIdx,
        filename = source.filename,
        trackers = source.trackers,
    )
    val lock = torrentLock(source.infoHash)
    if (!lock.tryLock()) {
        downloadTorrentStatsStore.setQueued(item.id, true)
        try {
            lock.lock()
        } finally {
            downloadTorrentStatsStore.setQueued(item.id, false)
        }
    }
    try {
        while (true) {
            val startingBytes = partialBytes()
            val stream = streamingEngine.openDownloadStream(request)
            try {
                return coroutineScope {
                    val sampler = launch {
                        while (true) {
                            streamingEngine.downloadStreamStats(stream.id)?.let { stats ->
                                downloadTorrentStatsStore.update(item.id, stats)
                            }
                            delay(1_000L)
                        }
                    }
                    try {
                        transfer(stream.url)
                    } finally {
                        sampler.cancel()
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                if (partialBytes() <= startingBytes) throw error
            } finally {
                streamingEngine.closeDownloadStream(stream.id)
            }
        }
    } finally {
        downloadTorrentStatsStore.remove(item.id)
        lock.unlock()
    }
}
