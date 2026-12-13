package com.crimson.touch.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class MediaListStatus {
    CURRENT,
    PLANNING,
    COMPLETED,
    DROPPED,
    PAUSED,
    REPEATING
}

@Serializable
data class FormatBreakdown(
    val format: String,
    val count: Int,
    val percentage: Float
)

@Serializable
data class UserActivityHistoryPoint(
    val date: Long,
    val amount: Int,
    val level: Int = 0
)

@Serializable
data class UserStatusStatistic(
    val status: String,
    val count: Int
)

@Serializable
data class UserScoreStatistic(
    val score: Int,
    val count: Int
)

@Serializable
data class UserGenreStatistic(
    val genre: String,
    val count: Int,
    val meanScore: Float = 0f,
    val minutesWatched: Int = 0,
    val chaptersRead: Int = 0
)

@Serializable
data class AniListMediaStatistics(
    val count: Int? = null,
    val meanScore: Float? = null,
    val minutesWatched: Int? = null,
    val episodesWatched: Int? = null,
    val chaptersRead: Int? = null,
    val volumesRead: Int? = null,
    val formats: List<FormatBreakdown> = emptyList(),
    val statuses: List<UserStatusStatistic> = emptyList(),
    val scores: List<UserScoreStatistic> = emptyList(),
    val genres: List<UserGenreStatistic> = emptyList()
)

@Serializable
data class UserStats(
    val episodesWatched: Int? = null,
    val daysWatched: Float? = null,
    val animeMeanScore: Float? = null,
    val animeCount: Int? = null,
    val chaptersRead: Int? = null,
    val volumesRead: Int? = null,
    val mangaMeanScore: Float? = null,
    val mangaCount: Int? = null,
    val formatBreakdown: List<FormatBreakdown>? = null,
    val anime: AniListMediaStatistics? = null,
    val manga: AniListMediaStatistics? = null,
    val activityHistory: List<UserActivityHistoryPoint> = emptyList()
)

@Serializable
data class User(
    val id: Long = 0,
    val name: String = "",
    val avatar: String? = null,
    val banner: String? = null,
    val about: String? = null,
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val unreadNotificationCount: Int = 0,
    val displayAdultContent: Boolean? = null,
    val isLoggedIn: Boolean = false,
    val isFollowing: Boolean = false,
    val stats: UserStats? = null
)
