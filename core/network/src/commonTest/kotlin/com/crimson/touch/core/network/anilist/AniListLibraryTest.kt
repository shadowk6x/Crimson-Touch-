package com.crimson.touch.core.network.anilist

import com.crimson.touch.core.model.FuzzyDate
import com.crimson.touch.core.model.Media
import com.crimson.touch.core.model.MediaListEntry
import com.crimson.touch.core.model.MediaListStatus
import com.crimson.touch.core.network.jsonConfiguration
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestData
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AniListLibraryTest {
    @Test
    fun retrievesAllChunksAndPreservesEntryProgressAndRelations() = runTest {
        val authorizations = mutableListOf<String?>()
        val client = mockClient { request, index ->
            authorizations += request.headers[HttpHeaders.Authorization]
            when (index) {
                0 -> mockJson(VIEWER)
                1 -> mockJson(collection(hasNextChunk = true, entry(100, "CURRENT", 4, 501)))
                2 -> mockJson(collection(hasNextChunk = false, entry(101, "COMPLETED", 12, 502)))
                else -> error("Unexpected request")
            }
        }

        val result = AniListApi(client).getAuthenticatedAnimeLibrary("test-token", perChunk = 2)

        val library = assertIs<AniListResult.Success<List<com.crimson.touch.core.model.Media>>>(result).value
        assertEquals(listOf(100L, 101L), library.map { it.anilistId })
        assertEquals(MediaListStatus.CURRENT, library[0].userProgress?.status)
        assertEquals(4, library[0].userProgress?.progress)
        assertEquals(501L, library[0].relations.single().media.id)
        assertEquals(MediaListStatus.COMPLETED, library[1].userProgress?.status)
        assertEquals(
            listOf("Bearer test-token", "Bearer test-token", "Bearer test-token"),
            authorizations.filterNotNull()
        )
        client.close()
    }

    @Test
    fun emptyLibraryIsSuccessfulAndEmpty() = runTest {
        val client = mockClient { _, index ->
            if (index == 0) mockJson(VIEWER) else mockJson(collection(hasNextChunk = false))
        }

        val result = AniListApi(client).getAuthenticatedAnimeLibrary("test-token")

        assertEquals(emptyList<Media>(), assertIs<AniListResult.Success<List<Media>>>(result).value)
        client.close()
    }

    @Test
    fun absentProgressRemainsNullAndStatusIsPreserved() = runTest {
        val client = mockClient { _, index ->
            if (index == 0) mockJson(VIEWER)
            else mockJson(collection(hasNextChunk = false, entryWithoutProgress(200, "PAUSED")))
        }

        val result = AniListApi(client).getAuthenticatedAnimeLibrary("test-token")
        val media = assertIs<AniListResult.Success<List<com.crimson.touch.core.model.Media>>>(result).value.single()

        assertNull(media.userProgress?.progress)
        assertEquals(MediaListStatus.PAUSED, media.userProgress?.status)
        client.close()
    }

    @Test
    fun malformedEntryDoesNotBecomeAnEmptyLibrary() = runTest {
        val client = mockClient { _, index ->
            if (index == 0) mockJson(VIEWER)
            else mockJson(collection(hasNextChunk = false, """{"status":"CURRENT","progress":2,"media":{"type":"ANIME"}}"""))
        }

        val result = AniListApi(client).getAuthenticatedAnimeLibrary("test-token")

        assertIs<AniListError.MalformedResponse>(assertIs<AniListResult.Failure>(result).error)
        client.close()
    }

    @Test
    fun invalidProgressFieldIsReportedAsMalformed() = runTest {
        val client = mockClient { _, index ->
            if (index == 0) mockJson(VIEWER)
            else mockJson(collection(hasNextChunk = false, """
                {"status":"CURRENT","progress":"many","media":{"id":201,"type":"ANIME"}}
            """.trimIndent()))
        }

        val result = AniListApi(client).getAuthenticatedAnimeLibrary("test-token")

        assertIs<AniListError.MalformedResponse>(assertIs<AniListResult.Failure>(result).error)
        client.close()
    }

    @Test
    fun graphQlApiAndAuthenticationErrorsAreDistinctFromEmptySuccess() = runTest {
        val apiClient = mockClient { _, index ->
            if (index == 0) mockJson(VIEWER)
            else mockJson("""{"errors":[{"message":"Query validation failed"}]}""")
        }
        val apiResult = AniListApi(apiClient).getAuthenticatedAnimeLibrary("test-token")
        assertIs<AniListError.ApiError>(assertIs<AniListResult.Failure>(apiResult).error)
        apiClient.close()

        val authClient = mockClient { _, _ -> mockJson("{}", HttpStatusCode.Unauthorized) }
        val authResult = AniListApi(authClient).getAuthenticatedAnimeLibrary("test-token")
        assertEquals(AniListError.AuthenticationRequired, assertIs<AniListResult.Failure>(authResult).error)
        authClient.close()

        val graphqlAuthClient = mockClient { _, _ ->
            mockJson("""{"errors":[{"message":"You must be authenticated"}]}""")
        }
        val graphqlAuth = AniListApi(graphqlAuthClient).getAuthenticatedAnimeLibrary("test-token")
        assertEquals(AniListError.AuthenticationRequired, assertIs<AniListResult.Failure>(graphqlAuth).error)
        graphqlAuthClient.close()
    }

    @Test
    fun malformedJsonAndNetworkFailureAreNotReportedAsEmptySuccess() = runTest {
        val malformedClient = mockClient { _, index ->
            if (index == 0) mockJson(VIEWER) else mockJson("not-json")
        }
        val malformed = AniListApi(malformedClient).getAuthenticatedAnimeLibrary("test-token")
        assertIs<AniListError.MalformedResponse>(assertIs<AniListResult.Failure>(malformed).error)
        malformedClient.close()

        val networkClient = mockClient { _, _ -> MockReply.NetworkFailure }
        val network = AniListApi(networkClient).getAuthenticatedAnimeLibrary("test-token")
        assertEquals(AniListError.NetworkFailure, assertIs<AniListResult.Failure>(network).error)
        networkClient.close()
    }

    @Test
    fun blankTokenFailsWithoutMakingARequest() = runTest {
        var requests = 0
        val client = mockClient { _, _ ->
            requests += 1
            mockJson(VIEWER)
        }

        val result = AniListApi(client).getAuthenticatedAnimeLibrary("  ")

        assertEquals(AniListError.AuthenticationRequired, assertIs<AniListResult.Failure>(result).error)
        assertEquals(0, requests)
        client.close()
    }

    @Test
    fun fetchesAndParsesFullMediaListEntry() = runTest {
        val client = mockClient { _, index ->
            if (index == 0) {
                mockJson(VIEWER)
            } else mockJson("""
                {"data":{"MediaList":{
                  "id":5001,"mediaId":123,"status":"CURRENT","score":85.0,"progress":5,"progressVolumes":1,"repeat":0,"private":false,"notes":"Good","hiddenFromStatusLists":false,
                  "startedAt":{"year":2024,"month":1,"day":15},
                  "completedAt":null
                }}}
            """.trimIndent())
        }

        val res = AniListApi(client).getMediaListEntry("token", 123)
        val entry = assertIs<AniListResult.Success<MediaListEntry?>>(res).value
        assertEquals(5001L, entry?.id)
        assertEquals(123L, entry?.mediaId)
        assertEquals(MediaListStatus.CURRENT, entry?.status)
        assertEquals(85.0f, entry?.score)
        assertEquals(5, entry?.progress)
        assertEquals("Good", entry?.notes)
        assertEquals(FuzzyDate(2024, 1, 15), entry?.startedAt)
        assertNull(entry?.completedAt)
        client.close()
    }

    @Test
    fun savesFullMediaListEntry() = runTest {
        val client = mockClient { _, _ ->
            mockJson("""
                {"data":{"SaveMediaListEntry":{
                  "id":5001,"mediaId":123,"status":"COMPLETED","score":90.0,"progress":12,"progressVolumes":null,"repeat":1,"private":true,"notes":"Finished","hiddenFromStatusLists":true,
                  "startedAt":{"year":2024,"month":1,"day":1},
                  "completedAt":{"year":2024,"month":2,"day":1}
                }}}
            """.trimIndent())
        }

        val entryToSave = MediaListEntry(
            id = 5001,
            mediaId = 123,
            status = MediaListStatus.COMPLETED,
            score = 90.0f,
            progress = 12,
            repeat = 1,
            isPrivate = true,
            notes = "Finished",
            hiddenFromStatusLists = true,
            startedAt = FuzzyDate(2024, 1, 1),
            completedAt = FuzzyDate(2024, 2, 1)
        )

        val res = AniListApi(client).saveFullMediaListEntry("token", entryToSave)
        val saved = assertIs<AniListResult.Success<MediaListEntry>>(res).value
        assertEquals(5001L, saved.id)
        assertEquals(MediaListStatus.COMPLETED, saved.status)
        assertEquals(90.0f, saved.score)
        assertEquals(12, saved.progress)
        assertTrue(saved.isPrivate)
        assertTrue(saved.hiddenFromStatusLists)
        assertEquals(FuzzyDate(2024, 2, 1), saved.completedAt)
        client.close()
    }

    @Test
    fun deletesMediaListEntrySuccessfully() = runTest {
        val client = mockClient { _, _ ->
            mockJson("""{"data":{"DeleteMediaListEntry":{"deleted":true}}}""")
        }

        val res = AniListApi(client).deleteMediaListEntry("token", 5001)
        val deleted = assertIs<AniListResult.Success<Boolean>>(res).value
        assertTrue(deleted)
        client.close()
    }

    private fun mockClient(
        handler: (HttpRequestData, Int) -> MockReply
    ): HttpClient {
        var requestCount = 0
        return HttpClient(MockEngine { request ->
            when (val reply = handler(request, requestCount++)) {
                is MockReply.Json -> respond(
                    content = reply.body,
                    status = reply.status,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                )
                MockReply.NetworkFailure -> throw IllegalStateException("offline")
            }
        }) {
            install(ContentNegotiation) { json(jsonConfiguration) }
        }
    }

    private fun mockJson(
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK
    ) = MockReply.Json(body, status)

    private sealed interface MockReply {
        data class Json(val body: String, val status: HttpStatusCode) : MockReply
        data object NetworkFailure : MockReply
    }

    private companion object {
        const val VIEWER = """{"data":{"Viewer":{"id":7}}}"""

        fun entry(id: Long, status: String, progress: Int, sequelId: Long) = """
            {"status":"$status","progress":$progress,"media":{
              "id":$id,"type":"ANIME","format":"TV","status":"RELEASING",
              "title":{"userPreferred":"Sample $id"},
              "relations":{"edges":[{"relationType":"SEQUEL","node":{"id":$sequelId,"format":"TV","status":"NOT_YET_RELEASED"}}]}
            }}
        """.trimIndent()

        fun entryWithoutProgress(id: Long, status: String) = """
            {"status":"$status","media":{"id":$id,"type":"ANIME","format":"TV"}}
        """.trimIndent()

        fun collection(hasNextChunk: Boolean, vararg entries: String) = """
            {"data":{"MediaListCollection":{"hasNextChunk":$hasNextChunk,"lists":[{"entries":[${entries.joinToString(",")}] }]}}}
        """.trimIndent()

    }
}

