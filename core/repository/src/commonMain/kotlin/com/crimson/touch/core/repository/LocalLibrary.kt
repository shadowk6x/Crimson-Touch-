package com.crimson.touch.core.repository

import com.crimson.touch.core.model.Media
import com.crimson.touch.core.model.MediaIdProvider
import com.crimson.touch.core.model.MediaListStatus
import com.crimson.touch.core.model.MediaType
import kotlinx.serialization.Serializable

/** Durable, tracker-independent library row. The local key survives remote unlinking. */
@Serializable
data class LocalLibraryTitle(
    val localId: String,
    val media: Media,
    val anilistId: Long? = media.anilistId ?: media.externalIds.firstOrNull { it.provider == MediaIdProvider.ANILIST }?.value,
    val malId: Long? = media.malId ?: media.externalIds.firstOrNull { it.provider == MediaIdProvider.MYANIMELIST }?.value,
    val extensionId: String? = null,
    val extensionMediaId: String? = null,
    val progress: Int = 0,
    val maxProgress: Int? = if (media.type == MediaType.ANIME) media.episodes else media.chapters,
    val status: MediaListStatus? = null,
    val volumeProgress: Int = 0,
    val maxVolumes: Int? = media.volumes,
    val score: Float? = null,
    val note: String = "",
    val isPrivate: Boolean = false,
    val hideInHomeScreen: Boolean = false,
    val startedAtEpochMillis: Long? = null,
    val completedAtEpochMillis: Long? = null,
    val totalRepeats: Int = 0,
    /** Last in-app episode/chapter progress advance; null for imported or untouched entries. */
    val lastConsumedAtEpochMillis: Long? = null,
    val updatedAtEpochMillis: Long = 0L,
    val revision: Long = 0L
) {
    init {
        require(localId.isNotBlank()) { "A local library title requires a stable key." }
        require(anilistId == null || anilistId > 0L)
        require(malId == null || malId > 0L)
        require((extensionId == null) == (extensionMediaId == null)) {
            "Extension origin requires both an extension ID and a source media ID."
        }
        require(progress >= 0 && (maxProgress == null || maxProgress >= 0))
        require(volumeProgress >= 0 && (maxVolumes == null || maxVolumes >= 0) && totalRepeats >= 0)
        require(revision >= 0L)
    }
}

/** Persistence boundary implemented by the platform database. */
interface LocalLibraryStore {
    suspend fun getAll(): List<LocalLibraryTitle>
    suspend fun find(localId: String): LocalLibraryTitle?
    suspend fun upsert(title: LocalLibraryTitle)
    suspend fun upsertAll(titles: List<LocalLibraryTitle>) {
        titles.forEach { upsert(it) }
    }
    suspend fun remove(localId: String)
}

/** Durable retry queue item; remote writes always follow the local transaction. */
@Serializable
data class PendingTrackerUpdate(
    val localId: String,
    val providerId: String,
    val localRevision: Long,
    val progress: Int? = null,
    val status: MediaListStatus? = null,
    val createdAtEpochMillis: Long
) {
    init {
        require(localId.isNotBlank() && providerId.isNotBlank())
        require(localRevision >= 0L && (progress == null || progress >= 0))
    }
}

interface PendingTrackerUpdateStore {
    suspend fun getPending(): List<PendingTrackerUpdate>
    /** Replaces an older progress-only write for the same title/provider. */
    suspend fun enqueue(update: PendingTrackerUpdate)
    suspend fun remove(update: PendingTrackerUpdate)
}

/** Atomic local title + outbox write used by completion events. */
interface LocalFirstProgressStore : LocalLibraryStore, PendingTrackerUpdateStore {
    suspend fun commitProgress(title: LocalLibraryTitle, updates: List<PendingTrackerUpdate>)
}
