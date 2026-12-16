package com.nuvio.app.features.collection


interface CollectionStore {
    fun loadPayload(): String?
    fun savePayload(payload: String)
}
