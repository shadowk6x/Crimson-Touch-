package com.crimson.touch.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class MediaIdentityTest {
    @Test
    fun numericIdsFromDifferentProvidersAreDistinct() {
        val aniListId = ExternalMediaId(MediaIdProvider.ANILIST, 123)
        val malId = ExternalMediaId(MediaIdProvider.MYANIMELIST, 123)
        assertEquals(false, aniListId == malId)
        assertEquals(
            MediaMatchOutcome.NoMatch,
            MediaIdentityMatcher.match(
                MediaMatchInput(externalIds = setOf(aniListId)),
                listOf(
                    MediaIdentityCandidate(
                        identity = MediaIdentity(setOf(malId))
                    )
                )
            )
        )
    }

    @Test
    fun identityCanContainSeveralProviderIds() {
        val identity = MediaIdentity(
            setOf(
                ExternalMediaId(MediaIdProvider.ANILIST, 10),
                ExternalMediaId(MediaIdProvider.MYANIMELIST, 20)
            )
        )
        assertEquals(2, identity.externalIds.size)
    }

    @Test
    fun sharedNamespacedIdConfirmsIdentity() {
        val candidate = candidate(id = 1)
        val result = MediaIdentityMatcher.match(
            MediaMatchInput(externalIds = setOf(ExternalMediaId(MediaIdProvider.MYANIMELIST, 1))),
            listOf(candidate)
        )
        assertEquals(MediaMatchOutcome.Confirmed(candidate.identity), result)
    }

    @Test
    fun exactAndAlternateTitleMatchesRequireReview() {
        val exact = candidate(1, title = "Example")
        val alternate = candidate(2, title = "Other", alternates = setOf("Example"))
        assertIs<MediaMatchOutcome.CandidateForReview>(
            MediaIdentityMatcher.match(MediaMatchInput(primaryTitle = " example "), listOf(exact))
        )
        assertIs<MediaMatchOutcome.CandidateForReview>(
            MediaIdentityMatcher.match(MediaMatchInput(primaryTitle = "Example"), listOf(alternate))
        )
    }

    @Test
    fun knownYearAndFormatConflictsDisqualifyTitleCandidate() {
        val input = MediaMatchInput(primaryTitle = "Example", format = "TV", releaseYear = 2020)
        assertEquals(
            MediaMatchOutcome.NoMatch,
            MediaIdentityMatcher.match(input, listOf(candidate(1, title = "Example", format = "movie", year = 2020)))
        )
        assertEquals(
            MediaMatchOutcome.NoMatch,
            MediaIdentityMatcher.match(input, listOf(candidate(2, title = "Example", format = "tv", year = 2019)))
        )
    }

    @Test
    fun multiplePlausibleCandidatesAreAmbiguous() {
        val result = MediaIdentityMatcher.match(
            MediaMatchInput(primaryTitle = "Example"),
            listOf(candidate(1, title = "Example"), candidate(2, title = "Example"))
        )
        assertIs<MediaMatchOutcome.Ambiguous>(result)
    }

    @Test
    fun missingMetadataAndEmptyResultsDoNotFabricateMatches() {
        assertEquals(MediaMatchOutcome.NoMatch, MediaIdentityMatcher.match(MediaMatchInput(), listOf(candidate(1))))
        assertEquals(MediaMatchOutcome.NoMatch, MediaIdentityMatcher.match(MediaMatchInput(primaryTitle = "Unknown"), emptyList()))
        val review = MediaIdentityMatcher.match(
            MediaMatchInput(primaryTitle = "Example"),
            listOf(candidate(1, title = "Example", year = null, format = null))
        )
        assertIs<MediaMatchOutcome.CandidateForReview>(review)
    }

    @Test
    fun conflictingIdsWithinSameProviderAreNotConfirmed() {
        val result = MediaIdentityMatcher.match(
            MediaMatchInput(
                externalIds = setOf(ExternalMediaId(MediaIdProvider.ANILIST, 10)),
                primaryTitle = "Example"
            ),
            listOf(candidate(1, title = "Example", provider = MediaIdProvider.ANILIST, externalId = 11))
        )
        assertEquals(MediaMatchOutcome.NoMatch, result)
    }

    private fun candidate(
        id: Long,
        title: String? = null,
        alternates: Set<String> = emptySet(),
        format: String? = null,
        year: Int? = null,
        provider: MediaIdProvider = MediaIdProvider.MYANIMELIST,
        externalId: Long = id
    ) = MediaIdentityCandidate(
        identity = MediaIdentity(setOf(ExternalMediaId(provider, externalId))),
        primaryTitle = title,
        alternateTitles = alternates,
        format = format,
        releaseYear = year
    )
}
