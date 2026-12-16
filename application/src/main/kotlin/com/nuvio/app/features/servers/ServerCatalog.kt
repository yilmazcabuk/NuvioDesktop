package com.nuvio.app.features.servers

import com.nuvio.app.features.addons.AddonManifest
import com.nuvio.app.features.addons.AddonRepositoryWorkflow
import com.nuvio.app.features.addons.enabledAddons
import com.nuvio.app.features.addons.supportsResource
import com.nuvio.app.features.catalog.CatalogPage
import com.nuvio.app.features.catalog.CatalogTarget
import com.nuvio.app.features.home.HomeCatalogDefinition
import com.nuvio.app.features.home.HomeCatalogSection
import com.nuvio.app.features.home.MetaPreview
import com.nuvio.app.text.MessageKey
import com.nuvio.app.text.Messages
import kotlinx.coroutines.runBlocking

const val SERVER_CATALOG_PAGE_SIZE = 50
private const val SERVER_SEARCH_LIMIT = 30

fun ServerTitle.catalogPreview(manifests: List<AddonManifest>): MetaPreview {
    if (preview.type == ServerMediaKind.COLLECTION.contentType) return preview
    val ids = externalIds.catalogIds()
    val id = manifests.firstNotNullOfOrNull { manifest ->
        ids.firstOrNull { manifest.supportsResource("meta", preview.type, it) }
    } ?: ids.firstOrNull { it.startsWith("tmdb:") } ?: return preview
    return preview.copy(id = id)
}

private fun metaManifests(addonRepository: AddonRepositoryWorkflow): List<AddonManifest> =
    addonRepository.uiState.value.addons.enabledAddons().mapNotNull { it.manifest }

private fun ServerConnection.presenter(addonRepository: AddonRepositoryWorkflow): (ServerTitle) -> MetaPreview {
    if (!useCatalogMetadata) return ServerTitle::preview
    val manifests = metaManifests(addonRepository)
    return { title -> title.catalogPreview(manifests) }
}

data class ServerLibraryRef(
    val connection: ServerConnection,
    val library: ServerLibrary,
) {
    val title: String
        get() = "${connection.name} · ${library.name}"

    val target: CatalogTarget.Server
        get() = CatalogTarget.Server(connection.id, library.id, library.kind.contentType)
}

data class ServerSearchRef(
    val connection: ServerConnection,
    val kind: ServerMediaKind,
)

