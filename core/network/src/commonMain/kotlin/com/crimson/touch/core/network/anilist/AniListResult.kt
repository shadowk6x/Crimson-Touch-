package com.crimson.touch.core.network.anilist

/** Result for authenticated AniList operations, where an empty value is distinct from failure. */
sealed interface AniListResult<out T> {
    data class Success<T>(val value: T) : AniListResult<T>
    data class Failure(val error: AniListError) : AniListResult<Nothing>
}

sealed interface AniListError {
    data object AuthenticationRequired : AniListError
    data class ApiError(
        val messages: List<String>,
        val httpStatus: Int? = null,
        val retryAfterSeconds: Long? = null
    ) : AniListError
    data object NetworkFailure : AniListError
    data object Timeout : AniListError
    data class MalformedResponse(val detail: String) : AniListError
    data class InvalidRequest(val detail: String) : AniListError
}
