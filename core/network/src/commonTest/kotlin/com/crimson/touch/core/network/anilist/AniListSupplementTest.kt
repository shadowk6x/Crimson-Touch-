package com.crimson.touch.core.network.anilist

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
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class AniListSupplementTest {
    @Test
    fun charactersMapVoiceActorsForAnimeAndOmitThemForManga() = runTest {
        val animeClient = client { CHARACTERS }
        val anime = assertIs<AniListResult.Success<List<AniListCharacter>>>(AniListApi(animeClient).getCharactersResult(42, true)).value.single()
        assertEquals("Mika", anime.name)
        assertEquals("MAIN", anime.role)
        assertEquals("Kana", anime.voiceActorName)
        assertEquals("kana.jpg", anime.voiceActorImageUrl)

        val mangaClient = client { CHARACTERS }
        val manga = assertIs<AniListResult.Success<List<AniListCharacter>>>(AniListApi(mangaClient).getCharactersResult(42, false)).value.single()
        assertNull(manga.voiceActorName)
        assertNull(manga.voiceActorImageUrl)
        animeClient.close(); mangaClient.close()
    }

    @Test
    fun mapsRelationsAndRecommendationsAndFiltersAdultEntries() = runTest {
        var call = 0
        val client = client {
            when (call++) {
                0 -> RELATIONS
                else -> RECOMMENDATIONS
            }
        }
        val api = AniListApi(client)
        val relations = assertIs<AniListResult.Success<List<AniListRelatedMedia>>>(api.getRelatedMediaResult(42)).value
        assertEquals(1, relations.size)
        assertEquals("SEQUEL", relations.single().relationType)
        assertEquals("Follow Up", relations.single().title)
        assertEquals(8.4f, relations.single().score)
        val recommendations = assertIs<AniListResult.Success<List<AniListRecommendation>>>(api.getRecommendationsResult(42)).value
        assertEquals(1, recommendations.size)
        assertEquals("Suggested", recommendations.single().title)
        client.close()
    }

    @Test
    fun emptySupplementalListsAreSuccessful() = runTest {
        val emptyClient = client { """{"data":{"Media":{"characters":{"edges":[]},"relations":{"edges":[]},"recommendations":{"nodes":[]}}}}""" }
        val api = AniListApi(emptyClient)
        assertEquals(emptyList(), assertIs<AniListResult.Success<List<AniListCharacter>>>(api.getCharactersResult(7, true)).value)
        assertEquals(emptyList(), assertIs<AniListResult.Success<List<AniListRelatedMedia>>>(api.getRelatedMediaResult(7)).value)
        assertEquals(emptyList(), assertIs<AniListResult.Success<List<AniListRecommendation>>>(api.getRecommendationsResult(7)).value)
        emptyClient.close()
    }

    @Test
    fun nullRelatedTitleFieldsFallBackToUntitled() = runTest {
        val client = client { """{"data":{"Media":{"relations":{"edges":[{"relationType":"SEQUEL","node":{"id":10,"isAdult":false,"title":{"english":null,"romaji":null,"native":null},"format":null,"coverImage":{"large":null,"medium":null}}}]}}}}""" }
        val related = assertIs<AniListResult.Success<List<AniListRelatedMedia>>>(AniListApi(client).getRelatedMediaResult(42)).value.single()
        assertEquals("Untitled", related.title)
        assertEquals(null, related.format)
        assertEquals(null, related.coverImageUrl)
        client.close()
    }

    @Test
    fun nullCharacterNamesAndPortraitUrlsStayNullInsteadOfTheWordNull() = runTest {
        val client = client { """{"data":{"Media":{"characters":{"edges":[{"role":"MAIN","node":{"id":9,"name":{"full":"Character"},"image":{"large":null,"medium":null}},"voiceActors":[{"name":{"full":null},"image":{"large":null,"medium":null}}]}]}}}}""" }
        val character = assertIs<AniListResult.Success<List<AniListCharacter>>>(AniListApi(client).getCharactersResult(42, true)).value.single()
        assertEquals(null, character.imageUrl)
        assertEquals(null, character.voiceActorName)
        assertEquals(null, character.voiceActorImageUrl)
        client.close()
    }

    private fun client(response: suspend () -> String) = HttpClient(MockEngine {
        respond(response(), HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
    }) { install(ContentNegotiation) { json(jsonConfiguration) } }

    private companion object {
        const val CHARACTERS = """{"data":{"Media":{"characters":{"edges":[{"role":"MAIN","node":{"id":9,"name":{"full":"Mika"},"image":{"large":"mika.jpg"}},"voiceActors":[{"name":{"full":"Kana"},"image":{"large":"kana.jpg"}}]}]}}}}"""
        const val RELATIONS = """{"data":{"Media":{"relations":{"edges":[{"relationType":"SEQUEL","node":{"id":10,"isAdult":false,"title":{"english":"Follow Up","romaji":"Follow Up"},"format":"TV","meanScore":84,"coverImage":{"large":"cover.jpg"}}},{"relationType":"SEQUEL","node":{"id":11,"isAdult":true,"title":{"english":"Adult"}}}]}}}}"""
        const val RECOMMENDATIONS = """{"data":{"Media":{"recommendations":{"nodes":[{"mediaRecommendation":{"id":20,"isAdult":false,"title":{"romaji":"Suggested"},"format":"MOVIE","averageScore":78,"coverImage":{"medium":"suggested.jpg"}}},{"mediaRecommendation":{"id":21,"isAdult":true,"title":{"english":"Adult Suggestion"}}}]}}}}"""
    }
}
