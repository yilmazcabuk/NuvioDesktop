package com.nuvio.app.features.downloads

import java.io.File
import java.net.URI

class WindowsDownloadSubtitles(localVideoUri: String) : DownloadSubtitleStorage {
    private val directory = File(File(URI(localVideoUri)).path + ".subtitles")

    override fun read(fileName: String): String? =
        runCatching { file(fileName).takeIf(File::isFile)?.readText(Charsets.UTF_8) }.getOrNull()

    override fun write(fileName: String, text: String) {
        check(directory.isDirectory || directory.mkdirs()) { "Cannot create subtitle directory" }
        file(fileName).writeText(text, Charsets.UTF_8)
    }

    override fun localFileUri(fileName: String): String? =
        file(fileName).takeIf(File::isFile)?.toURI()?.toString()

    override fun remove() {
        directory.deleteRecursively()
    }

    private fun file(fileName: String): File {
        require(fileName.isNotBlank() && File(fileName).name == fileName && fileName != "." && fileName != "..")
        return File(directory, fileName)
    }
}
