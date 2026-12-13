package com.crimson.touch

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.crimson.touch.core.repository.LocalFirstProgressStore
import com.crimson.touch.core.repository.LocalLibraryTitle
import com.crimson.touch.core.repository.PendingTrackerUpdate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** App-private SQLite database for local titles and the tracker retry queue. */
class AndroidLocalLibraryDatabase(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
), LocalFirstProgressStore {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE library_title (
                local_id TEXT NOT NULL PRIMARY KEY,
                anilist_id INTEGER,
                mal_id INTEGER,
                extension_id TEXT,
                extension_media_id TEXT,
                revision INTEGER NOT NULL,
                record_json TEXT NOT NULL
            )""".trimIndent()
        )
        db.execSQL("CREATE UNIQUE INDEX library_anilist_id ON library_title(anilist_id) WHERE anilist_id IS NOT NULL")
        db.execSQL("CREATE UNIQUE INDEX library_mal_id ON library_title(mal_id) WHERE mal_id IS NOT NULL")
        db.execSQL(
            "CREATE UNIQUE INDEX library_extension_media_id ON library_title(extension_id, extension_media_id) " +
                "WHERE extension_id IS NOT NULL AND extension_media_id IS NOT NULL"
        )
        db.execSQL(
            """CREATE TABLE pending_tracker_update (
                local_id TEXT NOT NULL,
                provider_id TEXT NOT NULL,
                local_revision INTEGER NOT NULL,
                record_json TEXT NOT NULL,
                PRIMARY KEY(local_id, provider_id)
            )""".trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    override suspend fun getAll(): List<LocalLibraryTitle> = withContext(Dispatchers.IO) {
        readableDatabase.rawQuery("SELECT record_json FROM library_title ORDER BY local_id", null).use { cursor ->
            buildList { while (cursor.moveToNext()) add(json.decodeFromString(LocalLibraryTitle.serializer(), cursor.getString(0))) }
        }
    }

    override suspend fun find(localId: String): LocalLibraryTitle? = withContext(Dispatchers.IO) {
        readableDatabase.query(
            "library_title", arrayOf("record_json"), "local_id = ?", arrayOf(localId), null, null, null
        ).use { cursor -> if (cursor.moveToFirst()) json.decodeFromString(LocalLibraryTitle.serializer(), cursor.getString(0)) else null }
    }

    override suspend fun upsert(title: LocalLibraryTitle) {
        withContext(Dispatchers.IO) {
            writeTitle(writableDatabase, title)
        }
    }

    override suspend fun upsertAll(titles: List<LocalLibraryTitle>) {
        if (titles.isEmpty()) return
        withContext(Dispatchers.IO) {
            val db = writableDatabase
            db.beginTransaction()
            try {
                titles.forEach { writeTitle(db, it) }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    /** Applies a validated backup merge as one transaction, leaving the live library intact on failure. */
    suspend fun mergeBackupTitles(titles: List<LocalLibraryTitle>) {
        withContext(Dispatchers.IO) {
            val db = writableDatabase
            db.beginTransaction()
            try {
                titles.forEach { writeTitle(db, it) }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    override suspend fun commitProgress(title: LocalLibraryTitle, updates: List<PendingTrackerUpdate>) {
        require(updates.all { it.localId == title.localId && it.localRevision == title.revision })
        withContext(Dispatchers.IO) {
            val db = writableDatabase
            db.beginTransaction()
            try {
                writeTitle(db, title)
                updates.forEach { writeUpdate(db, it) }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    override suspend fun remove(localId: String) {
        withContext(Dispatchers.IO) {
            writableDatabase.delete("library_title", "local_id = ?", arrayOf(localId))
            writableDatabase.delete("pending_tracker_update", "local_id = ?", arrayOf(localId))
        }
    }

    override suspend fun getPending(): List<PendingTrackerUpdate> = withContext(Dispatchers.IO) {
        readableDatabase.rawQuery("SELECT record_json FROM pending_tracker_update ORDER BY rowid", null).use { cursor ->
            buildList { while (cursor.moveToNext()) add(json.decodeFromString(PendingTrackerUpdate.serializer(), cursor.getString(0))) }
        }
    }

    override suspend fun enqueue(update: PendingTrackerUpdate) {
        withContext(Dispatchers.IO) {
            val db = writableDatabase
            db.beginTransaction()
            try {
                val current = db.query(
                    "pending_tracker_update", arrayOf("record_json"), "local_id = ? AND provider_id = ?",
                    arrayOf(update.localId, update.providerId), null, null, null
                ).use { cursor ->
                    if (cursor.moveToFirst()) json.decodeFromString(PendingTrackerUpdate.serializer(), cursor.getString(0)) else null
                }
                if (current == null || current.localRevision <= update.localRevision) {
                    val coalesced = if (current == null || current.localRevision < update.localRevision) update else update.copy(
                        progress = listOfNotNull(current.progress, update.progress).maxOrNull(),
                        status = update.status ?: current.status,
                        createdAtEpochMillis = minOf(current.createdAtEpochMillis, update.createdAtEpochMillis)
                    )
                    writeUpdate(db, coalesced)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    override suspend fun remove(update: PendingTrackerUpdate) {
        withContext(Dispatchers.IO) {
            writableDatabase.delete(
                "pending_tracker_update",
                "local_id = ? AND provider_id = ? AND local_revision = ?",
                arrayOf(update.localId, update.providerId, update.localRevision.toString())
            )
        }
    }

    private fun ContentValues.putNullable(key: String, value: Long?) {
        if (value == null) putNull(key) else put(key, value)
    }

    private fun writeTitle(db: SQLiteDatabase, title: LocalLibraryTitle) {
        val values = ContentValues().apply {
            put("local_id", title.localId)
            putNullable("anilist_id", title.anilistId)
            putNullable("mal_id", title.malId)
            put("extension_id", title.extensionId)
            put("extension_media_id", title.extensionMediaId)
            put("revision", title.revision)
            put("record_json", json.encodeToString(LocalLibraryTitle.serializer(), title))
        }
        val updated = db.update("library_title", values, "local_id = ?", arrayOf(title.localId))
        if (updated == 0) {
            val rowId = db.insertWithOnConflict("library_title", null, values, SQLiteDatabase.CONFLICT_ABORT)
            check(rowId != -1L) { "A tracker or extension ID is already linked to another local title." }
        }
    }

    private fun writeUpdate(db: SQLiteDatabase, update: PendingTrackerUpdate) {
        val values = ContentValues().apply {
            put("local_id", update.localId)
            put("provider_id", update.providerId)
            put("local_revision", update.localRevision)
            put("record_json", json.encodeToString(PendingTrackerUpdate.serializer(), update))
        }
        val rowId = db.insertWithOnConflict(
            "pending_tracker_update", null, values, SQLiteDatabase.CONFLICT_REPLACE
        )
        check(rowId != -1L) { "Unable to queue tracker update." }
    }

    private companion object {
        const val DATABASE_NAME = "crimson_touch_library.db"
        const val DATABASE_VERSION = 1
    }
}
