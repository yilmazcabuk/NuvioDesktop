package com.nuvio.app.features.servers

import com.nuvio.app.TestRemoteServices
import com.nuvio.app.WindowsAdapters
import com.nuvio.app.features.addons.AddonManifest
import com.nuvio.app.features.addons.AddonResource
import com.nuvio.app.features.catalog.CatalogTarget
import com.nuvio.app.features.home.MetaPreview
import com.nuvio.app.features.tracking.TrackingExternalIds
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class ServerCatalogTest {
    private val testApp by lazy { WindowsAdapters(::TestRemoteServices) }

    @AfterTest
    fun tearDown() = testApp.removeFakeServer()

    @Test
    fun paginatesLibraryWithOpaqueNumericIds() = runTest {
        val connection = testApp.installFakeServer()
        val target = CatalogTarget.Server(connection.id, FakeServerProvider.MOVIE_LIBRARY.id, "movie")

        val first = testApp.graph.serverCatalog.page(target, skip = 0)
        assertEquals(SERVER_CATALOG_PAGE_SIZE, first.items.size)
        assertEquals(SERVER_CATALOG_PAGE_SIZE, first.nextSkip)
        assertEquals(ServerItemRef(connection.id, "0"), ServerItemRef.parse(first.items.first().id))

        val last = testApp.graph.serverCatalog.page(target, skip = 100)
        assertEquals(20, last.items.size)
        assertNull(last.nextSkip)
    }

    @Test
    fun buildsLibraryShelvesThatOpenTheFullLibrary() = runTest {
        val connection = testApp.installFakeServer()
        val ref = testApp.graph.serverCatalog.libraries().first { it.library.kind == ServerMediaKind.MOVIE }

        val section = testApp.graph.serverCatalog.librarySection(ref, limit = 18)

        assertEquals("Box · Movies", section.title)
        assertEquals(CatalogTarget.Server(connection.id, "10", "movie"), section.target)
        assertEquals(18, section.items.size)
        assertTrue(section.hasMore)
        assertEquals(ServerItemRef(connection.id, "0"), ServerItemRef.parse(section.items.first().id))
    }

    @Test
    fun searchesEachTypeOnce() = runTest {
        val provider = FakeServerProvider()
        val connection = testApp.installFakeServer(provider)

        val targets = testApp.graph.serverCatalog.searchTargets()
        assertEquals(listOf(ServerMediaKind.MOVIE, ServerMediaKind.SERIES), targets.map { it.kind })

        val items = testApp.graph.serverCatalog.search(targets.last(), "item")
        assertEquals(listOf(ServerItemRef(connection.id, "7").encode()), items.map { it.id })
        assertEquals(listOf(ServerMediaKind.SERIES to listOf(FakeServerProvider.SERIES_LIBRARY.id)), provider.searches)
    }

    @Test
    fun mixedLibrariesServeBothSearches() = runTest {
        val provider = FakeServerProvider()
        val mixed = ServerLibrary("90", "Everything", ServerMediaKind.MIXED)
        testApp.installFakeServer(provider, libraries = listOf(mixed))

        val targets = testApp.graph.serverCatalog.searchTargets()
        assertEquals(listOf(ServerMediaKind.MOVIE, ServerMediaKind.SERIES), targets.map { it.kind })
        testApp.graph.serverCatalog.search(targets.first(), "item")
        assertEquals(listOf(ServerMediaKind.MOVIE to listOf("90")), provider.searches)
    }

    @Test
    fun buildsAttributedHomeRowsForSelectedLibraries() {
        val connection = testApp.installFakeServer()
        testApp.graph.serverRepository.setLibrarySelected(connection.id, FakeServerProvider.SERIES_LIBRARY.id, false)

        val rows = testApp.graph.serverCatalog.homeDefinitions().filter { it.serverConnectionId == connection.id }
        assertEquals(listOf("Box · Movies"), rows.map { it.defaultTitle })
        assertEquals("Fake · Box", rows.single().addonName)
        assertTrue(testApp.graph.serverCatalog.isServerKey(rows.single().key))
    }

    @Test
    fun disabledConnectionsProvideNoLibraries() {
        val connection = testApp.installFakeServer()
        testApp.graph.serverRepository.setEnabled(connection.id, false)
        assertTrue(testApp.graph.serverCatalog.libraries().none { it.connection.id == connection.id })
    }

    @Test
    fun collectionCardsOpenTheirContentsAsACatalog() = runTest {
        val connection = testApp.installFakeServer(
            libraries = listOf(FakeServerProvider.MOVIE_LIBRARY, FakeServerProvider.COLLECTION_LIBRARY),
        )
        assertTrue(testApp.graph.serverCatalog.homeDefinitions().any { it.defaultTitle == "Box · Featured" && it.type == "collection" })
        assertTrue(testApp.graph.serverCatalog.titleLibraries().none { it.library.kind == ServerMediaKind.COLLECTION })
        assertTrue(testApp.graph.serverMatcher.supports(connection, ServerMediaKind.MOVIE))

        val card = MetaPreview(id = ServerItemRef(connection.id, "c-popular").encode(), type = "collection", name = "Popular")
        val target = assertNotNull(testApp.graph.serverCatalog.collectionTarget(card))
        assertEquals("c-popular", target.collectionId)
        assertEquals("Fake · Box", testApp.graph.serverCatalog.sourceLabel(target))
        assertNull(testApp.graph.serverCatalog.collectionTarget(card.copy(type = "movie")))

        val page = testApp.graph.serverCatalog.page(target, skip = 0)
        assertEquals(listOf("movie", "series"), page.items.map { it.type })
        assertNull(page.nextSkip)
    }

    @Test
    fun catalogDetailsSettingUsesCompatibleIdsOnly() = runTest {
        val provider = FakeServerProvider().apply {
            indexedIds["0"] = TrackingExternalIds(imdb = "tt0111161", tmdb = 278)
            indexedIds["1"] = TrackingExternalIds(tmdb = 550)
        }
        val connection = testApp.installFakeServer(provider)
        val target = CatalogTarget.Server(connection.id, FakeServerProvider.MOVIE_LIBRARY.id, "movie")

        val native = testApp.graph.serverCatalog.page(target, skip = 0).items.take(3).map { it.id }
        assertTrue(native.all(ServerItemRef::isServerId))

        testApp.graph.serverRepository.setCatalogMetadata(connection.id, true)
        val catalog = testApp.graph.serverCatalog.page(target, skip = 0).items.take(3)
        assertEquals(listOf("tmdb:278", "tmdb:550", ServerItemRef(connection.id, "2").encode()), catalog.map { it.id })
        assertEquals("Item 0", catalog.first().name)
    }

    @Test
    fun collectionsKeepServerIdentity() {
        val collection = ServerTitle(
            MetaPreview(id = ServerItemRef("c1", "b1").encode(), type = "collection", name = "Popular"),
            TrackingExternalIds(imdb = "tt1"),
        )
        assertEquals(collection.preview, collection.catalogPreview(listOf(metaAddon("any", emptyList()))))
    }

    @Test
    fun catalogIdFollowsInstalledMetaAddonsInOrder() {
        val title = ServerTitle(
            MetaPreview(id = ServerItemRef("c1", "7").encode(), type = "series", name = "Show"),
            TrackingExternalIds(imdb = "tt1", tmdb = 2, kitsu = 3),
        )
        val kitsu = metaAddon("kitsu", listOf("kitsu:"))
        val cinemeta = metaAddon("cinemeta", listOf("tt"))
        assertEquals("kitsu:3", title.catalogPreview(listOf(kitsu, cinemeta)).id)
        assertEquals("tt1", title.catalogPreview(listOf(cinemeta, kitsu)).id)
        assertEquals("tmdb:2", title.catalogPreview(listOf(metaAddon("mal", listOf("mal:")))).id)
        assertEquals(title.preview.id, title.copy(externalIds = TrackingExternalIds(kitsu = 3)).catalogPreview(emptyList()).id)
    }

    private fun metaAddon(id: String, prefixes: List<String>) = AddonManifest(
        id = id,
        name = id,
        description = "",
        version = "1",
        resources = listOf(AddonResource(name = "meta", types = listOf("movie", "series"), idPrefixes = prefixes)),
        types = listOf("movie", "series"),
        idPrefixes = prefixes,
        transportUrl = "https://$id.example/manifest.json",
    )

    @Test
    fun loadsNativeDetailsWithoutExternalIds() = runTest {
        val connection = testApp.installFakeServer()
        val details = testApp.graph.serverCatalog.details(ServerItemRef(connection.id, FakeServerProvider.SHOW_ID))
        assertEquals("series", details.meta.type)
        assertEquals(false, details.externalIds.hasAny)
        assertEquals(ServerItemRef(connection.id, "901"), ServerItemRef.parse(details.meta.videos.single().id))
    }
}
