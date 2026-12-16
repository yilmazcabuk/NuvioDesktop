package com.nuvio.app

val desktopPlatformName = "Desktop ${System.getProperty("os.name").orEmpty()}".trim()
const val isDesktop = true
val isWindows = System.getProperty("os.name").orEmpty().startsWith("Windows", ignoreCase = true)
const val supportsPosterNavigationMotion = false
