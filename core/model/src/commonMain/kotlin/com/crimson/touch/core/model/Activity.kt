package com.crimson.touch.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class ActivityType {
    TEXT,
    ANIME_LIST,
    MANGA_LIST,
    MESSAGE
}

@Serializable
data class UserActivity(
    val id: Long,
    val userId: Long,
    val userName: String,
    val userAvatar: String? = null,
    val type: ActivityType = ActivityType.TEXT,
    val text: String = "",
    val mediaTitle: String? = null,
    val mediaCover: String? = null,
    val mediaId: Long? = null,
    val mediaType: MediaType? = null,
    val mediaIsAdult: Boolean = false,
    val progress: String? = null,
    val status: String? = null,
    val likeCount: Int = 0,
    val replyCount: Int = 0,
    val isLiked: Boolean = false,
    val isPinned: Boolean = false,
    val createdAt: Long = 0
)
