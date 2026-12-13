package com.crimson.touch.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SequelSelectionTest {
    @Test
    fun selectsOneReliableTvSequel() {
        val result = selectNextSequel(source(sequel(20, "TV")))

        assertEquals(SequelSelection.Suggested(MediaRelationTarget(id = 20, format = "TV")), result)
    }

    @Test
    fun doesNotTreatPrequelAsSequel() {
        val result = selectNextSequel(source(relation(20, "TV", MediaRelationType.PREQUEL)))

        assertEquals(SequelSelection.None, result)
    }

    @Test
    fun excludesSpecialsAndMusicFormats() {
        val result = selectNextSequel(source(sequel(20, "SPECIAL"), sequel(21, "MUSIC")))

        assertEquals(SequelSelection.None, result)
    }

    @Test
    fun deduplicatesSequelEdgesByMediaId() {
        val result = selectNextSequel(source(sequel(20, "TV"), sequel(20, "TV")))

        assertIs<SequelSelection.Suggested>(result)
        assertEquals(20L, result.candidate.id)
    }

    @Test
    fun missingTargetsAndFormatsAreHandledConservatively() {
        val result = selectNextSequel(
            source(
                MediaRelation(MediaRelationType.SEQUEL, media = MediaRelationTarget(format = "TV")),
                sequel(20, format = null)
            )
        )

        assertEquals(SequelSelection.None, result)
    }

    @Test
    fun multiplePlausibleTvSequelsAreReportedAsAmbiguous() {
        val result = selectNextSequel(source(sequel(30, "TV"), sequel(20, "TV")))

        assertEquals(
            SequelSelection.Ambiguous(
                listOf(MediaRelationTarget(id = 20, format = "TV"), MediaRelationTarget(id = 30, format = "TV"))
            ),
            result
        )
    }

    @Test
    fun doesNotRecommendCompletedCandidate() {
        val completed = libraryEntry(20, MediaListStatus.COMPLETED, progress = 12)

        assertEquals(SequelSelection.None, selectNextSequel(source(sequel(20, "TV")), listOf(completed)))
    }

    @Test
    fun identifiesInProgressCandidateWithProgress() {
        val current = libraryEntry(20, MediaListStatus.CURRENT, progress = 5)

        val result = selectNextSequel(source(sequel(20, "TV")), listOf(current))

        assertEquals(
            SequelSelection.InProgress(MediaRelationTarget(id = 20, format = "TV"), 5, MediaListStatus.CURRENT),
            result
        )
    }

    @Test
    fun missingProgressIsDistinctFromZeroAndDoesNotLookNew() {
        val entryWithoutProgress = Media(id = "20", anilistId = 20)

        val result = selectNextSequel(source(sequel(20, "TV")), listOf(entryWithoutProgress))

        assertEquals(SequelSelection.AlreadyEncountered(20, progress = null, status = null), result)
    }

    @Test
    fun knownZeroProgressRemainsZero() {
        val plannedAtZero = libraryEntry(20, MediaListStatus.CURRENT, progress = 0)

        val result = selectNextSequel(source(sequel(20, "TV")), listOf(plannedAtZero))

        assertEquals(
            SequelSelection.InProgress(MediaRelationTarget(id = 20, format = "TV"), 0, MediaListStatus.CURRENT),
            result
        )
    }

    @Test
    fun doesNotRecommendCandidateEncounteredThroughAnotherPath() {
        val result = selectNextSequel(source(sequel(20, "TV")), encounteredMediaIds = setOf(20))

        assertEquals(SequelSelection.AlreadyEncountered(20, progress = null, status = null), result)
    }

    @Test
    fun noEligibleSequelReturnsNone() {
        val result = selectNextSequel(source(sequel(20, "MOVIE"), sequel(21, "UNKNOWN_FORMAT")))

        assertEquals(SequelSelection.None, result)
    }

    private fun source(vararg relations: MediaRelation) = Media(id = "1", anilistId = 1, relations = relations.toList())

    private fun sequel(id: Long, format: String?) = relation(id, format, MediaRelationType.SEQUEL)

    private fun relation(id: Long, format: String?, type: MediaRelationType) =
        MediaRelation(type, media = MediaRelationTarget(id = id, format = format))

    private fun libraryEntry(id: Long, status: MediaListStatus, progress: Int) =
        Media(id = id.toString(), anilistId = id, userProgress = UserProgress(status = status, progress = progress))
}

