package com.nuvio.app.features.player

interface SubtitleFontFiles {
    fun read(name: String): ByteArray?
    fun write(name: String, bytes: ByteArray)
    fun remove(name: String)
    fun mpvFontName(id: String): String
    fun fontsDir(): String
}

val SubtitleFontResolver: SubtitleFontFiles get() = com.nuvio.app.adapters.fontFiles
