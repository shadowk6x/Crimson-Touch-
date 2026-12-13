package com.crimson.touch.core.repository

import com.crimson.touch.core.model.MediaType
import com.crimson.touch.core.network.anilist.AniListApi
import com.crimson.touch.core.network.jsonConfiguration
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class DetailDataTest {
    @Test
    fun detailSuccessMapsAniListFields() = runTest {
        val client = client { detail("ANIME") }
        val holder = holder(client, this)
        holder.load(42)?.join()

        val media = assertIs<DetailUiState.Success>(holder.state.value).media
        assertEquals(42L, media.anilistId)
        assertEquals("Ani Title", media.displayTitle)
        assertEquals("TV", media.format)
        assertEquals("FINISHED", media.status)
        assertEquals(listOf("Studio One"), media.studios)
        assertEquals(listOf("Action"), media.genres)
        assertEquals(8.6f, media.score)
        assertEquals("Plain synopsis & detail", media.description)
        assertEquals("LIGHT_NOVEL", media.sourceMaterial)
        client.close()
    }

    @Test
    fun failureCanRetrySuccessfully() = runTest {
        var attempt = 0
        val client = client {
            attempt++
            if (attempt == 1) """{"errors":[{"message":"Temporary failure"}]}"""
            else detail("ANIME")
        }
        val holder = holder(client, this)
        holder.load(42)?.join()
        val error = assertIs<DetailUiState.Error>(holder.state.value)
        assertEquals("Temporary failure", error.message)
        holder.retry()?.join()
        assertEquals(2, attempt)
        assertIs<DetailUiState.Success>(holder.state.value)
        client.close()
    }

    @Test
    fun cancellationIsNotReportedAsError() = runTest {
        val client = client { throw CancellationException("cancelled") }
        val holder = holder(client, this)
        holder.load(42)?.join()
        assertEquals(DetailUiState.Loading, holder.state.value)
        client.close()
    }

    @Test
    fun mangaAndAnimeAreMappedToTheirCorrectKinds() = runTest {
        val animeClient = client { detail("ANIME") }
        val animeHolder = holder(animeClient, this)
        animeHolder.load(42)?.join()
        assertEquals(false, assertIs<DetailUiState.Success>(animeHolder.state.value).media.isManga)

        val mangaClient = client { detail("MANGA") }
        val mangaHolder = holder(mangaClient, this)
        mangaHolder.load(42)?.join()
        val manga = assertIs<DetailUiState.Success>(mangaHolder.state.value).media
        assertEquals(true, manga.isManga)
        assertEquals(100, manga.chapters)
        assertEquals(10, manga.volumes)
        assertEquals(MediaType.MANGA, manga.type)
        animeClient.close()
        mangaClient.close()
    }

    @Test
    fun synopsisTrimsEndsAndCollapsesLongBlankRuns() = runTest {
        val client = client { detail("ANIME").replace("<p>Plain synopsis &amp; detail</p>", "<p>\n  Alpha</p><p></p><p></p><p>Beta  </p>\n") }
        val holder = holder(client, this)
        holder.load(42)?.join()
        val media = assertIs<DetailUiState.Success>(holder.state.value).media
        assertEquals("Alpha\n\nBeta", media.description)
        client.close()
    }

    private fun holder(client: HttpClient, scope: CoroutineScope) = DetailDataStateHolder(
        scope = scope,
        catalog = AniListDetailCatalog(AniListApi(client)),
        nowMillis = { 1_000L }
    )

    private fun client(handler: suspend () -> String): HttpClient = HttpClient(MockEngine {
        respond(handler(), HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
    }) { install(ContentNegotiation) { json(jsonConfiguration) } }

    private fun detail(type: String) = """{"data":{"Media":{
        "id":42,"type":"$type","title":{"english":"Ani Title","romaji":"Romaji","native":"Native"},
        "coverImage":{"large":"cover.jpg"},"bannerImage":"banner.jpg","format":"TV","status":"FINISHED",
        "description":"<p>Plain synopsis &amp; detail</p>","meanScore":86,"popularity":1234,
        "episodes":24,"chapters":100,"volumes":10,"season":"FALL","seasonYear":2026,
        "source":"LIGHT_NOVEL","studios":{"nodes":[{"name":"Studio One"}]},
        "genres":["Action"],"isAdult":false,"nextAiringEpisode":{"episode":4,"airingAt":1800000000}
    }}}""".trimIndent()
}
