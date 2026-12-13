package com.crimson.touch.core.repository

import com.crimson.touch.core.model.Media
import com.crimson.touch.core.model.MediaTitle
import com.crimson.touch.core.model.MediaType
import com.crimson.touch.core.network.anilist.AniListError
import com.crimson.touch.core.network.anilist.AniListResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class QuickSearchDataTest {
    @Test
    fun minimumLengthAndDebounceAreApplied() = runTest {
        val catalog = FakeSearchCatalog()
        val holder = QuickSearchStateHolder(this, catalog)
        holder.setQuery("a")
        advanceTimeBy(1000)
        assertEquals(0, catalog.queries.size)
        holder.setQuery("ab")
        advanceTimeBy(349)
        assertEquals(0, catalog.queries.size)
        advanceTimeBy(1)
        runCurrent()
        assertEquals(listOf("ab"), catalog.queries)
        assertIs<QuickSearchResults.Success>(holder.state.value.results)
    }

    @Test
    fun newQueryCancelsPreviousRequestWithoutPublishingAnError() = runTest {
        val catalog = FakeSearchCatalog { query ->
            if (query == "first") delay(5000)
            AniListResult.Success(listOf(media(if (query == "second") 2L else 1L)))
        }
        val holder = QuickSearchStateHolder(this, catalog, debounceMillis = 300)
        holder.setQuery("first")
        advanceTimeBy(300); runCurrent()
        holder.setQuery("second")
        advanceUntilIdle()
        val results = assertIs<QuickSearchResults.Success>(holder.state.value.results)
        assertEquals(listOf(2L), results.items.map { it.anilistId })
        assertFalse(holder.state.value.results is QuickSearchResults.Error)
    }

    @Test
    fun errorsCanBeRetried() = runTest {
        var count = 0
        val catalog = FakeSearchCatalog {
            if (count++ == 0) AniListResult.Failure(AniListError.NetworkFailure)
            else AniListResult.Success(listOf(media(8)))
        }
        val holder = QuickSearchStateHolder(this, catalog, debounceMillis = 0)
        holder.setQuery("retry")
        advanceUntilIdle()
        assertIs<QuickSearchResults.Error>(holder.state.value.results)
        holder.retry()
        advanceUntilIdle()
        assertIs<QuickSearchResults.Success>(holder.state.value.results)
    }

    private class FakeSearchCatalog(
        private val fetch: suspend (String) -> AniListResult<List<Media>> = { AniListResult.Success(emptyList()) }
    ) : QuickSearchCatalog {
        val queries = mutableListOf<String>()
        override suspend fun search(query: String): AniListResult<List<Media>> {
            queries += query
            return fetch(query)
        }
    }
    private fun media(id: Long) = Media(id = id.toString(), anilistId = id, type = MediaType.ANIME, title = MediaTitle(english = "Title $id"))
}
