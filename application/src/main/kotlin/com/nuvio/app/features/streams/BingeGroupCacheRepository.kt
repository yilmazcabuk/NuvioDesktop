package com.nuvio.app.features.streams

class BingeGroupCacheRepositoryWorkflow(
    private val bingeGroupCacheStorage: BingeGroupCacheStore,
) {

    fun save(contentId: String, bingeGroup: String, filename: String? = null, infoHash: String? = null) {
        bingeGroupCacheStorage.save(hashedKey(contentId), bingeGroup)
        val fn = filename?.takeIf { it.isNotBlank() }
        if (fn != null) {
            bingeGroupCacheStorage.save(filenameHashedKey(contentId), fn)
        } else {
            bingeGroupCacheStorage.remove(filenameHashedKey(contentId))
        }
        val ih = infoHash?.takeIf { it.isNotBlank() }
        if (ih != null) {
            bingeGroupCacheStorage.save(infoHashHashedKey(contentId), ih)
        } else {
            bingeGroupCacheStorage.remove(infoHashHashedKey(contentId))
        }
    }

    fun get(contentId: String): String? {
        return bingeGroupCacheStorage.load(hashedKey(contentId))
    }

    fun getFilename(contentId: String): String? {
        return bingeGroupCacheStorage.load(filenameHashedKey(contentId))
    }

    fun getInfoHash(contentId: String): String? {
        return bingeGroupCacheStorage.load(infoHashHashedKey(contentId))
    }

    fun remove(contentId: String) {
        bingeGroupCacheStorage.remove(hashedKey(contentId))
        bingeGroupCacheStorage.remove(filenameHashedKey(contentId))
        bingeGroupCacheStorage.remove(infoHashHashedKey(contentId))
    }

    private fun hashedKey(contentId: String): String {
        val hash = contentId.fold(0L) { acc, c -> acc * 31 + c.code }.toULong()
        return "binge_group_$hash"
    }

    private fun filenameHashedKey(contentId: String): String {
        val hash = contentId.fold(0L) { acc, c -> acc * 31 + c.code }.toULong()
        return "binge_group_fn_$hash"
    }

    private fun infoHashHashedKey(contentId: String): String {
        val hash = contentId.fold(0L) { acc, c -> acc * 31 + c.code }.toULong()
        return "binge_group_ih_$hash"
    }
}
