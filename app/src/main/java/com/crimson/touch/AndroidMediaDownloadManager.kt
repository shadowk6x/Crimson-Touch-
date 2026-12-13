package com.crimson.touch

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.core.content.ContextCompat
import androidx.media3.common.MimeTypes
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import com.crimson.touch.core.model.Chapter
import com.crimson.touch.core.model.ResolvedMediaSource
import com.crimson.touch.media.Media as PlayerMedia
import com.crimson.touch.media.anime.CrimsonPlayerActivity
import com.crimson.touch.media.anime.Episode as PlayerEpisode
import com.crimson.touch.media.manga.MangaChapter
import com.crimson.touch.media.manga.reader.CrimsonReaderActivity
import com.crimson.touch.media.parsers.MangaImage
import com.crimson.touch.media.parsers.Video
import com.crimson.touch.ui.model.TitleCard
import eu.kanade.tachiyomi.source.model.Page
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import android.os.StatFs
import java.security.MessageDigest
import java.util.Locale

@OptIn(UnstableApi::class)
object AndroidMediaDownloadManager {
    private fun db(context: Context) = AndroidDownloadDatabase(context.applicationContext)

    internal suspend fun enqueueVideo(
        context: Context,
        title: TitleCard,
        providerId: String,
        mediaId: String,
        episode: com.crimson.touch.core.model.Episode,
        source: ResolvedMediaSource
    ): Boolean = withContext(Dispatchers.IO) {
        require(source.uri.startsWith("http://", true) || source.uri.startsWith("https://", true)) {
            "This source did not provide a downloadable HTTP stream."
        }
        val episodeNumber = formatNumber(episode.number)
        val quality = source.quality?.takeIf(String::isNotBlank) ?: "Auto"
        val videoSegmentConcurrency = context.getSharedPreferences("crimson_touch_ui", Context.MODE_PRIVATE)
            .getInt("downloads_anime_segment_concurrency", 3).coerceIn(1, 8)
        val identity = "anime|$providerId|$mediaId|${episode.id}|$quality"
        val store = db(context)
        val existing = store.findByIdentity(identity)
        if (existing?.status in setOf(MediaDownloadStatus.QUEUED, MediaDownloadStatus.DOWNLOADING, MediaDownloadStatus.COMPLETED)) {
            return@withContext false
        }
        val now = System.currentTimeMillis()
        val storagePath = AndroidDownloadRuntime.cacheDirectory(context).absolutePath
        val record = MediaDownloadRecord(
            id = existing?.id ?: stableId(identity),
            identityKey = identity,
            mediaTitle = title.title,
            mediaId = mediaId,
            providerId = providerId,
            localLibraryId = stableLocalId(title),
            anilistId = title.rawMedia?.anilistId ?: title.anilistId,
            malId = title.rawMedia?.malId,
            extensionMediaId = mediaId,
            isAdult = title.rawMedia?.isAdult == true,
            isDoujin = title.kind == com.crimson.touch.ui.model.MediaKind.Manga && (title.title.contains("doujin", true) || providerId.contains("doujin", true)),
            itemTitle = episode.title?.takeIf(String::isNotBlank) ?: "Episode $episodeNumber",
            itemNumber = episodeNumber,
            kind = MediaDownloadKind.VIDEO,
            coverUrl = title.coverUrl,
            uri = source.uri,
            mimeType = inferMimeType(source.uri, source.mimeType),
            quality = quality,
            videoSegmentConcurrency = videoSegmentConcurrency,
            headers = source.headers,
            storagePath = storagePath,
            cacheKey = "${identity}:${stableId(storagePath)}",
            createdAtEpochMillis = existing?.createdAtEpochMillis ?: now,
            updatedAtEpochMillis = now
        )
        store.save(record)
        start(context)
        true
    }

