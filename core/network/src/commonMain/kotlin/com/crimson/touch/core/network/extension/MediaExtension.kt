package com.crimson.touch.core.network.extension

import com.crimson.touch.core.model.Episode
import com.crimson.touch.core.model.Extension
import com.crimson.touch.core.model.Media
import com.crimson.touch.core.model.ProviderMediaReference
import com.crimson.touch.core.model.ResolvedMediaSource
import com.crimson.touch.core.network.ProviderError
import com.crimson.touch.core.network.ProviderResult
import com.crimson.touch.core.network.anilist.AniListApi
import com.crimson.touch.core.network.anilist.AniListError
import com.crimson.touch.core.network.anilist.AniListResult
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ExtensionCapability {
    SEARCH_ANIME, ANIME_DETAILS, EPISODES,
    SEARCH_MANGA, MANGA_DETAILS, CHAPTERS,
    SOURCE_RESOLUTION, TORRENT_SEARCH, POPULAR_CATALOGUE, LATEST_CATALOGUE
}

enum class CatalogueListing { POPULAR, LATEST }

/** Runtime contract for providers compiled into the shared app. Platform APIs stay outside this interface. */
interface MediaExtension {
    val manifest: Extension
    val capabilities: Set<ExtensionCapability>

    suspend fun searchAnime(query: String): ProviderResult<List<Media>> = unsupported("anime search")
    suspend fun getAnimeDetails(id: String): ProviderResult<Media?> = unsupported("anime details")
    suspend fun getEpisodes(mediaId: String): ProviderResult<List<Episode>> = unsupported("episode listing")
    /** Optional source preference support for extensions that can switch SUB/DUB before loading episodes. */
    suspend fun selectableAudioModes(mediaId: String): Set<String> = emptySet()
    suspend fun preferredAudioMode(mediaId: String): String? = null
    suspend fun setAudioMode(mediaId: String, mode: String): Boolean = false
    suspend fun searchManga(query: String): ProviderResult<List<Media>> = unsupported("manga search")
    suspend fun getMangaDetails(id: String): ProviderResult<Media?> = unsupported("manga details")
    suspend fun getChapters(mediaId: String): ProviderResult<List<com.crimson.touch.core.model.Chapter>> = unsupported("chapter listing")
    suspend fun getPages(chapterId: String): ProviderResult<List<eu.kanade.tachiyomi.source.model.Page>> = unsupported("manga page resolution")
    suspend fun getPageHeaders(chapterId: String): Map<String, String> = emptyMap()
    suspend fun resolveSource(reference: ProviderMediaReference): ProviderResult<List<ResolvedMediaSource>> =
        unsupported("source resolution")
    suspend fun searchTorrents(query: String): ProviderResult<List<com.crimson.touch.core.model.Torrent>> =
        unsupported("torrent search")
    suspend fun browseCatalogue(listing: CatalogueListing, page: Int = 1): ProviderResult<List<Media>> =
        unsupported("catalogue browsing")

    private fun <T> unsupported(operation: String): ProviderResult<T> = ProviderResult.Failure(
        ProviderError.InvalidRequest(manifest.id, "This extension does not support $operation.")
    )
}

data class ExtensionSearchReport(
    val results: List<Media>,
    val failures: Map<String, ProviderError>
)

data class ExtensionTorrentSearchReport(
    val results: List<com.crimson.touch.core.model.Torrent>,
    val failures: Map<String, ProviderError>
)

/** In-memory registry. Installed extension discovery is intentionally not implied by registration. */
class ExtensionRegistry(extensions: Iterable<MediaExtension> = emptyList()) {
    private val providers = linkedMapOf<String, MediaExtension>()
    private val disabledProviderIds = mutableSetOf<String>()
    private val _revision = MutableStateFlow(0)
    val revision: StateFlow<Int> = _revision.asStateFlow()

    init { extensions.forEach(::registerInternal) }

    fun register(extension: MediaExtension) {
        registerInternal(extension)
        _revision.value++
    }

    private fun registerInternal(extension: MediaExtension) {
        require(extension.manifest.id.isNotBlank()) { "Extension ID must not be blank." }
        providers[extension.manifest.id] = extension
    }

    fun unregister(id: String): Boolean {
        val removed = providers.remove(id) != null
        disabledProviderIds.remove(id)
        if (removed) {
            _revision.value++
        }
        return removed
    }

