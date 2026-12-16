package com.nuvio.app.features.membership


interface MembershipOverviewSource {
    suspend fun getMembershipOverview(): MembershipOverview
}