    internal suspend fun enqueueChapter(
        context: Context,
        title: TitleCard,
        providerId: String,
        mediaId: String,
        chapter: Chapter,
        pages: List<Page>,
        chapterHeaders: Map<String, String>
    ): Boolean = withContext(Dispatchers.IO) {
        require(pages.isNotEmpty()) { "The extension returned no pages for this chapter." }
        val number = formatNumber(chapter.number)
        val identity = "manga|$providerId|$mediaId|${chapter.id}"
        val store = db(context)
        val existing = store.findByIdentity(identity)
        if (existing?.status in setOf(MediaDownloadStatus.QUEUED, MediaDownloadStatus.DOWNLOADING, MediaDownloadStatus.COMPLETED)) {
            return@withContext false
        }
        val queuedPages = pages.sortedBy { it.index }.mapIndexedNotNull { index, page ->
            val url = page.imageUrl?.takeIf(String::isNotBlank)
                ?: page.uri?.toString()?.takeIf(String::isNotBlank)
                ?: page.url.takeIf(String::isNotBlank)
                ?: return@mapIndexedNotNull null
            DownloadPage(
                url = url,
                headers = chapterHeaders,
                fileName = "${(index + 1).toString().padStart(4, '0')}.${imageExtension(url)}"
            )
        }
        require(queuedPages.isNotEmpty()) { "The extension did not resolve any page image URLs." }
        val pageConcurrency = context.getSharedPreferences("crimson_touch_ui", Context.MODE_PRIVATE)
            .getInt("downloads_manga_page_concurrency", 4).coerceIn(1, 8)
        val now = System.currentTimeMillis()
        val pendingRecord = MediaDownloadRecord(
            id = existing?.id ?: stableId(identity),
            identityKey = identity,
            mediaTitle = title.title,
            mediaId = mediaId,
            providerId = providerId,
            localLibraryId = stableLocalId(title),
            anilistId = title.rawMedia?.anilistId ?: title.anilistId,
            malId = title.rawMedia?.malId,
            extensionMediaId = mediaId,
            isAdult = title.rawMedia?.isAdult == true,
            isDoujin = title.title.contains("doujin", true) || providerId.contains("doujin", true),
            itemTitle = chapter.title?.takeIf(String::isNotBlank) ?: "Chapter $number",
            itemNumber = number,
            kind = MediaDownloadKind.CHAPTER,
            coverUrl = title.coverUrl,
            pages = queuedPages,
            pageConcurrency = pageConcurrency,
            createdAtEpochMillis = existing?.createdAtEpochMillis ?: now,
            updatedAtEpochMillis = now
        )
        val record = pendingRecord.copy(localPath = chapterDirectory(context, pendingRecord).absolutePath)
        store.save(record)
        start(context)
        true
    }

    fun start(context: Context) {
        val intent = Intent(context, AndroidMediaDownloadService::class.java)
        ContextCompat.startForegroundService(context, intent)
    }

    fun all(context: Context): List<MediaDownloadRecord> = db(context).all()

    fun pauseAll(context: Context) {
        all(context).filter { it.status == MediaDownloadStatus.QUEUED || it.status == MediaDownloadStatus.DOWNLOADING }
            .forEach { pause(context, it.id) }
    }

    fun resumeAll(context: Context) {
        all(context).filter { it.status in setOf(MediaDownloadStatus.PAUSED, MediaDownloadStatus.FAILED, MediaDownloadStatus.WAITING_FOR_WIFI) }
            .forEach { resume(context, it.id) }
        start(context)
    }

    fun storageBytes(context: Context): Long {
        fun size(file: File): Long = if (!file.exists()) 0L else if (file.isFile) file.length() else file.listFiles()?.sumOf(::size) ?: 0L
        val paths = buildSet {
            add(AndroidDownloadRuntime.cacheDirectory(context).absoluteFile)
            add(File(context.filesDir, "offline_media3").absoluteFile)
            add(mangaRoot(context, "default").absoluteFile)
            add(mangaRoot(context, "internal").absoluteFile)
            add(mangaRoot(context, "external").absoluteFile)
            all(context).forEach { record ->
                record.storagePath?.let { add(File(it).absoluteFile) }
                record.localPath?.let { add(File(it).absoluteFile) }
            }
        }
        val roots = paths.sortedBy { it.absolutePath.length }.fold(mutableListOf<File>()) { selected, path ->
            if (selected.none { parent -> path.absolutePath.startsWith(parent.absolutePath + File.separator, ignoreCase = true) }) {
                selected += path
            }
            selected
        }
        return roots.sumOf(::size)
    }

