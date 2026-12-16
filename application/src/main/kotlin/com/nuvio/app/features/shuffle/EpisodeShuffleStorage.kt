package com.nuvio.app.features.shuffle


interface EpisodeShuffleStore {
    fun load(profileId: Int): String?
    fun save(profileId: Int, payload: String)
}
