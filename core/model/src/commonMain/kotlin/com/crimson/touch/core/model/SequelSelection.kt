package com.crimson.touch.core.model

/**
 * The conservative result of evaluating direct AniList SEQUEL relations.
 * A suggestion is a possible continuation, not a definitive watch order.
 */
sealed interface SequelSelection {
    data class Suggested(val candidate: MediaRelationTarget) : SequelSelection

    data class InProgress(
        val candidate: MediaRelationTarget,
        val progress: Int?,
        val status: MediaListStatus?
    ) : SequelSelection

    data class AlreadyEncountered(
        val mediaId: Long,
        val progress: Int?,
        val status: MediaListStatus?
    ) : SequelSelection

    data class Ambiguous(val candidates: List<MediaRelationTarget>) : SequelSelection

    data object None : SequelSelection
}

/**
 * Selects a single direct TV-format sequel only when the relation data supports it.
 * Similar titles are never used to infer relations.
 *
 * [library] should contain the user's known entries; [encounteredMediaIds] can carry
 * IDs encountered through other relation paths when their full entries are unavailable.
 */
fun selectNextSequel(
    media: Media,
    library: Collection<Media> = emptyList(),
    encounteredMediaIds: Set<Long> = emptySet()
): SequelSelection {
    if (media.type != MediaType.ANIME) return SequelSelection.None

    val relationTargets = media.relations
        .asSequence()
        .filter { it.relationType == MediaRelationType.SEQUEL }
        .map { it.media }
        .filter { it.id != null && it.id > 0L }
        .groupBy { it.id!! }
        .toSortedMap()
        .map { (id, duplicates) -> canonicalTarget(id, duplicates) }

    val tvCandidates = mutableListOf<MediaRelationTarget>()
    val uncertainCandidates = mutableListOf<MediaRelationTarget>()

    relationTargets.forEach { candidate ->
        val candidateRelations = media.relations.asSequence()
            .filter { it.relationType == MediaRelationType.SEQUEL && it.media.id == candidate.id }
            .toList()
        val formats = candidateRelations.asSequence()
            .map { it.media.format?.trim()?.uppercase() }
            .toSet()

        when {
            candidateRelations.any { it.media.status == MediaStatus.CANCELLED } -> Unit
            formats == setOf("TV") -> tvCandidates += candidate
            formats.isNotEmpty() && formats.all { it in KNOWN_NON_TV_FORMATS } -> Unit
            else -> uncertainCandidates += candidate
        }
    }

    if (tvCandidates.size > 1 || (tvCandidates.isNotEmpty() && uncertainCandidates.isNotEmpty())) {
        return SequelSelection.Ambiguous((tvCandidates + uncertainCandidates).sortedBy { it.id })
    }

    val candidate = tvCandidates.singleOrNull() ?: return SequelSelection.None
    val candidateId = candidate.id ?: return SequelSelection.None
    val libraryMatches = library.filter { it.anilistId == candidateId }

    if (libraryMatches.any { it.userProgress?.status == MediaListStatus.COMPLETED }) {
        return SequelSelection.None
    }

    if (libraryMatches.isEmpty()) {
        return if (candidateId in encounteredMediaIds) {
            SequelSelection.AlreadyEncountered(candidateId, progress = null, status = null)
        } else {
            SequelSelection.Suggested(candidate)
        }
    }

    if (libraryMatches.size > 1) {
        // Duplicate or conflicting library rows are evidence of prior encounter, not a new pick.
        return SequelSelection.AlreadyEncountered(candidateId, progress = null, status = null)
    }

    val progress = libraryMatches.single().userProgress
    val status = progress?.status
    val watched = progress?.progress
    val isInProgress = status in ACTIVE_LIST_STATUSES ||
        (status == null && watched != null && watched > 0)

    return if (isInProgress) {
        SequelSelection.InProgress(candidate, progress = watched, status = status)
    } else {
        SequelSelection.AlreadyEncountered(candidateId, progress = watched, status = status)
    }
}

private fun canonicalTarget(id: Long, duplicates: List<MediaRelationTarget>): MediaRelationTarget {
    val formats = duplicates.map { it.format?.trim()?.uppercase() }.distinct()
    val statuses = duplicates.map { it.status }.distinct()
    val format = if (formats.size == 1) duplicates.first().format?.trim() else null
    val status = if (statuses.size == 1) statuses.single() else null
    return MediaRelationTarget(id = id, format = format, status = status)
}

private val KNOWN_NON_TV_FORMATS = setOf("TV_SHORT", "MOVIE", "SPECIAL", "OVA", "ONA", "MUSIC")

private val ACTIVE_LIST_STATUSES = setOf(
    MediaListStatus.CURRENT,
    MediaListStatus.REPEATING,
    MediaListStatus.PAUSED
)
