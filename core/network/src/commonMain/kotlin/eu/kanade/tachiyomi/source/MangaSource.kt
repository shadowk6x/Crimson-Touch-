package eu.kanade.tachiyomi.source

import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.model.SMangaUpdate

interface Source {
    val id: Long
    val name: String
    val lang: String get() = ""
    /**
     * BCP 47 source language used by current Mihon extensions. Older extensions
     * only expose [lang], so keep it as the compatibility fallback.
     */
    val language: String get() = lang
    val supportsLatest: Boolean get() = false

    fun getFilterList(): FilterList = FilterList()
    suspend fun getPopularManga(page: Int): MangasPage = throw UnsupportedOperationException()
    suspend fun getLatestUpdates(page: Int): MangasPage = throw UnsupportedOperationException()
    suspend fun getSearchManga(page: Int, query: String, filters: FilterList): MangasPage = throw UnsupportedOperationException()

    /**
     * Modern Mihon extensions fetch metadata and chapters through one combined
     * update call. Keeping the legacy methods below as the default path means
     * older HttpSource-based extensions continue to work unchanged.
     */
    suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate {
        val updatedManga = if (fetchDetails) getMangaDetails(manga) else manga
        val updatedChapters = if (fetchChapters) getChapterList(manga) else chapters
        return SMangaUpdate(updatedManga, updatedChapters)
    }

    @Deprecated("Use the combined update API instead", ReplaceWith("getMangaUpdate(manga, emptyList(), true, false).manga"))
    suspend fun getMangaDetails(manga: SManga): SManga = manga

    @Deprecated("Use the combined update API instead", ReplaceWith("getMangaUpdate(manga, emptyList(), false, true).chapters"))
    suspend fun getChapterList(manga: SManga): List<SChapter> = emptyList()

    suspend fun getPageList(chapter: SChapter): List<Page> = throw UnsupportedOperationException()
}

/** Marker retained for newer generated manga extensions. */
interface ConfigurableSource : Source

typealias MangaSource = Source

/** Platform bridge for HTTP-backed sources that resolve image URLs from page URLs. */
interface PageImageUrlResolver {
    suspend fun getImageUrl(page: Page): String
}

interface PageRequestHeadersProvider {
    fun pageRequestHeaders(): Map<String, String>
}
