package com.nuvio.app.features.usenet

import com.nuvio.app.features.streams.AddonStreamGroup
import com.nuvio.app.features.streams.StreamItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

enum class UsenetProviderTestResult { SUCCESS, UNREACHABLE, TLS, AUTH, REFUSED, PRIVATE_NETWORK, INVALID }

/** Why the last request to an indexer failed. Categories only: raw errors could echo keys. */
@kotlinx.serialization.Serializable
enum class UsenetIndexerProblem { AUTH, UNREACHABLE, RESPONSE }

/**
 * What settings show for an indexer: a limit pause, the last failure, and the API hits and
 * grabs it reported left for today, when it reports them.
 */
data class UsenetIndexerStatus(
    val pausedUntil: Long = 0,
    val problem: UsenetIndexerProblem? = null,
    val apiHitsLeft: Int? = null,
    val grabsLeft: Int? = null,
    /** When the indexer reported what is left. */
    val leftAt: Long = 0,
)

/** One delivery of a built-in search: the group as it stands now, or an indexer's failure. */
data class UsenetSearchUpdate(
    val group: AddonStreamGroup? = null,
    val failure: String? = null,
)

/** What a failed open says about the next attempt: another release, another provider, or nothing. */
enum class UsenetFailureScope {
    /** This release; other releases may play. */
    SOURCE,
    /** The release's provider accounts; releases read from other providers may play. */
    PROVIDER,
    /** The engine itself; no other release can play now. */
    ENGINE,
}

/** Why preparing a Usenet stream failed, as the engine and the app classify it. */
class UsenetPlaybackException(
    message: String,
    /** The engine's failure kind, such as "missing-article", when it sent one. */
    val failure: String? = null,
    val scope: UsenetFailureScope = UsenetFailureScope.SOURCE,
) : Exception(message)
