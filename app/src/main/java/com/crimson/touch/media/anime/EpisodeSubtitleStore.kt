package com.crimson.touch.media.anime

import android.content.Context

object EpisodeSubtitleStore {
    private const val PREFS_NAME = "episode_subtitle_store"

    data class SavedEpisodeSubtitle(
        val id: String,
        val displayName: String,
        val provider: String,
        val language: String,
        val filePath: String? = null,
        val url: String? = null
    )

    private fun key(mediaId: Long, episodeNumber: String): String = "sub_${mediaId}_${episodeNumber}"

    fun saveSubtitle(
        context: Context,
        mediaId: Long,
        episodeNumber: String,
        sub: SavedEpisodeSubtitle
    ) {
        if (mediaId <= 0L) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val value = "${sub.id}|${sub.displayName}|${sub.provider}|${sub.language}|${sub.filePath.orEmpty()}|${sub.url.orEmpty()}"
        prefs.edit().putString(key(mediaId, episodeNumber), value).apply()
    }

    fun getSavedSubtitle(
        context: Context,
        mediaId: Long,
        episodeNumber: String
    ): SavedEpisodeSubtitle? {
        if (mediaId <= 0L) return null
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(key(mediaId, episodeNumber), null) ?: return null
        val parts = raw.split("|")
        if (parts.size < 4) return null
        return SavedEpisodeSubtitle(
            id = parts[0],
            displayName = parts[1],
            provider = parts[2],
            language = parts[3],
            filePath = parts.getOrNull(4)?.takeIf { it.isNotBlank() },
            url = parts.getOrNull(5)?.takeIf { it.isNotBlank() }
        )
    }

    fun clearSavedSubtitle(context: Context, mediaId: Long, episodeNumber: String) {
        if (mediaId <= 0L) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(key(mediaId, episodeNumber)).apply()
    }
}
