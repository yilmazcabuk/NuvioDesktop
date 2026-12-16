package com.nuvio.app.features.debrid

import com.nuvio.app.features.streams.StreamClientResolve
import kotlinx.coroutines.CancellationException

suspend fun resolvePremiumizeDirectDownload(
    premiumizeApiClient: PremiumizeApiClientWorkflow,
    apiKey: String,
    source: String,
    resolve: StreamClientResolve,
    season: Int?,
    episode: Int?,
    fallbackFilename: String? = null,
    fallbackSize: Long? = null,
    fileSelector: PremiumizeDirectDownloadFileSelector = PremiumizeDirectDownloadFileSelector(),
): DirectDebridResolveResult {
    val normalizedSource = source.trim().takeIf { it.isNotBlank() } ?: return DirectDebridResolveResult.Stale
    return try {
        val response = premiumizeApiClient.directDownload(apiKey = apiKey, source = normalizedSource)
        if (!response.isSuccessful) {
            return when (response.status) {
                401, 403 -> DirectDebridResolveResult.Error
                else -> DirectDebridResolveResult.Stale
            }
        }
        val body = response.body ?: return DirectDebridResolveResult.Stale
        if (body.status.equals("error", ignoreCase = true)) {
            val message = listOfNotNull(body.message, body.code).joinToString(" ").lowercase()
            return if (message.contains("cache") || message.contains("not found")) {
                DirectDebridResolveResult.NotCached
            } else {
                DirectDebridResolveResult.Stale
            }
        }
        val file = fileSelector.selectFile(
            files = body.content.orEmpty(),
            resolve = resolve,
            season = season,
            episode = episode,
        ) ?: return DirectDebridResolveResult.Stale
        val url = file.link?.takeIf { it.isNotBlank() } ?: return DirectDebridResolveResult.Stale
        DirectDebridResolveResult.Success(
            url = url,
            filename = file.displayName().takeIf { it.isNotBlank() } ?: fallbackFilename,
            videoSize = file.size ?: fallbackSize,
        )
    } catch (error: Exception) {
        if (error is CancellationException) throw error
        DirectDebridResolveResult.Error
    }
}
