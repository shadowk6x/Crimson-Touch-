package com.crimson.touch.media

import android.content.Context
import android.content.Intent
import com.crimson.touch.media.anime.CrimsonPlayerActivity
import com.crimson.touch.media.anime.Episode
import com.crimson.touch.media.manga.MangaChapter
import com.crimson.touch.media.manga.reader.CrimsonReaderActivity
import com.crimson.touch.media.parsers.MangaImage
import com.crimson.touch.media.parsers.Subtitle
import com.crimson.touch.media.parsers.Video
import com.crimson.touch.media.parsers.ExternalAudioTrack
import com.crimson.touch.core.model.ResolvedMediaSource
import com.crimson.touch.core.model.Episode as CoreEpisode
import com.crimson.touch.core.model.Chapter
import com.crimson.touch.core.model.MediaIdProvider
import com.crimson.touch.ui.model.TitleCard
import eu.kanade.tachiyomi.source.model.Page

internal object CrimsonMediaBridge {
    private var episodeSourceResolver: (suspend (String) -> List<ResolvedMediaSource>)? = null
    private var playerLaunchPending = false
    private var playerActivityActive = false

    @Synchronized
    private fun reservePlayerLaunch(): Boolean {
        if (playerLaunchPending || playerActivityActive) return false
        playerLaunchPending = true
        return true
    }

    @Synchronized
    fun onPlayerActivityCreated() {
        playerLaunchPending = false
        playerActivityActive = true
    }

    @Synchronized
    fun onPlayerActivityDestroyed() {
        playerLaunchPending = false
        playerActivityActive = false
    }

    fun setEpisodeSourceResolver(resolver: (suspend (String) -> List<ResolvedMediaSource>)?) {
        episodeSourceResolver = resolver
    }

    suspend fun resolveEpisodeSources(episodeId: String): List<ResolvedMediaSource> =
        episodeSourceResolver?.invoke(episodeId).orEmpty()

