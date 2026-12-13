package com.crimson.touch.core.repository

import com.crimson.touch.core.network.anilist.AniListApi
import com.crimson.touch.core.network.jsonConfiguration
import com.crimson.touch.core.model.Media
import com.crimson.touch.core.model.MediaCoverImage
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import io.ktor.http.content.OutgoingContent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class HomeDataTest {
    @Test
    fun loadsAllSectionsAndSelectsBannerHero() = runTest {
        val client = client { _, _ -> response(listOf(media(1, "Cover only"), media(2, "Banner hero", banner = "https://img/banner.jpg"))) }
        val holder = holder(client, this)
        testScheduler.advanceUntilIdle()
        holder.awaitSections()

        val state = holder.state.value
        val heroes = assertIs<HomeSectionState.Success<List<HomeHero>>>(state.hero).data
        assertEquals(true, heroes.firstOrNull()?.media?.titleEnglish?.isNotBlank())
        assertEquals(2, assertIs<HomeSectionState.Success<List<HomeMediaItem>>>(state.trending).data.size)
        assertEquals(2, assertIs<HomeSectionState.Success<List<HomeMediaItem>>>(state.popularManga).data.size)
        assertEquals(8.5f, heroes.firstOrNull()?.media?.score)
        client.close()
    }

    @Test
    fun sectionFailureDoesNotBlockOtherSectionsAndCanRetry() = runTest {
        var failSeason = true
        val client = client { request, _ ->
            val query = requestBody(request)
            if (failSeason && "season: MediaSeason!" in query) {
                """{"errors":[{"message":"season endpoint failed"}]}"""
            } else response(listOf(media(7, "Working")))
        }
        val holder = holder(client, this)
        testScheduler.advanceUntilIdle()
        holder.awaitSections()

        assertIs<HomeSectionState.Error>(holder.state.value.trending)
        assertIs<HomeSectionState.Success<List<HomeHero>>>(holder.state.value.hero)
        assertIs<HomeSectionState.Success<List<HomeMediaItem>>>(holder.state.value.popularManga)
        failSeason = false
        holder.retry(HomeSection.Trending)?.join()
        holder.awaitSections()
        testScheduler.runCurrent()
        testScheduler.advanceUntilIdle()
        assertIs<HomeSectionState.Success<List<HomeMediaItem>>>(holder.state.value.trending)
        client.close()
    }

    @Test
    fun cancellationIsNotPresentedAsAnError() = runTest {
        val client = client { request, _ ->
            if ("sort: TRENDING_DESC" in requestBody(request) && "season: MediaSeason!" !in requestBody(request)) throw CancellationException("cancelled")
            response(listOf(media(1, "Working")))
        }
        val holder = holder(client, this)
        testScheduler.advanceUntilIdle()
        assertEquals(HomeSectionState.Loading, holder.state.value.hero)
        assertNull((holder.state.value.hero as? HomeSectionState.Error)?.message)
        client.close()
    }

    @Test
    fun calculatesSeasonForSuppliedDateIncludingDecemberRollover() {
        assertEquals(SeasonYear(AniListSeason.FALL, 2026), currentAniListSeason(HomeCalendarDate(2026, 10, 20)))
        assertEquals(SeasonYear(AniListSeason.WINTER, 2027), currentAniListSeason(HomeCalendarDate(2026, 12, 1)))
        assertEquals(SeasonYear(AniListSeason.WINTER, 2027), currentAniListSeason(HomeCalendarDate(2027, 1, 1)))
    }

    @Test
    fun stripsDescriptionMarkupAndDecodesEntities() {
        assertEquals("Hello & world\n\nNext <line> ©", "<p>Hello &amp; world</p><p>Next &lt;line&gt; &#169;</p>".htmlToPlainText())
    }

    @Test
    fun heroSelectionPrefersBannersThenFillsWithCoversAndRespectsCountLimit() {
        val covers = (1..8).map { id -> Media(id = id.toString(), coverImage = MediaCoverImage(large = "cover$id.jpg")) }
        val banners = (9..18).map { id -> Media(id = id.toString(), bannerImage = "banner$id.jpg", coverImage = MediaCoverImage(large = "cover$id.jpg")) }

        val bannerPreferred = selectFeaturedHeroes(covers.take(2) + banners.take(2))
        assertEquals(listOf(9L, 10L, 1L), bannerPreferred.map { it.media.anilistId })
        assertEquals("banner9.jpg", bannerPreferred.first().imageUrl)
        assertEquals("cover1.jpg", bannerPreferred.last().imageUrl)

        assertEquals(6, selectFeaturedHeroes(banners).size)
        assertEquals((9L..14L).toList(), selectFeaturedHeroes(banners).map { it.media.anilistId })
        assertEquals(3, selectFeaturedHeroes(banners.take(1) + covers.take(2)).size)
        assertEquals(emptyList(), selectFeaturedHeroes(emptyList()))
    }

    private fun holder(client: HttpClient, scope: CoroutineScope) = HomeDataStateHolder(
        scope = scope,
        catalog = AniListHomeCatalog(AniListApi(client)),
        today = { HomeCalendarDate(2026, 10, 20) },
        nowMillis = { 1000L }
    )

    private fun client(handler: (HttpRequestData, Int) -> String): HttpClient {
        var index = 0
        return HttpClient(MockEngine { request ->
            val body = handler(request, index++)
            respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
        }) { install(ContentNegotiation) { json(jsonConfiguration) } }
    }

    private fun response(items: List<String>) = """{"data":{"Page":{"media":[${items.joinToString(",")}]}}}"""

    private fun media(id: Int, title: String, banner: String? = null): String = """{
        "id":$id,"type":"ANIME","title":{"english":"$title","romaji":"R$title","native":"N$title"},
        "coverImage":{"large":"https://img/$id.jpg"},"bannerImage":${banner?.let { "\"$it\"" } ?: "null"},
        "format":"TV","description":"<p>story &amp; more</p>","averageScore":85,"popularity":$id,
        "episodes":12,"genres":["Adventure"],"seasonYear":2026,"isAdult":false,
        "nextAiringEpisode":{"episode":3,"airingAt":1800000000}
    }""".trimIndent()

    private fun requestBody(request: HttpRequestData): String =
        (request.body as? OutgoingContent.ByteArrayContent)?.bytes()?.decodeToString().orEmpty()
}