    fun pause(context: Context, id: String) {
        db(context).find(id)?.let { db(context).save(it.copy(status = MediaDownloadStatus.PAUSED, updatedAtEpochMillis = System.currentTimeMillis())) }
        control(context, AndroidMediaDownloadService.ACTION_PAUSE, id)
    }

    fun resume(context: Context, id: String) {
        db(context).find(id)?.let {
            if (it.status in setOf(MediaDownloadStatus.PAUSED, MediaDownloadStatus.FAILED, MediaDownloadStatus.WAITING_FOR_WIFI)) {
                db(context).save(it.copy(status = MediaDownloadStatus.QUEUED, error = null, updatedAtEpochMillis = System.currentTimeMillis()))
            }
        }
        start(context)
    }

    fun retry(context: Context, id: String) = resume(context, id)

    fun cancel(context: Context, id: String) {
        db(context).find(id)?.let { db(context).save(it.copy(status = MediaDownloadStatus.CANCELLED, error = null, updatedAtEpochMillis = System.currentTimeMillis())) }
        control(context, AndroidMediaDownloadService.ACTION_CANCEL, id)
    }

    fun remove(context: Context, id: String) {
        db(context).find(id)?.let { record ->
            if (record.kind == MediaDownloadKind.CHAPTER) record.localPath?.let { File(it).deleteRecursively() }
            else runCatching { AndroidDownloadRuntime.removeVideo(context, record) }
        }
        db(context).remove(id)
        control(context, AndroidMediaDownloadService.ACTION_REFRESH, id)
    }

    fun clearCompleted(context: Context) {
        all(context).filter { it.status == MediaDownloadStatus.COMPLETED }.forEach { remove(context, it.id) }
    }

    fun open(context: Context, record: MediaDownloadRecord) {
        when (record.kind) {
            MediaDownloadKind.VIDEO -> openVideo(context, record)
            MediaDownloadKind.CHAPTER -> openChapter(context, record)
        }
    }

