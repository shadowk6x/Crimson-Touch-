package com.crimson.touch.core.repository

import com.crimson.touch.core.model.Media
import com.crimson.touch.core.model.MediaType
import com.crimson.touch.core.network.anilist.AniListApi
import com.crimson.touch.core.network.anilist.AniListBrowseQuery
import com.crimson.touch.core.network.anilist.AniListError
import com.crimson.touch.core.network.anilist.AniListMediaPage
import com.crimson.touch.core.network.anilist.AniListResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class BrowseSort(val apiValue: String, val label: String) {
    TRENDING("TRENDING_DESC", "Trending"), POPULAR("POPULARITY_DESC", "Popular"),
    TOP_RATED("SCORE_DESC", "Top Rated"), NEWEST("START_DATE_DESC", "Newest"), TITLE("TITLE_ROMAJI", "Title")
}
data class BrowseFilters(
    val search: String = "", val genres: Set<String> = emptySet(), val year: Int? = null,
    val season: String? = null, val format: String? = null, val status: String? = null,
    val sort: BrowseSort = BrowseSort.TRENDING
) {
    val hasActiveFilters: Boolean get() = genres.isNotEmpty() || year != null || season != null || format != null || status != null || sort != BrowseSort.TRENDING
}
data class BrowseSuccess(
    val items: List<Media>, val hasNextPage: Boolean, val loadingMore: Boolean = false,
    val appendError: String? = null
)
sealed interface BrowseResultsState {
    data object Loading : BrowseResultsState
    data class Success(val value: BrowseSuccess) : BrowseResultsState
    data class Error(val message: String) : BrowseResultsState
}
data class BrowseUiState(
    val type: MediaType,
    val filters: BrowseFilters = BrowseFilters(),
    val results: BrowseResultsState = BrowseResultsState.Loading,
    val genres: List<String> = BUNDLED_BROWSE_GENRES,
    val genresLoading: Boolean = false
)

interface BrowseCatalog {
    suspend fun media(query: AniListBrowseQuery): AniListResult<AniListMediaPage>
    suspend fun genres(): AniListResult<List<String>>
}
class AniListBrowseCatalog(private val api: AniListApi) : BrowseCatalog {
    override suspend fun media(query: AniListBrowseQuery) = api.getBrowseMediaResult(query)
    override suspend fun genres() = api.getGenreCollectionResult()
}

private val BUNDLED_BROWSE_GENRES = listOf("Action", "Adventure", "Comedy", "Drama", "Fantasy", "Horror", "Mystery", "Romance", "Sci-Fi", "Slice of Life", "Sports", "Supernatural", "Thriller")
private object BrowseGenreMemoryCache { var value: List<String>? = null }
const val BROWSE_PAGE_SIZE = 30
const val BROWSE_FILTER_DEBOUNCE_MILLIS = 300L

