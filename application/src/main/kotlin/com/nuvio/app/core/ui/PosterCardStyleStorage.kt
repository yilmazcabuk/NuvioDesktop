package com.nuvio.app.core.ui


interface PosterCardStyleStore {
    fun loadPayload(): String?
    fun savePayload(payload: String)
}
