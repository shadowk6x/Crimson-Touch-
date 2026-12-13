package eu.kanade.tachiyomi.animesource.online

import android.content.Context
import android.net.Uri
import eu.kanade.tachiyomi.animesource.AnimeCatalogueSource
import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import eu.kanade.tachiyomi.animesource.model.AnimesPage
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.animesource.model.SEpisode
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.ExtensionRuntimeContext
import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.awaitSuccess
import eu.kanade.tachiyomi.network.asObservableSuccess
import okhttp3.Headers
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.security.MessageDigest
import rx.Observable
import tachiyomi.core.common.util.lang.awaitSingle

/**
 * Compatibility base class used by current Aniyomi anime extensions.
 * The extension owns parsing; Crimson supplies the same request and client surface.
 */
abstract class AnimeHttpSource : AnimeCatalogueSource {
    abstract val baseUrl: String
    protected open val network: NetworkHelper by lazy { NetworkHelper(context) }
    protected open val context: Context
        get() = ExtensionRuntimeContext.context
            ?: error("Extension context was not attached")
    open val client: OkHttpClient get() = network.client
    // Keep the lazy delegated property used by current Aniyomi extensions.
    // Some generated sources access the delegate during class initialization.
    val headers: Headers by lazy { headersBuilder().build() }
    protected open fun headersBuilder(): Headers.Builder = Headers.Builder()
        .add("User-Agent", NetworkHelper.defaultUserAgentProvider())
    open val versionId: Int get() = 1

    override val id: Long by lazy { generateId(name, lang, versionId) }

    override val supportsLatest: Boolean get() = false
    @Suppress("DEPRECATION")
    override suspend fun getPopularAnime(page: Int): AnimesPage = fetchPopularAnime(page).awaitSingle()

    @Suppress("DEPRECATION")
    override suspend fun getSearchAnime(page: Int, query: String, filters: AnimeFilterList): AnimesPage =
        fetchSearchAnime(page, query, filters).awaitSingle()

    @Suppress("DEPRECATION")
    override suspend fun getLatestUpdates(page: Int): AnimesPage = fetchLatestUpdates(page).awaitSingle()

    @Suppress("DEPRECATION")
    override fun fetchPopularAnime(page: Int): Observable<AnimesPage> =
        client.newCall(popularAnimeRequest(page)).asObservableSuccess().map { response ->
            response.use(::popularAnimeParse)
        }

    @Suppress("DEPRECATION")
    override fun fetchSearchAnime(page: Int, query: String, filters: AnimeFilterList): Observable<AnimesPage> =
        client.newCall(searchAnimeRequest(page, query, filters)).asObservableSuccess().map { response ->
            response.use(::searchAnimeParse)
        }

    @Suppress("DEPRECATION")
    override fun fetchLatestUpdates(page: Int): Observable<AnimesPage> =
        client.newCall(latestUpdatesRequest(page)).asObservableSuccess().map { response ->
            response.use(::latestUpdatesParse)
        }

    override suspend fun getAnimeDetails(anime: SAnime): SAnime =
        client.newCall(animeDetailsRequest(anime)).awaitSuccess().use { response ->
            animeDetailsParse(response).apply { initialized = true }
        }

    override suspend fun getEpisodeList(anime: SAnime): List<SEpisode> =
        client.newCall(episodeListRequest(anime)).awaitSuccess().use(::episodeListParse)

    override suspend fun getSeasonList(anime: SAnime): List<SAnime> =
        client.newCall(seasonListRequest(anime)).awaitSuccess().use(::seasonListParse)

    /** Compatibility entry point for extensions built against the pre-suspend API. */
    @Deprecated("Use getVideoList(episode) instead")
    open fun fetchVideoList(episode: SEpisode): Observable<List<Video>> =
        client.newCall(videoListRequest(episode))
            .asObservableSuccess()
            .map { response -> response.use { videoListParse(it) } }

    override suspend fun getVideoList(episode: SEpisode): List<eu.kanade.tachiyomi.animesource.model.Video> {
        // Keep the pre-lib-16 extension hook in the dispatch path. Older
        // extensions override fetchVideoList(episode), while newer ones can
        // override this suspend method directly. Calling the hook here lets
        // both generations use the same source instance and network client.
        @Suppress("DEPRECATION")
        return fetchVideoList(episode).awaitSingle()
    }

