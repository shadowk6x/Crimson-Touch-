package com.crimson.touch.core.repository

import com.crimson.touch.core.model.Media
import com.crimson.touch.core.model.MediaMatchOutcome
import com.crimson.touch.core.model.MediaIdentityMatcher
import com.crimson.touch.core.model.MediaMatchInput
import com.crimson.touch.core.model.MediaIdentityCandidate
import com.crimson.touch.core.model.SequelSelection
import com.crimson.touch.core.network.anilist.AniListApi
import com.crimson.touch.core.network.anilist.AniListResult

/** Application-facing catalog operations backed by AniList's existing media catalog. */
interface AnimeCatalog {
    suspend fun searchAnime(query: String, page: Int = 1, perPage: Int = 20): AniListResult<List<Media>>
    suspend fun getAnimeDetails(anilistId: Long): AniListResult<Media?>
}

class AniListCatalogRepository(private val api: AniListApi) : AnimeCatalog {
    override suspend fun searchAnime(query: String, page: Int, perPage: Int) =
        api.searchAnimeResult(query, page, perPage)

    override suspend fun getAnimeDetails(anilistId: Long) = api.getMediaDetailsResult(anilistId)
}

/** Authenticated library access and the existing pure sequel-selection capability. */
interface AnimeTrackingRepository {
    suspend fun getAnimeLibrary(accessToken: String, perChunk: Int = 500): AniListResult<List<Media>>

    fun selectNextSequel(
        media: Media,
        library: Collection<Media> = emptyList(),
        encounteredMediaIds: Set<Long> = emptySet()
    ): SequelSelection
}

class AniListTrackingRepository(private val api: AniListApi) : AnimeTrackingRepository {
    override suspend fun getAnimeLibrary(accessToken: String, perChunk: Int) =
        api.getAuthenticatedAnimeLibrary(accessToken, perChunk)

    override fun selectNextSequel(
        media: Media,
        library: Collection<Media>,
        encounteredMediaIds: Set<Long>
    ): SequelSelection = com.crimson.touch.core.model.selectNextSequel(media, library, encounteredMediaIds)
}

/** Exposes conservative cross-provider matching to application-facing repository consumers. */
interface MediaIdentityRepository {
    fun match(input: MediaMatchInput, candidates: Collection<MediaIdentityCandidate>): MediaMatchOutcome
}

class DefaultMediaIdentityRepository : MediaIdentityRepository {
    override fun match(input: MediaMatchInput, candidates: Collection<MediaIdentityCandidate>) =
        MediaIdentityMatcher.match(input, candidates)
}
