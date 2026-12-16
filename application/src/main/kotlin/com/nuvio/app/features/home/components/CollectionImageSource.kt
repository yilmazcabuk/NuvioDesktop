package com.nuvio.app.features.home.components

interface CollectionImageSource {
    fun read(url: String): ByteArray?
    fun invalidate(url: String)
    fun write(url: String, bytes: ByteArray)
    suspend fun download(url: String): ByteArray?
}
