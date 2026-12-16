package com.nuvio.app.features.updater

object ReleaseSelector {
    private val prereleaseNamePattern = Regex(
        "(?:^|[\\s._-])(alpha|beta|rc|preview)(?:[\\s._-]|$)",
        RegexOption.IGNORE_CASE
    )

    fun eligibleReleases(
        releases: List<Release>,
        channel: UpdateChannel
    ): List<Release> {
        if (channel == UpdateChannel.ALL_RELEASES) {
            return releases.filterNot(Release::draft)
        }

        return releases
            .asSequence()
            .filterNot(Release::draft)
            .mapNotNull { release ->
                val version = releaseVersion(release) ?: return@mapNotNull null
                ReleaseCandidate(
                    release = release,
                    version = version,
                    prerelease = isPrerelease(release, version)
                )
            }
            .filter { candidate -> channel == UpdateChannel.BETA || !candidate.prerelease }
            .sortedByDescending(ReleaseCandidate::version)
            .map(ReleaseCandidate::release)
            .toList()
    }

    private fun releaseVersion(release: Release): SemanticVersion? =
        VersionUtils.parse(release.tagName) ?: VersionUtils.parse(release.name)

    private fun isPrerelease(
        release: Release,
        version: SemanticVersion
    ): Boolean = release.prerelease ||
        version.prerelease.isNotEmpty() ||
        prereleaseNamePattern.containsMatchIn(release.name.orEmpty())

    private data class ReleaseCandidate(
        val release: Release,
        val version: SemanticVersion,
        val prerelease: Boolean
    )
}
