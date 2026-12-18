import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.Sync
import org.gradle.api.tasks.TaskAction
import org.gradle.jvm.tasks.Jar
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.compose.desktop.application.tasks.AbstractJPackageTask
import java.io.File
import java.nio.file.Files

fun cmdQuote(value: String): String = "\"${value.replace("\"", "\"\"")}\""

fun psSingleQuote(value: String): String = "'${value.replace("'", "''")}'"

fun semanticVersionSortKey(value: String): String =
    value.split('.', '-', '_')
        .joinToString(".") { part ->
            part.toIntOrNull()?.toString()?.padStart(8, '0') ?: part
        }

fun newestDirectory(root: File): File? =
    root.takeIf(File::exists)
        ?.listFiles(File::isDirectory)
        ?.maxByOrNull { semanticVersionSortKey(it.name) }

fun jpackageCompatibleVersion(version: String): String {
    val versionCore = version.substringBefore('-').substringBefore('+').trim()
    val parts = versionCore.split('.').filter { it.isNotBlank() }
    require(parts.isNotEmpty() && parts.size <= 3) {
        "Desktop package version must use one to three numeric components: $version"
    }
    val numbers = parts.map { part ->
        part.toIntOrNull() ?: error("Desktop package version component is not numeric: $version")
    }.toMutableList()
    require(numbers.all { it >= 0 }) {
        "Desktop package version components must not be negative: $version"
    }
    while (numbers.size < 3) {
        numbers += 0
    }
    numbers[0] = numbers[0].coerceAtLeast(1)
    return numbers.joinToString(".")
}

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeDesktop)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinxSerialization)
}

val desktopReleaseVersionName = rootProject.extra["desktopVersionName"] as String
val desktopReleasePackageVersion = jpackageCompatibleVersion(desktopReleaseVersionName)
val windowsPackageName = rootProject.extra["windowsPackageName"] as String
// Keep this identity stable across custom builds and distinct from upstream Nuvio.
val windowsMsiUpgradeUuid = "f2caaafd-e0cd-4124-aa1c-024e43819212"
val desktopSentryResourceDir = rootProject.layout.projectDirectory.dir("desktopSentry/build/generated/sentry")

val isWindowsHost = System.getProperty("os.name").startsWith("Windows", ignoreCase = true)
require(isWindowsHost) { "Nuvio requires Windows." }

val windowsPlayerBridgeArch = when (System.getProperty("os.arch").lowercase()) {
    "aarch64", "arm64" -> "arm64"
    "x86" -> "x86"
    else -> "x64"
}
val windowsPlayerBridgeSource = layout.projectDirectory.file("src/main/native/windows/player_bridge.cpp")
val windowsPlayerBridgeOutput = layout.buildDirectory.file("native/windows/player_bridge.dll")
val windowsPlayerBridgeImportLib = layout.buildDirectory.file("native/windows/player_bridge.lib")
val windowsPlayerBridgePdb = layout.buildDirectory.file("native/windows/player_bridge.pdb")
val windowsPlayerBridgeObj = layout.buildDirectory.file("native/windows/player_bridge.obj")
val windowsPlayerBridgeScript = layout.buildDirectory.file("native/windows/build-player-bridge.bat")
val windowsPlayerRuntimeOutput = layout.buildDirectory.dir("native/windows-runtime")
windowsPlayerBridgeOutput.get().asFile.parentFile.mkdirs()
val windowsWebView2Root = providers.gradleProperty("nuvio.webview2.dir")
    .orElse(providers.environmentVariable("NUVIO_WEBVIEW2_DIR")).orNull
    ?.takeIf { it.isNotBlank() }
    ?.let(::File)
    ?: newestDirectory(File(System.getProperty("user.home"), ".nuget/packages/microsoft.web.webview2"))
    ?: File("__missing_webview2__")
