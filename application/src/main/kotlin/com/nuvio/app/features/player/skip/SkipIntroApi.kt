package com.nuvio.app.features.player.skip


interface IntroSource {
    suspend fun getIntroDbMovieSegments(imdbId: String): IntroDbSegmentsResponse?
    suspend fun getIntroDbSegments(
        imdbId: String,
        season: Int,
        episode: Int,
    ): IntroDbSegmentsResponse?
    suspend fun submitIntro(
        apiKey: String,
        request: SubmitIntroRequest,
    ): Boolean
    suspend fun verifyIntroDbApiKey(apiKey: String): Boolean
    suspend fun getAniSkipTimes(
        malId: String,
        episode: Int,
    ): AniSkipResponse?
    suspend fun queryAnimeSkip(clientId: String, graphqlQuery: String): AnimeSkipGraphqlResponse?
}
