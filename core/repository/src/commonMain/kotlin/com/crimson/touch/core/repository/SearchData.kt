package com.crimson.touch.core.repository

import com.crimson.touch.core.model.Media
import com.crimson.touch.core.network.anilist.AniListApi
import com.crimson.touch.core.network.anilist.AniListError
import com.crimson.touch.core.network.anilist.AniListResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

const val QUICK_SEARCH_MIN_LENGTH = 2
const val QUICK_SEARCH_DEBOUNCE_MILLIS = 350L
const val QUICK_SEARCH_RESULT_LIMIT = 8

sealed interface QuickSearchResults {
    data object Idle : QuickSearchResults
    data object Loading : QuickSearchResults
    data class Success(val items: List<Media>) : QuickSearchResults
    data class Error(val message: String) : QuickSearchResults
}
data class QuickSearchUiState(val query: String = "", val results: QuickSearchResults = QuickSearchResults.Idle)

interface QuickSearchCatalog {
    suspend fun search(query: String): AniListResult<List<Media>>
}
class AniListQuickSearchCatalog(private val api: AniListApi) : QuickSearchCatalog {
    override suspend fun search(query: String) = api.searchMediaResult(query, QUICK_SEARCH_RESULT_LIMIT)
}

class QuickSearchStateHolder(
    private val scope: CoroutineScope,
    private val catalog: QuickSearchCatalog,
    private val debounceMillis: Long = QUICK_SEARCH_DEBOUNCE_MILLIS
) {
    private val _state = MutableStateFlow(QuickSearchUiState())
    val state: StateFlow<QuickSearchUiState> = _state.asStateFlow()
    private var request: Job? = null
    private var generation = 0

    fun setQuery(value: String) {
        if (value == _state.value.query) return
        generation += 1
        val requestedGeneration = generation
        request?.cancel()
        val trimmed = value.trim()
        _state.value = when {
            trimmed.length < QUICK_SEARCH_MIN_LENGTH -> QuickSearchUiState(value, QuickSearchResults.Idle)
            else -> QuickSearchUiState(value, QuickSearchResults.Loading)
        }
        if (trimmed.length < QUICK_SEARCH_MIN_LENGTH) return
        request = scope.launch { runSearch(value, trimmed, requestedGeneration, debounceMillis) }
    }

    fun clear() {
        generation += 1
        request?.cancel()
        request = null
        _state.value = QuickSearchUiState()
    }

    fun retry() {
        val current = _state.value.query
        if (current.trim().length >= QUICK_SEARCH_MIN_LENGTH) {
            generation += 1
            val requestedGeneration = generation
            request?.cancel()
            _state.value = QuickSearchUiState(current, QuickSearchResults.Loading)
            request = scope.launch { runSearch(current, current.trim(), requestedGeneration, 0) }
        }
    }

    private suspend fun runSearch(value: String, trimmed: String, requestedGeneration: Int, waitMillis: Long) {
        try {
            if (waitMillis > 0) delay(waitMillis)
            when (val result = catalog.search(trimmed)) {
                is AniListResult.Success -> {
                    currentCoroutineContext().ensureActive()
                    if (requestedGeneration == generation) {
                        _state.value = QuickSearchUiState(value, QuickSearchResults.Success(result.value.take(QUICK_SEARCH_RESULT_LIMIT)))
                    }
                }
                is AniListResult.Failure -> if (requestedGeneration == generation) {
                    _state.value = QuickSearchUiState(value, QuickSearchResults.Error(result.error.toSearchMessage()))
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Throwable) {
            if (requestedGeneration == generation) {
                _state.value = QuickSearchUiState(value, QuickSearchResults.Error(failure.message?.takeIf(String::isNotBlank) ?: "Unable to search AniList."))
            }
        }
    }
}

private fun AniListError.toSearchMessage(): String = when (this) {
    AniListError.AuthenticationRequired -> "AniList authentication is required."
    is AniListError.ApiError -> messages.firstOrNull() ?: "AniList request failed."
    AniListError.NetworkFailure -> "Unable to reach AniList."
    AniListError.Timeout -> "AniList request timed out."
    is AniListError.MalformedResponse -> detail
    is AniListError.InvalidRequest -> detail
}