val windowsWebView2IncludeDir = File(windowsWebView2Root, "build/native/include")
val windowsWebView2NativeDir = File(windowsWebView2Root, "build/native/$windowsPlayerBridgeArch")
val windowsWebView2LoaderLib = File(windowsWebView2NativeDir, "WebView2Loader.dll.lib")
val windowsWebView2LoaderDll = File(windowsWebView2NativeDir, "WebView2Loader.dll")
val bundledWindowsLibmpvRuntimeDir = layout.projectDirectory.dir("src/main/native/windows/runtime").asFile
val windowsLibmpvRuntimeDirOverride = providers.gradleProperty("nuvio.windows.libmpv.runtimeDir").orNull
    ?.takeIf { it.isNotBlank() }
    ?.let(::File)
val windowsLibmpvRuntimeDir = windowsLibmpvRuntimeDirOverride
    ?: bundledWindowsLibmpvRuntimeDir.takeIf { File(it, "libmpv-2.dll").exists() }
val windowsLibmpvDllOverride = providers.gradleProperty("nuvio.windows.libmpv.dll").orNull
    ?.takeIf { it.isNotBlank() }
    ?.let(::File)
val windowsLibmpvDll = windowsLibmpvDllOverride
    ?: windowsLibmpvRuntimeDir?.resolve("libmpv-2.dll")
    ?: listOf(
        File("C:/msys64/ucrt64/bin/libmpv-2.dll"),
        File("C:/msys64/mingw64/bin/libmpv-2.dll"),
    ).firstOrNull(File::exists)
val windowsCppRuntimeDllNames = listOf(
    "vcruntime140.dll",
    "vcruntime140_1.dll",
    "msvcp140.dll",
    "msvcp140_1.dll",
    "msvcp140_2.dll",
    "msvcp140_atomic_wait.dll",
    "msvcp140_codecvt_ids.dll",
    "concrt140.dll",
)
val windowsCppRuntimeDlls = windowsCppRuntimeDllNames
    .map { File("C:/Windows/System32", it) }
    .filter(File::exists)
val windowsVsWhere = File("C:/Program Files (x86)/Microsoft Visual Studio/Installer/vswhere.exe")
val windowsVcvarsRelativePath = when (windowsPlayerBridgeArch) {
    "x86" -> "VC\\Auxiliary\\Build\\vcvars32.bat"
    "arm64" -> "VC\\Auxiliary\\Build\\vcvarsarm64.bat"
    else -> "VC\\Auxiliary\\Build\\vcvars64.bat"
}
val windowsVcvarsPath = providers.gradleProperty("nuvio.windows.vcvars.path").orNull
    ?.takeIf { it.isNotBlank() }
