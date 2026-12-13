package com.crimson.touch.core.network.anilist

import com.crimson.touch.core.model.MediaType
import com.crimson.touch.core.network.jsonConfiguration
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.http.content.OutgoingContent
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class AniListBrowseTest {
    @Test
    fun separateApiClientsDoNotReuseAnotherClientsResponse() = runTest {
        val firstClient = client { """{"data":{"Page":{"pageInfo":{"hasNextPage":false},"media":[{"id":1,"type":"ANIME","title":{"english":"First"}}]}}}""" }
        val secondClient = client { """{"data":{"Page":{"pageInfo":{"hasNextPage":false},"media":[{"id":2,"type":"ANIME","title":{"english":"Second"}}]}}}""" }
        val filters = AniListBrowseQuery(type = MediaType.ANIME, search = "same query", perPage = 1)
        try {
            val first = assertIs<AniListResult.Success<AniListMediaPage>>(AniListApi(firstClient).getBrowseMediaResult(filters))
            val second = assertIs<AniListResult.Success<AniListMediaPage>>(AniListApi(secondClient).getBrowseMediaResult(filters))
            assertEquals("First", first.value.media.single().title.english)
            assertEquals("Second", second.value.media.single().title.english)
        } finally {
            firstClient.close()
            secondClient.close()
        }
    }

    @Test
    fun mixedQuickSearchPreservesSearchMatchOrderAndFiltersAdultItems() = runTest {
        var body = ""
        val client = client { request ->
            body = request.bodyText()
            """{"data":{"Page":{"media":[{"id":31,"type":"MANGA","title":{"english":null,"romaji":"Manga match","native":"Native"},"format":"MANGA","seasonYear":2023,"meanScore":91,"isAdult":false},{"id":32,"type":"ANIME","title":{"english":"Anime match"},"format":"TV","seasonYear":2024,"averageScore":82,"isAdult":false},{"id":33,"type":"ANIME","title":{"english":"Adult match"},"isAdult":true}]}}}"""
        }
        val result = AniListApi(client).searchMediaResult("match")
        val media = assertIs<AniListResult.Success<List<com.crimson.touch.core.model.Media>>>(result).value
        assertEquals(listOf(31L, 32L), media.map { it.anilistId })
        assertEquals(listOf(MediaType.MANGA, MediaType.ANIME), media.map { it.type })
        assertEquals("Manga match", media.first().title.romaji)
        val variables = Json.parseToJsonElement(body).let { (it as kotlinx.serialization.json.JsonObject)["variables"] as kotlinx.serialization.json.JsonObject }
        assertTrue(body.contains("SEARCH_MATCH"))
        assertEquals("false", variables["isAdult"]?.toString())
        assertEquals(null, variables["type"])
        client.close()
    }

    @Test
    fun browseQueryBuildsVariablesForAllOptionalFiltersAndExcludesAdults() = runTest {
        var body = ""
        val client = client { request ->
            body = request.bodyText()
            """{"data":{"Page":{"pageInfo":{"hasNextPage":true},"media":[{"id":10,"type":"ANIME","title":{"english":"Allowed"},"isAdult":false},{"id":11,"type":"ANIME","isAdult":true}]}}}"""
        }
        val result = AniListApi(client).getBrowseMediaResult(AniListBrowseQuery(
            type = MediaType.ANIME, search = "space", genres = listOf("Action", "Sci-Fi"), year = 2026,
            season = "FALL", format = "TV", status = "RELEASING", sort = "SCORE_DESC", page = 2, perPage = 30
        ))
        val page = assertIs<AniListResult.Success<AniListMediaPage>>(result).value
        assertEquals(listOf(10L), page.media.map { it.anilistId })
        assertTrue(page.hasNextPage)
        val variables = Json.parseToJsonElement(body).let { (it as kotlinx.serialization.json.JsonObject)["variables"] as kotlinx.serialization.json.JsonObject }
        assertEquals("space", variables["search"]?.toString()?.trim('"'))
        assertEquals(listOf("Action", "Sci-Fi"), (variables["genreIn"] as kotlinx.serialization.json.JsonArray).map { it.toString().trim('"') })
        assertEquals("FALL", variables["season"]?.toString()?.trim('"'))
        assertEquals("false", variables["isAdult"]?.toString())
        client.close()
    }

    @Test
    fun genreCollectionFiltersAdultGenre() = runTest {
        val client = client { _ -> """{"data":{"GenreCollection":["Action","Hentai","Comedy"]}}""" }
        assertEquals(listOf("Action", "Comedy"), assertIs<AniListResult.Success<List<String>>>(AniListApi(client).getGenreCollectionResult()).value)
        client.close()
    }

    private fun client(response: suspend (HttpRequestData) -> String) = HttpClient(MockEngine { request ->
        respond(response(request), HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
    }) { install(ContentNegotiation) { json(jsonConfiguration) } }

    private fun HttpRequestData.bodyText(): String = ((body as OutgoingContent.ByteArrayContent).bytes()).decodeToString()
}
