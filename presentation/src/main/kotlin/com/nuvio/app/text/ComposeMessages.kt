package com.nuvio.app.text

import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.allStringResources
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

val MessageKey.resource: StringResource get() = Res.allStringResources.getValue(name)

object ComposeMessages : Messages {
    override suspend fun resolve(key: MessageKey, vararg arguments: Any): String =
        if (arguments.isEmpty()) getString(key.resource) else getString(key.resource, *arguments)

    @OptIn(ExperimentalResourceApi::class)
    suspend fun readVoiceModel(): ByteArray = Res.readBytes("files/silero_vad_v5_16k.bin")
}
