package com.nuvio.app.features.home.components

import com.nuvio.app.core.storage.Storage
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.isSuccess
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

// How many decoded gif bytes we're willing to keep on disk between app runs.
private const val MAX_DISK_CACHE_FILES = 200

// Disk-persisted cache of raw gif bytes, so a gif that was ever hovered doesn't need to hit
// the network again on the next app launch - only the very first hover ever pays network cost.
private fun gifDiskCacheDir(storage: com.nuvio.app.core.storage.Storage): Path {
    return storage.cacheDir.resolve("gif-cache").also {
        runCatching { Files.createDirectories(it) }
    }
}

private fun gifDiskCacheFile(storage: Storage, url: String): Path {
    val hash = MessageDigest.getInstance("SHA-256")
        .digest(url.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
    return gifDiskCacheDir(storage).resolve("$hash.gif")
}

private fun readGifDiskCache(storage: Storage, url: String): ByteArray? = runCatching {
    val file = gifDiskCacheFile(storage, url)
    if (Files.exists(file)) Files.readAllBytes(file) else null
}.getOrNull()

private fun writeGifDiskCache(storage: Storage, url: String, bytes: ByteArray) {
    runCatching {
        val target = gifDiskCacheFile(storage, url)
        Files.createDirectories(target.parent)
        val pending = Files.createTempFile(target.parent, target.fileName.toString(), ".part")
        try {
            Files.write(pending, bytes)
            runCatching {
                Files.move(pending, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            }.getOrElse {
                Files.move(pending, target, StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            Files.deleteIfExists(pending)
        }
        trimGifDiskCache(storage)
    }
}

// Best-effort LRU trim so the cache folder doesn't grow unbounded over many app sessions.
private fun trimGifDiskCache(storage: Storage) {
    runCatching {
        val files = Files.list(gifDiskCacheDir(storage)).use { it.toList() }
        if (files.size <= MAX_DISK_CACHE_FILES) return
        files
            .sortedBy { runCatching { Files.getLastModifiedTime(it) }.getOrNull() }
            .take(files.size - MAX_DISK_CACHE_FILES)
            .forEach { runCatching { Files.deleteIfExists(it) } }
    }
}

class WindowsCollectionImageSource(
    private val storage: Storage,
) : CollectionImageSource {
    private val desktopGifHttpClient by lazy {
        HttpClient(CIO) {
            followRedirects = true
            engine {
                requestTimeout = 15_000
            }
        }
    }

    override fun read(url: String) = readGifDiskCache(storage, url)
    override fun write(url: String, bytes: ByteArray) = writeGifDiskCache(storage, url, bytes)
    override fun invalidate(url: String) {
        runCatching { Files.deleteIfExists(gifDiskCacheFile(storage, url)) }
    }

    override suspend fun download(url: String): ByteArray? {
        val response = desktopGifHttpClient.get(url) {
            header(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36",
            )
        }
        if (!response.status.isSuccess()) return null
        return response.body<ByteArray>()
    }
}
