package eu.kanade.tachiyomi.source.model

/** Result of the combined metadata and chapter update API used by Mihon sources. */
class SMangaUpdate(
    val manga: SManga,
    val chapters: List<SChapter>,
)
