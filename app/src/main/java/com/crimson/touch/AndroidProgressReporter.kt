package com.crimson.touch

import android.content.Context
import android.widget.Toast
import com.crimson.touch.core.model.ExternalMediaId
import com.crimson.touch.core.model.Media as CoreMedia
import com.crimson.touch.core.model.MediaIdProvider
import com.crimson.touch.core.model.MediaTitle
import com.crimson.touch.core.model.MediaType
import com.crimson.touch.core.model.MediaListStatus
import com.crimson.touch.core.model.UserProgress
import com.crimson.touch.core.network.anilist.AniListApi
import com.crimson.touch.core.network.anilist.AniListResult
import com.crimson.touch.core.repository.LocalFirstProgressStore
import com.crimson.touch.core.repository.LocalLibraryTitle
import com.crimson.touch.core.repository.PendingTrackerUpdate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Records completion locally first, then best-effort pushes linked tracker updates. */
object AndroidProgressReporter {
    // Progress commits outlive the reader activity, so a quick chapter change or
    // leaving the reader cannot cancel the local list update.
    private val reportScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val reportMutex = Mutex()

    fun reportAsync(context: Context, media: com.crimson.touch.media.Media, reportedProgress: Int) {
        reportScope.launch {
            reportMutex.withLock {
                try {
                    report(context.applicationContext, media, reportedProgress)
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    android.util.Log.w("ProgressReporter", "Could not save manga/anime progress", error)
                }
            }
        }
    }