val windowsPlayerBridgeJavaHome = providers.systemProperty("java.home").get()
val missingWindowsPlayerBridgeInputs = listOfNotNull(
    "WebView2.h".takeUnless { windowsWebView2IncludeDir.resolve("WebView2.h").exists() },
    "WebView2Loader.dll.lib".takeUnless { windowsWebView2LoaderLib.exists() },
)
val missingWindowsPlayerBridgeMessage = """
    Windows desktop player bridge inputs are missing: ${missingWindowsPlayerBridgeInputs.joinToString()}.
    Install the Microsoft.Web.WebView2 NuGet package or pass -Pnuvio.webview2.dir=C:/path/to/microsoft.web.webview2/version.
    libmpv is loaded at runtime; pass -Pnuvio.windows.libmpv.runtimeDir=C:/path/to/mpv-dlls to bundle it.
""".trimIndent()
val windowsPlayerBridgeCommand = if (missingWindowsPlayerBridgeInputs.isNotEmpty()) {
    listOf(
        "cmd",
        "/c",
        "echo ${missingWindowsPlayerBridgeMessage.replace("\n", " ")} 1>&2 && exit /b 1",
    )
} else {
    val sourceFile = windowsPlayerBridgeSource.asFile
    val outputFile = windowsPlayerBridgeOutput.get().asFile
    val importLibFile = windowsPlayerBridgeImportLib.get().asFile
    val pdbFile = windowsPlayerBridgePdb.get().asFile
    val objFile = windowsPlayerBridgeObj.get().asFile
    val javaIncludeDir = File(windowsPlayerBridgeJavaHome, "include")
    val javaWin32IncludeDir = File(javaIncludeDir, "win32")
    val compileCommand = listOf(
        "cl",
        "/nologo",
        "/EHsc",
        "/std:c++17",
        "/LD",
        "/DUNICODE",
        "/D_UNICODE",
        "/DNOMINMAX",
        "/DWIN32_LEAN_AND_MEAN",
        "/permissive-",
        cmdQuote(sourceFile.absolutePath),
        "/I${cmdQuote(javaIncludeDir.absolutePath)}",
        "/I${cmdQuote(javaWin32IncludeDir.absolutePath)}",
        "/I${cmdQuote(windowsWebView2IncludeDir.absolutePath)}",
        "/Fo${cmdQuote(objFile.absolutePath)}",
        "/Fd${cmdQuote(pdbFile.absolutePath)}",
        "/Fe${cmdQuote(outputFile.absolutePath)}",
        "/link",
        "/NOLOGO",
        "/INCREMENTAL:NO",
        "/IMPLIB:${cmdQuote(importLibFile.absolutePath)}",
        cmdQuote(windowsWebView2LoaderLib.absolutePath),
        "Ole32.lib",
        "User32.lib",
        "Comctl32.lib",
        "Gdi32.lib",
        "Dwmapi.lib",
        "Shell32.lib",
        "D3d11.lib",
    ).joinToString(" ")
    val powershellCompileCommand = compileCommand.replace("\"", "__DQ__")
    val powershellCommand = """
        ${'$'}ErrorActionPreference = 'Stop'
        ${'$'}dq = [char]34
        ${'$'}vcvars = ${psSingleQuote(windowsVcvarsPath.orEmpty())}
        if ([string]::IsNullOrWhiteSpace(${'$'}vcvars)) {
          ${'$'}vswhere = ${psSingleQuote(windowsVsWhere.absolutePath)}
          if (Test-Path -LiteralPath ${'$'}vswhere) {
            ${'$'}vcvars = & ${'$'}vswhere -latest -products '*' -requires Microsoft.VisualStudio.Component.VC.Tools.x86.x64 -find ${psSingleQuote(windowsVcvarsRelativePath)} | Select-Object -First 1
          }
        }
        if ([string]::IsNullOrWhiteSpace(${'$'}vcvars) -or -not (Test-Path -LiteralPath ${'$'}vcvars)) {
          Write-Error 'Visual Studio C++ toolchain was not found. Install MSVC or pass -Pnuvio.windows.vcvars.path=C:\path\to\vcvars64.bat.'
          exit 1
        }
        ${'$'}vcvars = ([string]${'$'}vcvars).Trim()
        ${'$'}bat = ${psSingleQuote(windowsPlayerBridgeScript.get().asFile.absolutePath)}
        ${'$'}compile = ${psSingleQuote(powershellCompileCommand)}.Replace('__DQ__', ${'$'}dq)
        ${'$'}lines = @(
          '@echo off',
          ('set {0}VCVARS={1}{0}' -f ${'$'}dq, ${'$'}vcvars),
          ('call {0}%VCVARS%{0} >nul' -f ${'$'}dq),
          'if errorlevel 1 exit /b %errorlevel%',
          ${'$'}compile,
          'exit /b %ERRORLEVEL%'
        )
        Set-Content -LiteralPath ${'$'}bat -Value ${'$'}lines -Encoding ASCII
        & cmd.exe /d /c ${'$'}bat
        ${'$'}code = ${'$'}LASTEXITCODE
        if (${'$'}code -ne 0) { exit ${'$'}code }
    """.trimIndent()
    listOf(
        "powershell",
        "-NoProfile",
        "-ExecutionPolicy",
        "Bypass",
        "-Command",
        powershellCommand,
    )
}
val buildWindowsPlayerBridge = tasks.register<Exec>("buildWindowsPlayerBridge") {
    notCompatibleWithConfigurationCache("Builds a host-local player bridge against WebView2 and libmpv for Windows.")
    inputs.file(windowsPlayerBridgeSource)
    inputs.file("src/main/native/windows/extended_title_bar.h")
    inputs.file("src/main/native/windows/seek_preview.h")
    if (windowsWebView2IncludeDir.exists()) {
        inputs.dir(windowsWebView2IncludeDir)
    }
    if (windowsWebView2LoaderLib.exists()) {
        inputs.file(windowsWebView2LoaderLib)
    }
    outputs.file(windowsPlayerBridgeOutput)
    outputs.file(windowsPlayerBridgeImportLib)
    outputs.file(windowsPlayerBridgePdb)
    commandLine(windowsPlayerBridgeCommand)
}

