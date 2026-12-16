package com.nuvio.app.features.usenet

class IndexerCooldownException(val until: Long) : IllegalStateException("Indexer limit reached")

interface IndexerSearch {
    suspend fun capabilities(indexer: UsenetIndexer, live: Boolean = false): NewznabCapabilities
    suspend fun search(
        indexer: UsenetIndexer,
        request: UsenetSearchRequest,
        caps: NewznabCapabilities,
        results: Int = UsenetSourceConfiguration.DEFAULT_INDEXER_RESULTS,
    ): List<UsenetRelease>
}
