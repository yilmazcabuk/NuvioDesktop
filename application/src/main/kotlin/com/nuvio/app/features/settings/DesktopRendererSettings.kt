package com.nuvio.app.features.settings

import com.nuvio.app.core.storage.Storage
import com.nuvio.app.core.storage.appStorage
import java.util.Locale

private const val OpenGlRenderer = "OPENGL"
private const val RenderApiEnvironmentVariable = "SKIKO_RENDER_API"
private const val RenderApiSystemProperty = "skiko.renderApi"

class DesktopRendererSettingsWorkflow(
    private val appStorage: Storage,
) {
    private val openGlEnabledKey = "open_gl_enabled"
    private val store by lazy { appStorage.store("nuvio_desktop_renderer") }
    private var appliedStoredPreference = false

    val isSupported: Boolean
        get() = supportsWindowsOpenGlRenderer(
            osName = System.getProperty("os.name").orEmpty(),
            osArchitecture = System.getProperty("os.arch").orEmpty(),
        )

    val useOpenGl: Boolean
        get() {
            val externalRenderer = externalRendererOverride()
            return if (externalRenderer != null && !appliedStoredPreference) {
                externalRenderer == OpenGlRenderer
            } else {
                loadStoredPreference()
            }
        }

    val isExternallyControlled: Boolean
        get() = externalRendererOverride() != null && !appliedStoredPreference

    fun setUseOpenGl(enabled: Boolean) {
        store.putBoolean(openGlEnabledKey, enabled)
    }

    fun applyBeforeCompose() {
        val storedOpenGlEnabled = runCatching(::loadStoredPreference).getOrDefault(false)
        if (!shouldApplyStoredOpenGlRenderer(
                osName = System.getProperty("os.name").orEmpty(),
                osArchitecture = System.getProperty("os.arch").orEmpty(),
                environmentRenderer = System.getenv(RenderApiEnvironmentVariable),
                systemPropertyRenderer = System.getProperty(RenderApiSystemProperty),
                storedOpenGlEnabled = storedOpenGlEnabled,
            )
        ) {
            return
        }

        runCatching {
            System.setProperty(RenderApiSystemProperty, OpenGlRenderer)
        }.onSuccess {
            appliedStoredPreference = true
        }
    }

    private fun loadStoredPreference(): Boolean =
        store.getBoolean(openGlEnabledKey) ?: false

    private fun externalRendererOverride(): String? =
        System.getenv(RenderApiEnvironmentVariable) ?: System.getProperty(RenderApiSystemProperty)
}

fun applyDesktopRendererPreference() {
    DesktopRendererSettings.applyBeforeCompose()
}

fun supportsWindowsOpenGlRenderer(
    osName: String,
    osArchitecture: String,
): Boolean {
    val normalizedOsName = osName.lowercase(Locale.ROOT)
    val normalizedArchitecture = osArchitecture.lowercase(Locale.ROOT)
    val isArm64 = normalizedArchitecture.contains("aarch64") ||
        normalizedArchitecture.contains("arm64")
    return normalizedOsName.startsWith("windows") && !isArm64
}

fun shouldApplyStoredOpenGlRenderer(
    osName: String,
    osArchitecture: String,
    environmentRenderer: String?,
    systemPropertyRenderer: String?,
    storedOpenGlEnabled: Boolean,
): Boolean =
    storedOpenGlEnabled &&
        environmentRenderer == null &&
        systemPropertyRenderer == null &&
        supportsWindowsOpenGlRenderer(osName, osArchitecture)

val DesktopRendererSettings: DesktopRendererSettingsWorkflow get() = com.nuvio.app.workflows.desktopRendererSettings
