package com.crimson.touch

import android.content.Context
import com.crimson.touch.core.model.MediaType
import org.json.JSONArray
import org.json.JSONObject

data class AndroidMediaReleaseUpdate(
    val id: String,
    val title: String,
    val mediaType: MediaType,
    val releaseNumber: Float,
    val coverUrl: String?,
    val anilistId: Long?,
    val createdAtEpochMillis: Long
)

object AndroidMediaReleaseHistory {
    private const val PREFERENCES_NAME = "crimson_touch_ui"
    private const val HISTORY_KEY = "media_release_history"
    private const val MAX_ITEMS = 120

    @Synchronized
    fun record(context: Context, item: AndroidMediaReleaseUpdate) {
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        val existing = decode(preferences.getString(HISTORY_KEY, null))
        if (existing.any { it.id == item.id }) return
        val updated = (listOf(item) + existing)
            .sortedByDescending(AndroidMediaReleaseUpdate::createdAtEpochMillis)
            .take(MAX_ITEMS)
        val json = JSONArray()
        updated.forEach { update ->
            json.put(
                JSONObject()
                    .put("id", update.id)
                    .put("title", update.title)
                    .put("mediaType", update.mediaType.name)
                    .put("releaseNumber", update.releaseNumber.toDouble())
                    .put("coverUrl", update.coverUrl)
                    .put("anilistId", update.anilistId)
                    .put("createdAtEpochMillis", update.createdAtEpochMillis)
            )
        }
        preferences.edit().putString(HISTORY_KEY, json.toString()).apply()
    }

    @Synchronized
    fun read(context: Context): List<AndroidMediaReleaseUpdate> {
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        return decode(preferences.getString(HISTORY_KEY, null))
    }

    private fun decode(serialized: String?): List<AndroidMediaReleaseUpdate> {
        if (serialized.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(serialized)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val id = item.optString("id").takeIf(String::isNotBlank) ?: continue
                    val title = item.optString("title").takeIf(String::isNotBlank) ?: continue
                    val mediaType = runCatching { MediaType.valueOf(item.optString("mediaType")) }.getOrNull()
                        ?.takeIf { it == MediaType.ANIME || it == MediaType.MANGA } ?: continue
                    val releaseNumber = item.optDouble("releaseNumber", -1.0).toFloat()
                    val createdAt = item.optLong("createdAtEpochMillis")
                    if (releaseNumber < 0f || createdAt <= 0L) continue
                    add(
                        AndroidMediaReleaseUpdate(
                            id = id,
                            title = title,
                            mediaType = mediaType,
                            releaseNumber = releaseNumber,
                            coverUrl = item.optString("coverUrl").takeIf(String::isNotBlank),
                            anilistId = item.optLong("anilistId").takeIf { it > 0L },
                            createdAtEpochMillis = createdAt
                        )
                    )
                }
            }.sortedByDescending(AndroidMediaReleaseUpdate::createdAtEpochMillis).take(MAX_ITEMS)
        }.getOrDefault(emptyList())
    }
}
