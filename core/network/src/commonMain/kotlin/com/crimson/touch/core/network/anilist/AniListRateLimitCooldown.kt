package com.crimson.touch.core.network.anilist

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Semaphore
import kotlinx.datetime.Clock

/** Shared cooldown so screens do not keep querying AniList during a server rate limit. */
object AniListRateLimitCooldown {
    private const val FALLBACK_COOLDOWN_SECONDS = 60L
    private const val MAX_CONCURRENT_REQUESTS = 2

    private val _cooldownUntilEpochSeconds = MutableStateFlow(0L)
    val cooldownUntilEpochSeconds = _cooldownUntilEpochSeconds.asStateFlow()
    private val requestSemaphore = Semaphore(MAX_CONCURRENT_REQUESTS)

    /** Bounds requests across every AniListApi instance without adding artificial delays. */
    suspend fun <T> withRequestPermit(block: suspend () -> T): T {
        requestSemaphore.acquire()
        try {
            return block()
        } finally {
            requestSemaphore.release()
        }
    }

    fun recordRateLimit(retryAfterHeader: String?, resetHeader: String?): Long {
        val now = Clock.System.now().epochSeconds
        val retryAfterDeadline = retryAfterHeader
            ?.trim()
            ?.toLongOrNull()
            ?.takeIf { it > 0L }
            ?.let { now + it }
        val resetDeadline = resetHeader
            ?.trim()
            ?.toLongOrNull()
            ?.takeIf { it > now }
        val requestedDeadline = maxOf(retryAfterDeadline ?: 0L, resetDeadline ?: 0L)
            .takeIf { it > now }
            ?: (now + FALLBACK_COOLDOWN_SECONDS)

        _cooldownUntilEpochSeconds.update { maxOf(it, requestedDeadline) }
        return secondsRemaining(now)
    }

    fun secondsRemaining(nowEpochSeconds: Long = Clock.System.now().epochSeconds): Long =
        (_cooldownUntilEpochSeconds.value - nowEpochSeconds).coerceAtLeast(0L)
}