val prepareWindowsPlayerRuntime = tasks.register<Sync>("prepareWindowsPlayerRuntime") {
    into(windowsPlayerRuntimeOutput)
    if (windowsWebView2LoaderDll.exists()) {
        from(windowsWebView2LoaderDll)
    }
    windowsCppRuntimeDlls.forEach { dllFile ->
        from(dllFile)
    }
    when {
        windowsLibmpvRuntimeDir?.exists() == true -> {
            from(windowsLibmpvRuntimeDir) {
                include("*.dll")
            }
        }
        windowsLibmpvDll?.exists() == true -> {
            from(windowsLibmpvDll)
        }
    }
}

val generateWindowsPlayerRuntimeIndex = tasks.register<GenerateNativeRuntimeIndexTask>("generateWindowsPlayerRuntimeIndex") {
    dependsOn(prepareWindowsPlayerRuntime)
    runtimeDir.set(windowsPlayerRuntimeOutput)
    indexFile.set(windowsPlayerRuntimeOutput.map { it.file("runtime-files.txt") })
}

abstract class GenerateNativeRuntimeIndexTask : DefaultTask() {
    @get:InputDirectory
    abstract val runtimeDir: DirectoryProperty

    @get:OutputFile
    abstract val indexFile: RegularFileProperty

    @TaskAction
    fun generate() {
        val dir = runtimeDir.get().asFile
        val files = dir
            .listFiles { file -> file.isFile && file.name != indexFile.get().asFile.name }
            .orEmpty()
            .map { it.name }
            .sorted()
        indexFile.get().asFile.writeText(files.joinToString(separator = "\n", postfix = "\n"))
    }
}

tasks.named<Jar>("jar") {
    dependsOn(buildWindowsPlayerBridge, prepareWindowsPlayerRuntime, generateWindowsPlayerRuntimeIndex)
    from(windowsPlayerBridgeOutput) {
        into("native/windows")
    }
    from(windowsPlayerRuntimeOutput) {
        into("native/windows")
    }
    from(layout.projectDirectory.file("src/main/native/windows/engine/nuvio_engine.dll")) {
        into("native/windows")
    }
}

val desktopNativePlayerTasks = setOf(
    "run",
    "runRelease",
    "runDistributable",
    "runReleaseDistributable",
    "createDistributable",
    "createReleaseDistributable",
    "createRuntimeImage",
    "package",
    "packageDistributionForCurrentOS",
    "packageMsi",
    "packageUberJarForCurrentOS",
    "packageReleaseDistributionForCurrentOS",
    "packageReleaseMsi",
    "packageReleaseUberJarForCurrentOS",
)
tasks.matching { it.name in desktopNativePlayerTasks }.configureEach {
    dependsOn(buildWindowsPlayerBridge, prepareWindowsPlayerRuntime, generateWindowsPlayerRuntimeIndex)
}

val desktopLauncher = javaToolchains.launcherFor {
    languageVersion.set(JavaLanguageVersion.of(25))
}

