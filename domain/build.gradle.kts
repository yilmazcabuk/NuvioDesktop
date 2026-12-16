plugins {
    alias(libs.plugins.kotlinJvm)
}

kotlin { jvmToolchain(25) }

dependencies {
    testImplementation(libs.kotlin.test)
}