    suspend fun report(context: Context, media: com.crimson.touch.media.Media, reportedProgress: Int) {
        if (reportedProgress < 0) return
        val appContext = context.applicationContext
        val preferences = appContext.getSharedPreferences("crimson_touch_ui", Context.MODE_PRIVATE)
        if (preferences.getBoolean("incognito_mode", false)) return
        if (media.isManga) {
            if (!preferences.getBoolean("reader_auto_update_progress", true)) return
            if (media.isAdult) {
                val allowed = if (media.isDoujin) preferences.getBoolean("reader_update_doujin_progress", false)
                    else preferences.getBoolean("reader_update_adult_progress", false)
                if (!allowed) return
            }
        } else {
            if (!preferences.getBoolean("player_auto_update_progress", true)) return
            if (media.isAdult && !preferences.getBoolean("player_update_adult_progress", false)) return
        }
        val store = AndroidLocalLibraryDatabase(appContext)
        val rows = store.getAll()
        val existing = rows.firstOrNull { row ->
            (media.localLibraryId != null && row.localId == media.localLibraryId) ||
                (media.id > 0L && row.anilistId == media.id) ||
                (media.malId != null && row.malId == media.malId) ||
                (media.extensionId != null && row.extensionId == media.extensionId && row.extensionMediaId == media.extensionMediaId)
        }
        val anilistId = media.id.takeIf { it > 0L } ?: existing?.anilistId
        val malId = media.malId ?: existing?.malId
        val externalIds = buildSet {
            addAll(existing?.media?.externalIds.orEmpty())
            anilistId?.let { add(ExternalMediaId(MediaIdProvider.ANILIST, it)) }
            malId?.let { add(ExternalMediaId(MediaIdProvider.MYANIMELIST, it)) }
        }
        val coreMedia = existing?.media?.copy(
            anilistId = anilistId,
            malId = malId,
            externalIds = externalIds,
            title = MediaTitle(userPreferred = media.title, english = media.title)
        ) ?: CoreMedia(
            id = media.localLibraryId ?: anilistId?.let { "anilist:$it" } ?: malId?.let { "mal:$it" }
                ?: "catalog:${media.title.lowercase().replace(' ', '_')}",
            anilistId = anilistId,
            malId = malId,
            externalIds = externalIds,
            type = if (media.isManga) MediaType.MANGA else MediaType.ANIME,
            title = MediaTitle(userPreferred = media.title, english = media.title),
            coverImage = com.crimson.touch.core.model.MediaCoverImage(extraLarge = media.coverUrl, large = media.coverUrl)
        )
        val localId = existing?.localId ?: media.localLibraryId ?: anilistId?.let { "anilist:$it" }
            ?: malId?.let { "mal:$it" }
            ?: "catalog:${coreMedia.id}"
        val currentProgress = existing?.progress ?: existing?.media?.userProgress?.progress ?: 0
        if (reportedProgress <= currentProgress) return

        // Source catalogs and AniList totals are often incomplete (especially for
        // ongoing manga). Match apply the reported chapter/episode number
        // without clamping it to a catalog total.
        val progress = reportedProgress
        val currentStatus = existing?.status ?: existing?.media?.userProgress?.status
        val status = when {
            currentStatus == MediaListStatus.REPEATING -> MediaListStatus.REPEATING
            else -> MediaListStatus.CURRENT
        }
        val now = System.currentTimeMillis()
        val trackedMedia = coreMedia.copy(
            userProgress = (coreMedia.userProgress ?: UserProgress()).copy(
                progress = progress,
                status = status,
                updatedAtEpochMillis = now
            )
        )
        val incomingExtensionId = media.extensionId
        val incomingExtensionMediaId = media.extensionMediaId
        val extensionOrigin = when {
            !incomingExtensionId.isNullOrBlank() && !incomingExtensionMediaId.isNullOrBlank() ->
                incomingExtensionId to incomingExtensionMediaId
            existing != null && !existing.extensionId.isNullOrBlank() && !existing.extensionMediaId.isNullOrBlank() ->
                existing.extensionId to existing.extensionMediaId
            else -> null to null
        }
        val updated = (existing ?: LocalLibraryTitle(localId = localId, media = coreMedia)).copy(
            localId = localId,
            media = trackedMedia,
            anilistId = anilistId,
            malId = malId,
            extensionId = extensionOrigin.first,
            extensionMediaId = extensionOrigin.second,
            progress = progress,
            status = status,
            maxProgress = existing?.maxProgress?.takeIf { it > 0 }
                ?: (if (media.isManga) media.chapters.size else media.episodes.size).takeIf { it > 0 },
            lastConsumedAtEpochMillis = now,
            updatedAtEpochMillis = now,
            startedAtEpochMillis = existing?.startedAtEpochMillis ?: now,
            completedAtEpochMillis = existing?.completedAtEpochMillis,
            revision = (existing?.revision ?: 0L) + 1L
        )
        val queued = buildList {
            if (updated.anilistId != null) add(update(updated, "anilist", now))
        }
        store.commitProgress(updated, queued)

        val progressLabel = if (media.isManga) "Chapter" else "Episode"
        Toast.makeText(appContext, "Progress set to $progressLabel $progress", Toast.LENGTH_SHORT).show()
        retryPending(appContext)
    }

    suspend fun retryPending(context: Context) {
        val appContext = context.applicationContext
        val preferences = appContext.getSharedPreferences("crimson_touch_ui", Context.MODE_PRIVATE)
        if (!preferences.getBoolean("tracking_auto_sync", true) || preferences.getBoolean("offline_mode", false)) return
        retryPendingAniList(appContext)
    }

    private suspend fun retryPendingAniList(context: Context) {
        val token = runCatching { AniListTokenStore.read(context) }.getOrNull() ?: return
        val store = AndroidLocalLibraryDatabase(context.applicationContext)
        store.getPending().filter { it.providerId == "anilist" }.forEach { update ->
            val title = store.find(update.localId) ?: return@forEach
            val anilistId = title.anilistId ?: return@forEach
            val progress = update.progress ?: title.progress
            when (AniListApi().saveMediaListEntry(token, anilistId, update.status?.name, progress)) {
                is AniListResult.Success -> store.remove(update)
                is AniListResult.Failure -> Unit
            }
        }
    }

    private fun update(title: LocalLibraryTitle, providerId: String, now: Long) = PendingTrackerUpdate(
        localId = title.localId,
        providerId = providerId,
        localRevision = title.revision,
        progress = title.progress,
        status = title.status,
        createdAtEpochMillis = now
    )
}
