package com.crimson.touch.ui.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.crimson.touch.core.model.Media
import com.crimson.touch.core.model.MediaCoverImage
import com.crimson.touch.core.model.MediaTitle
import com.crimson.touch.core.model.MediaType

internal enum class MediaKind { Anime, Manga }

@Immutable
internal data class TitleCard(
    val title: String,
    val info: String,
    val genres: String,
    val description: String,
    val mark: String,
    val colors: List<Color>,
    val kind: MediaKind = MediaKind.Anime,
    val coverUrl: String? = null,
    val bannerUrl: String? = null,
    val count: Int? = null,
    val rating: Int? = null,
    val anilistId: Long? = null,
    val rawMedia: Media? = null,
    val sourceLabel: String? = null,
    val sourceId: String? = null
)

internal fun Media.toTitleCard(): TitleCard {
    val mediaTitle = title.english?.takeIf { it.isNotBlank() } ?: title.userPreferred.ifBlank { title.romaji ?: title.native ?: "Untitled" }
    val displayFormat = format?.replace('_', ' ')
    val currentProg = userProgress?.progress
    val maxCount = when (type) {
        MediaType.MANGA -> chapters ?: volumes
        else -> episodes
    }
    val countString = when {
        currentProg != null && currentProg > 0 -> {
            val prefix = if (type == MediaType.MANGA) "Ch" else "Ep"
            if (maxCount != null && maxCount > 0) "$prefix $currentProg/$maxCount" else "$prefix $currentProg"
        }
        type == MediaType.MANGA -> chapters?.let { "$it ch" } ?: volumes?.let { "$it vol" }
        else -> episodes?.let { "$it eps" }
    }
    val infoParts = listOfNotNull(displayFormat, seasonYear?.toString(), countString)
    return TitleCard(
        title = mediaTitle,
        info = infoParts.joinToString(" · "),
        genres = genres.take(3).joinToString("  •  ").uppercase(),
        description = description.orEmpty().replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ").trim(),
        mark = mediaTitle.firstOrNull()?.uppercase() ?: "✦",
        colors = listOf(Color(0xFF172744), Color(0xFF405D91)),
        kind = if (type == MediaType.MANGA) MediaKind.Manga else MediaKind.Anime,
        coverUrl = coverImage.extraLarge ?: coverImage.large ?: coverImage.medium,
        bannerUrl = bannerImage,
        count = episodes ?: chapters,
        rating = averageScore ?: meanScore,
        // `Media.id` belongs to the supplying catalog and is not necessarily an AniList ID.
        // Provider IDs stay qualified because each tracker and extension has its own ID space.
        anilistId = anilistId,
        rawMedia = this
    )
}

internal fun TitleCard.toMedia(): Media {
    if (rawMedia != null) return rawMedia
    val isManga = kind == MediaKind.Manga
    return Media(
        id = anilistId?.toString() ?: title.lowercase().replace(" ", "_"),
        anilistId = anilistId,
        type = if (isManga) MediaType.MANGA else MediaType.ANIME,
        title = MediaTitle(userPreferred = title, english = title),
        coverImage = MediaCoverImage(extraLarge = coverUrl, large = coverUrl, medium = coverUrl),
        bannerImage = bannerUrl,
        episodes = if (!isManga) count else null,
        chapters = if (isManga) count else null,
        genres = genres.split("•").map { it.trim() },
        description = description,
        format = if (isManga) "MANGA" else "TV"
    )
}
