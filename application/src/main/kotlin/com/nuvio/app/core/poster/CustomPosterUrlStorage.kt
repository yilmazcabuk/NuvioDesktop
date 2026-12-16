package com.nuvio.app.core.poster


interface CustomPosterUrlStore {
    fun loadPattern(): String?
    fun savePattern(pattern: String?)
    fun loadEnabledScreens(): Set<String>?
    fun saveEnabledScreens(keys: Set<String>?)
}
