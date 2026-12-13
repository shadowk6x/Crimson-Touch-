package com.crimson.touch.media

import android.content.Context
import android.content.SharedPreferences

/** Stores exact, local playback and reading positions in the app's shared preferences. */
internal object MediaProgressStore {
    private const val PREFERENCES_NAME = "crimson_touch_ui"

    fun titleKey(localLibraryId: String?, mediaId: Long): String =
        localLibraryId?.trim()?.takeIf(String::isNotEmpty) ?: "anilist:$mediaId"

    fun episodePositionKey(titleKey: String, episodeIdOrNumber: String): String =
        "resume_video_${titleKey}_${canonicalPart(episodeIdOrNumber)}"

    fun episodeDurationKey(titleKey: String, episodeIdOrNumber: String): String =
        "resume_video_duration_${titleKey}_${canonicalPart(episodeIdOrNumber)}"

    fun chapterPageKey(titleKey: String, chapterIdOrNumber: String): String =
        "resume_reader_${titleKey}_${canonicalPart(chapterIdOrNumber)}"

    fun readLong(
        context: Context,
        key: String,
        legacyPreferences: SharedPreferences? = null,
        legacyKey: String? = null,
    ): Long {
        val preferences = appPreferences(context)
        if (preferences.contains(key)) return preferences.getLong(key, 0L).coerceAtLeast(0L)

        val legacyValue = legacyKey?.let { legacyPreferences?.getLong(it, 0L) } ?: 0L
        if (legacyValue > 0L) preferences.edit().putLong(key, legacyValue).apply()
        return legacyValue.coerceAtLeast(0L)
    }

    fun readInt(
        context: Context,
        key: String,
        defaultValue: Int,
        legacyPreferences: SharedPreferences? = null,
        legacyKey: String? = null,
    ): Int {
        val preferences = appPreferences(context)
        if (preferences.contains(key)) return preferences.getInt(key, defaultValue)

        val legacyValue = legacyKey?.let { legacyPreferences?.getInt(it, defaultValue) } ?: defaultValue
        if (legacyValue != defaultValue) preferences.edit().putInt(key, legacyValue).apply()
        return legacyValue
    }

    fun saveVideoPosition(context: Context, key: String, durationKey: String, positionMs: Long, durationMs: Long) {
        appPreferences(context).edit()
            .putLong(key, positionMs.coerceAtLeast(0L))
            .putLong(durationKey, durationMs.coerceAtLeast(0L))
            .apply()
    }

    fun saveReaderPage(context: Context, key: String, pageIndex: Int) {
        appPreferences(context).edit().putInt(key, pageIndex.coerceAtLeast(0)).apply()
    }

    fun clearVideoPosition(
        context: Context,
        key: String,
        durationKey: String,
        legacyPreferences: SharedPreferences? = null,
        legacyKey: String? = null,
    ) {
        appPreferences(context).edit().remove(key).remove(durationKey).apply()
        legacyKey?.let { legacyPreferences?.edit()?.remove(it)?.apply() }
    }

    private fun appPreferences(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    private fun canonicalPart(value: String): String {
        val trimmed = value.trim()
        val number = trimmed.toBigDecimalOrNull() ?: return trimmed
        return number.stripTrailingZeros().toPlainString()
    }
}
