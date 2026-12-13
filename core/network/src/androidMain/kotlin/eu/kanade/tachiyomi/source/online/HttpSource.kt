package eu.kanade.tachiyomi.source.online

import android.net.Uri
import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.source.PageImageUrlResolver
import eu.kanade.tachiyomi.source.PageRequestHeadersProvider
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.network.GET
import okhttp3.OkHttpClient
import okhttp3.Headers
import okhttp3.Request
import okhttp3.Response
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.ExtensionRuntimeContext
import eu.kanade.tachiyomi.network.awaitSuccess
import eu.kanade.tachiyomi.network.asObservableSuccess
import java.security.MessageDigest
import rx.Observable
import tachiyomi.core.common.util.lang.awaitSingle

/** Minimal compatible base for installed Tachiyomi/Mihon manga extensions. */
abstract class HttpSource : CatalogueSource, PageImageUrlResolver, PageRequestHeadersProvider {
    abstract val baseUrl: String
    protected open val network: NetworkHelper
        get() = NetworkHelper(ExtensionRuntimeContext.context
            ?: error("Extension context was not attached"))
    open val client: OkHttpClient get() = network.client
    // This must remain a lazy delegated property for ABI compatibility with
    // current Mihon/Tachiyomi extensions.
    val headers: Headers by lazy { headersBuilder().build() }
    override fun pageRequestHeaders(): Map<String, String> = headers.toMultimap().mapValues { (_, values) -> values.joinToString(",") }
    protected open fun headersBuilder(): Headers.Builder = Headers.Builder()
        .add("User-Agent", "Crimson Touch")
    open val versionId: Int get() = 1

    override val id: Long by lazy { generateId(name, lang, versionId) }

    @Suppress("DEPRECATION")
    override suspend fun getPopularManga(page: Int): MangasPage = fetchPopularManga(page).awaitSingle()

    @Suppress("DEPRECATION")
    override suspend fun getLatestUpdates(page: Int): MangasPage = fetchLatestUpdates(page).awaitSingle()

    @Suppress("DEPRECATION")
    override suspend fun getSearchManga(page: Int, query: String, filters: FilterList): MangasPage =
        fetchSearchManga(page, query, filters).awaitSingle()

    @Suppress("DEPRECATION")
    override fun fetchPopularManga(page: Int): Observable<MangasPage> =
        client.newCall(popularMangaRequest(page)).asObservableSuccess().map { response ->
            response.use(::popularMangaParse)
        }

    @Suppress("DEPRECATION")
    override fun fetchSearchManga(page: Int, query: String, filters: FilterList): Observable<MangasPage> =
        client.newCall(searchMangaRequest(page, query, filters)).asObservableSuccess().map { response ->
            response.use(::searchMangaParse)
        }

    @Suppress("DEPRECATION")
    override fun fetchLatestUpdates(page: Int): Observable<MangasPage> =
        client.newCall(latestUpdatesRequest(page)).asObservableSuccess().map { response ->
            response.use(::latestUpdatesParse)
        }

    override suspend fun getMangaDetails(manga: SManga): SManga =
        client.newCall(mangaDetailsRequest(manga)).awaitSuccess().use { response ->
            mangaDetailsParse(response).apply { initialized = true }
        }

    override suspend fun getChapterList(manga: SManga): List<SChapter> =
        client.newCall(chapterListRequest(manga)).awaitSuccess().use(::chapterListParse)

    override suspend fun getPageList(chapter: SChapter): List<Page> =
        client.newCall(pageListRequest(chapter)).awaitSuccess().use(::pageListParse)

    /** Resolve the actual image URL when a chapter page points to an intermediate HTML page. */
    override suspend fun getImageUrl(page: Page): String =
        client.newCall(imageUrlRequest(page)).awaitSuccess().use(::imageUrlParse)

    protected open fun popularMangaRequest(page: Int): Request = GET(baseUrl, headers)
    protected open fun popularMangaParse(response: Response): MangasPage = MangasPage(emptyList(), false)
    protected open fun latestUpdatesRequest(page: Int): Request = GET(baseUrl, headers)
    protected open fun latestUpdatesParse(response: Response): MangasPage = MangasPage(emptyList(), false)
    protected open fun searchMangaRequest(page: Int, query: String, filters: FilterList): Request = GET(baseUrl, headers)
    protected open fun searchMangaParse(response: Response): MangasPage = MangasPage(emptyList(), false)
    protected open fun mangaDetailsRequest(manga: SManga): Request =
        GET(if (manga.url.startsWith("http://") || manga.url.startsWith("https://")) manga.url else baseUrl + manga.url, headers)
    protected open fun mangaDetailsParse(response: Response): SManga = SManga.create()
    protected open fun chapterListRequest(manga: SManga): Request =
        GET(if (manga.url.startsWith("http://") || manga.url.startsWith("https://")) manga.url else baseUrl + manga.url, headers)
    protected open fun chapterListParse(response: Response): List<SChapter> = emptyList()
    protected open fun pageListRequest(chapter: SChapter): Request =
        GET(if (chapter.url.startsWith("http://") || chapter.url.startsWith("https://")) chapter.url else baseUrl + chapter.url, headers)
    protected open fun pageListParse(response: Response): List<Page> = emptyList()
    protected open fun imageUrlRequest(page: Page): Request =
        GET(if (page.url.startsWith("http://") || page.url.startsWith("https://")) page.url else baseUrl + page.url, headers)
    protected open fun imageUrlParse(response: Response): String =
        throw UnsupportedOperationException("This source does not implement image URL resolution.")

    /** ABI-compatible helper used by current Mihon/Tachiyomi manga extensions. */
    protected fun setUrlWithoutDomain(manga: SManga, url: String) {
        val normalized = url.trim()
        manga.url = when {
            normalized.isBlank() -> normalized
            normalized.startsWith(baseUrl) -> normalized.removePrefix(baseUrl).ifBlank { "/" }
            normalized.startsWith("http://") || normalized.startsWith("https://") -> {
                Uri.parse(normalized).let { parsed ->
                    buildString {
                        append(parsed.path ?: "/")
                        parsed.query?.let { append("?").append(it) }
                        parsed.fragment?.let { append("#").append(it) }
                    }
                }
            }
            else -> if (normalized.startsWith("/")) normalized else "/$normalized"
        }
    }

    override fun toString(): String = "$name (${lang.uppercase()})"

    protected fun generateId(name: String, lang: String, versionId: Int): Long {
        val bytes = MessageDigest.getInstance("MD5")
            .digest("${name.lowercase()}/$lang/$versionId".toByteArray())
        return (0..7).map { bytes[it].toLong() and 0xff shl 8 * (7 - it) }
            .reduce(Long::or) and Long.MAX_VALUE
    }
}