    override suspend fun getHosterList(episode: SEpisode): List<Hoster> =
        client.newCall(hosterListRequest(episode)).awaitSuccess().use(::hosterListParse)

    override suspend fun getVideoList(hoster: Hoster): List<Video> =
        hoster.videoList ?: client.newCall(videoListRequest(hoster)).awaitSuccess().use { response ->
            videoListParse(response, hoster)
        }

    /** Newer extensions separate hoster discovery from video URL resolution. */
    override open suspend fun resolveVideo(video: Video): Video? = video

    /** Legacy extension hook. Newer extensions should override resolveVideo. */
    override open suspend fun getVideoUrl(video: Video): String =
        client.newCall(videoUrlRequest(video)).awaitSuccess().use(::videoUrlParse)

    protected open fun popularAnimeRequest(page: Int): Request = GET(baseUrl, headers)
    protected open fun popularAnimeParse(response: Response): AnimesPage = AnimesPage(emptyList(), false)
    protected open fun searchAnimeRequest(page: Int, query: String, filters: AnimeFilterList): Request = GET(baseUrl, headers)
    protected open fun searchAnimeParse(response: Response): AnimesPage = AnimesPage(emptyList(), false)
    protected open fun latestUpdatesRequest(page: Int): Request = GET(baseUrl, headers)
    protected open fun latestUpdatesParse(response: Response): AnimesPage = AnimesPage(emptyList(), false)
    protected open fun animeDetailsRequest(anime: SAnime): Request = GET(baseUrl + anime.url, headers)
    protected open fun animeDetailsParse(response: Response): SAnime = SAnime.create()
    protected open fun episodeListRequest(anime: SAnime): Request = GET(baseUrl + anime.url, headers)
    protected open fun episodeListParse(response: Response): List<SEpisode> = emptyList()
    protected open fun seasonListRequest(anime: SAnime): Request = GET(baseUrl + anime.url, headers)
    protected open fun seasonListParse(response: Response): List<SAnime> = emptyList()
    protected open fun videoListRequest(episode: SEpisode): Request = GET(baseUrl + episode.url, headers)
    protected open fun videoListParse(response: Response): List<eu.kanade.tachiyomi.animesource.model.Video> = emptyList()
    protected open fun hosterListRequest(episode: SEpisode): Request = GET(baseUrl + episode.url, headers)
    protected open fun hosterListParse(response: Response): List<Hoster> = emptyList()
    protected open fun videoListRequest(hoster: Hoster): Request = GET(hoster.hosterUrl, headers)
    protected open fun videoListParse(response: Response, hoster: Hoster): List<Video> = emptyList()
    protected open fun videoUrlRequest(video: Video): Request = GET(video.url, headers)
    protected open fun videoUrlParse(response: Response): String =
        throw UnsupportedOperationException("This source does not implement legacy video URL resolution.")

    /** ABI-compatible helper used by current Aniyomi anime extensions. */
    protected fun setUrlWithoutDomain(anime: SAnime, url: String) {
        anime.url = urlWithoutDomain(url)
    }

    /** ABI-compatible helper used by anime extensions when parsing episode links. */
    fun SEpisode.setUrlWithoutDomain(url: String) {
        this.url = urlWithoutDomain(url)
    }

    private fun urlWithoutDomain(url: String): String {
        val normalized = url.trim()
        return when {
            normalized.isBlank() -> normalized
            normalized.startsWith(baseUrl) -> normalized.removePrefix(baseUrl)
            normalized.startsWith("http://") || normalized.startsWith("https://") -> {
                Uri.parse(normalized).let { parsed ->
                    buildString {
                        append(parsed.path ?: "/")
                        parsed.query?.let { append("?").append(it) }
                        parsed.fragment?.let { append("#").append(it) }
                    }
                }
            }
            // Keep relative extension identifiers relative. Some sources store
            // opaque IDs such as "anime-slug/episode" rather than a path.
            else -> normalized
        }
    }

    protected fun generateId(name: String, lang: String, versionId: Int): Long {
        val bytes = MessageDigest.getInstance("MD5")
            .digest("${name.lowercase()}/$lang/$versionId".toByteArray())
        return (0..7).map { bytes[it].toLong() and 0xff shl 8 * (7 - it) }
            .reduce(Long::or) and Long.MAX_VALUE
    }
}
