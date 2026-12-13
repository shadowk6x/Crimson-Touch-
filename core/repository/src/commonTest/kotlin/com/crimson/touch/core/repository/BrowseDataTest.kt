package com.crimson.touch.core.repository

import com.crimson.touch.core.model.Media
import com.crimson.touch.core.model.MediaTitle
import com.crimson.touch.core.model.MediaType
import com.crimson.touch.core.network.anilist.AniListBrowseQuery
import com.crimson.touch.core.network.anilist.AniListError
import com.crimson.touch.core.network.anilist.AniListMediaPage
import com.crimson.touch.core.network.anilist.AniListResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class BrowseDataTest {
    @Test
    fun pagesAppendAndDeduplicateByAniListId() = runTest {
        val catalog = FakeCatalog { query ->
            if (query.page == 1) AniListResult.Success(AniListMediaPage(listOf(media(1), media(2)), true))
            else AniListResult.Success(AniListMediaPage(listOf(media(2), media(3)), false))
        }
        val holder = BrowseDataStateHolder(MediaType.ANIME, this, catalog, debounceMillis = 0)
        advanceUntilIdle()
        holder.loadMore(); advanceUntilIdle()
        val success = assertIs<BrowseResultsState.Success>(holder.state.value.results).value
        assertEquals(listOf(1L, 2L, 3L), success.items.map { it.anilistId })
        assertEquals(listOf(1, 2), catalog.queries.map(AniListBrowseQuery::page))
    }

    @Test
    fun changingFiltersCancelsOldRequestWithoutPublishingAnError() = runTest {
        val catalog = FakeCatalog { query ->
            if (query.search == "first") delay(2_000)
            AniListResult.Success(AniListMediaPage(listOf(media(if (query.search == "second") 2 else 1)), false))
        }
        val holder = BrowseDataStateHolder(MediaType.MANGA, this, catalog, debounceMillis = 300)
        advanceUntilIdle()
        holder.updateFilters(holder.state.value.filters.copy(search = "first"))
        runCurrent(); advanceTimeBy(300); runCurrent()
        holder.updateFilters(holder.state.value.filters.copy(search = "second"))
        advanceUntilIdle()
        val success = assertIs<BrowseResultsState.Success>(holder.state.value.results).value
        assertEquals(listOf(2L), success.items.map { it.anilistId })
        kotlin.test.assertFalse(holder.state.value.results is BrowseResultsState.Error)
    }

    @Test
    fun filtersAreForwardedAndHentaiRemovedFromGenres() = runTest {
        val catalog = FakeCatalog({ query -> AniListResult.Success(AniListMediaPage(emptyList(), false)) })
        catalog.genreResult = AniListResult.Success(listOf("Action", "Hentai", "Drama"))
        val holder = BrowseDataStateHolder(MediaType.ANIME, this, catalog, debounceMillis = 0)
        advanceUntilIdle()
        holder.updateFilters(BrowseFilters(genres = setOf("Action"), year = 2024, season = "SPRING", format = "TV", status = "RELEASING", sort = BrowseSort.POPULAR))
        advanceUntilIdle()
        kotlin.test.assertFalse(holder.state.value.genres.any { it.equals("Hentai", ignoreCase = true) })
        val query = catalog.queries.last()
        assertEquals(listOf("Action"), query.genres)
        assertEquals(2024, query.year)
        assertEquals("SPRING", query.season)
        assertEquals("TV", query.format)
        assertEquals("RELEASING", query.status)
        assertEquals("POPULARITY_DESC", query.sort)
    }

    private class FakeCatalog(private val fetch: suspend (AniListBrowseQuery) -> AniListResult<AniListMediaPage>) : BrowseCatalog {
        val queries = mutableListOf<AniListBrowseQuery>()
        var genreResult: AniListResult<List<String>> = AniListResult.Success(listOf("Action", "Hentai"))
        override suspend fun media(query: AniListBrowseQuery): AniListResult<AniListMediaPage> {
            queries += query
            return fetch(query)
        }
        override suspend fun genres() = genreResult
    }
    private fun media(id: Long) = Media(id = id.toString(), anilistId = id, type = MediaType.ANIME, title = MediaTitle(english = "Title $id"))
}
