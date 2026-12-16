package com.nuvio.app.features.updater

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String? = null,
    val name: String? = null,
    val body: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    @SerialName("html_url") val htmlUrl: String? = null,
    val assets: List<GitHubAssetDto> = emptyList(),
)

@Serializable
internal data class GitHubAssetDto(
    val name: String,
    @SerialName("browser_download_url") val browserDownloadUrl: String,
    val size: Long? = null,
    @SerialName("content_type") val contentType: String? = null,
)

data class ReleaseResponse(val status: Int, val body: String)

class GitHubReleaseRepository(
    private val source: AppUpdateReleaseSource,
    private val get: suspend (String, Map<String, String>) -> ReleaseResponse,
) : ReleaseRepository {
    override suspend fun releases(channel: UpdateChannel): List<Release> {
        val response = get(
            "https://api.github.com/repos/${source.owner}/${source.repo}/${releasePath(channel)}",
            mapOf(
                "Accept" to "application/vnd.github+json",
                "User-Agent" to source.userAgent,
            ),
        )
        currentCoroutineContext().ensureActive()
        if (response.status == 404) throw NoChannelReleaseException()
        if (response.status !in 200..299) throw ReleaseHttpException(response.status)
        return decodeReleases(response.body, channel)
    }
}

private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
}

internal fun releasePath(channel: UpdateChannel): String = when (channel) {
    UpdateChannel.STABLE -> "releases/latest"
    UpdateChannel.BETA -> "releases?per_page=100"
    UpdateChannel.ALL_RELEASES -> "releases?per_page=20"
}

internal fun decodeReleases(responseBody: String, channel: UpdateChannel): List<Release> {
    val releases = when (channel) {
        UpdateChannel.STABLE -> listOf(json.decodeFromString<GitHubReleaseDto>(responseBody))
        UpdateChannel.BETA, UpdateChannel.ALL_RELEASES ->
            json.decodeFromString<List<GitHubReleaseDto>>(responseBody)
    }
    return releases.map { dto ->
        Release(
            tagName = dto.tagName,
            name = dto.name,
            body = dto.body,
            draft = dto.draft,
            prerelease = dto.prerelease,
            htmlUrl = dto.htmlUrl,
            assets = dto.assets.map { AppUpdateAssetCandidate(it.name, it.browserDownloadUrl, it.size, it.contentType) },
        )
    }
}
