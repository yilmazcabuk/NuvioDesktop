package com.nuvio.app.features.party

import com.nuvio.app.core.network.SupabaseProvider
import kotlinx.serialization.json.JsonElement
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.broadcastFlow
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import kotlinx.serialization.json.JsonObject

class SupabasePartyChannel(
    private val supabaseProviderRef: Lazy<SupabaseProvider>,
    private val partyId: String,
    private val memberId: String,
    private val events: List<String>,
) : PartyChannel {
    private var channel: RealtimeChannel? = null
    private var jobs: List<Job> = emptyList()

    override val isConnected: Boolean
        get() = channel?.status?.value == RealtimeChannel.Status.SUBSCRIBED

    override suspend fun open(
        scope: CoroutineScope,
        onMessage: (String, JsonObject) -> Unit,
        onConnected: (Boolean) -> Unit,
        onPresence: ((joins: Map<String, JsonElement>, leaves: Map<String, JsonElement>) -> Unit)?,
    ) {
        val created = supabaseProviderRef.value.client.channel("watch-party:$partyId") {
            isPrivate = true
            broadcast {
                receiveOwnBroadcasts = false
                acknowledgeBroadcasts = false
            }
            presence {
                key = memberId
            }
        }
        channel = created
        jobs = events.map { event ->
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                created.broadcastFlow<JsonObject>(event).collect { payload -> onMessage(event, payload) }
            }
        } + listOfNotNull(
            onPresence?.let { handler ->
                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    created.presenceChangeFlow().collect { action ->
                        handler(
                            action.joins.mapValues { it.value.state },
                            action.leaves.mapValues { it.value.state },
                        )
                    }
                }
            },
        ) + scope.launch(start = CoroutineStart.UNDISPATCHED) {
            created.status.collect { status -> onConnected(status == RealtimeChannel.Status.SUBSCRIBED) }
        }
        yield()
        created.subscribe(blockUntilSubscribed = false)
    }

    override suspend fun send(event: String, payload: JsonObject) {
        val current = channel ?: return
        if (current.status.value != RealtimeChannel.Status.SUBSCRIBED) return
        current.broadcast(event, payload)
    }

    override suspend fun track(payload: JsonObject) {
        val current = channel ?: return
        if (current.status.value != RealtimeChannel.Status.SUBSCRIBED) return
        current.track(payload)
    }

    override suspend fun close() {
        jobs.forEach { it.cancel() }
        jobs = emptyList()
        val current = channel ?: return
        channel = null
        runCatching { supabaseProviderRef.value.client.realtime.removeChannel(current) }
    }

}
