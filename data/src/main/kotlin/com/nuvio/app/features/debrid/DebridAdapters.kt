package com.nuvio.app.features.debrid

import com.nuvio.app.features.streams.StreamClientResolve
import com.nuvio.app.features.streams.StreamItem
import kotlinx.coroutines.CancellationException

fun debridAdapters(
    premiumizeApiClient: PremiumizeApiClientWorkflow,
    realDebridApiClient: RealDebridApiClientWorkflow,
    torboxApiClient: TorboxApiClientWorkflow,
): List<DebridProviderApi> = listOf(
    TorboxDebridProviderApi(lazy { torboxApiClient }),
    PremiumizeDebridProviderApi(lazy { premiumizeApiClient }),
    RealDebridProviderApi(lazy { realDebridApiClient }),
)

private class TorboxDebridProviderApi(
    private val torboxApiClientRef: Lazy<TorboxApiClientWorkflow>,
    private val fileSelector: TorboxFileSelector = TorboxFileSelector(),
) : DebridProviderApi {
    override val provider: DebridProvider = DebridProviders.Torbox

    override suspend fun validateApiKey(apiKey: String): Boolean =
        torboxApiClientRef.value.validateApiKey(apiKey)

    override suspend fun startDeviceAuthorization(appName: String): DebridDeviceAuthorization? {
        val response = torboxApiClientRef.value.startDeviceAuthorization(appName = appName)
        val data = response.body?.takeIf { response.isSuccessful && it.success != false }?.data
            ?: return null
        val deviceCode = data.deviceCode?.takeIf { it.isNotBlank() } ?: return null
        val userCode = data.code?.takeIf { it.isNotBlank() } ?: return null
        val verificationUrl = data.verificationUrl?.takeIf { it.isNotBlank() } ?: return null
        return DebridDeviceAuthorization(
            providerId = provider.id,
            deviceCode = deviceCode,
            userCode = userCode,
            verificationUrl = verificationUrl,
            friendlyVerificationUrl = data.friendlyVerificationUrl?.takeIf { it.isNotBlank() }
                ?: verificationUrl,
            intervalSeconds = data.interval?.coerceAtLeast(1) ?: 5,
            expiresAt = data.expiresAt?.takeIf { it.isNotBlank() },
        )
    }

    override suspend fun redeemDeviceAuthorization(deviceCode: String): DebridDeviceAuthorizationTokenResult {
        val normalized = deviceCode.trim()
        if (normalized.isBlank()) return DebridDeviceAuthorizationTokenResult.Failed(null)
        val response = torboxApiClientRef.value.redeemDeviceAuthorization(deviceCode = normalized)
        return torboxDeviceAuthorizationTokenResult(response)
    }

    override suspend fun resolveClientStream(
        stream: StreamItem,
        apiKey: String,
        season: Int?,
        episode: Int?,
    ): DirectDebridResolveResult {
        val resolve = stream.clientResolve ?: return DirectDebridResolveResult.Error
        val magnet = resolve.magnetUri?.takeIf { it.isNotBlank() }
            ?: buildMagnetUri(resolve)
            ?: return DirectDebridResolveResult.Stale

        return try {
            val create = torboxApiClientRef.value.createTorrent(apiKey = apiKey, magnet = magnet)
            val torrentId = create.body?.takeIf { it.success != false }?.data?.resolvedTorrentId()
                ?: return create.toFailureForCreate()

            val torrent = torboxApiClientRef.value.getTorrent(apiKey = apiKey, id = torrentId)
            if (!torrent.isSuccessful) {
                return DirectDebridResolveResult.Stale
            }
            val files = torrent.body?.data?.files.orEmpty()
            val file = fileSelector.selectFile(files, resolve, season, episode)
                ?: return DirectDebridResolveResult.Stale
            val fileId = file.id ?: return DirectDebridResolveResult.Stale

            val link = torboxApiClientRef.value.requestDownloadLink(
                apiKey = apiKey,
                torrentId = torrentId,
                fileId = fileId,
            )
            if (!link.isSuccessful) {
                return DirectDebridResolveResult.Stale
            }
            val url = link.body?.data?.takeIf { it.isNotBlank() }
                ?: return DirectDebridResolveResult.Stale

            DirectDebridResolveResult.Success(
                url = url,
                filename = file.displayName().takeIf { it.isNotBlank() },
                videoSize = file.size,
            )
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            DirectDebridResolveResult.Error
        }
    }
}

