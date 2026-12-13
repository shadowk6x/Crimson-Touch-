package com.crimson.touch.core.repository

import com.crimson.touch.core.model.ExternalMediaId
import com.crimson.touch.core.model.Media
import com.crimson.touch.core.model.MediaIdProvider
import com.crimson.touch.core.model.MediaRelation
import com.crimson.touch.core.model.MediaRelationTarget
import com.crimson.touch.core.model.MediaRelationType
import com.crimson.touch.core.network.anilist.AniListApi
import com.crimson.touch.core.network.anilist.AniListError
import com.crimson.touch.core.network.anilist.AniListResult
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
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertFailsWith

class MediaRepositoriesTest {
    @Test
    fun catalogDelegatesSearchAndDetailsAndPreservesProviderIds() = runTest {
        var requestCount = 0
        val repository = AniListCatalogRepository(AniListApi(client { _, _ ->
            requestCount++
            if (requestCount == 1) {
                jsonResponse("""{"data":{"Page":{"media":[{"id":7,"idMal":70,"title":{"userPreferred":"Title"}}]}}}""")
            } else {
                jsonResponse("""{"data":{"Media":{"id":7,"idMal":70,"title":{"userPreferred":"Title"}}}}""")
            }
        }))

        val search = assertIs<AniListResult.Success<List<Media>>>(repository.searchAnime("Title"))
        assertEquals("7", search.value.single().id)
        assertEquals(null, search.value.single().format)
        assertEquals(
            setOf(
                ExternalMediaId(MediaIdProvider.ANILIST, 7),
                ExternalMediaId(MediaIdProvider.MYANIMELIST, 70)
            ),
            search.value.single().externalIds
        )
        val details = assertIs<AniListResult.Success<Media?>>(repository.getAnimeDetails(7))
        assertEquals("7", details.value?.id)
        assertEquals(2, requestCount)
    }

    @Test
    fun emptySearchAndApiFailureRemainDistinct() = runTest {
        val emptyRepository = AniListCatalogRepository(AniListApi(client { _, _ ->
            jsonResponse("""{"data":{"Page":{"media":[]}}}""")
        }))
        assertEquals(emptyList(), assertIs<AniListResult.Success<List<Media>>>(emptyRepository.searchAnime("none")).value)

        val failedRepository = AniListCatalogRepository(AniListApi(client { _, _ ->
            jsonResponse("""{"errors":[{"message":"unavailable"}]}""", HttpStatusCode.InternalServerError)
        }))
        assertIs<AniListError.ApiError>(assertIs<AniListResult.Failure>(failedRepository.searchAnime("Title")).error)
    }

    @Test
    fun detailsNoResultIsAValidNullSuccessAndMalformedResponseStaysFailure() = runTest {
        val noResult = AniListCatalogRepository(AniListApi(client { _, _ -> jsonResponse("""{"data":{"Media":null}}""") }))
        assertEquals(null, assertIs<AniListResult.Success<Media?>>(noResult.getAnimeDetails(999)).value)

        val malformed = AniListCatalogRepository(AniListApi(client { _, _ -> jsonResponse("""{"data":{}}""") }))
        assertIs<AniListError.MalformedResponse>(assertIs<AniListResult.Failure>(malformed.getAnimeDetails(9)).error)
    }

    @Test
    fun trackingDelegatesAuthenticatedLibraryAndPureSequelSelection() = runTest {
        var requests = 0
        val repository = AniListTrackingRepository(AniListApi(client { _, _ ->
            requests++
            if (requests == 1) jsonResponse("""{"data":{"Viewer":{"id":3}}}""")
            else jsonResponse("""{"data":{"MediaListCollection":{"hasNextChunk":false,"lists":[]}}}""")
        }))
        assertEquals(emptyList(), assertIs<AniListResult.Success<List<Media>>>(repository.getAnimeLibrary("offline-token")).value)
        assertEquals(2, requests)

        val media = Media(id = "1", anilistId = 1, relations = listOf(MediaRelation(MediaRelationType.SEQUEL, media = MediaRelationTarget(2, "TV"))))
        assertIs<com.crimson.touch.core.model.SequelSelection.Suggested>(repository.selectNextSequel(media))
    }

    @Test
    fun cancellationPropagatesThroughTrackingRepository() = runTest {
        val repository = AniListTrackingRepository(AniListApi(client { _, _ -> throw CancellationException("cancelled") }))
        assertFailsWith<CancellationException> { repository.getAnimeLibrary("offline-token") }
    }

    @Test
    fun authenticatedLibraryFailureRemainsVisible() = runTest {
        val repository = AniListTrackingRepository(AniListApi(client { _, _ ->
            jsonResponse("""{"errors":[{"message":"unauthorized"}]}""", HttpStatusCode.Unauthorized)
        }))
        assertEquals(
            AniListError.AuthenticationRequired,
            assertIs<AniListResult.Failure>(repository.getAnimeLibrary("offline-token")).error
        )
    }

    private fun client(handler: (io.ktor.client.request.HttpRequestData, Int) -> MockReply): HttpClient {
        var index = 0
        return HttpClient(MockEngine { request ->
            when (val reply = handler(request, index++)) {
                is MockReply.Json -> respond(
                    content = reply.body,
                    status = reply.status,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                )
                MockReply.Cancelled -> throw CancellationException("cancelled")
            }
        }) {
            install(ContentNegotiation) { json(jsonConfiguration) }
        }
    }

    private fun jsonResponse(body: String, status: HttpStatusCode = HttpStatusCode.OK) = MockReply.Json(body, status)

    private sealed interface MockReply {
        data class Json(val body: String, val status: HttpStatusCode) : MockReply
        data object Cancelled : MockReply
    }
}


