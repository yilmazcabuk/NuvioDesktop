package com.nuvio.app.core.ui


interface CardDepthStyleStore {
    fun loadPayload(): String?
    fun savePayload(payload: String)
}
