package com.nuvio.app.core.ui

import coil3.ComponentRegistry
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.request.crossfade
import coil3.network.CacheStrategy
import coil3.network.NetworkFetcher
import okio.FileSystem

private const val ImageMemoryCacheBytes = 256L * 1024 * 1024
private const val ImageDiskCacheBytes = 512L * 1024 * 1024

internal val platformProvidesImageLoader: Boolean = false

internal fun ImageLoader.Builder.configurePlatformImageLoader(): ImageLoader.Builder {
    // Disable multi-frame alpha crossfades on desktop so scrolling through poster rows does not
    // continuously composite dozens of transitioning image layers on top of scroll frames.
    return crossfade(false).memoryCache {
        MemoryCache.Builder()
            .maxSizeBytes(ImageMemoryCacheBytes)
            .build()
    }.diskCache {
        DiskCache.Builder()
            .directory(FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "nuvio_custom_image_cache")
            .maxSizeBytes(ImageDiskCacheBytes)
            .build()
    }
}

internal fun ComponentRegistry.Builder.addPlatformDecoders(client: coil3.network.NetworkClient) {
    // Prefer HTTP/2 multiplexed OkHttp with direct disk-cache hits over HTTP/1.1 Ktor CIO on desktop.
    add(
        NetworkFetcher.Factory(
            networkClient = { client },
            cacheStrategy = { CacheStrategy.DEFAULT },
        ),
    )
    add(SkiaGifDecoder.Factory())
    add(SvgEmbeddedImageDecoder.Factory())
    add(HighQualitySkiaImageDecoder.Factory())
}
