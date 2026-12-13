package com.crimson.touch.core.model

import kotlinx.serialization.Serializable

/** Provider namespace is part of the identity: equal numeric values from different providers differ. */
@Serializable
enum class MediaIdProvider {
    ANILIST,
    MYANIMELIST,
    /** Kept so locally saved identities from older builds can still be decoded. */
    SIMKL
}

@Serializable
data class ExternalMediaId(
    val provider: MediaIdProvider,
    val value: Long
) {
    init {
        require(value > 0L) { "External media IDs must be positive." }
    }
}

/** A media identity backed by one or more real provider IDs; no synthetic internal ID is assigned. */
@Serializable
data class MediaIdentity(val externalIds: Set<ExternalMediaId>) {
    init {
        require(externalIds.isNotEmpty()) { "A media identity requires at least one external ID." }
    }
}

data class MediaMatchInput(
    val externalIds: Set<ExternalMediaId> = emptySet(),
    val primaryTitle: String? = null,
    val alternateTitles: Set<String> = emptySet(),
    val type: MediaType? = null,
    val format: String? = null,
    val releaseYear: Int? = null
)

data class MediaIdentityCandidate(
    val identity: MediaIdentity,
    val primaryTitle: String? = null,
    val alternateTitles: Set<String> = emptySet(),
    val type: MediaType? = null,
    val format: String? = null,
    val releaseYear: Int? = null
)

sealed interface MediaMatchOutcome {
    data class Confirmed(val identity: MediaIdentity) : MediaMatchOutcome
    data class CandidateForReview(val candidate: MediaIdentityCandidate) : MediaMatchOutcome
    data class Ambiguous(val candidates: List<MediaIdentityCandidate>) : MediaMatchOutcome
    data object NoMatch : MediaMatchOutcome
}

/**
 * Pure conservative matcher. Only a shared namespaced provider ID can confirm identity;
 * title matches are suggestions and known contradictory metadata disqualifies a candidate.
 */
object MediaIdentityMatcher {
    fun match(
        input: MediaMatchInput,
        candidates: Collection<MediaIdentityCandidate>
    ): MediaMatchOutcome {
        val eligible = candidates.filterNot { hasConflictingEvidence(input, it) }
        val idMatches = eligible.filter { candidate ->
            input.externalIds.any { it in candidate.identity.externalIds }
        }
        if (idMatches.size == 1) return MediaMatchOutcome.Confirmed(idMatches.single().identity)
        if (idMatches.size > 1) return MediaMatchOutcome.Ambiguous(idMatches)

        val inputTitles = allTitles(input.primaryTitle, input.alternateTitles)
        if (inputTitles.isEmpty()) return MediaMatchOutcome.NoMatch
        val titleMatches = eligible.filter { candidate ->
            allTitles(candidate.primaryTitle, candidate.alternateTitles).any(inputTitles::contains)
        }
        return when (titleMatches.size) {
            0 -> MediaMatchOutcome.NoMatch
            1 -> MediaMatchOutcome.CandidateForReview(titleMatches.single())
            else -> MediaMatchOutcome.Ambiguous(titleMatches)
        }
    }

    private fun hasConflictingEvidence(input: MediaMatchInput, candidate: MediaIdentityCandidate): Boolean {
        val candidateIds = candidate.identity.externalIds
        val providerIdConflict = input.externalIds.any { incoming ->
            candidateIds.any { existing -> incoming.provider == existing.provider && incoming.value != existing.value }
        }
        val typeConflict = input.type != null && candidate.type != null && input.type != candidate.type
        val formatConflict = input.format.canonicalFormat() != null && candidate.format.canonicalFormat() != null &&
            input.format.canonicalFormat() != candidate.format.canonicalFormat()
        val yearConflict = input.releaseYear != null && candidate.releaseYear != null &&
            input.releaseYear != candidate.releaseYear
        return providerIdConflict || typeConflict || formatConflict || yearConflict
    }

    private fun allTitles(primary: String?, alternates: Set<String>): Set<String> =
        (listOfNotNull(primary) + alternates).mapNotNull(::normalizeTitle).toSet()

    private fun normalizeTitle(title: String): String? =
        title.trim().lowercase().replace(Regex("\\s+"), " ").takeIf(String::isNotEmpty)

    private fun String?.canonicalFormat(): String? = this?.trim()?.lowercase()?.takeIf(String::isNotEmpty)
}

/** Builds a matching profile from titles already supplied by the provider parser. */
fun Media.toMediaMatchInput(): MediaMatchInput = MediaMatchInput(
    externalIds = externalIds,
    primaryTitle = title.userPreferred,
    alternateTitles = setOfNotNull(title.english, title.romaji, title.native),
    type = type,
    format = format,
    releaseYear = seasonYear
)