class PremiumizeDebridProviderApi(
    private val premiumizeApiClientRef: Lazy<PremiumizeApiClientWorkflow>,
    private val fileSelector: PremiumizeDirectDownloadFileSelector = PremiumizeDirectDownloadFileSelector(),
    private val clientIdProvider: () -> String = { PremiumizeConfig.CLIENT_ID },
) : DebridProviderApi {
    override val provider: DebridProvider = DebridProviders.Premiumize

    override suspend fun validateApiKey(apiKey: String): Boolean =
        premiumizeApiClientRef.value.validateApiKey(apiKey)

    override suspend fun startDeviceAuthorization(appName: String): DebridDeviceAuthorization? {
        val clientId = premiumizeClientIdOrThrow()
        val response = premiumizeApiClientRef.value.startDeviceAuthorization(clientId = clientId)
        return premiumizeDeviceAuthorizationFromResponse(response, provider.id)
    }

    override suspend fun redeemDeviceAuthorization(deviceCode: String): DebridDeviceAuthorizationTokenResult {
        val clientId = premiumizeClientIdOrThrow()
        val normalized = deviceCode.trim()
        if (normalized.isBlank()) return DebridDeviceAuthorizationTokenResult.Failed(null)
        val response = premiumizeApiClientRef.value.redeemDeviceAuthorization(
            clientId = clientId,
            deviceCode = normalized,
        )
        return premiumizeDeviceAuthorizationTokenResult(response)
    }

    override suspend fun resolveClientStream(
        stream: StreamItem,
        apiKey: String,
        season: Int?,
        episode: Int?,
    ): DirectDebridResolveResult {
        val resolve = stream.clientResolve ?: return DirectDebridResolveResult.Error
        val source = resolve.magnetUri?.takeIf { it.isNotBlank() }
            ?: buildMagnetUri(resolve)
            ?: stream.playableDirectUrl?.takeIf { it.isNotBlank() }
            ?: return DirectDebridResolveResult.Stale
        return resolvePremiumizeDirectDownload(
            premiumizeApiClientRef.value,
            apiKey = apiKey,
            source = source,
            resolve = resolve,
            season = season,
            episode = episode,
            fallbackFilename = stream.behaviorHints.filename,
            fallbackSize = stream.behaviorHints.videoSize,
            fileSelector = fileSelector,
        )
    }

    private fun premiumizeClientIdOrThrow(): String =
        clientIdProvider().trim().takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Premiumize sign-in is missing PREMIUMIZE_CLIENT_ID.")
}

private class RealDebridProviderApi(
    private val realDebridApiClientRef: Lazy<RealDebridApiClientWorkflow>,
    private val fileSelector: RealDebridFileSelector = RealDebridFileSelector(),
) : DebridProviderApi {
    override val provider: DebridProvider = DebridProviders.RealDebrid

    override suspend fun validateApiKey(apiKey: String): Boolean =
        realDebridApiClientRef.value.validateApiKey(apiKey)

    override suspend fun resolveClientStream(
        stream: StreamItem,
        apiKey: String,
        season: Int?,
        episode: Int?,
    ): DirectDebridResolveResult {
        val resolve = stream.clientResolve ?: return DirectDebridResolveResult.Error
        val magnet = resolve.magnetUri?.takeIf { it.isNotBlank() }
            ?: buildMagnetUri(resolve)
            ?: return DirectDebridResolveResult.Stale

        return try {
            val add = realDebridApiClientRef.value.addMagnet(apiKey, magnet)
            val torrentId = add.body?.id?.takeIf { add.isSuccessful && it.isNotBlank() }
                ?: return add.toFailureForAdd()
            var resolved = false
            try {
                val infoBefore = realDebridApiClientRef.value.getTorrentInfo(apiKey, torrentId)
                if (!infoBefore.isSuccessful) {
                    return DirectDebridResolveResult.Stale
                }
                val filesBefore = infoBefore.body?.files.orEmpty()
                val file = fileSelector.selectFile(
                    files = filesBefore,
                    resolve = resolve,
                    season = season,
                    episode = episode,
                ) ?: return DirectDebridResolveResult.Stale
                val fileId = file.id ?: return DirectDebridResolveResult.Stale
                val select = realDebridApiClientRef.value.selectFiles(apiKey, torrentId, fileId.toString())
                if (!select.isSuccessful && select.status != 202) {
                    return DirectDebridResolveResult.Stale
                }

                val infoAfter = realDebridApiClientRef.value.getTorrentInfo(apiKey, torrentId)
                if (!infoAfter.isSuccessful) {
                    return DirectDebridResolveResult.Stale
                }
                val link = infoAfter.body?.firstDownloadLink()
                    ?: return DirectDebridResolveResult.Stale
                val unrestrict = realDebridApiClientRef.value.unrestrictLink(apiKey, link)
                if (!unrestrict.isSuccessful) {
                    return DirectDebridResolveResult.Stale
                }
                val body = unrestrict.body
                val url = body?.download?.takeIf { it.isNotBlank() }
                    ?: return DirectDebridResolveResult.Stale
                resolved = true
                DirectDebridResolveResult.Success(
                    url = url,
                    filename = body.filename?.takeIf { it.isNotBlank() }
                        ?: file.displayName().takeIf { it.isNotBlank() },
                    videoSize = body.filesize ?: file.bytes,
                )
            } finally {
                if (!resolved) {
                    runCatching { realDebridApiClientRef.value.deleteTorrent(apiKey, torrentId) }
                }
            }
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            DirectDebridResolveResult.Error
        }
    }
}