tasks.test {
    systemProperty("nuvio.projectRoot", rootProject.projectDir.absolutePath)
    useJUnitPlatform { includeEngines("junit-vintage") }
    javaLauncher.set(desktopLauncher)
    jvmArgs("--add-opens=java.desktop/java.awt.event=ALL-UNNAMED")
    doFirst {
        val profile = Files.createTempDirectory(temporaryDir.toPath(), "profile-").toFile()
        systemProperty("user.home", profile.absolutePath)
        environment("HOME", profile.absolutePath)
        environment("APPDATA", profile.resolve("Roaming").absolutePath)
        environment("LOCALAPPDATA", profile.resolve("Local").absolutePath)
    }
}


kotlin {
    jvmToolchain(25)
}

sourceSets.main {
    resources.srcDir(desktopSentryResourceDir)
}

// Integration tests exercise internal UI and feature behavior across the assembled app.
tasks.compileTestKotlin {
    for (module in listOf("application", "presentation", "data", "domain")) {
        friendPaths.from(rootProject.file("$module/build/libs/$module.jar"))
        friendPaths.from(rootProject.file("$module/build/classes/kotlin/main"))
    }
}

dependencies {
    implementation(projects.application)
    implementation(projects.domain)
    implementation(projects.data)
    implementation("io.coil-kt.coil3:coil-network-core:${libs.versions.coil.get()}")
    implementation(projects.presentation)

    implementation(compose.desktop.currentOs)

    testImplementation(libs.ktor.client.cio)
    testImplementation(libs.compose.foundation)
    testImplementation(libs.compose.material3)
    testImplementation(libs.compose.components.resources)
    testImplementation(libs.androidx.lifecycle.runtimeCompose)
    testImplementation(libs.androidx.navigation3.ui)
    testImplementation(libs.kotlinx.atomicfu)
    testImplementation(libs.kotlinx.serialization.json)
    testImplementation(libs.reorderable)
    testImplementation("dev.chrisbanes.haze:haze:1.7.3")
    testImplementation("io.coil-kt.coil3:coil-compose:${libs.versions.coil.get()}")
    testImplementation("io.coil-kt.coil3:coil-network-ktor3:${libs.versions.coil.get()}")
    testImplementation("io.coil-kt.coil3:coil-svg:${libs.versions.coil.get()}")
    testImplementation(compose.desktop.uiTestJUnit4)
    testImplementation(kotlin("test-junit"))
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.12.2")
    testRuntimeOnly("org.junit.vintage:junit-vintage-engine:5.12.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:${libs.versions.kotlinx.coroutines.get()}")
    testImplementation("io.ktor:ktor-client-mock:${libs.versions.ktor.get()}")
}

tasks.processResources {
    dependsOn(":desktopSentry:generateSentryDebugMetaPropertiesjava")
}

compose.resources {
    generateResClass = never
}

