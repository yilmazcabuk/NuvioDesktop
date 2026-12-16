package com.nuvio.app.core.storage

import com.nuvio.app.adapters
import java.net.URL
import java.nio.file.Path

interface Storage {
    val rootDir: Path
    val cacheDir: Path
    fun store(name: String): PreferenceStore
    fun wipe()
}

interface PreferenceStore {
    fun contains(key: String): Boolean
    fun getString(key: String): String?
    fun putString(key: String, value: String?)
    fun getBoolean(key: String): Boolean?
    fun putBoolean(key: String, value: Boolean)
    fun getInt(key: String): Int?
    fun putInt(key: String, value: Int)
    fun getFloat(key: String): Float?
    fun putFloat(key: String, value: Float)
    fun getStringSet(key: String): Set<String>?
    fun putStringSet(key: String, values: Set<String>)
    fun remove(key: String)
    fun removeAll(keys: Iterable<String>)
    fun clearInMemory()
}

interface ResourceCache {
    fun installVersionedFiles(namespace: String, files: Map<String, ByteArray>): Path
    fun installVersionedResources(namespace: String, resources: Map<String, URL>): Path
}

val appStorage: Storage get() = adapters.storage
val appCache: ResourceCache get() = adapters.cache
