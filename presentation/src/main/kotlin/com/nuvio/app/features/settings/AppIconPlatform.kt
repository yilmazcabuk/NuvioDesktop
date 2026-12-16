package com.nuvio.app.features.settings

import com.nuvio.app.core.build.AppVersionConfig.PACKAGE_NAME

import java.nio.file.Files
import java.nio.file.Paths
import kotlin.system.exitProcess

class WindowsAppIcons(storage: com.nuvio.app.core.storage.Storage) : AppIcons {
    override val isSupported: Boolean = true
    override val requiresCloseConfirmation: Boolean = true

    private val store = storage.store("nuvio_app_icon")
    private val selectedIconKey = "selected_icon"
    private val selectedIconKeyKey = "selected_icon_key"

    override fun loadSelectedIconKey(): String? = store.getString(selectedIconKeyKey)

    override fun saveSelectedIconKey(key: String) = store.putString(selectedIconKeyKey, key)

    override fun currentIconName(): String? = store.getString(selectedIconKey)

    override suspend fun activateIcon(name: String?): Boolean {
        store.putString(selectedIconKey, name)
                WindowsAppShortcutIconUpdater.updateAsync(AppIconOption.fromPlatformName(name)) {
                    restartWindowsApp()
                }
        return true
    }

    private fun restartWindowsApp() {
        Thread({
            runCatching {
                Thread.sleep(900)
                val appHome = System.getProperty("compose.application.home")?.let { Paths.get(it) }
                val installedLauncher = appHome?.parent?.resolve("$PACKAGE_NAME.exe")
                val parentLauncher = ProcessHandle.current().parent().orElse(null)?.info()?.command()?.orElse(null)?.let { Paths.get(it) }
                val currentLauncher = ProcessHandle.current().info().command().orElse(null)?.let { Paths.get(it) }
                val launcher = sequenceOf(installedLauncher, parentLauncher, currentLauncher).filterNotNull().firstOrNull(Files::isRegularFile)
                    ?: return@runCatching
                ProcessBuilder(launcher.toString()).start()
                exitProcess(0)
            }
        }, "Nuvio Windows app restart").apply {
            isDaemon = false
            start()
        }
    }
}
