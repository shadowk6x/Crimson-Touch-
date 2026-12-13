package com.crimson.touch.core.network

import com.crimson.touch.core.model.AniSkipInterval
import com.crimson.touch.core.network.anilist.AniListApi
import com.crimson.touch.core.network.anilist.AniListError
import com.crimson.touch.core.network.anilist.AniListResult
import com.crimson.touch.core.network.aniskip.AniSkipApi
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class ProviderErrorHandlingTest {
    @Test
    fun aniskipDistinguishesDataEmptyInvalidMalformedHttpAndNetworkResults() = runTest {
        val data = assertIs<ProviderResult.Success<*>>(
            AniSkipApi(client(json = """{"results":[{"skipType":"op","interval":{"startTime":1.5,"endTime":90}}]}""")).getSkipTimes(10, 2)
        ).value as List<*>
        assertEquals(AniSkipInterval(1.5f, 90f, "op"), data.single())
        assertEquals(
            ProviderResult.Success(emptyList<AniSkipInterval>()),
            AniSkipApi(client(json = """{"results":[]}""")).getSkipTimes(10, 2)
        )
        assertIs<ProviderError.InvalidRequest>(
            assertIs<ProviderResult.Failure>(AniSkipApi(client(failNetwork = true)).getSkipTimes(0, 2)).error
        )
        assertIs<ProviderError.MalformedResponse>(
            assertIs<ProviderResult.Failure>(AniSkipApi(client(json = """{"results":[{"skipType":"op","interval":{"startTime":1}}]}""")).getSkipTimes(10, 2)).error
        )
        val httpFailure = assertIs<ProviderResult.Failure>(
            AniSkipApi(client(json = """{"message":"temporarily unavailable"}""", status = HttpStatusCode.ServiceUnavailable)).getSkipTimes(10, 2)
        ).error
        assertEquals(503, (httpFailure as ProviderError.ApiError).httpStatus)
        assertIs<ProviderError.NetworkFailure>(
            assertIs<ProviderResult.Failure>(AniSkipApi(client(failNetwork = true)).getSkipTimes(10, 2)).error
        )
    }

    @Test
    fun listProvidersPropagateCoroutineCancellation() = runTest {
        assertFailsWith<CancellationException> { AniSkipApi(client(cancel = true)).getSkipTimes(10, 2) }
    }

    @Test
    fun requestTimeoutsAreDistinctFromNetworkFailures() = runTest {
        assertIs<ProviderError.Timeout>(
            assertIs<ProviderResult.Failure>(AniSkipApi(client(timeout = true)).getSkipTimes(10, 2)).error
        )
        assertEquals(
            AniListError.Timeout,
            assertIs<AniListResult.Failure>(
                AniListApi(client(timeout = true)).getAuthenticatedAnimeLibrary("offline-test-token")
            ).error
        )
    }

    private fun client(
        json: String = "{}",
        status: HttpStatusCode = HttpStatusCode.OK,
        failNetwork: Boolean = false,
        timeout: Boolean = false,
        cancel: Boolean = false
    ): HttpClient = HttpClient(MockEngine { request ->
        when {
            cancel -> throw CancellationException("cancelled")
            timeout -> throw HttpRequestTimeoutException(request)
            failNetwork -> throw IllegalStateException("offline")
            else -> respond(
                content = json,
                status = status,
                headers = headersOf("Content-Type", ContentType.Application.Json.toString())
            )
        }
    }) {
        install(ContentNegotiation) { json(jsonConfiguration) }
    }
}
