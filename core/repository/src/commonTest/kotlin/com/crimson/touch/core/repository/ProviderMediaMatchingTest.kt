package com.crimson.touch.core.repository

import com.crimson.touch.core.model.Media
import com.crimson.touch.core.model.MediaTitle
import com.crimson.touch.core.model.MediaType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ProviderMediaMatchingTest {
    @Test
    fun normalizesTitlePunctuationAndUsesSynonymVariants() {
        val detail = detail(synonyms = listOf("Kimi no Na wa", "Your Name (2016)", "Name of You", "Extra"))
        assertEquals(listOf("Your Name", "Kimi no Na wa", "Your Name (2016)", "Name of You"), providerSearchQueries(detail))
        val result = candidate("Kimi no Na Wa!")
        assertTrue(scoreProviderMedia(detail, result) > 0.9f)
    }

    @Test
    fun seasonMismatchLowersScoreAndOnlyHighConfidenceAutoSelects() {
        val detail = detail(romaji = "Example Season 2", english = "Example Season 2")
        val right = candidate("Example S2")
        val wrong = candidate("Example Season 1")
        assertTrue(scoreProviderMedia(detail, right) > scoreProviderMedia(detail, wrong))
        assertIs<ProviderMatchDecision.Automatic>(decideProviderMatch(detail, listOf(right, wrong)))
        assertIs<ProviderMatchDecision.Candidates>(decideProviderMatch(detail, listOf(candidate("Totally Different"))))
    }

    @Test
    fun matchingAniListIdIsAnUnambiguousMatch() {
        val decision = decideProviderMatch(detail(), listOf(candidate("Other", anilistId = 42L)))
        assertEquals(1f, assertIs<ProviderMatchDecision.Automatic>(decision).match.score)
    }

    private fun detail(
        romaji: String? = "Your Name",
        english: String? = "Your Name",
        synonyms: List<String> = emptyList()
    ) = DetailMedia(
        anilistId = 42L,
        type = MediaType.ANIME,
        titleEnglish = english,
        titleRomaji = romaji,
        titleNative = null,
        synonyms = synonyms,
        format = null,
        status = null,
        episodes = 1,
        chapters = null,
        volumes = null,
        season = null,
        seasonYear = null,
        studios = emptyList(),
        genres = emptyList(),
        score = null,
        popularity = null,
        description = "",
        coverImageUrl = null,
        bannerImageUrl = null,
        nextAiring = null,
        sourceMaterial = null
    )

    private fun candidate(title: String, anilistId: Long? = null) = Media(
        id = title,
        anilistId = anilistId,
        type = MediaType.ANIME,
        title = MediaTitle(userPreferred = title)
    )
}
