package com.nuvio.app.core.storage

class PlatformLocalAccountDataCleanerWorkflow(
    private val appStorage: Storage,
) {
    fun wipe() {
        appStorage.wipe()
    }
}
