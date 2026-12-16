import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import java.io.File
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.kotlinxSerialization)
}

kotlin { jvmToolchain(25) }

abstract class DownloadAudioSyncRuntimeTask : DefaultTask() {
    @get:Input
    abstract val version: Property<String>

    @get:Input
    abstract val sha256: Property<String>

    @get:Input
    abstract val fileName: Property<String>

    @get:OutputFile
    abstract val outputFile: RegularFileProperty

    @TaskAction
    fun download() {
        val jar = outputFile.get().asFile
        fun checksum(file: File) = MessageDigest.getInstance("SHA-256")
            .digest(file.readBytes()).joinToString("") { "%02x".format(it) }
        if (jar.isFile && checksum(jar) == sha256.get()) return
        jar.parentFile.mkdirs()
        val partial = File(jar.path + ".part")
        val url = URI("https://github.com/k2-fsa/sherpa-onnx/releases/download/v${version.get()}/${fileName.get()}")
        try {
            url.toURL().openConnection().apply {
                connectTimeout = 30_000
                readTimeout = 60_000
            }.getInputStream().use { input -> partial.outputStream().use { input.copyTo(it) } }
            val digest = checksum(partial)
            check(digest == sha256.get()) { "Checksum mismatch for $url" }
            Files.move(partial.toPath(), jar.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } finally {
            partial.delete()
        }
    }
}

// Same pinned speech runtime as NuvioTV. Download only during a build, never at
// configuration time, and verify the upstream release before adding it to the classpath.
val sherpaOnnxVersion = "1.13.8"
val sherpaOnnxDesktopJars = buildMap {
    put("sherpa-onnx-jvm-$sherpaOnnxVersion.jar", "77b7b047fade4eadada96b568eb92615049aaf1dc317c7244e46c1ea38b9a63b")
        put(
            "sherpa-onnx-native-lib-win-x64-$sherpaOnnxVersion.jar",
            "33fbdbd5410e9ba9bdda94aa164ec8f7825bb49246420d8ce9bdd88219d97039",
        )
}
val downloadDesktopAudioSyncRuntime = sherpaOnnxDesktopJars.map { (jarName, jarSha256) ->
    tasks.register<DownloadAudioSyncRuntimeTask>("downloadDesktopAudioSyncRuntime-${jarName.removeSuffix(".jar")}") {
        version.set(sherpaOnnxVersion)
        sha256.set(jarSha256)
        fileName.set(jarName)
        outputFile.set(layout.buildDirectory.file("audio-sync/desktop/$jarName"))
    }
}

dependencies {
    implementation(
        files(downloadDesktopAudioSyncRuntime.map { task -> task.flatMap { it.outputFile } })
            .builtBy(downloadDesktopAudioSyncRuntime),
    )
    implementation(libs.quickjs.kt)
    implementation(libs.ksoup)
    api(files("libs/nuvio-engine-jvm-0.1.9.jar"))
    implementation(libs.jna)
    implementation(projects.domain)
    implementation(projects.application)
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation(libs.ktor.client.cio)
    implementation(libs.supabase.postgrest)
    implementation(libs.supabase.auth)
    implementation(libs.supabase.functions)
    implementation(libs.supabase.storage)
    implementation(libs.supabase.realtime)
    implementation(libs.kotlinx.atomicfu)
    implementation("io.coil-kt.coil3:coil-network-core:${libs.versions.coil.get()}")
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kermit)
    testImplementation(libs.kotlin.test)
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:${libs.versions.kotlinx.coroutines.get()}")
}
