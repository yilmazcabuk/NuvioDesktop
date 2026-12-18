<div align="center">

  <img src="https://nuvio.tv/assets/nuvio-app-logo-wordmark.webp" alt="Nuvio" width="320" />

  <p>
    A free, open-source media app for Windows x64.
    <br />
    Bring your own sources. Nuvio turns them into a library with artwork, ratings, subtitles, and your place saved on every screen.
  </p>

  [Website](https://nuvio.tv) · [GitHub releases](https://github.com/NuvioMedia/NuvioDesktop/releases/latest) · [Support Nuvio](https://nuvio.tv/support)

</div>

## Side-by-side installation

The installer registers **Nuvio Custom** as a separate Windows product. It uses
its own shortcuts, `%APPDATA%\Nuvio Custom` profile and
`%LOCALAPPDATA%\Nuvio Custom` cache and WebView2 data. It leaves the original
Nuvio installation and its local data untouched. Install a newer custom MSI
to upgrade this build. The upstream in-app updater is disabled.

## Local interface fonts

Nuvio Custom checks `%APPDATA%\Nuvio Custom\ui-fonts` at startup. Copy the
SF Pro Display and SF Mono OpenType files there, keeping the original names
such as `SFPRODISPLAYREGULAR.OTF` and `SF-Mono-Regular.otf`. Each family needs
its regular face. The UI and player use the available weights and fall back
to the bundled or system fonts when a family is missing. Subtitle choices
stay independent. The MSI does not include these optional fonts.

## Build on Windows x64

Install JDK 25, Git LFS, Visual Studio Build Tools with Desktop development with C++, and the Microsoft WebView2 SDK. The app uses the WebView2 Runtime for playback controls.

From the repository root, fetch the bundled player and install the SDK if needed.

```powershell
git lfs pull
nuget install Microsoft.Web.WebView2 -Version 1.0.4078.44 -OutputDirectory .gradle\nuget
$env:NUVIO_WEBVIEW2_DIR = "$PWD\.gradle\nuget\Microsoft.Web.WebView2.1.0.4078.44"
```

## Run and test

```powershell
.\gradlew.bat :composeApp:run
.\gradlew.bat test
```

## Architecture

Nuvio is a Kotlin/JVM application for Windows x64. Feature packages span
modules, each using standard JVM source directories.

| Module | Responsibility | Project dependencies |
| --- | --- | --- |
| `domain` | Independent business rules, use cases and repository contracts | None |
| `application` | Feature workflows, service contracts, message keys and configuration | `domain` |
| `data` | Profile storage, networking, account sync, media servers and native adapters | `application`, `domain` |
| `presentation` | Compose resources, screens, presenters, window lifecycle and player integration | `application`, `domain` |
| `composeApp` | Windows entry point, dependency wiring, integration tests and installer | All four modules |

[Main.kt](composeApp/src/main/kotlin/com/nuvio/app/Main.kt) creates a
`WindowsAdapters` runtime that owns the data and desktop services and an
[ApplicationGraph](application/src/main/kotlin/com/nuvio/app/ApplicationGraph.kt).
Each graph owns its workflow instances, tracking provider registry and watched-show
cache. The graph creates workflows on first use. Lazy references defer
initialization between features that depend on each other.

Keep business rules in the domain. Define a service interface beside its
consumer, implement it in the outer layer and pass it to the workflow constructor.
For example, `LibraryDisplaySettingsRepositoryWorkflow` accepts a
`LibraryDisplaySettingsStore`. Windows supplies a properties-backed store.
The unit test supplies an in-memory store without starting the desktop app.
Profile-aware stores receive a key generator that reads the active profile at
operation time.

Compose entry points can obtain the current graph through `LocalGraph`.
Pass individual dependencies to child components and workflows. The window supplies
`LocalGraph` and `LocalDesktop` explicitly. Both fail immediately if the
provider is missing. Read those values during composition and pass the
required ports or callbacks into event handlers, background jobs and helpers.
Each integration test can construct its own runtime and decorate remote services
without installing a process-wide graph. `DependencyBoundaryTest` checks
compiled workflows for desktop dependencies and global service lookups.
`GlobalAccessTest` inspects compiled Kotlin files across all five modules for
global graph, workflow and store getters. Windows creates a clock per runtime,
which tests can replace with a fixed clock.

Run the layer tests independently with
`.\gradlew.bat :domain:test :application:test :data:test :presentation:test`
and the Windows integration tests with `.\gradlew.bat :composeApp:test`.

## Package the Windows installer

Set the release version in `composeApp/Configuration/DesktopVersion.properties`. Build the MSI with WiX Toolset installed.

```powershell
.\gradlew.bat :composeApp:packageReleaseMsi
```

The installer is copied to `composeApp/build/compose/release-msis/`.

## License

[GNU General Public License v3.0](./LICENSE)