class BrowseDataStateHolder(
    type: MediaType,
    private val scope: CoroutineScope,
    private val catalog: BrowseCatalog,
    private val debounceMillis: Long = BROWSE_FILTER_DEBOUNCE_MILLIS,
    initialFilters: BrowseFilters = BrowseFilters()
) {
    private val _state = MutableStateFlow(BrowseUiState(type, filters = initialFilters))
    val state: StateFlow<BrowseUiState> = _state.asStateFlow()
    private var requestJob: Job? = null
    private var genreJob: Job? = null
    private var page = 1

    init { reload(debounce = false); loadGenres() }

    fun updateFilters(filters: BrowseFilters) {
        if (_state.value.filters == filters) return
        _state.value = _state.value.copy(filters = filters, results = BrowseResultsState.Loading)
        requestJob?.cancel()
        page = 1
        requestJob = scope.launch { if (debounceMillis > 0) delay(debounceMillis); fetchFirst(filters) }
    }
    fun clearFilters() = updateFilters(BrowseFilters(search = _state.value.filters.search))
    fun retry() = reload(debounce = false)
    fun retryAppend() {
        val current = (_state.value.results as? BrowseResultsState.Success)?.value ?: return
        if (!current.hasNextPage || current.loadingMore) return
        requestJob?.cancel()
        requestJob = scope.launch { fetchMore(current) }
    }
    fun loadMore() {
        val current = (_state.value.results as? BrowseResultsState.Success)?.value ?: return
        if (!current.hasNextPage || current.loadingMore || current.appendError != null) return
        requestJob?.cancel()
        requestJob = scope.launch { fetchMore(current) }
    }
    fun reload(debounce: Boolean = false) {
        requestJob?.cancel(); page = 1
        _state.value = _state.value.copy(results = BrowseResultsState.Loading)
        val filters = _state.value.filters
        requestJob = scope.launch { if (debounce) delay(debounceMillis); fetchFirst(filters) }
    }
    private suspend fun fetchFirst(filters: BrowseFilters) {
        try {
            when (val result = catalog.media(filters.query(_state.value.type, 1))) {
                is AniListResult.Success -> { page = 1; _state.value = _state.value.copy(results = BrowseResultsState.Success(BrowseSuccess(result.value.media.distinctBy { it.anilistId?.toString() ?: it.id }, result.value.hasNextPage))) }
                is AniListResult.Failure -> _state.value = _state.value.copy(results = BrowseResultsState.Error(result.error.toBrowseMessage()))
            }
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (failure: Throwable) { _state.value = _state.value.copy(results = BrowseResultsState.Error(failure.message ?: "Unable to load results.")) }
    }
    private suspend fun fetchMore(current: BrowseSuccess) {
        _state.value = _state.value.copy(results = BrowseResultsState.Success(current.copy(loadingMore = true, appendError = null)))
        try {
            val nextPage = page + 1
            when (val result = catalog.media(_state.value.filters.query(_state.value.type, nextPage))) {
                is AniListResult.Success -> {
                    val ids = current.items.mapNotNull { it.anilistId ?: it.id.toLongOrNull() }.toHashSet()
                    val appended = result.value.media.filter { media -> (media.anilistId ?: media.id.toLongOrNull())?.let(ids::add) ?: false }
                    page = nextPage
                    _state.value = _state.value.copy(results = BrowseResultsState.Success(BrowseSuccess(current.items + appended, result.value.hasNextPage)))
                }
                is AniListResult.Failure -> _state.value = _state.value.copy(results = BrowseResultsState.Success(current.copy(appendError = result.error.toBrowseMessage())))
            }
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (failure: Throwable) { _state.value = _state.value.copy(results = BrowseResultsState.Success(current.copy(appendError = failure.message ?: "Unable to load more results."))) }
    }
    private fun loadGenres() {
        BrowseGenreMemoryCache.value?.let { cached ->
            _state.value = _state.value.copy(genres = cached)
            return
        }
        genreJob?.cancel()
        genreJob = scope.launch {
            _state.value = _state.value.copy(genresLoading = true)
            try {
                when (val result = catalog.genres()) {
                    is AniListResult.Success -> {
                        val safeGenres = result.value.filterNot { it.equals("Hentai", true) }
                        BrowseGenreMemoryCache.value = safeGenres
                        _state.value = _state.value.copy(genres = safeGenres, genresLoading = false)
                    }
                    is AniListResult.Failure -> _state.value = _state.value.copy(genresLoading = false)
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Throwable) { _state.value = _state.value.copy(genresLoading = false) }
        }
    }
}

private fun BrowseFilters.query(type: MediaType, page: Int) = AniListBrowseQuery(
    type = type, search = search.takeIf(String::isNotBlank), genres = genres.toList(), year = year,
    season = season.takeIf { type == MediaType.ANIME }, format = format, status = status,
    sort = sort.apiValue, page = page, perPage = BROWSE_PAGE_SIZE
)
private fun AniListError.toBrowseMessage(): String = when (this) {
    AniListError.AuthenticationRequired -> "AniList authentication is required."
    is AniListError.ApiError -> messages.firstOrNull() ?: "AniList request failed."
    AniListError.NetworkFailure -> "Unable to reach AniList."
    AniListError.Timeout -> "AniList request timed out."
    is AniListError.MalformedResponse -> detail
    is AniListError.InvalidRequest -> detail
}
