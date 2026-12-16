package com.nuvio.app.core.storage

import com.nuvio.app.core.build.AppVersionConfig.PACKAGE_NAME

import co.touchlab.kermit.Logger
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.util.Comparator
import java.util.Properties
import kotlin.io.path.exists

object DesktopStorage : Storage {
    private val json = Json { ignoreUnknownKeys = true }
    private val log = Logger.withTag("DesktopStorage")
    private val stores = mutableMapOf<String, Store>()

    override val rootDir: Path by lazy {
        resolveAppDataDir().also { Files.createDirectories(it) }
    }

    override val cacheDir: Path by lazy {
        runCatching { resolveCacheDir().also { Files.createDirectories(it) } }
            .getOrElse {
                Paths.get(System.getProperty("java.io.tmpdir")).resolve("nuvio-custom-cache")
                    .also { Files.createDirectories(it) }
            }
    }

    override fun store(name: String): Store = synchronized(stores) {
        stores.getOrPut(name) { Store(rootDir.resolve("$name.properties")) }
    }

    override fun wipe() {
        synchronized(stores) {
            stores.values.forEach(Store::clearInMemory)
            stores.clear()
        }
        if (!rootDir.exists()) return
        Files.walk(rootDir).use { stream ->
            stream
                .sorted(Comparator.reverseOrder())
                .filter { it != rootDir }
                .forEach { path -> runCatching { Files.deleteIfExists(path) } }
        }
    }

    private fun resolveAppDataDir(): Path {
        val userHome = Paths.get(System.getProperty("user.home").orEmpty())
        val appData = System.getenv("APPDATA")?.takeIf { it.isNotBlank() }
        return (appData?.let(Paths::get) ?: userHome.resolve("AppData/Roaming")).resolve(PACKAGE_NAME)
    }

    private fun resolveCacheDir(): Path {
        val userHome = Paths.get(System.getProperty("user.home").orEmpty())
        val localAppData = System.getenv("LOCALAPPDATA")?.takeIf { it.isNotBlank() }
        return (localAppData?.let(Paths::get) ?: userHome.resolve("AppData/Local")).resolve(PACKAGE_NAME).resolve("Cache")
    }

    class Store(
        private val file: Path,
    ) : PreferenceStore {
        private val lock = Any()
        private val properties = Properties()
        private var loaded = false

        override fun contains(key: String): Boolean = synchronized(lock) {
            ensureLoaded()
            properties.containsKey(key)
        }

        override fun getString(key: String): String? = synchronized(lock) {
            ensureLoaded()
            properties.getProperty(key)
        }

        override fun putString(key: String, value: String?) = synchronized(lock) {
            ensureLoaded()
            val changed = if (value == null) {
                properties.remove(key) != null
            } else {
                properties.setProperty(key, value) != value
            }
            if (changed) persist()
        }

        override fun getBoolean(key: String): Boolean? =
            getString(key)?.toBooleanStrictOrNull()

        override fun putBoolean(key: String, value: Boolean) {
            putString(key, value.toString())
        }

        override fun getInt(key: String): Int? =
            getString(key)?.toIntOrNull()

        override fun putInt(key: String, value: Int) {
            putString(key, value.toString())
        }

        override fun getFloat(key: String): Float? =
            getString(key)?.toFloatOrNull()

        override fun putFloat(key: String, value: Float) {
            putString(key, value.toString())
        }

        override fun getStringSet(key: String): Set<String>? =
            getString(key)?.let { payload ->
                runCatching { json.decodeFromString<List<String>>(payload).toSet() }.getOrNull()
            }

        override fun putStringSet(key: String, values: Set<String>) {
            putString(key, json.encodeToString(values.toList()))
        }

        override fun remove(key: String) = synchronized(lock) {
            ensureLoaded()
            if (properties.remove(key) != null) persist()
        }

        override fun removeAll(keys: Iterable<String>) = synchronized(lock) {
            ensureLoaded()
            var changed = false
            keys.forEach { key ->
                if (properties.remove(key) != null) changed = true
            }
            if (changed) persist()
        }

        override fun clearInMemory() = synchronized(lock) {
            properties.clear()
            loaded = false
        }

        private fun ensureLoaded() {
            if (loaded) return
            loaded = true
            properties.clear()
            if (!file.exists()) return
            runCatching {
                Files.newInputStream(file).use { input ->
                    properties.load(input)
                }
            }
        }

        private fun persist() {
            runCatching {
                DesktopCache.writeAtomically(file) { pending ->
                    Files.newOutputStream(pending).use { output ->
                        properties.store(output, "Nuvio desktop preferences")
                    }
                }
            }.onFailure { error -> log.w(error) { "could not save ${file.fileName}" } }
        }
    }
}
