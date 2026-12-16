package com.nuvio.app.features.profiles

import com.nuvio.app.TestRemoteServices
import com.nuvio.app.WindowsAdapters
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AvatarAccessTest {
    private val testApp by lazy { WindowsAdapters(::TestRemoteServices) }

    @Test
    fun supporterAvatarsAreOnlyPublishedWithAccess() {
        val standard = AvatarCatalogItem(id = "standard", storagePath = "standard.png")
        val supporter = AvatarCatalogItem(
            id = "supporter-gold",
            storagePath = "gold.png",
            localImageUrl = "file:///cache/supporter-gold.png",
            memberOnly = true,
        )

        assertEquals(
            listOf(standard),
            availableAvatarCatalog(listOf(standard), listOf(supporter), hasMemberAccess = false),
        )
        assertEquals(
            listOf(standard, supporter),
            availableAvatarCatalog(listOf(standard), listOf(supporter), hasMemberAccess = true),
        )
    }

    @Test
    fun supporterAvatarUsesAuthenticatedLocalAsset() {
        val supporter = AvatarCatalogItem(
            id = "supporter-gold",
            storagePath = "private/gold.png",
            localImageUrl = "file:///cache/supporter-gold.png",
            memberOnly = true,
        )

        assertEquals("file:///cache/supporter-gold.png", avatarImageUrl(testApp.graph.serverConfigurationRepository, supporter))
        assertNull(avatarImageUrl(testApp.graph.serverConfigurationRepository, supporter.copy(localImageUrl = null)))
    }
}