    fun extensions(): List<Extension> = providers.values.map { it.manifest.copy(isInstalled = true) }
    fun enabledExtensions(): List<Extension> = providers.values
        .filterNot { it.manifest.id in disabledProviderIds }
        .map { it.manifest.copy(isInstalled = true) }
    fun isEnabled(id: String): Boolean = id !in disabledProviderIds && id in providers
    fun setEnabled(id: String, enabled: Boolean) {
        if (id !in providers) return
        val changed = if (enabled) disabledProviderIds.remove(id) else disabledProviderIds.add(id)
        if (changed) _revision.value++
    }
    fun capabilities(id: String): Set<ExtensionCapability> = providers[id]?.capabilities.orEmpty()
    fun extension(id: String): MediaExtension? = enabledProvider(id)

    private fun enabledProvider(id: String): MediaExtension? = providers[id]?.takeIf { id !in disabledProviderIds }

    suspend fun searchAnime(providerId: String, query: String): ProviderResult<List<Media>> =
        enabledProvider(providerId)?.searchAnime(query)
            ?: ProviderResult.Failure(ProviderError.InvalidRequest(providerId, "Provider is not installed."))

    suspend fun getEpisodes(providerId: String, mediaId: String): ProviderResult<List<Episode>> =
        enabledProvider(providerId)?.getEpisodes(mediaId)
            ?: ProviderResult.Failure(ProviderError.InvalidRequest(providerId, "Provider is not installed."))

    suspend fun searchManga(providerId: String, query: String): ProviderResult<List<Media>> =
        enabledProvider(providerId)?.searchManga(query)
            ?: ProviderResult.Failure(ProviderError.InvalidRequest(providerId, "Provider is not installed."))

    suspend fun browseCatalogue(providerId: String, listing: CatalogueListing, page: Int = 1): ProviderResult<List<Media>> =
        enabledProvider(providerId)?.browseCatalogue(listing, page)
            ?: ProviderResult.Failure(ProviderError.InvalidRequest(providerId, "Provider is not installed."))

    suspend fun getChapters(providerId: String, mediaId: String): ProviderResult<List<com.crimson.touch.core.model.Chapter>> =
        enabledProvider(providerId)?.getChapters(mediaId)
            ?: ProviderResult.Failure(ProviderError.InvalidRequest(providerId, "Provider is not installed."))

    suspend fun getPages(providerId: String, chapterId: String): ProviderResult<List<eu.kanade.tachiyomi.source.model.Page>> =
        enabledProvider(providerId)?.getPages(chapterId)
            ?: ProviderResult.Failure(ProviderError.InvalidRequest(providerId, "Provider is not installed."))

    suspend fun getPageHeaders(providerId: String, chapterId: String): Map<String, String> =
        enabledProvider(providerId)?.getPageHeaders(chapterId).orEmpty()

    suspend fun resolveSource(providerId: String, reference: ProviderMediaReference): ProviderResult<List<ResolvedMediaSource>> =
        enabledProvider(providerId)?.resolveSource(reference)
            ?: ProviderResult.Failure(ProviderError.InvalidRequest(providerId, "Provider is not installed."))

    suspend fun searchTorrents(providerId: String, query: String): ProviderResult<List<com.crimson.touch.core.model.Torrent>> =
        enabledProvider(providerId)?.searchTorrents(query)
            ?: ProviderResult.Failure(ProviderError.InvalidRequest(providerId, "Provider is not installed."))

    suspend fun searchManga(query: String): ExtensionSearchReport {
        if (query.isBlank()) return ExtensionSearchReport(emptyList(), emptyMap())
        val eligible = providers.values.filter { it.manifest.id !in disabledProviderIds && ExtensionCapability.SEARCH_MANGA in it.capabilities }
        val responses = coroutineScope {
            eligible.map { extension -> async { extension.manifest.id to extension.searchManga(query) } }.awaitAll()
        }
        val failures = linkedMapOf<String, ProviderError>()
        val results = mutableListOf<Media>()
        val seen = mutableSetOf<Set<com.crimson.touch.core.model.ExternalMediaId>>()
        for ((id, response) in responses) when (response) {
            is ProviderResult.Failure -> failures[id] = response.error
            is ProviderResult.Success -> response.value.forEach { media ->
                val key = media.externalIds
                if (key.isEmpty() || seen.add(key)) results += media
            }
        }
        return ExtensionSearchReport(results, failures)
    }

