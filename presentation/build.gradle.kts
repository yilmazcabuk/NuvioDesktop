plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.kotlinxSerialization)
    alias(libs.plugins.composeDesktop)
    alias(libs.plugins.composeCompiler)
}

kotlin { jvmToolchain(25) }

dependencies {
    implementation(projects.application)
    implementation(projects.domain)
    implementation("io.coil-kt.coil3:coil-compose:${libs.versions.coil.get()}") {
        exclude(group = "org.jetbrains.skiko", module = "skiko")
    }
    implementation("io.coil-kt.coil3:coil-network-ktor3:${libs.versions.coil.get()}") {
        exclude(group = "org.jetbrains.skiko", module = "skiko")
    }
    implementation("io.coil-kt.coil3:coil-network-cache-control:${libs.versions.coil.get()}") {
        exclude(group = "org.jetbrains.skiko", module = "skiko")
    }
    implementation("io.coil-kt.coil3:coil-svg:${libs.versions.coil.get()}") {
        exclude(group = "org.jetbrains.skiko", module = "skiko")
    }
    implementation("dev.chrisbanes.haze:haze:1.7.3")
    implementation(libs.compose.runtime)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.materialRipple)
    implementation(libs.compose.ui)
    implementation(libs.compose.components.resources)
    implementation(libs.compottie.lite.get().copy()) {
        exclude(group = "org.jetbrains.skiko", module = "skiko")
    }
    implementation(libs.compose.uiToolingPreview)
    implementation(libs.androidx.lifecycle.viewmodelCompose)
    implementation(libs.androidx.lifecycle.runtimeCompose)
    implementation(libs.androidx.savedstate)
    implementation(libs.androidx.savedstate.compose)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.atomicfu)
    implementation(libs.kmpalette.core)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.kermit)
    implementation(libs.reorderable)
    implementation(libs.jna)
    implementation(libs.sentry.jvm)
    implementation(libs.kotlinx.coroutines.swing)
    testImplementation(libs.kotlin.test)
    testImplementation(compose.desktop.uiTestJUnit4)
    testImplementation(compose.desktop.currentOs)
}

compose.resources {
    publicResClass = true
    packageOfResClass = "nuvio.composeapp.generated.resources"
}

composeCompiler {
    stabilityConfigurationFiles.add(rootProject.layout.projectDirectory.file("composeApp/compose_stability_config.conf"))
}