class ServerCatalogWorkflow(
    private val addonRepositoryRef: Lazy<AddonRepositoryWorkflow>,
    serverRepositoryRef: Lazy<ServerRepositoryWorkflow>,
    private val messages: Messages,
) {
    private val serverRepository by serverRepositoryRef

    fun libraries(): List<ServerLibraryRef> =
        serverRepository.enabledConnections().flatMap { connection ->
            connection.selectedLibraries.map { ServerLibraryRef(connection, it) }
        }

    fun titleLibraries(): List<ServerLibraryRef> =
        libraries().filter { it.library.kind != ServerMediaKind.COLLECTION }

    fun searchTargets(): List<ServerSearchRef> =
        serverRepository.enabledConnections()
            .filter { serverRepository.provider(it)?.supports(ServerCapability.SEARCH) == true }
            .flatMap { connection ->
                SEARCH_KINDS.filter { connection.selectedLibraries(it).isNotEmpty() }.map { ServerSearchRef(connection, it) }
            }

    fun collectionTarget(meta: MetaPreview): CatalogTarget.Server? {
        if (meta.type != ServerMediaKind.COLLECTION.contentType) return null
        val ref = ServerItemRef.parse(meta.id) ?: return null
        return CatalogTarget.Server(ref.connectionId, null, meta.type, collectionId = ref.itemId)
    }

    fun sourceLabel(target: CatalogTarget.Server): String =
        serverRepository.connection(target.connectionId)?.let(serverRepository::sourceLabel).orEmpty()

    fun homeDefinitions(): List<HomeCatalogDefinition> = resumeDefinitions() + libraries().map { ref ->
        HomeCatalogDefinition(
            key = homeKey(ref.connection.id, ref.library.id),
            defaultTitle = ref.title,
            catalogName = ref.title,
            addonName = serverRepository.sourceLabel(ref.connection),
            manifestUrl = "",
            type = ref.library.kind.contentType,
            catalogId = ref.library.id,
            supportsPagination = true,
            descriptorSignature = "${ref.connection.address}|${ref.connection.name}|${ref.library.name}|${ref.connection.metaSignature()}",
            serverConnectionId = ref.connection.id,
        )
    }

    private fun resumeDefinitions(): List<HomeCatalogDefinition> {
        val connections = serverRepository.enabledConnections().filter { connection ->
            connection.selectedLibraries.isNotEmpty() &&
                serverRepository.provider(connection)?.supports(ServerCapability.USER_STATE_READ) == true
        }
        if (connections.isEmpty()) return emptyList()
        val rowName = runBlocking { messages.resolve(MessageKey.servers_resume_row) }
        return connections.map { connection ->
            val title = "${connection.name} · $rowName"
            HomeCatalogDefinition(
                key = homeKey(connection.id, RESUME_ID),
                defaultTitle = title,
                catalogName = title,
                addonName = serverRepository.sourceLabel(connection),
                manifestUrl = "",
                type = ServerMediaKind.MOVIE.contentType,
                catalogId = RESUME_ID,
                supportsPagination = false,
                descriptorSignature = "${connection.address}|${connection.name}|resume|${connection.metaSignature()}",
                serverConnectionId = connection.id,
            )
        }
    }

    private fun ServerConnection.metaSignature(): String =
        if (!useCatalogMetadata) {
            ""
        } else {
            metaManifests(addonRepositoryRef.value).joinToString(",") { manifest ->
                manifest.id + manifest.resources.filter { it.name == "meta" }.joinToString("") { "${it.types}${it.idPrefixes}" }
            }
        }

    fun isServerKey(key: String): Boolean = key.startsWith(HOME_KEY_PREFIX)

    suspend fun page(target: CatalogTarget.Server, skip: Int, limit: Int = SERVER_CATALOG_PAGE_SIZE): CatalogPage {
        val connection = serverRepository.connection(target.connectionId) ?: throw ServerException(ServerFailure.NOT_FOUND)
        target.collectionId?.let { collectionId ->
            return pageOf(connection, skip, limit) {
                serverRepository.call(target.connectionId) { provider, session ->
                    provider.collectionPage(session, collectionId, skip, limit)
                }
            }
        }
        if (target.libraryId == RESUME_ID) {
            val items = if (skip > 0) {
                emptyList()
            } else {
                serverRepository.call(target.connectionId) { provider, session -> provider.resumeItems(session, limit) }
            }.map(connection.presenter(addonRepositoryRef.value))
            return CatalogPage(items = items, rawItemCount = items.size, nextSkip = null)
        }
        val library = connection.libraries.firstOrNull { it.id == target.libraryId }
            ?: throw ServerException(ServerFailure.NOT_FOUND)
        return pageOf(connection, skip, limit) {
            serverRepository.call(target.connectionId) { provider, session ->
                provider.libraryPage(session, library, skip, limit)
            }
        }
    }

    private suspend fun pageOf(
        connection: ServerConnection,
        skip: Int,
        limit: Int,
        load: suspend () -> ServerPage<ServerTitle>,
    ): CatalogPage {
        val page = load()
        val loaded = skip + page.items.size
        val hasMore = page.items.isNotEmpty() && (page.totalCount?.let { loaded < it } ?: (page.items.size >= limit))
        return CatalogPage(
            items = page.items.map(connection.presenter(addonRepositoryRef.value)),
            rawItemCount = page.items.size,
            nextSkip = loaded.takeIf { hasMore },
        )
    }

    suspend fun librarySection(ref: ServerLibraryRef, limit: Int): HomeCatalogSection {
        val page = page(ref.target, skip = 0, limit = limit)
        val label = serverRepository.sourceLabel(ref.connection)
        return HomeCatalogSection(
            key = homeKey(ref.connection.id, ref.library.id),
            title = ref.title,
            subtitle = label,
            addonName = label,
            target = ref.target,
            items = page.items,
            availableItemCount = page.rawItemCount,
            hasMore = page.nextSkip != null,
        )
    }

    suspend fun search(ref: ServerSearchRef, query: String): List<MetaPreview> =
        serverRepository.call(ref.connection.id) { provider, session ->
            if (!provider.supports(ServerCapability.SEARCH)) throw ServerException(ServerFailure.UNSUPPORTED)
            provider.search(session, ref.kind, ref.connection.selectedLibraries(ref.kind), query, SERVER_SEARCH_LIMIT)
        }.map(ref.connection.presenter(addonRepositoryRef.value))

    suspend fun searchSection(ref: ServerSearchRef, query: String): HomeCatalogSection {
        val items = search(ref, query)
        val label = serverRepository.sourceLabel(ref.connection)
        return HomeCatalogSection(
            key = "${homeKey(ref.connection.id, SEARCH_PREFIX + ref.kind.contentType)}:${query.lowercase()}",
            title = "${ref.connection.name} · ${messages.resolve(ref.kind.searchLabel())}",
            subtitle = label,
            addonName = label,
            target = CatalogTarget.Server(ref.connection.id, null, ref.kind.contentType),
            items = items,
        )
    }

    private fun ServerMediaKind.searchLabel(): MessageKey =
        if (this == ServerMediaKind.SERIES) MessageKey.media_series else MessageKey.media_movies

    suspend fun details(ref: ServerItemRef): ServerItemDetails =
        serverRepository.call(ref.connectionId) { provider, session -> provider.details(session, ref.itemId) }

    private fun homeKey(connectionId: String, libraryId: String) = "$HOME_KEY_PREFIX$connectionId:$libraryId"

    private val HOME_KEY_PREFIX = "server:"
    private val RESUME_ID = "resume"
    private val SEARCH_PREFIX = "search."
    private val SEARCH_KINDS = listOf(ServerMediaKind.MOVIE, ServerMediaKind.SERIES)
}
