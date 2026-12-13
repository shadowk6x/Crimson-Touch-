package com.crimson.touch.core.repository

import com.crimson.touch.core.network.anilist.AniListCharacter
import com.crimson.touch.core.network.anilist.AniListRecommendation
import com.crimson.touch.core.network.anilist.AniListRelatedMedia
import com.crimson.touch.core.network.anilist.AniListResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class DetailSupplementDataTest {
    @Test
    fun mapsAnimeCharactersWithJapaneseVoiceActorsAndMangaWithout() = runTest {
        val catalog = FakeCatalog()
        val holder = DetailSupplementStateHolder(this, catalog, { 10L })
        holder.selectMedia(42L, isAnime = true)
        holder.loadCharacters(); holder.awaitLoaded()
        val anime = assertIs<LazyDetailSection.Success<List<DetailCharacter>>>(holder.characters.value).data.single()
        assertEquals("MAIN", anime.role)
        assertEquals("Kana", anime.voiceActorName)

        holder.selectMedia(99L, isAnime = false)
        holder.loadCharacters(); holder.awaitLoaded()
        val manga = assertIs<LazyDetailSection.Success<List<DetailCharacter>>>(holder.characters.value).data.single()
        assertEquals(null, manga.voiceActorName)
        assertEquals(false, catalog.lastAnime)
    }

    @Test
    fun mapsRelationsAndRecommendationsAndUsesCache() = runTest {
        val catalog = FakeCatalog()
        val holder = DetailSupplementStateHolder(this, catalog, { 10L })
        holder.selectMedia(42L, isAnime = true)
        holder.loadRelated(); holder.awaitLoaded()
        val relation = assertIs<LazyDetailSection.Success<List<DetailRelatedMedia>>>(holder.relations.value).data.single()
        val recommendation = assertIs<LazyDetailSection.Success<List<HomeMediaItem>>>(holder.recommendations.value).data.single()
        assertEquals("SEQUEL", relation.relationType)
        assertEquals(51L, relation.item.anilistId)
        assertEquals(52L, recommendation.anilistId)
        holder.loadRelated(); holder.awaitLoaded()
        assertEquals(1, catalog.relationCalls)
        assertEquals(1, catalog.recommendationCalls)
    }

    @Test
    fun emptyListsStaySuccessfulAndCancellationDoesNotBecomeAnError() = runTest {
        val empty = FakeCatalog(empty = true)
        val holder = DetailSupplementStateHolder(this, empty, { 10L })
        holder.selectMedia(42L, isAnime = false)
        holder.loadCharacters(); holder.loadRelated(); holder.awaitLoaded()
        assertEquals(emptyList(), assertIs<LazyDetailSection.Success<List<DetailCharacter>>>(holder.characters.value).data)
        assertEquals(emptyList(), assertIs<LazyDetailSection.Success<List<DetailRelatedMedia>>>(holder.relations.value).data)
        assertEquals(emptyList(), assertIs<LazyDetailSection.Success<List<HomeMediaItem>>>(holder.recommendations.value).data)

        val cancelled = FakeCatalog(cancelCharacters = true)
        val cancellingHolder = DetailSupplementStateHolder(this, cancelled, { 10L })
        cancellingHolder.selectMedia(77L, isAnime = true)
        cancellingHolder.loadCharacters(); cancellingHolder.awaitLoaded()
        assertEquals(LazyDetailSection.Loading, cancellingHolder.characters.value)
    }

    private class FakeCatalog(private val empty: Boolean = false, private val cancelCharacters: Boolean = false) : DetailSupplementCatalog {
        var lastAnime: Boolean? = null
        var relationCalls = 0
        var recommendationCalls = 0
        override suspend fun characters(id: Long, anime: Boolean): AniListResult<List<AniListCharacter>> {
            lastAnime = anime
            if (cancelCharacters) throw CancellationException("cancelled")
            return AniListResult.Success(if (empty) emptyList() else listOf(AniListCharacter(1L, "Rin", null, "MAIN", if (anime) "Kana" else null)))
        }
        override suspend fun relations(id: Long): AniListResult<List<AniListRelatedMedia>> {
            relationCalls++
            return AniListResult.Success(if (empty) emptyList() else listOf(AniListRelatedMedia(51L, "SEQUEL", "Next", null, null, "TV", 8.2f, null)))
        }
        override suspend fun recommendations(id: Long): AniListResult<List<AniListRecommendation>> {
            recommendationCalls++
            return AniListResult.Success(if (empty) emptyList() else listOf(AniListRecommendation(52L, "Pick", null, null, "MOVIE", 7.8f, null)))
        }
    }
}
