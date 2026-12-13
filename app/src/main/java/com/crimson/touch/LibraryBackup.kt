package com.crimson.touch

import android.content.Context
import android.content.SharedPreferences
import com.crimson.touch.core.model.ManagementSettings
import com.crimson.touch.core.repository.LocalLibraryTitle
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.URI

/** Portable user backup. Authentication credentials and app-lock material are deliberately excluded. */
@Serializable
data class CrimsonTouchBackup(
    val format: String = FORMAT,
    val version: Int = VERSION,
    val createdAtEpochMillis: Long,
    val preferenceFiles: List<PreferenceFileBackup>,
    val managementSettings: ManagementSettings? = null,
    val libraryTitles: List<LocalLibraryTitle>,
    val omittedPrivateRepositoryCount: Int = 0
) {
    companion object {
        const val FORMAT = "crimson-touch-backup"
        const val VERSION = 1
    }
}

@Serializable
data class PreferenceFileBackup(
    val name: String,
    val values: List<PreferenceBackupValue>
)

@Serializable
data class PreferenceBackupValue(
    val key: String,
    val type: String,
    val value: String
)

object LibraryBackupSupport {
    private const val APP_PREFERENCES = "crimson_touch_ui"
    private const val BROWSE_PREFERENCES = "extension_browse"
    private const val MANAGEMENT_PREFERENCES = "crimson_management"
    private const val MANAGEMENT_SETTINGS_KEY = "settings_json"

    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
        prettyPrint = true
    }
    private val settingsJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val forbiddenPreferenceTerms = listOf("token", "secret", "credential", "password", "oauth", "pin")
    private val accountCacheKeys = setOf("anilist_username", "anilist_avatar", "anilist_banner", "anilist_user_id", "setup_page")
    private val allowedPreferenceFiles = setOf(APP_PREFERENCES, BROWSE_PREFERENCES)

    fun create(context: Context, titles: List<LocalLibraryTitle>): CrimsonTouchBackup {
        val preferences = listOf(
            preferenceSnapshot(APP_PREFERENCES, context.getSharedPreferences(APP_PREFERENCES, Context.MODE_PRIVATE), ::isPrivatePreference),
            preferenceSnapshot(BROWSE_PREFERENCES, context.getSharedPreferences(BROWSE_PREFERENCES, Context.MODE_PRIVATE), ::isPrivatePreference)
        )
        val rawManagementSettings = context.getSharedPreferences(MANAGEMENT_PREFERENCES, Context.MODE_PRIVATE)
            .getString(MANAGEMENT_SETTINGS_KEY, null)
            ?.let { settingsJson.decodeFromString<ManagementSettings>(it) }
        val safeSettings = rawManagementSettings?.let { original ->
            val safeRepositories = original.repositories.filter(::isSafeRepositoryLocation)
            original.copy(
                repositories = safeRepositories,
                // Indexer endpoints can contain credentials in their URL. Keep them on this device.
                torznabEndpoint = ""
            )
        }
        validateRows(titles)
        return CrimsonTouchBackup(
            createdAtEpochMillis = System.currentTimeMillis(),
            preferenceFiles = preferences,
            managementSettings = safeSettings,
            libraryTitles = titles,
            omittedPrivateRepositoryCount = (rawManagementSettings?.repositories?.size ?: 0) -
                (safeSettings?.repositories?.size ?: 0)
        )
    }

    fun encode(backup: CrimsonTouchBackup): String = json.encodeToString(backup)

    fun decode(text: String): CrimsonTouchBackup {
        require(text.length <= MAX_BACKUP_CHARACTERS) { "Backup file is too large." }
        val backup = json.decodeFromString<CrimsonTouchBackup>(text)
        require(backup.format == CrimsonTouchBackup.FORMAT) { "This file is not a Crimson Touch backup." }
        require(backup.version == CrimsonTouchBackup.VERSION) { "This backup version is not supported." }
        require(backup.createdAtEpochMillis >= 0L) { "Backup date is invalid." }
        require(backup.omittedPrivateRepositoryCount >= 0) { "Backup metadata is invalid." }
        require(backup.preferenceFiles.map { it.name }.distinct().size == backup.preferenceFiles.size) {
            "Backup contains duplicate settings sections."
        }
        require(backup.preferenceFiles.all { it.name in allowedPreferenceFiles }) {
            "Backup contains an unknown settings section."
        }
        backup.preferenceFiles.forEach { file ->
            require(file.values.map { it.key }.distinct().size == file.values.size) {
                "Backup contains duplicate settings."
            }
            require(file.values.none { isPrivatePreference(it.key) }) {
                "Backup contains a protected setting."
            }
            file.values.forEach(::validatePreferenceValue)
        }
        validateRows(backup.libraryTitles)
        return backup
    }

    fun mergeTitles(existing: List<LocalLibraryTitle>, restored: List<LocalLibraryTitle>): List<LocalLibraryTitle> {
        validateRows(existing)
        validateRows(restored)
        val merged = existing.toMutableList()
        restored.forEach { incoming ->
            val matches = merged.indices.filter { index -> sameTitle(merged[index], incoming) }
            require(matches.size <= 1) {
                "A backup title matches multiple saved entries. Resolve the duplicate entries before restoring."
            }
            val index = matches.singleOrNull()
            if (index == null) {
                merged += incoming
            } else {
                merged[index] = mergeTitle(merged[index], incoming)
            }
        }
        validateRows(merged)
        return merged
    }

    fun restorePreferences(context: Context, backup: CrimsonTouchBackup) {
        backup.preferenceFiles.forEach { file ->
            val preferences = context.getSharedPreferences(file.name, Context.MODE_PRIVATE)
            val editor = preferences.edit()
            if (file.name == APP_PREFERENCES) {
                preferences.all.keys.filterNot(::isPrivatePreference).forEach(editor::remove)
            } else {
                editor.clear()
            }
            file.values.forEach { value -> editor.putPreference(value) }
            check(editor.commit()) { "Could not restore ${file.name} settings." }
        }

        backup.managementSettings?.let { restored ->
            val preferences = context.getSharedPreferences(MANAGEMENT_PREFERENCES, Context.MODE_PRIVATE)
            val existing = preferences.getString(MANAGEMENT_SETTINGS_KEY, null)
                ?.let { settingsJson.decodeFromString<ManagementSettings>(it) }
                ?: ManagementSettings()
            val merged = restored.copy(torznabEndpoint = existing.torznabEndpoint)
            check(preferences.edit().putString(MANAGEMENT_SETTINGS_KEY, settingsJson.encodeToString(merged)).commit()) {
                "Could not restore extension settings."
            }
        }
    }

    private fun preferenceSnapshot(
        name: String,
        preferences: SharedPreferences,
        exclude: (String) -> Boolean
    ): PreferenceFileBackup = PreferenceFileBackup(
        name = name,
        values = preferences.all.entries.mapNotNull { (key, value) ->
            if (exclude(key)) return@mapNotNull null
            when (value) {
                is Boolean -> PreferenceBackupValue(key, "boolean", value.toString())
                is Int -> PreferenceBackupValue(key, "int", value.toString())
                is Long -> PreferenceBackupValue(key, "long", value.toString())
                is Float -> PreferenceBackupValue(key, "float", value.toString())
                is String -> PreferenceBackupValue(key, "string", value)
                is Set<*> -> {
                    val strings = value.filterIsInstance<String>()
                    if (strings.size != value.size) null
                    else PreferenceBackupValue(key, "string_set", json.encodeToString(strings.sorted()))
                }
                else -> null
            }
        }.sortedBy { it.key }
    )

    private fun isPrivatePreference(key: String): Boolean {
        val normalized = key.lowercase()
        return normalized in accountCacheKeys || forbiddenPreferenceTerms.any { term -> normalized.contains(term) }
    }

    private fun isSafeRepositoryLocation(setting: com.crimson.touch.core.model.SourceRepositorySetting): Boolean =
        runCatching {
            val uri = URI(setting.url)
            val sensitivePathMarkers = listOf("token", "api_key", "apikey", "secret", "password", "credential", "authorization")
            uri.rawUserInfo == null && uri.rawFragment == null && uri.rawQuery == null &&
                sensitivePathMarkers.none { marker -> setting.url.lowercase().contains(marker) }
        }.getOrDefault(false)

    private fun validatePreferenceValue(value: PreferenceBackupValue) {
        require(value.key.isNotBlank()) { "Backup contains an empty setting key." }
        when (value.type) {
            "boolean" -> require(value.value == "true" || value.value == "false")
            "int" -> value.value.toIntOrNull() ?: error("Backup contains an invalid integer setting.")
            "long" -> value.value.toLongOrNull() ?: error("Backup contains an invalid long setting.")
            "float" -> require(value.value.toFloatOrNull()?.isFinite() == true) { "Backup contains an invalid number setting." }
            "string" -> Unit
            "string_set" -> json.decodeFromString<List<String>>(value.value)
            else -> error("Backup contains an unsupported setting type.")
        }
    }

    private fun android.content.SharedPreferences.Editor.putPreference(value: PreferenceBackupValue) {
        when (value.type) {
            "boolean" -> putBoolean(value.key, value.value.toBooleanStrict())
            "int" -> putInt(value.key, value.value.toInt())
            "long" -> putLong(value.key, value.value.toLong())
            "float" -> putFloat(value.key, value.value.toFloat())
            "string" -> putString(value.key, value.value)
            "string_set" -> putStringSet(value.key, json.decodeFromString<List<String>>(value.value).toSet())
        }
    }

    private fun validateRows(rows: List<LocalLibraryTitle>) {
        val identities = HashSet<String>()
        rows.forEach { row ->
            identityTokens(row).forEach { token ->
                require(identities.add(token)) { "Backup has duplicate title identities." }
            }
        }
    }

    private fun identityTokens(title: LocalLibraryTitle): List<String> = buildList {
        add("local:${title.localId}")
        title.anilistId?.let { add("anilist:$it") }
        title.malId?.let { add("mal:$it") }
        if (title.extensionId != null && title.extensionMediaId != null) {
            add("extension:${title.extensionId}:${title.extensionMediaId}")
        }
    }

    private fun sameTitle(first: LocalLibraryTitle, second: LocalLibraryTitle): Boolean =
        first.localId == second.localId ||
            first.anilistId != null && first.anilistId == second.anilistId ||
            first.malId != null && first.malId == second.malId ||
            first.extensionId != null && first.extensionId == second.extensionId && first.extensionMediaId == second.extensionMediaId

    private fun mergeTitle(current: LocalLibraryTitle, incoming: LocalLibraryTitle): LocalLibraryTitle {
        val preferred = if (incoming.updatedAtEpochMillis >= current.updatedAtEpochMillis) incoming else current
        val other = if (preferred === incoming) current else incoming
        val extension = if (incoming.extensionId != null) incoming else current
        return preferred.copy(
            localId = current.localId,
            anilistId = incoming.anilistId ?: current.anilistId,
            malId = incoming.malId ?: current.malId,
            extensionId = extension.extensionId,
            extensionMediaId = extension.extensionMediaId,
            progress = maxOf(current.progress, incoming.progress),
            maxProgress = preferred.maxProgress ?: other.maxProgress,
            status = preferred.status ?: other.status,
            volumeProgress = maxOf(current.volumeProgress, incoming.volumeProgress),
            maxVolumes = preferred.maxVolumes ?: other.maxVolumes,
            score = preferred.score ?: other.score,
            note = preferred.note.ifBlank { other.note },
            startedAtEpochMillis = listOfNotNull(current.startedAtEpochMillis, incoming.startedAtEpochMillis).minOrNull(),
            completedAtEpochMillis = listOfNotNull(current.completedAtEpochMillis, incoming.completedAtEpochMillis).maxOrNull(),
            totalRepeats = maxOf(current.totalRepeats, incoming.totalRepeats),
            lastConsumedAtEpochMillis = listOfNotNull(current.lastConsumedAtEpochMillis, incoming.lastConsumedAtEpochMillis).maxOrNull(),
            updatedAtEpochMillis = maxOf(current.updatedAtEpochMillis, incoming.updatedAtEpochMillis),
            revision = maxOf(current.revision, incoming.revision) + 1L
        )
    }

    private const val MAX_BACKUP_CHARACTERS = 50 * 1024 * 1024
}
