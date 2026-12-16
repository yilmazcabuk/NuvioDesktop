package com.nuvio.app.core.ui

const val StandardDesktopViewportAspectRatio = 16f / 9f
const val WideDesktopViewportAspectRatio = 24f / 9f
const val StreamResultsWideArtworkAspectRatio = 26f / 9f
const val UltrawideDesktopViewportAspectRatio = 32f / 9f
const val DesktopBackdropVerticalBias = -0.6f

fun expandingWideArtworkWidthDp(
    widthDp: Float,
    heightDp: Float,
    expansionBreakpointAspectRatio: Float = WideDesktopViewportAspectRatio,
): Float =
    (
        heightDp * StandardDesktopViewportAspectRatio +
            (widthDp - heightDp * expansionBreakpointAspectRatio).coerceAtLeast(0f)
        ).coerceAtMost(widthDp)

fun ultrawideViewportProgress(
    widthDp: Float,
    heightDp: Float?,
): Float {
    if (heightDp == null || heightDp <= 0f) return 0f

    val aspectRatio = widthDp / heightDp
    return (
        (aspectRatio - StandardDesktopViewportAspectRatio) /
            (UltrawideDesktopViewportAspectRatio - StandardDesktopViewportAspectRatio)
        ).coerceIn(0f, 1f)
}
