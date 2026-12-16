package com.nuvio.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.nuvio.app.features.catalog.CatalogScreen
import com.nuvio.app.features.catalog.CatalogTarget
import com.nuvio.app.features.home.MetaPreview
import com.nuvio.app.features.library.toLibraryItem
import com.nuvio.app.features.servers.ServerCatalogWorkflow
import com.nuvio.app.navigation.CatalogRoute
import com.nuvio.app.navigation.DetailRoute
import com.nuvio.app.navigation.NuvioNavigator

internal data class CatalogLaunch(
    val title: String,
    val subtitle: String,
    val target: CatalogTarget,
)

internal class CatalogLaunchStore {
    private var nextLaunchId = 1L
    private val launches = mutableMapOf<Long, CatalogLaunch>()

    fun put(launch: CatalogLaunch): Long {
        val launchId = nextLaunchId++
        launches[launchId] = launch
        return launchId
    }

    fun get(launchId: Long): CatalogLaunch? = launches[launchId]

    fun remove(launchId: Long) {
        launches.remove(launchId)
    }
}

// Opening the title that is already on screen (e.g. from its own collection rail) would push an
// equal DetailRoute. Nav3 then reuses the visible entry, so its guarded back handler stays spent.
internal fun NuvioNavigator.isShowingDetailFor(serverCatalog: ServerCatalogWorkflow, meta: MetaPreview): Boolean {
    if (serverCatalog.collectionTarget(meta) != null) return false
    val current = currentRoute as? DetailRoute ?: return false
    return current.type == meta.type && current.id == meta.id
}

internal fun NuvioNavigator.openPreview(catalogLaunchStore: CatalogLaunchStore, serverCatalog: ServerCatalogWorkflow, meta: MetaPreview) {
    val collection = serverCatalog.collectionTarget(meta)
    if (collection == null) {
        if (isShowingDetailFor(serverCatalog, meta)) return
        navigate(DetailRoute(type = meta.type, id = meta.id, title = meta.name))
        return
    }
    val subtitle = serverCatalog.sourceLabel(collection)
    val launchId = catalogLaunchStore.put(CatalogLaunch(title = meta.name, subtitle = subtitle, target = collection))
    navigate(CatalogRoute(launchId = launchId, title = meta.name, subtitle = subtitle))
}

@Composable
internal fun CatalogDestination(
    route: CatalogRoute,
    navController: NuvioNavigator,
    onPosterLongClick: (PosterActionTarget) -> Unit,
) {
    val screenDesktop = com.nuvio.app.LocalDesktop.current
    val screenGraph = com.nuvio.app.LocalGraph.current
    val onBack = rememberGuardedPopBackStack(navController, route)
    val launch = remember(route.launchId) { screenDesktop.catalogLaunchStore.get(route.launchId) }
    if (launch == null) {
        LaunchedEffect(route.launchId) { onBack() }
        return
    }

    val target = launch.target
    CatalogScreen(
        title = launch.title,
        subtitle = launch.subtitle,
        target = target,
        onBack = onBack,
        onPosterClick = { navController.openPreview(screenDesktop.catalogLaunchStore, screenGraph.serverCatalog, it) },
        onPosterLongClick = { meta: MetaPreview ->
            onPosterLongClick(
                if (target is CatalogTarget.Library) {
                    PosterActionTarget(
                        preview = meta,
                        libraryItem = meta.toLibraryItem(savedAtEpochMs = 0L),
                        libraryListKey = target.sectionType,
                    )
                } else {
                    PosterActionTarget(preview = meta)
                },
            )
        },
        modifier = Modifier.fillMaxSize(),
    )
}
