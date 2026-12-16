package com.nuvio.app.features.search

import com.nuvio.app.core.storage.DesktopStorage
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

class StoredSearchHistoryRepository(
    private val store: DesktopStorage.Store = DesktopStorage.store("nuvio_search_history"),
) : SearchHistoryRepository {
    override fun load(profileId: Int): SearchHistory {
        val payload = store.getString("search_history_$profileId")
        val entries = try {
            payload?.let { Json.decodeFromString<List<String>>(it) }.orEmpty()
        } catch (_: SerializationException) {
            emptyList()
        }
        return SearchHistory.restore(entries, store.getBoolean("recent_searches_enabled_$profileId") ?: true)
    }

    override fun saveEntries(profileId: Int, entries: List<String>) {
        store.putString("search_history_$profileId", Json.encodeToString(entries))
    }

    override fun saveEnabled(profileId: Int, enabled: Boolean) {
        store.putBoolean("recent_searches_enabled_$profileId", enabled)
    }
}
