package com.nuvio.app.features.membership


interface MemberAccessSource {
    suspend fun getMemberAccess(): MemberAccess
}
