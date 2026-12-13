package com.crimson.touch

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.widget.Toast
import com.crimson.touch.media.Media
import com.crimson.touch.media.anime.CrimsonPlayerActivity
import com.crimson.touch.media.anime.Episode
import com.crimson.touch.media.manga.MangaChapter
import com.crimson.touch.media.manga.reader.CrimsonReaderActivity
import com.crimson.touch.media.parsers.MangaImage
import com.crimson.touch.media.parsers.Video
import org.json.JSONArray
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.ZipInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class OfflineImportKind { ANIME_VIDEO, MANGA_FOLDER, MANGA_PAGES, MANGA_ARCHIVE }

data class OfflineLocalMedia(
    val id: String,
    val title: String,
    val kind: OfflineImportKind,
    /** A URI, tree URI, or JSON array of page URIs depending on [kind]. */
    val source: String,
    val displayName: String,
    val mimeType: String?,
    val sizeBytes: Long,
    val importedAtEpochMillis: Long
)

/** Keeps SAF grants and the user's local media list separate from tracker metadata. */
class AndroidOfflineMediaLibrary(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    "crimson_touch_offline_library.db",
    null,
    1
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE local_media (
                id TEXT NOT NULL PRIMARY KEY,
                title TEXT NOT NULL,
                kind TEXT NOT NULL,
                source TEXT NOT NULL,
                display_name TEXT NOT NULL,
                mime_type TEXT,
                size_bytes INTEGER NOT NULL DEFAULT 0,
                imported_at INTEGER NOT NULL
            )""".trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    @Synchronized
    fun all(): List<OfflineLocalMedia> = readableDatabase.rawQuery(
        "SELECT id, title, kind, source, display_name, mime_type, size_bytes, imported_at FROM local_media ORDER BY imported_at DESC",
        null
    ).use { cursor ->
        buildList {
            while (cursor.moveToNext()) {
                add(
                    OfflineLocalMedia(
                        id = cursor.getString(0),
                        title = cursor.getString(1),
                        kind = runCatching { OfflineImportKind.valueOf(cursor.getString(2)) }.getOrDefault(OfflineImportKind.ANIME_VIDEO),
                        source = cursor.getString(3),
                        displayName = cursor.getString(4),
                        mimeType = cursor.getString(5),
                        sizeBytes = cursor.getLong(6),
                        importedAtEpochMillis = cursor.getLong(7)
                    )
                )
            }
        }
    }

    @Synchronized
    fun save(media: OfflineLocalMedia) {
        val values = ContentValues().apply {
            put("id", media.id)
            put("title", media.title)
            put("kind", media.kind.name)
            put("source", media.source)
            put("display_name", media.displayName)
            put("mime_type", media.mimeType)
            put("size_bytes", media.sizeBytes)
            put("imported_at", media.importedAtEpochMillis)
        }
        check(writableDatabase.insertWithOnConflict("local_media", null, values, SQLiteDatabase.CONFLICT_REPLACE) != -1L) {
            "Could not add this file to the local library."
        }
    }

    @Synchronized
    fun remove(id: String) {
        writableDatabase.delete("local_media", "id = ?", arrayOf(id))
    }
}

object OfflineLocalMediaActions {
    private const val MAX_FOLDER_IMAGES = 4_000

    fun importVideo(context: Context, uri: Uri): OfflineLocalMedia {
        persistReadPermission(context, uri)
        val name = queryName(context, uri) ?: "Local anime"
        val mime = context.contentResolver.getType(uri)
        val size = querySize(context, uri)
        return OfflineLocalMedia(
            id = stableId("video:${uri}"),
            title = titleFromFileName(name),
            kind = OfflineImportKind.ANIME_VIDEO,
            source = uri.toString(),
            displayName = name,
            mimeType = mime,
            sizeBytes = size,
            importedAtEpochMillis = System.currentTimeMillis()
        )
    }

    fun importMangaFolder(context: Context, treeUri: Uri): OfflineLocalMedia {
        persistReadPermission(context, treeUri)
        val folderName = queryTreeName(context, treeUri) ?: "Imported manga"
        return OfflineLocalMedia(
            id = stableId("folder:$treeUri"),
            title = folderName,
            kind = OfflineImportKind.MANGA_FOLDER,
            source = treeUri.toString(),
            displayName = folderName,
            mimeType = null,
            sizeBytes = 0L,
            importedAtEpochMillis = System.currentTimeMillis()
        )
    }

    fun importMangaPages(context: Context, title: String, uris: List<Uri>): OfflineLocalMedia {
        require(uris.isNotEmpty())
        uris.forEach { persistReadPermission(context, it) }
        val source = JSONArray().apply { uris.forEach { put(it.toString()) } }.toString()
        val totalSize = uris.sumOf { querySize(context, it).coerceAtLeast(0L) }
        return OfflineLocalMedia(
            id = stableId("pages:$source"),
            title = title.trim().ifBlank { "Imported manga" },
            kind = OfflineImportKind.MANGA_PAGES,
            source = source,
            displayName = "${uris.size} page${if (uris.size == 1) "" else "s"}",
            mimeType = "image/*",
            sizeBytes = totalSize,
            importedAtEpochMillis = System.currentTimeMillis()
        )
    }

    fun importMangaArchive(context: Context, uri: Uri): OfflineLocalMedia {
        persistReadPermission(context, uri)
        val name = queryName(context, uri) ?: "Imported manga.cbz"
        return OfflineLocalMedia(
            id = stableId("archive:$uri"),
            title = titleFromFileName(name),
            kind = OfflineImportKind.MANGA_ARCHIVE,
            source = uri.toString(),
            displayName = name,
            mimeType = context.contentResolver.getType(uri),
            sizeBytes = querySize(context, uri),
            importedAtEpochMillis = System.currentTimeMillis()
        )
    }

    suspend fun open(context: Context, item: OfflineLocalMedia) {
        try {
            if (item.kind == OfflineImportKind.ANIME_VIDEO) {
                openVideo(context, item)
            } else {
                val pageUris = withContext(Dispatchers.IO) { loadMangaPages(context, item) }
                withContext(Dispatchers.Main.immediate) { openManga(context, item, pageUris) }
            }
        } catch (error: Exception) {
            withContext(Dispatchers.Main.immediate) {
                Toast.makeText(context, error.message ?: "This local file could not be opened.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun openVideo(context: Context, item: OfflineLocalMedia) {
        val episode = Episode(
            number = "1",
            title = item.displayName,
            streamUrl = item.source,
            videos = listOf(Video("Local", item.source))
        )
        CrimsonPlayerActivity.initialized = true
        CrimsonPlayerActivity.media = Media(
            id = item.id.hashCode().toLong().let { if (it == Long.MIN_VALUE) 0L else kotlin.math.abs(it) },
            title = item.title,
            episodes = listOf(episode),
            selectedEpisode = episode
        )
        CrimsonPlayerActivity.videoUrl = item.source
        CrimsonPlayerActivity.headers = emptyMap()
        CrimsonPlayerActivity.streamError = null
        // Local content:// URIs use Media3's content data source, while app downloads
        // continue to use the cache-only path in AndroidMediaDownloadManager.
        CrimsonPlayerActivity.offlineOnly = false
        CrimsonPlayerActivity.offlineCacheKey = null
        CrimsonPlayerActivity.offlineCacheDirectory = null
        context.startActivity(Intent(context, CrimsonPlayerActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun loadMangaPages(context: Context, item: OfflineLocalMedia): List<Uri> = when (item.kind) {
            OfflineImportKind.MANGA_FOLDER -> listFolderImages(context, Uri.parse(item.source)).map { it.uri }
            OfflineImportKind.MANGA_PAGES -> {
                val pages = JSONArray(item.source)
                (0 until pages.length()).map { Uri.parse(pages.getString(it)) }
            }
            OfflineImportKind.MANGA_ARCHIVE -> extractArchive(context, item)
            OfflineImportKind.ANIME_VIDEO -> emptyList()
        }

    private fun openManga(context: Context, item: OfflineLocalMedia, pageUris: List<Uri>) {
        check(pageUris.isNotEmpty()) { "No readable manga pages were found in ${item.displayName}." }
        val pages = pageUris.mapIndexed { index, uri -> MangaImage(uri.toString(), pageNumber = index + 1) }
        val chapter = MangaChapter(number = "1", title = item.displayName, images = pages)
        CrimsonReaderActivity.initialized = true
        CrimsonReaderActivity.media = Media(
            id = item.id.hashCode().toLong().let { if (it == Long.MIN_VALUE) 0L else kotlin.math.abs(it) },
            title = item.title,
            chapters = listOf(chapter),
            selectedChapter = chapter,
            localLibraryId = "offline:${item.id}",
            isManga = true
        )
        CrimsonReaderActivity.pageList = pages
        CrimsonReaderActivity.chapterList = emptyList()
        CrimsonReaderActivity.chapterLoader = null
        CrimsonReaderActivity.pageHeaders = emptyMap()
        context.startActivity(Intent(context, CrimsonReaderActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private data class FolderImage(val name: String, val uri: Uri)

    private fun listFolderImages(context: Context, treeUri: Uri): List<FolderImage> {
        val resolver = context.contentResolver
        val pending = ArrayDeque<Pair<String, String>>()
        pending.add(DocumentsContract.getTreeDocumentId(treeUri) to "")
        val images = mutableListOf<FolderImage>()
        var visited = 0
        while (pending.isNotEmpty() && images.size < MAX_FOLDER_IMAGES && visited < 5_000) {
            visited++
            val (parentId, parentPath) = pending.removeFirst()
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
            resolver.query(
                childrenUri,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE
                ),
                null,
                null,
                null
            )?.use { cursor ->
                while (cursor.moveToNext() && images.size < MAX_FOLDER_IMAGES) {
                    val documentId = cursor.getString(0) ?: continue
                    val name = cursor.getString(1) ?: continue
                    val mime = cursor.getString(2).orEmpty()
                    val relativePath = if (parentPath.isBlank()) name else "$parentPath/$name"
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        pending.addLast(documentId to relativePath)
                    } else if (mime.startsWith("image/") || isImageName(name)) {
                        images += FolderImage(
                            relativePath,
                            DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
                        )
                    }
                }
            }
        }
        return images.sortedWith { left, right -> compareNatural(left.name, right.name) }
    }

    private fun extractArchive(context: Context, item: OfflineLocalMedia): List<Uri> {
        val destination = File(File(context.cacheDir, "offline-manga"), item.id).apply {
            if (exists()) deleteRecursively()
            mkdirs()
        }
        val input = context.contentResolver.openInputStream(Uri.parse(item.source))
            ?: error("The selected manga archive is no longer available.")
        var writtenBytes = 0L
        var filesWritten = 0
        input.use { raw ->
            ZipInputStream(raw.buffered()).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && isImageName(entry.name)) {
                        val target = File(destination, entry.name.replace('\\', '/'))
                        val rootPath = destination.canonicalPath + File.separator
                        require(target.canonicalPath.startsWith(rootPath)) { "This archive contains an unsafe file path." }
                        target.parentFile?.mkdirs()
                        target.outputStream().buffered().use { output ->
                            val buffer = ByteArray(32 * 1024)
                            while (true) {
                                val count = zip.read(buffer)
                                if (count < 0) break
                                writtenBytes += count
                                require(writtenBytes <= 1_000L * 1024L * 1024L) { "This archive is too large to open safely." }
                                output.write(buffer, 0, count)
                            }
                        }
                        filesWritten++
                        require(filesWritten <= MAX_FOLDER_IMAGES) { "This archive has too many pages to open." }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        }
        return destination.walkTopDown()
            .filter { it.isFile && isImageName(it.name) }
            .sortedWith { left, right -> compareNatural(left.relativeTo(destination).path, right.relativeTo(destination).path) }
            .map { Uri.fromFile(it) }
            .toList()
    }

    private fun persistReadPermission(context: Context, uri: Uri) {
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    private fun queryTreeName(context: Context, uri: Uri): String? = runCatching {
        val documentUri = DocumentsContract.buildDocumentUriUsingTree(uri, DocumentsContract.getTreeDocumentId(uri))
        context.contentResolver.query(
            documentUri,
            arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
    }.getOrNull()?.takeIf(String::isNotBlank)

    private fun queryName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()?.takeIf(String::isNotBlank) ?: uri.lastPathSegment?.substringAfterLast('/')

    private fun querySize(context: Context, uri: Uri): Long = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else 0L
        } ?: 0L
    }.getOrDefault(0L)

    private fun titleFromFileName(name: String): String = name.substringBeforeLast('.', name)
        .replace(Regex("[._]+"), " ")
        .trim()
        .ifBlank { "Local media" }

    private fun isImageName(name: String): Boolean = name.substringAfterLast('.', "").lowercase(Locale.ROOT) in
        setOf("jpg", "jpeg", "png", "webp", "avif", "bmp", "gif")

    private fun compareNatural(left: String, right: String): Int {
        val numberParts = Regex("(\\d+|\\D+)")
        val a = numberParts.findAll(left.lowercase(Locale.ROOT)).map { it.value }.toList()
        val b = numberParts.findAll(right.lowercase(Locale.ROOT)).map { it.value }.toList()
        for (index in 0 until minOf(a.size, b.size)) {
            val first = a[index]
            val second = b[index]
            val result = if (first.firstOrNull()?.isDigit() == true && second.firstOrNull()?.isDigit() == true) {
                first.trimStart('0').length.compareTo(second.trimStart('0').length).takeIf { it != 0 }
                    ?: first.trimStart('0').compareTo(second.trimStart('0'))
            } else first.compareTo(second)
            if (result != 0) return result
        }
        return a.size.compareTo(b.size)
    }

    private fun stableId(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8))
        .take(16)
        .joinToString("") { "%02x".format(it) }
}
