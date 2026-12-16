package com.nuvio.app.features.updater

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GitHubReleaseRepositoryTest {
    private fun decodeUpdate(responseBody: String, channel: UpdateChannel, selector: AppUpdateAssetSelector) =
        selectUpdate(decodeReleases(responseBody, channel), channel, selector)

    @Test
    fun channelsUseTheSameReleaseEndpointsAsTv() {
        assertEquals("releases/latest", releasePath(UpdateChannel.STABLE))
        assertEquals("releases?per_page=100", releasePath(UpdateChannel.BETA))
        assertEquals("releases?per_page=20", releasePath(UpdateChannel.ALL_RELEASES))
    }

    @Test
    fun stableAcceptsReleasesFromAnyBranch() {
        listOf("main", "master", "cmp-rewrite", "1234567").forEach { branch ->
            val response = """{
                "tag_name": "v1.1.0", "target_commitish": "$branch",
                "assets": [{"name": "app.msi", "browser_download_url": "https://example.com/app.msi"}]
            }"""
            assertEquals("v1.1.0", select(response, UpdateChannel.STABLE)?.tag)
        }
    }

    @Test
    fun stableRejectsLegacyBetaNamesEvenIfGithubMarksThemStable() {
        val response = """{
            "tag_name": "1.1.0", "name": "Beta 1.1.0 Hotfix",
            "assets": [{"name": "app.msi", "browser_download_url": "https://example.com/app.msi"}]
        }"""
        assertNull(select(response, UpdateChannel.STABLE))
    }

    @Test
    fun betaSkipsReleasesWithoutAnApkAndSortsByVersion() {
        val response = """[
            {"tag_name": "1.1.0-beta.9", "assets": [
                {"name": "app.msi", "browser_download_url": "https://example.com/beta9.msi"}]},
            {"tag_name": "1.2.0", "assets": [
                {"name": "app.ipa", "browser_download_url": "https://example.com/app.ipa"}]},
            {"tag_name": "1.1.0-beta.10", "assets": [
                {"name": "app.msi", "browser_download_url": "https://example.com/beta10.msi"}]}
        ]"""
        assertEquals("1.1.0-beta.10", select(response, UpdateChannel.BETA)?.tag)
    }

    @Test
    fun betaReceivesFinalPromotion() {
        val response = """[
            {"tag_name": "1.1.0-beta.10", "prerelease": true, "assets": [
                {"name": "app.msi", "browser_download_url": "https://example.com/beta.msi"}]},
            {"tag_name": "1.1.0", "assets": [
                {"name": "app.msi", "browser_download_url": "https://example.com/stable.msi"}]}
        ]"""
        assertEquals("1.1.0", select(response, UpdateChannel.BETA)?.tag)
    }

    @Test
    fun desktopSelectsFirstPublishedReleaseInGithubOrderWithoutChannelOrSemverFiltering() {
        val response = """[
            {"tag_name": "desktop-preview", "name": "Desktop Preview", "prerelease": true, "assets": [
                {"name": "Nuvio.msi", "browser_download_url": "https://example.com/preview.msi"}]},
            {"tag_name": "2.0.0", "assets": [
                {"name": "Nuvio.msi", "browser_download_url": "https://example.com/stable.msi"}]}
        ]"""

        val update = decodeUpdate(
            responseBody = response,
            channel = UpdateChannel.ALL_RELEASES,
            selector = AppUpdateAssetSelector(fileExtensions = listOf(".msi")),
        )

        assertEquals("desktop-preview", update?.tag)
        assertEquals("https://example.com/preview.msi", update?.assetUrl)
    }

    @Test
    fun installerSelectionPrefersMatchingArchitecture() {
        val response = """{
            "tag_name": "1.1.0", "assets": [
                {"name": "app-universal.msi", "browser_download_url": "https://example.com/universal.msi"},
                {"name": "app-arm64.msi", "browser_download_url": "https://example.com/arm64.msi"},
                {"name": "app-x64.msi", "browser_download_url": "https://example.com/x64.msi"}
            ]
        }"""
        assertEquals("app-arm64.msi", select(response, UpdateChannel.STABLE)?.assetName)
        assertEquals(
            "app-universal.msi",
            decodeUpdate(response, UpdateChannel.STABLE, AppUpdateAssetSelector(fileExtensions = listOf(".msi"), preferredNameFragments = listOf("x86"), fallbackNameFragments = listOf("universal")))?.assetName,
        )
    }

    private fun select(response: String, channel: UpdateChannel): AppUpdate? =
        decodeUpdate(response, channel, AppUpdateAssetSelector(fileExtensions = listOf(".msi"), preferredNameFragments = listOf("arm64")))
}
