package com.crimson.touch.core.repository

import com.crimson.touch.core.network.ProviderResult

/** Provider-specific write implementation. It owns auth and API semantics, not local state. */
interface TrackerProgressSink {
    val providerId: String
    suspend fun push(title: LocalLibraryTitle, update: PendingTrackerUpdate): ProviderResult<Unit>
}

data class ProgressSyncSummary(
    val queued: Int,
    val synced: Int,
    val stillPending: Int
)

/** Persists completion before attempting any remote write, then retries durable outbox entries. */
class ProgressSyncCoordinator(
    private val store: LocalFirstProgressStore,
    sinks: Collection<TrackerProgressSink>
) {
    private val sinksById = sinks.associateBy(TrackerProgressSink::providerId)

    init {
        require(sinksById.size == sinks.size) { "Tracker progress sink IDs must be unique." }
    }

    suspend fun reportCompleted(
        localId: String,
        reportedProgress: Int,
        nowEpochMillis: Long
    ): LocalLibraryTitle? {
        require(reportedProgress >= 0 && nowEpochMillis >= 0L)
        val existing = store.find(localId) ?: return null
        val progress = maxOf(existing.progress, reportedProgress)
            .let { if (existing.maxProgress != null) it.coerceAtMost(existing.maxProgress) else it }
        if (progress == existing.progress) {
            retryPending()
            return existing
        }
        val updated = existing.copy(
            progress = progress,
            updatedAtEpochMillis = nowEpochMillis,
            revision = existing.revision + 1L
        )
        val updates = buildList {
            if (updated.anilistId != null) add(update(updated, "anilist", nowEpochMillis))
        }
        store.commitProgress(updated, updates)
        retryPending()
        return updated
    }

    suspend fun retryPending(): ProgressSyncSummary {
        val pending = store.getPending()
        var synced = 0
        for (update in pending) {
            val sink = sinksById[update.providerId] ?: continue
            val title = store.find(update.localId) ?: continue
            when (sink.push(title, update)) {
                is ProviderResult.Success -> {
                    store.remove(update)
                    synced += 1
                }
                is ProviderResult.Failure -> Unit
            }
        }
        return ProgressSyncSummary(
            queued = pending.size,
            synced = synced,
            stillPending = store.getPending().size
        )
    }

    private fun update(title: LocalLibraryTitle, provider: String, now: Long) = PendingTrackerUpdate(
        localId = title.localId,
        providerId = provider,
        localRevision = title.revision,
        progress = title.progress,
        status = title.status,
        createdAtEpochMillis = now
    )
}
