package com.nuvio.app.features.details


interface SeasonViewModeStore {
    fun load(): SeasonViewMode?
    fun save(mode: SeasonViewMode)
}
