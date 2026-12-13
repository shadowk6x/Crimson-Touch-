package com.crimson.touch.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class MediaType {
    ANIME,
    MANGA,
    NOVEL
}

@Serializable
enum class MediaStatus {
    FINISHED,
    RELEASING,
    NOT_YET_RELEASED,
    CANCELLED,
    HIATUS
}

@Serializable
data class MediaTitle(
    val userPreferred: String = "",
    val english: String? = null,
    val romaji: String? = null,
    val native: String? = null
) {
    val displayTitle: String
        get() = english?.takeIf { it.isNotBlank() }
            ?: userPreferred.ifBlank { romaji ?: native ?: "Untitled" }
}

@Serializable
data class MediaCoverImage(
    val extraLarge: String? = null,
    val large: String? = null,
    val medium: String? = null,
    val color: String? = null
)

@Serializable
data class AiringSchedule(
    val airingAt: Long? = null,
    val timeUntilAiring: Long? = null,
    val episode: Int? = null
)

/** Relationship kinds returned by AniList's MediaRelation enum. UNKNOWN covers future API values. */
@Serializable
enum class MediaRelationType {
    ADAPTATION,
    PREQUEL,
    SEQUEL,
    PARENT,
    SIDE_STORY,
    CHARACTER,
    SUMMARY,
    ALTERNATIVE,
    SPIN_OFF,
    SOURCE,
    COMPILATION,
    CONTAINS,
    OTHER,
    UNKNOWN
}

@Serializable
data class MediaRelationTarget(
    val id: Long? = null,
    val format: String? = null,
    val status: MediaStatus? = null
)

@Serializable
data class MediaRelation(
    val relationType: MediaRelationType? = null,
    /** Original AniList value, retained for forward compatibility when relationType is UNKNOWN. */
    val relationTypeRaw: String? = null,
    val media: MediaRelationTarget = MediaRelationTarget()
)

@Serializable
data class MediaTag(
    val id: Int = 0,
    val name: String = "",
    val rank: Int? = null,
    val isMediaSpoiler: Boolean = false,
    val isGeneralSpoiler: Boolean = false,
    val isAdult: Boolean = false
)

@Serializable
data class FuzzyDate(
    val year: Int? = null,
    val month: Int? = null,
    val day: Int? = null
)

@Serializable
data class MediaListEntry(
    val id: Long = 0,
    val mediaId: Long = 0,
    val status: MediaListStatus? = null,
    val score: Float? = null,
    val progress: Int = 0,
    val progressVolumes: Int? = null,
    val repeat: Int = 0,
    val isPrivate: Boolean = false,
    val notes: String? = null,
    val hiddenFromStatusLists: Boolean = false,
    val priority: Int = 0,
    val customLists: List<String> = emptyList(),
    val advancedScores: Map<String, Float> = emptyMap(),
    val startedAt: FuzzyDate? = null,
    val completedAt: FuzzyDate? = null
)

@Serializable
data class UserProgress(
    val progress: Int? = null,
    val status: MediaListStatus? = null,
    val score: Float? = null,
    val customLists: List<String> = emptyList(),
    val isFavorite: Boolean = false,
    /** AniList list-entry update time converted from Unix seconds to milliseconds. */
    val updatedAtEpochMillis: Long? = null
)

@Serializable
data class Media(
    /** Provider-scoped media identifier; providers may use opaque strings. */
    val id: String,
    /** Optional AniList catalog identifier used to link this provider entry to AniList. */
    val anilistId: Long? = null,
    val malId: Long? = null,
    /** Explicit provider IDs; legacy [id] remains unchanged for existing callers. */
    val externalIds: Set<ExternalMediaId> = emptySet(),
    val type: MediaType = MediaType.ANIME,
    val title: MediaTitle = MediaTitle(),
    val synonyms: List<String> = emptyList(),
    val coverImage: MediaCoverImage = MediaCoverImage(),
    val bannerImage: String? = null,
    val titleLogoImage: String? = null,
    val format: String? = null,
    val status: MediaStatus? = null,
    val description: String? = null,
    val averageScore: Int? = null,
    val meanScore: Int? = null,
    val popularity: Int? = null,
    val trending: Int? = null,
    val episodes: Int? = null,
    val chapters: Int? = null,
    val volumes: Int? = null,
    val genres: List<String> = emptyList(),
    val tags: List<MediaTag> = emptyList(),
    val studios: List<String> = emptyList(),
    val season: String? = null,
    val seasonYear: Int? = null,
    val sourceMaterial: String? = null,
    val nextAiringEpisode: AiringSchedule? = null,
    val relations: List<MediaRelation> = emptyList(),
    val isFavourite: Boolean = false,
    val isAdult: Boolean = false,
    val userProgress: UserProgress? = null,
    val favourites: Int? = null
) {
    val isManga: Boolean get() = type == MediaType.MANGA || type == MediaType.NOVEL
}