compose.desktop {
    application {
        javaHome = desktopLauncher.get().metadata.installationPath.asFile.absolutePath
        mainClass = "com.nuvio.app.MainKt"
        val smokePlayerUrl = providers.gradleProperty("nuvio.desktop.smokePlayerUrl").orNull
            ?: System.getenv("NUVIO_DESKTOP_SMOKE_PLAYER_URL")
        jvmArgs += listOfNotNull(
            "--add-opens=java.desktop/java.awt=ALL-UNNAMED",
            "--add-opens=java.desktop/java.awt.event=ALL-UNNAMED",
            "--add-opens=java.desktop/sun.awt.windows=ALL-UNNAMED",
            // The player bridge, JNA and Skiko load native libraries with System.load. JDK 25
            // warns about it at startup and later JDKs will block it unless this is set.
            "--enable-native-access=ALL-UNNAMED",
            // Without these the JVM sizes the heap from the machine's RAM (about
            // 1 GB initial and a quarter of RAM as maximum) and G1 keeps hundreds
            // of MB committed for a live set of roughly 100 MB.
            "-Xms256m",
            "-Xmx2g",
            "-XX:MinHeapFreeRatio=15",
            "-XX:MaxHeapFreeRatio=50",
            // Lets an idle app hand unused heap back to the system.
            "-XX:G1PeriodicGCInterval=15000",
            // Skiko's FrameWatcher calls System.gc() every 30 s while frames are
            // being rendered; as a full collection that is a 40-50 ms pause.
            "-XX:+ExplicitGCInvokesConcurrent",
            smokePlayerUrl?.takeIf { it.isNotBlank() }?.let { "-Dnuvio.desktop.smokePlayerUrl=$it" },
        )

        nativeDistributions {
            targetFormats(TargetFormat.Msi)
            packageName = windowsPackageName
            packageVersion = desktopReleasePackageVersion
            vendor = windowsPackageName
            modules(
                "java.instrument",
                "java.management",
                "java.net.http",
                "jdk.accessibility",
                "jdk.httpserver",
                "jdk.management",
                "jdk.net",
                "jdk.security.auth",
                "jdk.unsupported",
            )
            windows {
                iconFile.set(project.file("src/main/resources/icons/app-icon-original-transparent.ico"))
                upgradeUuid = windowsMsiUpgradeUuid
                shortcut = true
                menu = true
                menuGroup = windowsPackageName
            }
        }

        buildTypes.release.proguard {
            isEnabled.set(false)
        }
    }
}

tasks.withType<AbstractJPackageTask>()
    .matching { it.name.endsWith("Msi") || it.name.endsWith("Exe") }
    .configureEach {
        freeArgs.add("--win-shortcut-prompt")
    }

fun publishWindowsMsiOutput(release: Boolean) {

    val distributionName = if (release) "main-release" else "main"
    val outputDir = layout.buildDirectory.dir("compose/binaries/$distributionName/msi").get().asFile
    val finalMsi = outputDir.resolve("NuvioCustom-Windows-$windowsPlayerBridgeArch-$desktopReleaseVersionName.msi")
    val defaultMsi = outputDir.resolve("$windowsPackageName-$desktopReleasePackageVersion.msi")
    val sourceMsi = defaultMsi.takeIf { it.exists() }
        ?: finalMsi.takeIf { it.exists() }
        ?: error("Expected Windows MSI output in ${outputDir.absolutePath}")

    if (sourceMsi.canonicalFile != finalMsi.canonicalFile) {
        sourceMsi.copyTo(finalMsi, overwrite = true)
    }

    logger.lifecycle("Windows MSI artifact: ${finalMsi.absolutePath}")
    publishWindowsMsiArtifact(finalMsi)
}

fun publishWindowsMsiArtifact(msi: File) {
    val publishedDir = layout.buildDirectory.dir("compose/release-msis").get().asFile
    publishedDir.mkdirs()
    val publishedMsi = publishedDir.resolve(msi.name)
    if (msi.canonicalFile != publishedMsi.canonicalFile) {
        msi.copyTo(publishedMsi, overwrite = true)
    }
    logger.lifecycle("Published Windows MSI artifact: ${publishedMsi.absolutePath}")
}

tasks.matching { it.name == "packageMsi" }.configureEach {
    notCompatibleWithConfigurationCache("Windows MSI artifact publication uses script file operations.")
    doLast {
        publishWindowsMsiOutput(release = false)
    }
}

tasks.matching { it.name == "packageReleaseMsi" }.configureEach {
    notCompatibleWithConfigurationCache("Windows MSI artifact publication uses script file operations.")
    doLast {
        publishWindowsMsiOutput(release = true)
    }
}

composeCompiler {
    stabilityConfigurationFiles.add(project.layout.projectDirectory.file("compose_stability_config.conf"))
    if (providers.gradleProperty("composeCompilerReports").orNull == "true") {
        metricsDestination = layout.buildDirectory.dir("compose_metrics")
        reportsDestination = layout.buildDirectory.dir("compose_reports")
    }
}