    private fun openVideo(context: Context, record: MediaDownloadRecord) {
        val uri = record.uri ?: return
        val episode = PlayerEpisode(
            number = record.itemNumber,
            title = record.itemTitle,
            streamUrl = uri,
            headers = record.headers,
            videos = listOf(Video(record.quality ?: "Auto", uri, record.headers))
        )
        CrimsonPlayerActivity.initialized = true
        CrimsonPlayerActivity.media = PlayerMedia(
            id = record.anilistId ?: 0L,
            title = record.mediaTitle,
            episodes = listOf(episode),
            selectedEpisode = episode,
            localLibraryId = record.localLibraryId,
            malId = record.malId,
            extensionId = record.providerId,
            extensionMediaId = record.extensionMediaId,
            isAdult = record.isAdult,
            isDoujin = record.isDoujin
        )
        CrimsonPlayerActivity.videoUrl = uri
        CrimsonPlayerActivity.headers = record.headers
        CrimsonPlayerActivity.offlineOnly = true
        CrimsonPlayerActivity.offlineCacheKey = (record.cacheKey ?: record.identityKey)
            .takeIf { record.mimeType !in setOf(MimeTypes.APPLICATION_M3U8, MimeTypes.APPLICATION_MPD) }
        CrimsonPlayerActivity.offlineCacheDirectory = record.storagePath
        context.startActivity(Intent(context, CrimsonPlayerActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun openChapter(context: Context, record: MediaDownloadRecord) {
        val folder = record.localPath?.let(::File) ?: return
        val images = record.pages.mapIndexedNotNull { index, page ->
            val file = File(folder, page.fileName)
            if (!file.isFile || file.length() == 0L) null
            else MangaImage(Uri.fromFile(file).toString(), pageNumber = index + 1)
        }
        if (images.isEmpty()) return
        val chapter = MangaChapter(record.itemNumber, record.itemTitle, images)
        CrimsonReaderActivity.initialized = true
        CrimsonReaderActivity.media = PlayerMedia(
            id = record.anilistId ?: 0L,
            title = record.mediaTitle,
            chapters = listOf(chapter),
            selectedChapter = chapter,
            localLibraryId = record.localLibraryId,
            malId = record.malId,
            extensionId = record.providerId,
            extensionMediaId = record.extensionMediaId,
            isManga = true,
            isAdult = record.isAdult,
            isDoujin = record.isDoujin
        )
        CrimsonReaderActivity.pageList = images
        CrimsonReaderActivity.chapterList = emptyList()
        CrimsonReaderActivity.chapterLoader = null
        CrimsonReaderActivity.pageHeaders = emptyMap()
        context.startActivity(Intent(context, CrimsonReaderActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    internal fun chapterDirectory(context: Context, record: MediaDownloadRecord): File {
        record.localPath?.takeIf(String::isNotBlank)?.let { return File(it) }
        val target = context.getSharedPreferences("crimson_touch_ui", Context.MODE_PRIVATE)
            .getString("downloads_storage_target", "default")
        val root = mangaRoot(context, target)
        return File(File(root, safeSegment(record.mediaTitle)), "Chapter ${safeSegment(record.itemNumber)}")
    }

    private fun mangaRoot(context: Context, target: String?): File {
        val app = context.applicationContext
        val externalDownloads = app.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(app.filesDir, "downloads")
        return when (target) {
            "internal" -> File(app.filesDir, "downloads/Crimson Touch/Manga")
            "external" -> File(externalDownloads, "Crimson Touch/Manga")
            else -> File(externalDownloads, "Crimson Touch/Manga")
        }
    }

    internal fun videoRequestIdentity(record: MediaDownloadRecord): String = record.identityKey

    private fun control(context: Context, action: String, id: String) {
        val intent = Intent(context, AndroidMediaDownloadService::class.java).setAction(action).putExtra(AndroidMediaDownloadService.EXTRA_TASK_ID, id)
        runCatching { ContextCompat.startForegroundService(context, intent) }
    }

    private fun stableId(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8)).take(16).joinToString("") { "%02x".format(it) }

    private fun stableLocalId(card: TitleCard): String {
        val media = card.rawMedia
        return when {
            card.sourceId != null -> "extension:${card.sourceId}:${media?.id ?: card.title}"
            media?.anilistId != null -> "anilist:${media.anilistId}"
            media?.malId != null -> "mal:${media.malId}"
            else -> "catalog:${media?.id ?: card.title}"
        }
    }

    private fun safeSegment(value: String): String = value.trim().replace(Regex("[^A-Za-z0-9._ -]"), "_").take(80).ifBlank { "Untitled" }

    private fun imageExtension(url: String): String {
        val raw = runCatching { Uri.parse(url).lastPathSegment?.substringAfterLast('.', "")?.lowercase(Locale.ROOT) }.getOrNull()
        return raw?.takeIf { it in setOf("jpg", "jpeg", "png", "webp", "avif") } ?: "jpg"
    }

    private fun inferMimeType(uri: String, provided: String?): String? {
        val mime = provided?.lowercase(Locale.ROOT).orEmpty()
        if ("mpegurl" in mime || mime == MimeTypes.APPLICATION_M3U8.lowercase(Locale.ROOT)) return MimeTypes.APPLICATION_M3U8
        if ("dash+xml" in mime || mime == MimeTypes.APPLICATION_MPD.lowercase(Locale.ROOT)) return MimeTypes.APPLICATION_MPD
        if (mime == MimeTypes.VIDEO_MP4) return MimeTypes.VIDEO_MP4
        return when (Uri.parse(uri).lastPathSegment?.substringAfterLast('.', "")?.lowercase(Locale.ROOT)) {
            "m3u8" -> MimeTypes.APPLICATION_M3U8
            "mpd" -> MimeTypes.APPLICATION_MPD
            "mp4", "m4v" -> MimeTypes.VIDEO_MP4
            else -> provided?.takeIf(String::isNotBlank)
        }
    }

    private fun formatNumber(value: Float): String = if (value % 1f == 0f) value.toInt().toString() else value.toString()
}
