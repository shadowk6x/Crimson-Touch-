package com.crimson.touch.core.repository

import com.crimson.touch.core.model.Media
import com.crimson.touch.core.model.MediaType
import com.crimson.touch.core.network.ProviderError
import com.crimson.touch.core.network.ProviderResult
import com.crimson.touch.core.network.anilist.AniListApi
import com.crimson.touch.core.network.anilist.AniListResult

/** Provider-independent search contract. Provider IDs stay attached to each result. */
interface SearchProvider {
    val id: String
    val label: String

    suspend fun search(
        query: String,
        type: MediaType = MediaType.ANIME,
        page: Int = 1,
        pageSize: Int = 20
    ): ProviderResult<SearchPage>
}

data class SearchPage(
    val items: List<Media>,
    val nextPage: Int?
)

class AniListSearchProvider(private val api: AniListApi, private val includeAdult: Boolean? = false) : SearchProvider {
    override val id = "anilist"
    override val label = "AniList"

    override suspend fun search(query: String, type: MediaType, page: Int, pageSize: Int): ProviderResult<SearchPage> {
        if (!validSearch(query, type, page, pageSize)) return invalidSearch(id)
        val result = if (type == MediaType.ANIME) {
            api.searchAnimeResult(query.trim(), page, pageSize, includeAdult)
        } else {
            api.searchMangaResult(query.trim(), page, pageSize, includeAdult)
        }
        return when (result) {
            is AniListResult.Success -> ProviderResult.Success(
                SearchPage(result.value, if (result.value.size >= pageSize) page + 1 else null)
            )
            is AniListResult.Failure -> ProviderResult.Failure(
                when (val error = result.error) {
                    com.crimson.touch.core.network.anilist.AniListError.AuthenticationRequired -> ProviderError.ApiError(id, 401)
                    is com.crimson.touch.core.network.anilist.AniListError.ApiError -> ProviderError.ApiError(id, error.httpStatus ?: 0, error.messages.firstOrNull())
                    com.crimson.touch.core.network.anilist.AniListError.NetworkFailure -> ProviderError.NetworkFailure(id)
                    com.crimson.touch.core.network.anilist.AniListError.Timeout -> ProviderError.Timeout(id)
                    is com.crimson.touch.core.network.anilist.AniListError.MalformedResponse -> ProviderError.MalformedResponse(id, error.detail)
                    is com.crimson.touch.core.network.anilist.AniListError.InvalidRequest -> ProviderError.InvalidRequest(id, error.detail)
                }
            )
        }
    }
}

/** A fixed source order makes provider chips and result routing deterministic. */
class SearchProviderRegistry(providers: List<SearchProvider>) {
    private val byId = providers.associateBy(SearchProvider::id)
    val providers: List<SearchProvider> = providers.toList()

    init {
        require(this.providers.map(SearchProvider::id).distinct().size == this.providers.size) {
            "Search provider IDs must be unique."
        }
    }

    fun get(id: String): SearchProvider? = byId[id]
}

private fun validSearch(query: String, type: MediaType, page: Int, pageSize: Int): Boolean =
    query.isNotBlank() && type != MediaType.NOVEL && page > 0 && pageSize in 1..50

private fun invalidSearch(providerId: String) = ProviderResult.Failure(
    ProviderError.InvalidRequest(providerId, "Search query, media type, page, or page size is invalid.")
)
