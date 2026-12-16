package com.nuvio.app

import com.nuvio.app.core.network.SupabaseProvider
import com.nuvio.app.core.sync.SupabaseAccountSync
import com.nuvio.app.features.autosync.WindowsSubtitleHttp
import com.nuvio.app.features.cloud.PremiumizeCloudLibraryProviderApi
import com.nuvio.app.features.cloud.TorboxCloudLibraryProviderApi
import com.nuvio.app.features.debrid.debridAdapters
import com.nuvio.app.features.details.WindowsEpisodeRatingsSource
import com.nuvio.app.features.library.sync.SupabaseLibrarySyncAdapter
import com.nuvio.app.features.mdblist.MdbListConfiguration
import com.nuvio.app.features.mdblist.MdbListNetworkEngine
import com.nuvio.app.features.membership.WindowsMemberAccessSource
import com.nuvio.app.features.membership.WindowsMembershipOverviewSource
import com.nuvio.app.features.party.SupabasePartyChannel
import com.nuvio.app.features.party.WindowsPartyGateway
import com.nuvio.app.features.player.skip.WindowsIntroSource
import com.nuvio.app.features.servers.emby.EmbyProvider
import com.nuvio.app.features.servers.jellyfin.JellyfinProvider
import com.nuvio.app.features.servers.plex.PlexProvider
import com.nuvio.app.features.servers.silo.SiloProvider
import com.nuvio.app.features.watching.sync.SupabaseProgressSyncAdapter
import com.nuvio.app.features.watching.sync.SupabaseWatchedSyncAdapter

object WindowsRemoteServices : RemoteServices {
    override suspend fun resetConnection() = SupabaseProvider.reset()
    override fun partyChannel(partyId: String, memberId: String, events: List<String>) =
        SupabasePartyChannel(partyId, memberId, events)
    override val accounts get() = SupabaseAccountSync
    override val librarySync get() = SupabaseLibrarySyncAdapter
    override val watchedSync get() = SupabaseWatchedSyncAdapter
    override val progressSync get() = SupabaseProgressSyncAdapter
    override fun servers() = listOf(JellyfinProvider(), EmbyProvider(), PlexProvider(), SiloProvider())
    override fun cloudProviders() = listOf(TorboxCloudLibraryProviderApi(), PremiumizeCloudLibraryProviderApi())
    override fun debridProviders() = debridAdapters()
    override fun mdbList(configuration: MdbListConfiguration) = MdbListNetworkEngine(configuration)
    override val party get() = WindowsPartyGateway
    override val ratings get() = WindowsEpisodeRatingsSource
    override val subtitleHttp get() = WindowsSubtitleHttp
    override val memberAccess get() = WindowsMemberAccessSource
    override val membership get() = WindowsMembershipOverviewSource
    override val intros get() = WindowsIntroSource
}
