package com.nuvio.app.features.updater

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class UpdatePreferences(private val updateInstaller: UpdateInstaller, versionName: String = updateInstaller.currentVersionName) {
    private val storedChannel = UpdateChannel.fromStoredValue(updateInstaller.getUpdateChannel())
    private val singleChannel = updateInstaller.hasSingleUpdateChannel
    private val defaultChannel = if (singleChannel) {
        UpdateChannel.ALL_RELEASES
    } else {
        storedChannel ?: UpdateChannel.defaultForVersion(versionName)
    }
    private val _channel = MutableStateFlow(defaultChannel)
    val channel = _channel.asStateFlow()

    init {
        if (updateInstaller.isSupported && (storedChannel == null || storedChannel != defaultChannel)) {
            updateInstaller.setUpdateChannel(_channel.value.storedValue)
        }
    }

    fun setChannel(channel: UpdateChannel) {
        val selectedChannel = if (singleChannel) UpdateChannel.ALL_RELEASES else channel
        if (_channel.value == selectedChannel) return
        updateInstaller.setUpdateChannel(selectedChannel.storedValue)
        updateInstaller.setIgnoredTag(null)
        _channel.value = selectedChannel
    }

    companion object {

    }
}
