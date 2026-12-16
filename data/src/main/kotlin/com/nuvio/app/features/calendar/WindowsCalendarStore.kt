package com.nuvio.app.features.calendar

import com.nuvio.app.core.storage.ProfileKeys
import com.nuvio.app.core.storage.Storage

class WindowsCalendarStore(storage: Storage, private val profileKeys: ProfileKeys) : CalendarStore {
    private val payloadKey = "calendar_payload"
    private val viewModeKey = "calendar_view_mode"
    private val store = storage.store("nuvio_calendar")

    override fun loadPayload(profileId: Int): String? =
        store.getString(profileKeys.of(payloadKey, profileId))

    override fun savePayload(profileId: Int, payload: String) {
        store.putString(profileKeys.of(payloadKey, profileId), payload)
    }

    override fun loadViewMode(): String? =
        store.getString(profileKeys.of(viewModeKey))

    override fun saveViewMode(value: String) {
        store.putString(profileKeys.of(viewModeKey), value)
    }
}
