package com.nuvio.app.features.mdblist

data class MdbListSettings(
    val enabled: Boolean = false,
    val apiKey: String = "",
    val useImdb: Boolean = true,
    val useTmdb: Boolean = true,
    val useTomatoes: Boolean = true,
    val useMetacritic: Boolean = true,
    val useTrakt: Boolean = true,
    val useLetterboxd: Boolean = true,
    val useAudience: Boolean = true,
    val useMal: Boolean = true,
    val showOnHero: Boolean = false,
    val accountScope: MdbListAuthScope? = null,
) {
    val hasApiKey: Boolean
        get() = apiKey.isNotBlank()

    val hasCredentials: Boolean
        get() = hasApiKey || accountScope != null

    val isActive: Boolean
        get() = enabled && hasCredentials

    internal val credential: MdbListRatingsCredential?
        get() = apiKey.trim().takeIf { it.isNotEmpty() }?.let { MdbListRatingsCredential.ApiKey(it) }
            ?: accountScope?.let { MdbListRatingsCredential.Account(it) }

    internal fun withAccount(state: MdbListAuthState, profileId: Int): MdbListSettings = copy(
        accountScope = state.scope.takeIf { state.isAuthenticated && it.profileId == profileId }
    )

    fun isProviderEnabled(providerId: String): Boolean =
        when (providerId) {
            RatingProviders.PROVIDER_IMDB -> useImdb
            RatingProviders.PROVIDER_TMDB -> useTmdb
            RatingProviders.PROVIDER_TOMATOES -> useTomatoes
            RatingProviders.PROVIDER_METACRITIC -> useMetacritic
            RatingProviders.PROVIDER_TRAKT -> useTrakt
            RatingProviders.PROVIDER_LETTERBOXD -> useLetterboxd
            RatingProviders.PROVIDER_AUDIENCE -> useAudience
            RatingProviders.PROVIDER_MAL -> useMal
            else -> false
        }

    fun enabledProvidersInPriorityOrder(): List<String> =
        RatingProviders.PROVIDER_PRIORITY_ORDER.filter(::isProviderEnabled)
}
