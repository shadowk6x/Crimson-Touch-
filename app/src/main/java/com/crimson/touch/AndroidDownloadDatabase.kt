package com.crimson.touch

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString

@Serializable
enum class MediaDownloadKind { VIDEO, CHAPTER }

@Serializable
enum class MediaDownloadStatus { QUEUED, DOWNLOADING, WAITING_FOR_WIFI, PAUSED, COMPLETED, FAILED, CANCELLED }

@Serializable
data class DownloadPage(
    val url: String,
    val headers: Map<String, String> = emptyMap(),
    val fileName: String
)

/** Metadata and resumable state for one offline episode or chapter. */
@Serializable
data class MediaDownloadRecord(
    val id: String,
    val identityKey: String,
    val mediaTitle: String,
    val mediaId: String,
    val providerId: String? = null,
    val localLibraryId: String? = null,
    val anilistId: Long? = null,
    val malId: Long? = null,
    val extensionMediaId: String? = null,
    val isAdult: Boolean = false,
    val isDoujin: Boolean = false,
    val itemTitle: String,
    val itemNumber: String,
    val kind: MediaDownloadKind,
    val status: MediaDownloadStatus = MediaDownloadStatus.QUEUED,
    val uri: String? = null,
    val mimeType: String? = null,
    val quality: String? = null,
    val videoSegmentConcurrency: Int = 3,
    val headers: Map<String, String> = emptyMap(),
    val pages: List<DownloadPage> = emptyList(),
    val pageConcurrency: Int = 4,
    val localPath: String? = null,
    val storagePath: String? = null,
    val cacheKey: String? = null,
    val coverUrl: String? = null,
    val progress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long? = null,
    val error: String? = null,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long = createdAtEpochMillis
)

/** App-private durable queue; URLs and headers are never written to logs. */
class AndroidDownloadDatabase(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    "crimson_touch_downloads.db",
    null,
    DATABASE_VERSION
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE download_task (
                id TEXT NOT NULL PRIMARY KEY,
                identity_key TEXT NOT NULL UNIQUE,
                status TEXT NOT NULL,
                record_json TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )""".trimIndent()
        )
        db.execSQL("CREATE INDEX download_status_created ON download_task(status, created_at)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    @Synchronized
    fun all(): List<MediaDownloadRecord> = readableDatabase.rawQuery(
        "SELECT record_json FROM download_task ORDER BY created_at DESC", null
    ).use { cursor ->
        buildList { while (cursor.moveToNext()) add(json.decodeFromString<MediaDownloadRecord>(cursor.getString(0))) }
    }

    @Synchronized
    fun find(id: String): MediaDownloadRecord? = readableDatabase.query(
        "download_task", arrayOf("record_json"), "id = ?", arrayOf(id), null, null, null
    ).use { cursor -> if (cursor.moveToFirst()) json.decodeFromString<MediaDownloadRecord>(cursor.getString(0)) else null }

    @Synchronized
    fun findByIdentity(identity: String): MediaDownloadRecord? = readableDatabase.query(
        "download_task", arrayOf("record_json"), "identity_key = ?", arrayOf(identity), null, null, null
    ).use { cursor -> if (cursor.moveToFirst()) json.decodeFromString<MediaDownloadRecord>(cursor.getString(0)) else null }

    @Synchronized
    fun save(record: MediaDownloadRecord) {
        val values = ContentValues().apply {
            put("id", record.id)
            put("identity_key", record.identityKey)
            put("status", record.status.name)
            put("record_json", json.encodeToString(record))
            put("created_at", record.createdAtEpochMillis)
            put("updated_at", record.updatedAtEpochMillis)
        }
        val result = writableDatabase.insertWithOnConflict(
            "download_task", null, values, SQLiteDatabase.CONFLICT_REPLACE
        )
        check(result != -1L) { "Could not save the download task." }
    }

    @Synchronized
    fun remove(id: String) { writableDatabase.delete("download_task", "id = ?", arrayOf(id)) }

    companion object { private const val DATABASE_VERSION = 1 }
}
