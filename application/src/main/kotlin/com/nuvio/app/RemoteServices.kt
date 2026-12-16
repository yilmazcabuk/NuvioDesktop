package com.nuvio.app

import com.nuvio.app.core.sync.AccountSync
import com.nuvio.app.features.autosync.SubtitleHttp
import com.nuvio.app.features.cloud.CloudLibraryProviderApi
import com.nuvio.app.features.debrid.DebridProviderApi
import com.nuvio.app.features.details.EpisodeRatingsSource
import com.nuvio.app.features.library.sync.LibrarySyncAdapter
import com.nuvio.app.features.mdblist.MdbListConfiguration
import com.nuvio.app.features.mdblist.MdbListHttpEngine
import com.nuvio.app.features.membership.MemberAccessSource
import com.nuvio.app.features.membership.MembershipOverviewSource
import com.nuvio.app.features.party.PartyChannel
import com.nuvio.app.features.party.PartyGateway
import com.nuvio.app.features.player.skip.IntroSource
import com.nuvio.app.features.servers.ServerProvider
import com.nuvio.app.features.watching.sync.ProgressSyncAdapter
import com.nuvio.app.features.watching.sync.WatchedSyncAdapter

interface RemoteServices {
    suspend fun resetConnection()
    fun partyChannel(partyId: String, memberId: String, events: List<String>): PartyChannel
    val accounts: AccountSync
    val librarySync: LibrarySyncAdapter
    val watchedSync: WatchedSyncAdapter
    val progressSync: ProgressSyncAdapter
    fun servers(): List<ServerProvider>
    fun cloudProviders(): List<CloudLibraryProviderApi>
    fun debridProviders(): List<DebridProviderApi>
    fun mdbList(configuration: MdbListConfiguration): MdbListHttpEngine
    val party: PartyGateway
    val ratings: EpisodeRatingsSource
    val subtitleHttp: SubtitleHttp
    val memberAccess: MemberAccessSource
    val membership: MembershipOverviewSource
    val intros: IntroSource
}
