package com.nuvio.app.features.calendar


interface CalendarStore {
    fun loadPayload(profileId: Int): String?
    fun savePayload(profileId: Int, payload: String)
    fun loadViewMode(): String?
    fun saveViewMode(value: String)
}
