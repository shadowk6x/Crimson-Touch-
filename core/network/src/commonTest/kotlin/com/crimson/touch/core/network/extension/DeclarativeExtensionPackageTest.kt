package com.crimson.touch.core.network.extension

import com.crimson.touch.core.model.ProviderMediaReference
import com.crimson.touch.core.network.ProviderResult
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class DeclarativeExtensionPackageTest {
    @Test
    fun packageValidationAcceptsSupportedDataOnlyContract() {
        val packageDefinition = ExtensionPackageValidator.parseAndValidate(VALID_PACKAGE)
        assertEquals("example.provider", packageDefinition.id)
        assertEquals(setOf(PackageOperation.SEARCH_ANIME, PackageOperation.RESOLVE_SOURCE), packageDefinition.operations.keys)
    }

    @Test
    fun packageValidationRejectsUnsafeOrUnsupportedDefinitions() {
        assertFailsWith<IllegalArgumentException> {
            ExtensionPackageValidator.parseAndValidate(VALID_PACKAGE.replace("https://media.example", "http://media.example"))
        }
        assertFailsWith<IllegalArgumentException> {
            ExtensionPackageValidator.parseAndValidate(VALID_PACKAGE.replace("/search", "/../search"))
        }
        assertFailsWith<IllegalArgumentException> {
            ExtensionPackageValidator.parseAndValidate(VALID_PACKAGE.replace("\"schemaVersion\": 1", "\"schemaVersion\": 2"))
        }
        assertFailsWith<IllegalArgumentException> {
            ExtensionPackageValidator.parseAndValidate(VALID_PACKAGE.replace("SEARCH_ANIME", "SEARCH_MANGA"))
        }
        assertFailsWith<IllegalArgumentException> {
            ExtensionPackageValidator.parseAndValidate(VALID_PACKAGE.padEnd(ExtensionPackageValidator.MAX_PACKAGE_BYTES + 1, ' '))
        }
    }

    @Test
    fun loopbackHttpIsAllowedOnlyWhenDebugOptionIsEnabled() {
        assertFailsWith<IllegalArgumentException> {
            ExtensionPackageValidator.validateHttpsUrl("http://127.0.0.1:8765/index.json")
        }
        ExtensionPackageValidator.validateHttpsUrl("http://127.0.0.1:8765/index.json", allowLoopbackHttp = true)
        ExtensionPackageValidator.validateHttpsUrl("http://localhost:8765/index.json", allowLoopbackHttp = true)
        assertFailsWith<IllegalArgumentException> {
            ExtensionPackageValidator.validateHttpsUrl("http://example.com/index.json", allowLoopbackHttp = true)
        }
        assertFailsWith<IllegalArgumentException> {
            ExtensionPackageValidator.validateHttpsUrl("http://127.0.0.1:8765/index.json?api_key=secret", allowLoopbackHttp = true)
        }
    }

    @Test
    fun runtimeExecutesSearchAndSourceOperationsWithMockTransport() = runTest {
        val definition = ExtensionPackageValidator.parseAndValidate(VALID_PACKAGE)
        val client = HttpClient(MockEngine { request ->
            val body = when (request.url.encodedPath) {
                "/search" -> """{"results":[{"id":"provider-42","anilistId":42,"title":"Sample Anime","episodes":12}]}"""
                "/resolve" -> """{"sources":[{"uri":"https://stream.example/video.m3u8","mimeType":"application/vnd.apple.mpegurl","quality":"1080p"}]}"""
                else -> error("Unexpected request path: ${request.url.encodedPath}")
            }
            respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
        })
        try {
            val extension = DeclarativeMediaExtension(definition, client)
            val search = extension.searchAnime("sample")
            assertIs<ProviderResult.Success<*>>(search)
            val found = (search as ProviderResult.Success).value.single()
            assertEquals("provider-42", found.id)
            assertEquals(42L, found.anilistId)
            assertEquals("Sample Anime", found.title.userPreferred)
            val source = extension.resolveSource(ProviderMediaReference(definition.id, "42", "episode-1"))
            assertIs<ProviderResult.Success<*>>(source)
            assertEquals("https://stream.example/video.m3u8", (source as ProviderResult.Success).value.single().uri)
        } finally {
            client.close()
        }
    }

    @Test
    fun recordedSampleResponsesParseSearchDetailsEpisodesAndBothSourceTypes() = runTest {
        val definition = ExtensionPackageValidator.parseAndValidate(SAMPLE_PACKAGE)
        val client = HttpClient(MockEngine { request ->
            val body = when (request.url.encodedPath) {
                "/videos-search.json" -> SAMPLE_SEARCH
                "/videos-details.json" -> SAMPLE_DETAILS
                "/videos-episodes.json" -> SAMPLE_EPISODES
                "/videos-sources.json" -> SAMPLE_SOURCES
                else -> error("Unexpected request path: ${request.url.encodedPath}")
            }
            respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
        })
        try {
            val extension = DeclarativeMediaExtension(definition, client)
            val found = assertIs<ProviderResult.Success<*>>(extension.searchAnime("open movies")).value as List<*>
            val media = found.single() as com.crimson.touch.core.model.Media
            assertEquals("blender-open-movies", media.id)
            assertEquals(null, media.anilistId)
            assertEquals("Blender Open Movies", media.title.userPreferred)

            val details = assertIs<ProviderResult.Success<*>>(extension.getAnimeDetails(media.id)).value as com.crimson.touch.core.model.Media
            assertEquals(media.id, details.id)
            val episodes = assertIs<ProviderResult.Success<*>>(extension.getEpisodes(media.id)).value as List<*>
            assertEquals(listOf("Big Buck Bunny", "Tears of Steel", "Sintel"), episodes.map { (it as com.crimson.touch.core.model.Episode).title })

            val sources = assertIs<ProviderResult.Success<*>>(
                extension.resolveSource(ProviderMediaReference(definition.id, media.id, "big-buck-bunny"))
            ).value as List<*>
            assertEquals(setOf("video/mp4", "application/vnd.apple.mpegurl"), sources.map { (it as com.crimson.touch.core.model.ResolvedMediaSource).mimeType }.toSet())
        } finally {
            client.close()
        }
    }

    private companion object {
        val VALID_PACKAGE = """
            {
              "schemaVersion": 1,
              "id": "example.provider",
              "name": "Example Provider",
              "version": "1.0.0",
              "type": "ANIME",
              "baseUrl": "https://media.example",
              "operations": {
                "SEARCH_ANIME": { "path": "/search", "parameter": "q" },
                "RESOLVE_SOURCE": { "path": "/resolve", "parameter": "episode" }
              }
            }
        """.trimIndent()

        val SAMPLE_PACKAGE = """
            { "schemaVersion": 1, "id": "sample.openmovies", "name": "Sample Open Movies", "version": "1.0.0", "type": "ANIME", "baseUrl": "https://media.example", "operations": {
              "SEARCH_ANIME": { "path": "/videos-search.json", "parameter": "q" },
              "ANIME_DETAILS": { "path": "/videos-details.json", "parameter": "id" },
              "EPISODES": { "path": "/videos-episodes.json", "parameter": "mediaId" },
              "RESOLVE_SOURCE": { "path": "/videos-sources.json", "parameter": "episodeId" }
            } }
        """.trimIndent()
        val SAMPLE_SEARCH = """{"results":[{"id":"blender-open-movies","title":{"userPreferred":"Blender Open Movies","english":"Blender Open Movies"},"format":"SERIES","status":"FINISHED","description":"A small sample catalog of openly licensed Blender Foundation short films.","episodes":3}]}"""
        val SAMPLE_DETAILS = """{"media":{"id":"blender-open-movies","title":{"userPreferred":"Blender Open Movies","english":"Blender Open Movies"},"format":"SERIES","status":"FINISHED","description":"A small sample catalog of openly licensed Blender Foundation short films.","episodes":3}}"""
        val SAMPLE_EPISODES = """{"items":[{"id":"big-buck-bunny","number":1,"title":"Big Buck Bunny"},{"id":"tears-of-steel","number":2,"title":"Tears of Steel"},{"id":"sintel","number":3,"title":"Sintel"}]}"""
        val SAMPLE_SOURCES = """{"sources":[{"uri":"https://download.blender.org/peach/bigbuckbunny_movies/BigBuckBunny_320x180.mp4","mimeType":"video/mp4","quality":"320x180 MP4"},{"uri":"https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8","mimeType":"application/vnd.apple.mpegurl","quality":"Adaptive HLS"}]}"""
    }
}