    suspend fun searchAnime(query: String): ExtensionSearchReport {
        if (query.isBlank()) return ExtensionSearchReport(emptyList(), emptyMap())
        val eligible = providers.values.filter { it.manifest.id !in disabledProviderIds && ExtensionCapability.SEARCH_ANIME in it.capabilities }
        val responses = coroutineScope {
            eligible.map { extension -> async { extension.manifest.id to extension.searchAnime(query) } }.awaitAll()
        }
        val failures = linkedMapOf<String, ProviderError>()
        val results = mutableListOf<Media>()
        val seen = mutableSetOf<Set<com.crimson.touch.core.model.ExternalMediaId>>()
        for ((id, response) in responses) when (response) {
            is ProviderResult.Failure -> failures[id] = response.error
            is ProviderResult.Success -> response.value.forEach { media ->
                // Deduplicate only on namespaced provider IDs; never equate raw numeric IDs.
                val key = media.externalIds
                if (key.isEmpty() || seen.add(key)) results += media
            }
        }
        return ExtensionSearchReport(results, failures)
    }

    suspend fun searchTorrents(query: String): ExtensionTorrentSearchReport {
        if (query.isBlank()) return ExtensionTorrentSearchReport(emptyList(), emptyMap())
        val eligible = providers.values.filter { it.manifest.id !in disabledProviderIds && ExtensionCapability.TORRENT_SEARCH in it.capabilities }
        val responses = coroutineScope {
            eligible.map { extension -> async { extension.manifest.id to extension.searchTorrents(query) } }.awaitAll()
        }
        val failures = linkedMapOf<String, ProviderError>()
        val results = mutableListOf<com.crimson.touch.core.model.Torrent>()
        for ((id, response) in responses) when (response) {
            is ProviderResult.Failure -> failures[id] = response.error
            is ProviderResult.Success -> results += response.value
        }
        return ExtensionTorrentSearchReport(results, failures)
    }
}

/** Default shared registry currently exposes the real AniList metadata provider. */
fun createDefaultExtensionRegistry(anilistApi: AniListApi): ExtensionRegistry =
    ExtensionRegistry(listOf(AniListMediaExtension(anilistApi)))

/** Real catalog extension backed by the existing AniList client. It supplies metadata, not streams. */
class AniListMediaExtension(private val api: AniListApi) : MediaExtension {
    override val manifest = Extension(
        id = "anilist.catalog", name = "AniList", version = "1", type = com.crimson.touch.core.model.ExtensionType.ANIME,
        description = "Search anime metadata and relations from AniList."
    )
    override val capabilities = setOf(ExtensionCapability.SEARCH_ANIME, ExtensionCapability.ANIME_DETAILS)

    override suspend fun searchAnime(query: String): ProviderResult<List<Media>> = when (val result = api.searchAnimeResult(query)) {
        is AniListResult.Success -> ProviderResult.Success(result.value)
        is AniListResult.Failure -> ProviderResult.Failure(result.error.toProviderError())
    }

    override suspend fun getAnimeDetails(id: String): ProviderResult<Media?> = id.toLongOrNull()?.let { numericId -> when (val result = api.getMediaDetailsResult(numericId)) {
        is AniListResult.Success -> ProviderResult.Success(result.value)
        is AniListResult.Failure -> ProviderResult.Failure(result.error.toProviderError())
    } } ?: ProviderResult.Failure(ProviderError.InvalidRequest(manifest.id, "AniList media ID must be numeric."))
}

private fun AniListError.toProviderError(): ProviderError = when (this) {
    AniListError.AuthenticationRequired -> ProviderError.ApiError("AniList", 401)
    is AniListError.ApiError -> ProviderError.ApiError("AniList", httpStatus ?: 0, messages.firstOrNull())
    AniListError.NetworkFailure -> ProviderError.NetworkFailure("AniList")
    AniListError.Timeout -> ProviderError.Timeout("AniList")
    is AniListError.MalformedResponse -> ProviderError.MalformedResponse("AniList", detail)
    is AniListError.InvalidRequest -> ProviderError.InvalidRequest("AniList", detail)
}
