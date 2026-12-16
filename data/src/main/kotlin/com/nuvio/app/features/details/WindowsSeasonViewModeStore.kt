package com.nuvio.app.features.details

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.storage.Storage

class WindowsSeasonViewModeStore(storage: Storage, private val profileKeys: ProfileKeys) : SeasonViewModeStore {
    private val store = storage.store("nuvio_season_view_mode")

    override fun load(): SeasonViewMode? =
        SeasonViewMode.parse(store.getString(profileKeys.of("season_view_mode")))

    override fun save(mode: SeasonViewMode) {
        store.putString(profileKeys.of("season_view_mode"), SeasonViewMode.persist(mode))
    }
}