    fun launchPlayer(
        context: Context,
        titleCard: TitleCard,
        episodeNumber: String,
        resolvedSources: List<ResolvedMediaSource>,
        selectedSource: ResolvedMediaSource? = null,
        streamError: String? = null,
        episodeQueue: List<CoreEpisode> = emptyList(),
        sourceId: String? = titleCard.sourceId,
        sourceMediaId: String? = titleCard.rawMedia?.id
    ) {
        if (!reservePlayerLaunch()) return
        val videos = resolvedSources.map { res ->
            Video(
                quality = res.quality ?: "Auto",
                videoUrl = res.uri,
                headers = res.headers,
                subtitles = res.subtitles.map {
                    val pathExtension = runCatching {
                        android.net.Uri.parse(it.url).lastPathSegment?.substringAfterLast('.', "")?.lowercase().orEmpty()
                    }.getOrDefault("")
                    val knownFormats = setOf("vtt", "srt", "subrip", "ass", "ssa", "ttml", "dfxp")
                    val format = it.format.takeIf { value -> value.isNotBlank() }
                        ?: pathExtension.takeIf(knownFormats::contains).orEmpty()
                    Subtitle(it.url, it.language, format)
                },
                audioTracks = res.audioTracks.map { ExternalAudioTrack(it.url, it.language, it.label) },
                audioMode = res.audioMode,
                mimeType = res.mimeType
            )
        }
        val targetStream = selectedSource ?: resolvedSources.firstOrNull()
        val episode = Episode(
            number = episodeNumber,
            title = "Episode $episodeNumber",
            streamUrl = targetStream?.uri,
            headers = targetStream?.headers ?: emptyMap(),
            videos = videos,
            extensionEpisodeId = episodeQueue.firstOrNull { item ->
                (if (item.number % 1f == 0f) item.number.toInt().toString() else item.number.toString()) == episodeNumber
            }?.id
        )
        val queuedEpisodes = episodeQueue.map { item ->
            Episode(
                number = if (item.number % 1f == 0f) item.number.toInt().toString() else item.number.toString(),
                title = item.title,
                streamUrl = item.streamUrl,
                extensionEpisodeId = item.id
            )
        }.map { item -> if (item.number == episode.number) episode else item }
        val playerEpisodes = queuedEpisodes.ifEmpty { listOf(episode) }
        val media = Media(
            id = titleCard.rawMedia?.anilistId ?: titleCard.anilistId ?: 0L,
            title = titleCard.title,
            coverUrl = titleCard.coverUrl,
            episodes = playerEpisodes,
            selectedEpisode = episode,
            localLibraryId = stableLocalId(titleCard),
            malId = titleCard.rawMedia?.malId ?: titleCard.rawMedia?.externalIds?.firstOrNull { it.provider == MediaIdProvider.MYANIMELIST }?.value,
            extensionId = sourceId,
            extensionMediaId = sourceMediaId,
            isManga = titleCard.kind == com.crimson.touch.ui.model.MediaKind.Manga,
            isAdult = titleCard.rawMedia?.isAdult == true,
            isDoujin = titleCard.kind == com.crimson.touch.ui.model.MediaKind.Manga &&
                (titleCard.title.contains("doujin", ignoreCase = true) || titleCard.sourceId.orEmpty().contains("doujin", ignoreCase = true))
        )

        CrimsonPlayerActivity.initialized = true
        CrimsonPlayerActivity.media = media
        CrimsonPlayerActivity.offlineOnly = false
        CrimsonPlayerActivity.offlineCacheKey = null
        CrimsonPlayerActivity.videoUrl = targetStream?.uri
        CrimsonPlayerActivity.headers = targetStream?.headers ?: emptyMap()
        CrimsonPlayerActivity.streamError = streamError

        val intent = Intent(context, CrimsonPlayerActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (error: Exception) {
            onPlayerActivityDestroyed()
            throw error
        }
    }

    fun launchReader(
        context: Context,
        titleCard: TitleCard,
        chapterNumber: String,
        pages: List<Page>,
        headers: Map<String, String> = emptyMap(),
        chapters: List<Chapter> = emptyList(),
        loadChapter: (suspend (Chapter) -> List<Page>?)? = null,
        sourceId: String? = titleCard.sourceId,
        sourceMediaId: String? = titleCard.rawMedia?.id,
        sourceName: String? = titleCard.sourceLabel
    ) {
        // Page.index is the extension's canonical order. Some extensions resolve
        // image URLs asynchronously, so the returned list is not always ordered
        // even though every Page has the correct index.
        val mangaImages = pages.sortedBy { it.index }.mapNotNull { p ->
            // Aniyomi's Page.url identifies the page request, while imageUrl or
            // uri carries the actual image. Feeding Page.url to Coil can request
            // the chapter HTML and silently leave the reader blank.
            val imageUrl = p.imageUrl?.takeIf(String::isNotBlank)
                ?: p.uri?.toString()?.takeIf(String::isNotBlank)
                ?: p.url.takeIf(String::isNotBlank)
                ?: return@mapNotNull null
            MangaImage(
                url = imageUrl,
                headers = headers,
                pageNumber = p.number
            )
        }
        val chapter = MangaChapter(
            number = chapterNumber,
            title = "Chapter $chapterNumber",
            images = mangaImages
        )
        val media = Media(
            id = titleCard.rawMedia?.anilistId ?: titleCard.anilistId ?: 0L,
            title = titleCard.title,
            coverUrl = titleCard.coverUrl,
            chapters = listOf(chapter),
            selectedChapter = chapter,
            localLibraryId = stableLocalId(titleCard),
            malId = titleCard.rawMedia?.malId ?: titleCard.rawMedia?.externalIds?.firstOrNull { it.provider == MediaIdProvider.MYANIMELIST }?.value,
            extensionId = sourceId,
            extensionName = sourceName?.trim()?.takeIf(String::isNotBlank),
            extensionMediaId = sourceMediaId,
            isManga = true,
            isAdult = titleCard.rawMedia?.isAdult == true,
            isDoujin = titleCard.title.contains("doujin", ignoreCase = true) ||
                titleCard.sourceId.orEmpty().contains("doujin", ignoreCase = true)
        )

        CrimsonReaderActivity.initialized = true
        CrimsonReaderActivity.media = media
        CrimsonReaderActivity.pageList = mangaImages
        CrimsonReaderActivity.chapterList = chapters
        CrimsonReaderActivity.chapterLoader = loadChapter
        CrimsonReaderActivity.pageHeaders = headers

        val intent = Intent(context, CrimsonReaderActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun stableLocalId(card: TitleCard): String {
        val media = card.rawMedia
        return when {
            card.sourceId != null -> "extension:${card.sourceId}:${media?.id ?: card.title}"
            media?.anilistId != null -> "anilist:${media.anilistId}"
            media?.malId != null -> "mal:${media.malId}"
            else -> "catalog:${media?.id ?: card.title}"
        }
    }
}
