package com.nuvio.app.core.storage

class ProfileKeys(private val activeProfileId: () -> Int) {
    fun of(baseKey: String, profileId: Int = activeProfileId()): String = profileKey(baseKey, profileId)
}

fun profileKey(baseKey: String, profileId: Int): String = "${baseKey}_$profileId"
