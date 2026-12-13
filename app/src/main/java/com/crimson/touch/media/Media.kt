package com.crimson.touch.media

import com.crimson.touch.media.anime.Episode
import com.crimson.touch.media.manga.MangaChapter
import java.io.Serializable

data class Media(
    val id: Long,
    val title: String,
    val coverUrl: String? = null,
    val episodes: List<Episode> = emptyList(),
    val chapters: List<MangaChapter> = emptyList(),
    val selectedEpisode: Episode? = null,
    val selectedChapter: MangaChapter? = null,
    val localLibraryId: String? = null,
    val malId: Long? = null,
    val extensionId: String? = null,
    val extensionName: String? = null,
    val extensionMediaId: String? = null,
    val isManga: Boolean = false,
    val isAdult: Boolean = false,
    val isDoujin: Boolean = false
) : Serializable
