package com.nuvio.app.core.ui


const val DesktopCardDecodeSizePx = 640

enum class NuvioDesktopImageScaling {
    Auto,
    Card,
    Disabled,
}

/** Desktop only: how animated GIF / WebP artwork plays. Other platforms already animate. */
enum class NuvioDesktopAnimation {
    /** Show the first frame. */
    Off,

    /** Show the first frame until the pointer is over the image, then play. */
    OnHover,

    /** Play whenever the image is on screen. */
    Always,
}
