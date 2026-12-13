package com.crimson.touch.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class MediaSortOption {
    POPULARITY_DESC,
    SCORE_DESC,
    TRENDING_DESC,
    UPDATED_AT_DESC,
    TITLE_ROMAJI,
    START_DATE_DESC
}

@Serializable
data class FilterOptions(
    val query: String = "",
    val genre: String? = null,
    val status: MediaStatus? = null,
    val format: String? = null,
    val sortBy: MediaSortOption = MediaSortOption.POPULARITY_DESC,
    val season: String? = null,
    val year: Int? = null
)
