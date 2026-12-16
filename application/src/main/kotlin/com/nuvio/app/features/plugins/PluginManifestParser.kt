package com.nuvio.app.features.plugins

import com.nuvio.app.text.MessageKey
import com.nuvio.app.text.Messages
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json

class PluginManifestParserWorkflow(
    private val messages: Messages,
) {
    private val json = Json {
        ignoreUnknownKeys = true
    }

    fun parse(payload: String): PluginManifest {
        val manifest = json.decodeFromString<PluginManifest>(payload)
        require(manifest.name.isNotBlank()) {
            runBlocking { messages.resolve(MessageKey.plugins_manifest_name_missing) }
        }
        require(manifest.version.isNotBlank()) {
            runBlocking { messages.resolve(MessageKey.plugins_manifest_version_missing) }
        }
        require(manifest.scrapers.isNotEmpty()) {
            runBlocking { messages.resolve(MessageKey.plugins_manifest_no_providers) }
        }
        return manifest
    }
}
