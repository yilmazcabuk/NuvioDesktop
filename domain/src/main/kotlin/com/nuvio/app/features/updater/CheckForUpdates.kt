package com.nuvio.app.features.updater

data class AppUpdate(
    val tag: String,
    val title: String,
    val notes: String,
    val releaseUrl: String?,
    val assetName: String,
    val assetUrl: String,
    val assetSizeBytes: Long?,
)

data class AppUpdateAssetSelector(
    val fileExtensions: List<String>,
    val contentTypes: List<String> = emptyList(),
    val preferredNameFragments: List<String> = emptyList(),
    val fallbackNameFragments: List<String> = emptyList(),
)

data class Release(
    val tagName: String? = null,
    val name: String? = null,
    val body: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val htmlUrl: String? = null,
    val assets: List<AppUpdateAssetCandidate> = emptyList(),
)

class NoChannelReleaseException : IllegalStateException()

data class AppUpdateAssetCandidate(
    val name: String,
    val downloadUrl: String,
    val size: Long? = null,
    val contentType: String? = null,
)

fun selectBestUpdateAsset(
    assets: List<AppUpdateAssetCandidate>,
    selector: AppUpdateAssetSelector,
): AppUpdateAssetCandidate? {
    val updateAssets = assets.filter { asset ->
        selector.fileExtensions.any { extension -> asset.name.endsWith(extension, ignoreCase = true) } ||
            selector.contentTypes.any { it.equals(asset.contentType, ignoreCase = true) }
    }
    if (updateAssets.isEmpty()) return null
    if (updateAssets.size == 1) return updateAssets.first()

    for (fragment in selector.preferredNameFragments) {
        updateAssets.firstOrNull { it.name.contains(fragment, ignoreCase = true) }?.let { return it }
    }
    return updateAssets.firstOrNull { asset ->
        selector.fallbackNameFragments.any { asset.name.contains(it, ignoreCase = true) }
    } ?: updateAssets.first()
}

fun interface ReleaseRepository {
    suspend fun releases(channel: UpdateChannel): List<Release>
}

class CheckForUpdates(
    private val repository: ReleaseRepository,
    private val selector: AppUpdateAssetSelector,
) {
    suspend operator fun invoke(channel: UpdateChannel): Result<AppUpdate> = try {
        val releases = repository.releases(channel)
        Result.success(selectUpdate(releases, channel, selector) ?: throw NoChannelReleaseException())
    } catch (cancelled: java.util.concurrent.CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }
}

fun selectUpdate(
    releases: List<Release>,
    channel: UpdateChannel,
    selector: AppUpdateAssetSelector,
): AppUpdate? {
    val eligibleReleases = ReleaseSelector.eligibleReleases(releases, channel)
    val releasesToCheck = if (channel == UpdateChannel.ALL_RELEASES) {
        eligibleReleases.take(1)
    } else {
        eligibleReleases
    }
    return releasesToCheck.firstNotNullOfOrNull { release ->
        val asset = selectBestUpdateAsset(
            assets = release.assets,
            selector = selector,
        ) ?: return@firstNotNullOfOrNull null
        val tag = if (channel == UpdateChannel.ALL_RELEASES) {
            release.tagName?.takeIf(String::isNotBlank)
                ?: release.name?.takeIf(String::isNotBlank)
                ?: return@firstNotNullOfOrNull null
        } else {
            release.tagName?.takeIf { VersionUtils.parse(it) != null }
                ?: release.name.orEmpty()
        }
        AppUpdate(
            tag = tag,
            title = release.name?.takeIf { it.isNotBlank() } ?: tag,
            notes = release.body.orEmpty(),
            releaseUrl = release.htmlUrl,
            assetName = asset.name,
            assetUrl = asset.downloadUrl,
            assetSizeBytes = asset.size,
        )
    }
}