private fun buildMagnetUri(resolve: StreamClientResolve): String? {
    val hash = resolve.infoHash?.takeIf { it.isNotBlank() } ?: return null
    return buildString {
        append("magnet:?xt=urn:btih:")
        append(hash)
        resolve.sources
            .mapNotNull { it.toTrackerUrlOrNull() }
            .distinct()
            .forEach { source ->
                append("&tr=")
                append(encodePathSegment(source))
            }
    }
}

fun premiumizeDeviceAuthorizationFromResponse(
    response: DebridApiResponse<PremiumizeDeviceAuthorizationDto>,
    providerId: String,
): DebridDeviceAuthorization? {
    val data = response.body?.takeIf { response.isSuccessful } ?: return null
    val deviceCode = data.deviceCode?.takeIf { it.isNotBlank() } ?: return null
    val userCode = data.userCode?.takeIf { it.isNotBlank() } ?: return null
    val verificationUrl = data.verificationUri?.takeIf { it.isNotBlank() } ?: return null
    return DebridDeviceAuthorization(
        providerId = providerId,
        deviceCode = deviceCode,
        userCode = userCode,
        verificationUrl = verificationUrl,
        friendlyVerificationUrl = data.verificationUriComplete?.takeIf { it.isNotBlank() }
            ?: verificationUrl,
        intervalSeconds = data.interval?.coerceAtLeast(1) ?: 5,
        expiresAt = data.expiresIn?.takeIf { it > 0 }?.let { "${it}s" },
    )
}

fun torboxDeviceAuthorizationTokenResult(
    response: DebridApiResponse<TorboxEnvelopeDto<TorboxDeviceTokenDto>>,
): DebridDeviceAuthorizationTokenResult {
    val envelope = response.body
    val accessToken = envelope
        ?.takeIf { response.isSuccessful && it.success != false }
        ?.data
        ?.accessToken
        ?.takeIf { it.isNotBlank() }
    if (accessToken != null) {
        return DebridDeviceAuthorizationTokenResult.Authorized(accessToken)
    }
    val message = listOfNotNull(envelope?.error, envelope?.detail, response.rawBody)
        .joinToString(" ")
        .lowercase()
    return when {
        message.contains("pending") ||
            message.contains("not authorized") ||
            message.contains("not been used") ||
            message.contains("not used yet") ||
            message.contains("scan the code") ->
            DebridDeviceAuthorizationTokenResult.Pending
        message.contains("expired") ->
            DebridDeviceAuthorizationTokenResult.Expired
        response.status == 404 || response.status == 409 || response.status == 425 ->
            DebridDeviceAuthorizationTokenResult.Pending
        response.status == 410 ->
            DebridDeviceAuthorizationTokenResult.Expired
        else ->
            DebridDeviceAuthorizationTokenResult.Failed(envelope?.detail ?: envelope?.error)
    }
}

fun premiumizeDeviceAuthorizationTokenResult(
    response: DebridApiResponse<PremiumizeDeviceTokenDto>,
): DebridDeviceAuthorizationTokenResult {
    val body = response.body
    body?.accessToken?.takeIf { response.isSuccessful && it.isNotBlank() }?.let { accessToken ->
        return DebridDeviceAuthorizationTokenResult.Authorized(accessToken)
    }
    return when (body?.error?.lowercase()) {
        "authorization_pending", "slow_down" -> DebridDeviceAuthorizationTokenResult.Pending
        "invalid_grant", "expired_token" -> DebridDeviceAuthorizationTokenResult.Expired
        "access_denied" -> DebridDeviceAuthorizationTokenResult.Failed(body.errorDescription)
        else -> {
            if (response.status == 400 && body?.error.isNullOrBlank()) {
                DebridDeviceAuthorizationTokenResult.Pending
            } else {
                DebridDeviceAuthorizationTokenResult.Failed(body?.errorDescription ?: body?.error ?: response.rawBody)
            }
        }
    }
}

private fun String.toTrackerUrlOrNull(): String? {
    val value = trim()
    if (value.isBlank() || value.startsWith("dht:", ignoreCase = true)) return null
    return value.removePrefix("tracker:").trim().takeIf { it.isNotBlank() }
}

private fun DebridApiResponse<TorboxEnvelopeDto<TorboxCreateTorrentDataDto>>.toFailureForCreate(): DirectDebridResolveResult =
    when (status) {
        401, 403 -> DirectDebridResolveResult.Error
        409 -> DirectDebridResolveResult.NotCached
        else -> DirectDebridResolveResult.Stale
    }

private fun DebridApiResponse<RealDebridAddTorrentDto>.toFailureForAdd(): DirectDebridResolveResult =
    when (status) {
        401, 403 -> DirectDebridResolveResult.Error
        else -> DirectDebridResolveResult.Stale
    }

private fun RealDebridTorrentInfoDto.firstDownloadLink(): String? {
    if (!status.equals("downloaded", ignoreCase = true)) return null
    return links.orEmpty().firstOrNull { it.isNotBlank() }
}
