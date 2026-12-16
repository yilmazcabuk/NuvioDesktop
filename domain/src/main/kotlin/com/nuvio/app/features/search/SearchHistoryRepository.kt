package com.nuvio.app.features.search

interface SearchHistoryRepository {
    fun load(profileId: Int): SearchHistory
    fun saveEntries(profileId: Int, entries: List<String>)
    fun saveEnabled(profileId: Int, enabled: Boolean)
}

private const val MAX_RECENT_SEARCHES = 10

data class SearchHistory private constructor(
    val entries: List<String>,
    val enabled: Boolean,
) {
    val visibleEntries get() = if (enabled) entries else emptyList()

    fun record(query: String): SearchHistory {
        val term = query.trim()
        if (!enabled || term.length < 2) return this
        return copy(entries = applySearchHistoryEntry(entries, term, MAX_RECENT_SEARCHES))
    }

    fun remove(query: String) = copy(entries = entries.filterNot { it == query })
    fun withEnabled(value: Boolean) = copy(enabled = value)

    companion object {
        fun restore(entries: List<String>, enabled: Boolean) = SearchHistory(
            entries.map { it.trim() }.filter { it.length >= 2 }.distinct().take(MAX_RECENT_SEARCHES),
            enabled,
        )
    }
}

fun applySearchHistoryEntry(
    current: List<String>,
    query: String,
    limit: Int,
): List<String> =
    buildList {
        add(query)
        current.forEach { existing ->
            if (existing != query && size < limit) {
                add(existing)
            }
        }
    }
