package com.crimson.touch.core.repository

import com.crimson.touch.core.model.Chapter
import com.crimson.touch.core.model.Episode
import com.crimson.touch.core.model.Extension
import com.crimson.touch.core.model.ExtensionType
import com.crimson.touch.core.model.Media
import com.crimson.touch.core.model.MediaCoverImage
import com.crimson.touch.core.model.MediaTitle
import com.crimson.touch.core.model.MediaType
import com.crimson.touch.core.model.ProviderMediaReference
import com.crimson.touch.core.model.ResolvedMediaSource
import com.crimson.touch.core.network.ProviderError
import com.crimson.touch.core.network.ProviderResult
import com.crimson.touch.core.network.extension.ExtensionCapability
import com.crimson.touch.core.network.extension.CatalogueListing
import com.crimson.touch.core.network.extension.MediaExtension
import eu.kanade.tachiyomi.animesource.AnimeCatalogueSource
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.animesource.model.copyFrom
import eu.kanade.tachiyomi.animesource.model.SEpisode
import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.PageImageUrlResolver
import eu.kanade.tachiyomi.source.PageRequestHeadersProvider
import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withContext
import tachiyomi.core.common.util.lang.awaitSingle
import java.lang.reflect.Modifier
import java.util.concurrent.ConcurrentHashMap

private data class AudioPreferenceOption(val key: String, val modesByValue: Map<String, String>)
private const val EXTENSION_SEARCH_TIMEOUT_MS = 25_000L

private fun inferVideoMimeType(url: String, label: String): String? {
    val decoded = runCatching { java.net.URLDecoder.decode(url, "UTF-8") }
        .getOrDefault(url)
        .lowercase()
    val hints = "$decoded ${label.lowercase()}"
    return when {
        "m3u8" in hints || "hls" in label.lowercase() -> "application/x-mpegURL"
        ".mpd" in hints || "/mpd" in hints || "dash" in label.lowercase() -> "application/dash+xml"
        else -> null
    }
}

private suspend fun <T> sourceCallOrDefault(default: T, operation: String = "compatibility call", block: suspend () -> T): T = try {
    block()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (error: Throwable) {
    println("CrimsonExtension: $operation failed: ${error.describeForLog()}")
    default
}

class AniyomiAnimeMediaExtension(
    private val source: AnimeSource,
    version: String = "1.0.0",
    iconUrl: String? = null
) : MediaExtension {

    private data class EpisodeContext(val anime: SAnime, val episode: SEpisode)
    private val episodeContexts = ConcurrentHashMap<String, EpisodeContext>()
    private val animeContexts = ConcurrentHashMap<String, SAnime>()
    private val sourceCallMutex = Mutex()

    override val manifest = Extension(
        id = "aniyomi.${source.id}",
        name = source.name,
        version = version,
        lang = source.lang,
        type = ExtensionType.ANIME,
        iconUrl = iconUrl,
        repoUrl = "https://raw.githubusercontent.com/aniyomiorg/aniyomi-extensions/repo/",
        isInstalled = true
    )

    override val capabilities = setOf(
        ExtensionCapability.SEARCH_ANIME,
        ExtensionCapability.ANIME_DETAILS,
        ExtensionCapability.EPISODES,
        ExtensionCapability.SOURCE_RESOLUTION,
        ExtensionCapability.POPULAR_CATALOGUE,
        ExtensionCapability.LATEST_CATALOGUE
    )

    override suspend fun browseCatalogue(listing: CatalogueListing, page: Int): ProviderResult<List<Media>> = withContext(Dispatchers.IO) {
        if (page < 1) return@withContext ProviderResult.Failure(ProviderError.InvalidRequest(manifest.id, "Page must be positive."))
        val catalogueSource = source as? AnimeCatalogueSource
            ?: return@withContext ProviderResult.Failure(ProviderError.InvalidRequest(manifest.id, "Source does not support catalogue browsing."))
        if (listing == CatalogueListing.LATEST && !catalogueSource.supportsLatest) {
            return@withContext ProviderResult.Success(emptyList())
        }
        try {
            val result = sourceCallMutex.withLock {
                when (listing) {
                    CatalogueListing.POPULAR -> catalogueSource.getPopularAnime(page)
                    CatalogueListing.LATEST -> catalogueSource.getLatestUpdates(page)
                }
            }
            ProviderResult.Success(result.animes.map { it.toMedia() })
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            println("CrimsonExtension: catalogue load failed for ${source.name}: ${error.describeForLog()}")
            ProviderResult.Failure(ProviderError.NetworkFailure(manifest.id))
        }
    }

    override suspend fun searchAnime(query: String): ProviderResult<List<Media>> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext ProviderResult.Success(emptyList())
        val catalogueSource = source as? AnimeCatalogueSource
            ?: return@withContext ProviderResult.Failure(ProviderError.InvalidRequest(manifest.id, "Source does not support search."))
        try {
            val page = withTimeout(EXTENSION_SEARCH_TIMEOUT_MS) {
                sourceCallMutex.withLock {
                    val filters = catalogueSource.getFilterList()
                    try {
                        catalogueSource.getSearchAnime(1, query, filters)
                    } catch (error: UnsupportedOperationException) {
                        println("CrimsonExtension: using legacy anime search for ${source.name}")
                        catalogueSource.fetchSearchAnime(1, query, filters).awaitSingle()
                    } catch (error: NoSuchMethodError) {
                        println("CrimsonExtension: using legacy anime search for ${source.name}")
                        catalogueSource.fetchSearchAnime(1, query, filters).awaitSingle()
                    }
                }
            }
            val results = page.animes.map { sAnime -> sAnime.toMedia() }
            println("CrimsonExtension: anime search for ${source.name} returned ${results.size} result(s)")
            ProviderResult.Success(results)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            println("CrimsonExtension: anime search failed for ${source.name}: ${error.describeForLog()}")
            ProviderResult.Failure(ProviderError.NetworkFailure(manifest.id))
        }
    }

    override suspend fun getAnimeDetails(id: String): ProviderResult<Media?> = withContext(Dispatchers.IO) {
        if (id.isBlank()) return@withContext ProviderResult.Failure(ProviderError.InvalidRequest(manifest.id, "Media ID must not be blank."))
        try {
            val anime = animeFor(id)
            val details = source.getAnimeDetails(anime)
            if (details !== anime) anime.copyFrom(details)
            anime.url = id
            rememberAnime(anime)
            ProviderResult.Success(anime.toMedia())
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            println("CrimsonExtension: anime details failed for ${source.name}: ${error.describeForLog()}")
            ProviderResult.Failure(ProviderError.NetworkFailure(manifest.id))
        }
    }

    override suspend fun getEpisodes(mediaId: String): ProviderResult<List<Episode>> = withContext(Dispatchers.IO) {
        if (mediaId.isBlank()) return@withContext ProviderResult.Failure(ProviderError.InvalidRequest(manifest.id, "Media ID must not be blank."))
        try {
            println("CrimsonEpisodes: requesting ${source.name} for $mediaId")
            // Keep the source's search result model: extensions may need its
            // title, fetch type, or other metadata when loading episodes.
            val episodeAnime = animeFor(mediaId)
            episodeAnime.url = mediaId
            // Extensions are built against more than one Aniyomi API generation.
            // Resolve details first, then use the compatibility update call; older
            // extensions can still fall back to getEpisodeList below.
            val detailedAnime = sourceCallOrDefault(episodeAnime) { source.getAnimeDetails(episodeAnime) }
            if (detailedAnime !== episodeAnime) episodeAnime.copyFrom(detailedAnime)
            // A few released extensions return a display-only SAnime from their
            // details parser and drop the provider URL. Episode requests must use
            // the exact ID returned by search, so keep that canonical identifier.
            episodeAnime.url = mediaId
            rememberAnime(episodeAnime)
            val seasons = sourceCallOrDefault(emptyList()) { source.getSeasonList(episodeAnime) }
            val episodeList = if (seasons.isNotEmpty()) {
                seasons.flatMap { season ->
                    val seasonAnime = sourceCallOrDefault(season) { source.getAnimeDetails(season) }
                    val canonicalSeason = seasonAnime.withCanonicalUrl(season.url)
                    getEpisodeListCompat(canonicalSeason).onEach { episode ->
                        episodeContexts[episodeKey(mediaId, episode.url)] = EpisodeContext(canonicalSeason, episode)
                    }
                }.ifEmpty {
                    getEpisodeListCompat(episodeAnime).onEach { episode ->
                        episodeContexts[episodeKey(mediaId, episode.url)] = EpisodeContext(episodeAnime, episode)
                    }
                }
            } else {
                getEpisodeListCompat(episodeAnime).onEach { episode ->
                    episodeContexts[episodeKey(mediaId, episode.url)] = EpisodeContext(episodeAnime, episode)
                }
            }
            val episodes = episodeList.mapNotNull { sEpisode ->
                val number = sEpisode.episode_number
                if (number < 0f && sEpisode.url.isBlank()) return@mapNotNull null
                val episodeNumber = if (number >= 0f) number else 1f
                Episode(
                    id = sEpisode.url.ifBlank { "${mediaId}#${episodeNumber}" },
                    number = episodeNumber,
                    title = sEpisode.name.ifBlank { "Episode $episodeNumber" },
                    thumbnail = sEpisode.preview_url,
                    description = sEpisode.summary,
                    airDate = if (sEpisode.date_upload > 0) sEpisode.date_upload.toString() else null
                )
            }
            println("CrimsonEpisodes: ${source.name} returned ${episodes.size} episode(s)")
            ProviderResult.Success(episodes)
        } catch (cancelled: CancellationException) {
            throw cancelled
                } catch (error: Throwable) {
            println("CrimsonExtension: episode load failed for ${source.name}: ${error.describeForLog()}")
            ProviderResult.Failure(ProviderError.NetworkFailure(manifest.id))
        }
    }

    override suspend fun selectableAudioModes(mediaId: String): Set<String> = withContext(Dispatchers.IO) {
        val options = audioPreferenceOptions()
        val storedValues = sourceAudioPreferences()?.let(::readPreferenceStrings).orEmpty()
        val modes = buildSet {
            options.forEach { option ->
                addAll(option.modesByValue.values)
                storedValues[option.key]?.let(option.modesByValue::get)?.let(::add)
            }
        }
        println("CrimsonExtension: ${source.name} exposes audio modes ${modes.sorted().joinToString().ifBlank { "none" }}")
        modes
    }

    override suspend fun preferredAudioMode(mediaId: String): String? = withContext(Dispatchers.IO) {
        val values = sourceAudioPreferences()?.let(::readPreferenceStrings).orEmpty()
        audioPreferenceOptions().firstNotNullOfOrNull { option ->
            val selected = values[option.key] ?: return@firstNotNullOfOrNull null
            option.modesByValue[selected]
        }
    }

    override suspend fun setAudioMode(mediaId: String, mode: String): Boolean = withContext(Dispatchers.IO) {
        val target = mode.uppercase().takeIf { it == "SUB" || it == "DUB" } ?: return@withContext false
        val options = audioPreferenceOptions()
        val updates = options.mapNotNull { option ->
            option.modesByValue.entries.firstOrNull { it.value == target }?.key?.let { option.key to it }
        }
        if (updates.isEmpty()) return@withContext false
        val preferences = sourceAudioPreferences() ?: return@withContext false
        val editor = runCatching { preferences.javaClass.methods.first { it.name == "edit" && it.parameterCount == 0 }.invoke(preferences) }.getOrNull()
            ?: return@withContext false
        val putString = editor.javaClass.methods.firstOrNull { it.name == "putString" && it.parameterCount == 2 }
            ?: return@withContext false
        var changed = false
        updates.forEach { (key, selectedValue) ->
            if (runCatching { putString.invoke(editor, key, selectedValue) }.isSuccess) changed = true
        }
        if (changed) runCatching { editor.javaClass.methods.first { it.name == "apply" && it.parameterCount == 0 }.invoke(editor) }
        changed
    }

    /** Read single-choice audio preferences without mistaking multi-select filters for mode settings. */
    private fun audioPreferenceOptions(): List<AudioPreferenceOption> {
        return runCatching<List<AudioPreferenceOption>> {
            val contextClass = Class.forName("android.content.Context")
            val runtimeClass = Class.forName("eu.kanade.tachiyomi.network.ExtensionRuntimeContext")
            val runtime = runtimeClass.getField("INSTANCE").get(null)
            val context = runtimeClass.getMethod("getContext").invoke(runtime) ?: return@runCatching emptyList()
            val managerClass = Class.forName("androidx.preference.PreferenceManager")
            val probeManager = managerClass.getConstructor(contextClass).newInstance(context)
            val probeName = "crimson_extension_probe_${source.id}"
            managerClass.getMethod("setSharedPreferencesName", String::class.java)
                .invoke(probeManager, probeName)
            val screen = managerClass.getMethod("createPreferenceScreen", contextClass).invoke(probeManager, context)
                ?: error("Could not create the extension preference screen")
            val setup = source.javaClass.methods.firstOrNull {
                it.name == "setupPreferenceScreen" && it.parameterCount == 1
            } ?: return@runCatching emptyList()
            // Discover declared preference types against an empty, isolated store.
            // Some extensions read StringSets while building controls, and an old
            // Crimson audio toggle may have persisted a String under that key.
            setup.invoke(source, screen)

            val listPreferenceClass = Class.forName("androidx.preference.ListPreference")
            val multiSelectPreferenceClass = Class.forName("androidx.preference.MultiSelectListPreference")
            val actualManager = managerClass.getConstructor(contextClass).newInstance(context)
            val preferenceName = source.javaClass.methods.firstOrNull {
                it.name == "getPreferenceKey" && it.parameterCount == 0
            }?.let { runCatching { it.invoke(source)?.toString() }.getOrNull() }
                ?.takeIf(String::isNotBlank) ?: "source_${source.id}"
            managerClass.getMethod("setSharedPreferencesName", String::class.java)
                .invoke(actualManager, preferenceName)
            val preferences = sourceAudioPreferences()
                ?: managerClass.getMethod("getSharedPreferences").invoke(actualManager)
            val getAll = preferences.javaClass.methods.first { it.name == "getAll" && it.parameterCount == 0 }
            val storedValues = getAll.invoke(preferences) as? Map<*, *> ?: emptyMap<Any, Any>()
            val probePreferences = managerClass.getMethod("getSharedPreferences").invoke(probeManager)
            val invalidTypedKeys = linkedSetOf<String>()

            val options = buildList<AudioPreferenceOption> {
                fun visit(preference: Any) {
                    val key = preference.javaClass.methods.firstOrNull {
                        it.name == "getKey" && it.parameterCount == 0
                    }?.invoke(preference) as? String
                    val entries = preference.javaClass.methods.firstOrNull {
                        it.name == "getEntries" && it.parameterCount == 0
                    }?.invoke(preference) as? Array<*>
                    val entryValues = preference.javaClass.methods.firstOrNull {
                        it.name == "getEntryValues" && it.parameterCount == 0
                    }?.invoke(preference) as? Array<*>
                    val isMultiSelect = multiSelectPreferenceClass.isInstance(preference)
                    val isSingleChoice = !isMultiSelect && listPreferenceClass.isInstance(preference)
                    val storedValue = key?.let(storedValues::get)
                    if (isMultiSelect && storedValue is String || isSingleChoice && storedValue != null && storedValue !is String) {
                        // A previous audio-mode toggle could write a String into a
                        // MultiSelectListPreference. Remove only the invalid value;
                        // AndroidX then uses the extension's own default Set.
                        invalidTypedKeys += key.orEmpty()
                    }
                    if (isSingleChoice && !key.isNullOrBlank() && entries != null && entryValues != null && entries.size == entryValues.size) {
                        val modes = entries.indices.mapNotNull { index ->
                            val value = entryValues[index]?.toString()?.takeIf(String::isNotBlank) ?: return@mapNotNull null
                            val label = entries[index]?.toString().orEmpty()
                            val resolvedMode = classifyAudioPreference(key, label, value) ?: return@mapNotNull null
                            value to resolvedMode
                        }.toMap()
                        if (modes.values.containsAll(setOf("SUB", "DUB"))) {
                            add(AudioPreferenceOption(key, modes))
                        }
                    }

                    val count = preference.javaClass.methods.firstOrNull {
                        it.name == "getPreferenceCount" && it.parameterCount == 0
                    }?.let { runCatching { (it.invoke(preference) as Number).toInt() }.getOrNull() } ?: return
                    val child = preference.javaClass.methods.firstOrNull {
                        it.name == "getPreference" && it.parameterCount == 1 &&
                            it.parameterTypes[0] == Int::class.javaPrimitiveType
                    } ?: return
                    repeat(count) { index -> runCatching { child.invoke(preference, index) }.getOrNull()?.let(::visit) }
                }
                visit(screen)
            }
            if (invalidTypedKeys.isNotEmpty()) {
                val editor = preferences.javaClass.methods.first { it.name == "edit" && it.parameterCount == 0 }.invoke(preferences)
                val remove = editor.javaClass.methods.first { it.name == "remove" && it.parameterCount == 1 }
                invalidTypedKeys.forEach { key -> remove.invoke(editor, key) }
                editor.javaClass.methods.first { it.name == "apply" && it.parameterCount == 0 }.invoke(editor)
                println("CrimsonExtension: reset ${invalidTypedKeys.size} extension preference value(s) with incompatible types for ${source.name}")
            }
            val probeEditor = probePreferences.javaClass.methods.first { it.name == "edit" && it.parameterCount == 0 }
                .invoke(probePreferences)
            probeEditor.javaClass.methods.first { it.name == "clear" && it.parameterCount == 0 }.invoke(probeEditor)
            probeEditor.javaClass.methods.first { it.name == "apply" && it.parameterCount == 0 }.invoke(probeEditor)
            options
        }.onFailure { error ->
            println("CrimsonExtension: audio preference discovery failed for ${source.name}: ${error.describeForLog()}")
        }.getOrDefault(emptyList())
    }

    private fun classifyAudioPreference(key: String, label: String, value: String): String? {
        val normalizedKey = key.lowercase()
        val normalized = "$label $value".lowercase()
        val explicitDub = Regex("\\b(dub|dubbed|english\\s*dub)\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized)
        val explicitSub = Regex("\\b(sub|subbed|soft\\s*sub|hard\\s*sub|japanese|jpn)\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized)
        return when {
            explicitDub -> "DUB"
            explicitSub -> "SUB"
            value.equals("eng", ignoreCase = true) && Regex("(audio|lang|sub|dub|type|translation|prefer)", RegexOption.IGNORE_CASE).containsMatchIn(normalizedKey) -> "DUB"
            else -> null
        }
    }

    private fun sourceAudioPreferences(): Any? {
        val getter = source.javaClass.methods.firstOrNull { it.name == "getSourcePreferences" && it.parameterCount == 0 }
        runCatching { getter?.invoke(source) }.getOrNull()?.let { return it }

        // Older source APIs expose a preference key instead of a preferences getter.
        // Keep this optional path reflective so common code stays platform-neutral.
        return runCatching {
            val runtimeClass = Class.forName("eu.kanade.tachiyomi.network.ExtensionRuntimeContext")
            val runtime = runtimeClass.getField("INSTANCE").get(null)
            val context = runtimeClass.getMethod("getContext").invoke(runtime) ?: return@runCatching null
            val key = source.javaClass.methods.firstOrNull { it.name == "getPreferenceKey" && it.parameterCount == 0 }
                ?.invoke(source)?.toString()?.takeIf(String::isNotBlank)
                ?: "source_${source.id}"
            context.javaClass.methods.first { it.name == "getSharedPreferences" && it.parameterCount == 2 }
                .invoke(context, key, 0)
        }.getOrNull()
    }

    private fun readPreferenceStrings(preferences: Any): Map<String, String?> {
        val all = runCatching {
            preferences.javaClass.methods.first { it.name == "getAll" && it.parameterCount == 0 }.invoke(preferences) as? Map<*, *>
        }.getOrNull().orEmpty()
        return all.mapNotNull { (key, value) ->
            (key as? String)?.let { it to (value as? String) }
        }.toMap()
    }

    override suspend fun resolveSource(reference: ProviderMediaReference): ProviderResult<List<ResolvedMediaSource>> = withContext(Dispatchers.IO) {
        val itemId = reference.itemId
        if (reference.providerId != manifest.id || itemId.isNullOrBlank()) {
            return@withContext ProviderResult.Failure(ProviderError.InvalidRequest(manifest.id, "A matching provider and item ID are required."))
        }
        try {
            // Resolve the original episode object again. Several extensions need
            // episode_number/name/metadata in addition to url; recreating only a
            // url-shaped placeholder can make their video endpoint return null.
            val cachedContext = episodeContexts[episodeKey(reference.mediaId, itemId)]
            val resolvedEpisode = cachedContext?.episode ?: sourceCallOrDefault<SEpisode?>(null) {
                val animePlaceholder = cachedContext?.anime ?: SAnime.create().apply { url = reference.mediaId }
                val detailedAnime = sourceCallOrDefault(animePlaceholder) { source.getAnimeDetails(animePlaceholder) }
                val canonicalAnime = detailedAnime.takeIf { it.url.isNotBlank() }?.also {
                    it.url = animePlaceholder.url
                } ?: animePlaceholder
                getEpisodeListCompat(canonicalAnime).firstOrNull { it.url == itemId }
            }
            val episode = resolvedEpisode ?: SEpisode.create().apply { url = itemId }
            // Normalize any stale extension preference types before a newer
            // hoster API reads them (Anikoto stores multi-select filters as Sets).
            audioPreferenceOptions()
            // Newer extensions expose hosters first, while older ones return
            // videos directly from the episode. Support both contracts.
            val hosters = sourceCallOrDefault(emptyList(), "${source.name} hoster discovery") { source.getHosterList(episode) }
            // A lazy hoster is deferred by the source until the app asks for
            // that hoster's videos. This happens after the user opens the
            // episode. Follow Aniyomi's preferred-host behavior: resolve all
            // eager hosters, or the first lazy hoster if every hoster is lazy.
            val eagerHosters = hosters.filterNot { it.lazy }
            val hostersToResolve = if (eagerHosters.isNotEmpty()) eagerHosters else hosters.take(1)
            val hosterVideos = hostersToResolve.flatMap { hoster ->
                val listed = hoster.videoList.orEmpty().ifEmpty {
                    sourceCallOrDefault(emptyList(), "${source.name} hoster video lookup") { source.getVideoList(hoster) }
                }
                listed.map { video -> video to hoster.hosterName }
            }

            suspend fun toResolvedSources(
                discoveredVideos: List<Pair<eu.kanade.tachiyomi.animesource.model.Video, String>>
            ): List<ResolvedMediaSource> {
                // Both extension generations can return videos that still need
                // a URL resolution step. Older sources resolve from Video.url;
                // newer sources resolve the Video object through resolveVideo().
                val videos = discoveredVideos.map { (video, hosterName) ->
                    val modernResolved = if (video.initialized && video.videoUrl.isNotBlank() && video.videoUrl != "null") {
                        video
                    } else {
                        sourceCallOrDefault<eu.kanade.tachiyomi.animesource.model.Video?>(null, "${source.name} video resolution") {
                            source.resolveVideo(video)
                        }
                    }
                    val resolved = modernResolved?.takeIf {
                        it.videoUrl.isNotBlank() && it.videoUrl != "null"
                    } ?: video
                    val needsLegacyResolution = video.videoUrl.isBlank() || video.videoUrl == "null"
                    val legacyUrl = if (needsLegacyResolution) {
                        sourceCallOrDefault("", "${source.name} legacy video URL resolution") { source.getVideoUrl(video).orEmpty() }
                    } else ""
                    val playable = if (legacyUrl.isNotBlank() && legacyUrl != "null") {
                        video.copy(videoUrl = legacyUrl, initialized = true)
                    } else {
                        resolved
                    }
                    playable to hosterName
                }
                return videos.mapNotNull { (video, hosterName) ->
                    val uri = video.videoUrl.takeIf { it.isNotBlank() && it != "null" }
                        ?: video.url.takeIf { it.isNotBlank() && it != "null" }
                        ?: return@mapNotNull null
                    ResolvedMediaSource(
                        // Preserve legacy page URLs when an older source expects
                        // the host extractor/player to resolve the embed itself.
                        uri = uri,
                        mimeType = inferVideoMimeType(uri, video.videoTitle),
                        quality = video.quality.ifBlank { "Auto" },
                        headers = video.headers?.toMultimap()?.mapValues { (_, values) -> values.joinToString(",") } ?: emptyMap(),
                        subtitles = video.subtitleTracks.map { track ->
                            com.crimson.touch.core.model.ResolvedSubtitle(track.url, track.lang)
                        },
                        audioMode = detectAudioMode(video.videoTitle)
                            ?: detectAudioMode(hosterName),
                        audioTracks = video.audioTracks.map { track ->
                            com.crimson.touch.core.model.ResolvedAudioTrack(track.url, track.lang)
                        }
                    ).takeIf { it.uri.isNotBlank() && it.uri != "null" }
                }
            }

            val hosterSources = toResolvedSources(hosterVideos)
            // Older extensions may expose a hoster endpoint but still implement
            // their real stream extraction through getVideoList(episode).
            // Also use this path when hoster resolution returned no playable URL.
            val sources = if (hosterSources.isNotEmpty()) {
                hosterSources
            } else {
                val legacyRouteAvailable = source.supportsLegacyEpisodeVideoRoute()
                if (hosters.isNotEmpty() || !legacyRouteAvailable) {
                    println("CrimsonExtension: ${source.name} hoster route returned no playable videos")
                }
                if (legacyRouteAvailable) {
                    println("CrimsonExtension: ${source.name} trying legacy episode video route")
                    val episodeVideos = sourceCallOrDefault(emptyList(), "${source.name} legacy episode video lookup") {
                        source.getVideoList(episode)
                    }
                    toResolvedSources(episodeVideos.map { video -> video to "" })
                } else {
                    emptyList()
                }
            }
            println("CrimsonExtension: ${source.name} resolved ${sources.size} playable source(s) from ${hosters.size} hoster(s)")
            ProviderResult.Success(sources)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            println("CrimsonExtension: source resolve failed for ${source.name}: ${error.describeForLog()}")
            ProviderResult.Failure(ProviderError.NetworkFailure(manifest.id))
        }
    }

    private suspend fun getEpisodeListCompat(anime: SAnime): List<SEpisode> {
        return try {
            val updated = source.getAnimeEpisodeUpdate(
                anime = anime,
                episodes = emptyList(),
                fetchDetails = false,
                fetchEpisodes = true
            ).episodes
            // Some extensions inherit a combined-update implementation that
            // returns an empty list even though their legacy endpoint is valid.
            if (updated.isNotEmpty()) updated else source.getEpisodeList(anime)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            println("CrimsonExtension: ${source.name} combined episode lookup failed: ${error.describeForLog()}; trying legacy episode lookup")
            sourceCallOrDefault(emptyList()) { source.getEpisodeList(anime) }
        }
    }

    /** Newer HTTP sources can intentionally replace the legacy episode route with hosters. */
    private fun AnimeSource.supportsLegacyEpisodeVideoRoute(): Boolean {
        if (this !is eu.kanade.tachiyomi.animesource.online.AnimeHttpSource) return true

        val directVideoMethod = javaClass.methods.firstOrNull { method ->
            method.name == "getVideoList" &&
                method.parameterTypes.firstOrNull()?.name == SEpisode::class.qualifiedName
        }
        if (directVideoMethod != null && directVideoMethod.declaringClass !=
            eu.kanade.tachiyomi.animesource.online.AnimeHttpSource::class.java
        ) return true

        return generateSequence(javaClass as Class<*>?) { it.superclass }
            .takeWhile { it != eu.kanade.tachiyomi.animesource.online.AnimeHttpSource::class.java && it != Any::class.java }
            .flatMap { it.declaredMethods.asSequence() }
            .any { method ->
                !Modifier.isPrivate(method.modifiers) && when (method.name) {
                    "fetchVideoList" -> method.parameterTypes.firstOrNull()?.name == SEpisode::class.qualifiedName
                    "videoListRequest" -> method.parameterTypes.firstOrNull()?.name == SEpisode::class.qualifiedName
                    "videoListParse" -> method.parameterTypes.firstOrNull()?.name == "okhttp3.Response"
                    else -> false
                }
            }
    }

    private fun animeFor(mediaId: String): SAnime =
        animeContexts[mediaId]?.copy() ?: SAnime.create().apply { url = mediaId }

    private fun rememberAnime(anime: SAnime) {
        val id = anime.url.takeIf(String::isNotBlank) ?: return
        if (animeContexts.size >= 512 && !animeContexts.containsKey(id)) {
            animeContexts.keys.firstOrNull()?.let(animeContexts::remove)
        }
        animeContexts[id] = anime.copy()
    }

    private fun episodeKey(mediaId: String, episodeId: String) = "$mediaId\u0000$episodeId"

    private fun SAnime.withCanonicalUrl(canonicalUrl: String): SAnime = also {
        if (canonicalUrl.isNotBlank()) it.url = canonicalUrl
    }

    private fun SAnime.toMedia(): Media {
        rememberAnime(this)
        return Media(
            id = url,
            type = MediaType.ANIME,
            title = MediaTitle(userPreferred = title, english = title),
            coverImage = MediaCoverImage(extraLarge = thumbnail_url, large = thumbnail_url, medium = thumbnail_url),
            description = description,
            genres = getGenres().orEmpty()
        )
    }
}

private fun detectAudioMode(title: String): String? {
    val value = title.lowercase()
    return when {
        Regex("\\b(dub|dubbed|english\\s*dub)\\b").containsMatchIn(value) -> "DUB"
        Regex("\\b(sub|subbed|subtitle)\\b").containsMatchIn(value) -> "SUB"
        else -> null
    }
}

class TachiyomiMangaMediaExtension(
    private val source: Source,
    version: String = "1.0.0",
    iconUrl: String? = null
) : MediaExtension {

    private val chapterContexts = ConcurrentHashMap<String, SChapter>()
    private val sourceCallMutex = Mutex()

    override val manifest = Extension(
        id = "tachiyomi.${source.id}",
        name = source.name,
        version = version,
        lang = source.lang,
        type = ExtensionType.MANGA,
        iconUrl = iconUrl,
        repoUrl = "https://raw.githubusercontent.com/keiyoushi/extensions/repo/",
        isInstalled = true
    )

    override val capabilities = setOf(
        ExtensionCapability.SEARCH_MANGA,
        ExtensionCapability.MANGA_DETAILS,
        ExtensionCapability.CHAPTERS,
        ExtensionCapability.POPULAR_CATALOGUE,
        ExtensionCapability.LATEST_CATALOGUE
    )

    override suspend fun browseCatalogue(listing: CatalogueListing, page: Int): ProviderResult<List<Media>> = withContext(Dispatchers.IO) {
        if (page < 1) return@withContext ProviderResult.Failure(ProviderError.InvalidRequest(manifest.id, "Page must be positive."))
        val catalogueSource = source as? CatalogueSource
            ?: return@withContext ProviderResult.Failure(ProviderError.InvalidRequest(manifest.id, "Source does not support catalogue browsing."))
        if (listing == CatalogueListing.LATEST && !catalogueSource.supportsLatest) {
            return@withContext ProviderResult.Success(emptyList())
        }
        try {
            val result = sourceCallMutex.withLock {
                when (listing) {
                    CatalogueListing.POPULAR -> catalogueSource.getPopularManga(page)
                    CatalogueListing.LATEST -> catalogueSource.getLatestUpdates(page)
                }
            }
            ProviderResult.Success(result.mangas.map { it.toMedia() })
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            println("CrimsonExtension: catalogue load failed for ${source.name}: ${error.describeForLog()}")
            ProviderResult.Failure(ProviderError.NetworkFailure(manifest.id))
        }
    }

    override suspend fun searchManga(query: String): ProviderResult<List<Media>> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext ProviderResult.Success(emptyList())
        val catalogueSource = source as? CatalogueSource
            ?: return@withContext ProviderResult.Failure(ProviderError.InvalidRequest(manifest.id, "Source does not support search."))
        try {
            val page = withTimeout(EXTENSION_SEARCH_TIMEOUT_MS) {
                sourceCallMutex.withLock {
                    val filters = catalogueSource.getFilterList()
                    try {
                        catalogueSource.getSearchManga(1, query, filters)
                    } catch (error: UnsupportedOperationException) {
                        println("CrimsonExtension: using legacy manga search for ${source.name}")
                        catalogueSource.fetchSearchManga(1, query, filters).awaitSingle()
                    } catch (error: NoSuchMethodError) {
                        println("CrimsonExtension: using legacy manga search for ${source.name}")
                        catalogueSource.fetchSearchManga(1, query, filters).awaitSingle()
                    }
                }
            }
            val results = page.mangas.map { sManga -> sManga.toMedia() }
            println("CrimsonExtension: manga search for ${source.name} returned ${results.size} result(s)")
            ProviderResult.Success(results)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            println("CrimsonExtension: manga search failed for ${source.name}: ${error.describeForLog()}")
            ProviderResult.Failure(ProviderError.NetworkFailure(manifest.id))
        }
    }

    override suspend fun getMangaDetails(id: String): ProviderResult<Media?> = withContext(Dispatchers.IO) {
        if (id.isBlank()) return@withContext ProviderResult.Failure(ProviderError.InvalidRequest(manifest.id, "Media ID must not be blank."))
        try {
            val placeholder = SManga.create().apply { url = id }
            val details = sourceCallMutex.withLock {
                getMangaUpdateCompat(placeholder, fetchDetails = true, fetchChapters = false).manga
            }
            ProviderResult.Success(details.toMedia())
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            println("CrimsonExtension: manga details failed for ${source.name}: ${error.describeForLog()}")
            ProviderResult.Failure(ProviderError.NetworkFailure(manifest.id))
        }
    }

    override suspend fun getChapters(mediaId: String): ProviderResult<List<Chapter>> = withContext(Dispatchers.IO) {
        if (mediaId.isBlank()) return@withContext ProviderResult.Failure(ProviderError.InvalidRequest(manifest.id, "Media ID must not be blank."))
        try {
            val placeholder = SManga.create().apply { url = mediaId }
            val chapterList = sourceCallMutex.withLock {
                getMangaUpdateCompat(
                    manga = placeholder,
                    fetchDetails = true,
                    fetchChapters = true,
                ).chapters
            }
            val chapters = chapterList.map { sChapter ->
                chapterContexts[sChapter.url] = sChapter
                Chapter(
                    id = sChapter.url,
                    number = sChapter.displayNumber(),
                    title = sChapter.name.ifBlank { "Chapter ${sChapter.chapter_number}" },
                    scanlationGroup = sChapter.scanlator,
                    releaseDate = if (sChapter.date_upload > 0) sChapter.date_upload.toString() else null
                )
            }
            ProviderResult.Success(chapters)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            println("CrimsonExtension: chapter load failed for ${source.name}: ${error.describeForLog()}")
            ProviderResult.Failure(ProviderError.NetworkFailure(manifest.id))
        }
    }

    override suspend fun getPages(chapterId: String): ProviderResult<List<eu.kanade.tachiyomi.source.model.Page>> = withContext(Dispatchers.IO) {
        if (chapterId.isBlank()) return@withContext ProviderResult.Failure(ProviderError.InvalidRequest(manifest.id, "Chapter ID must not be blank."))
        try {
            val decodedId = try { java.net.URLDecoder.decode(chapterId, "UTF-8") } catch (_: Throwable) { chapterId }
            val chapter = chapterContexts[chapterId]
                ?: chapterContexts[decodedId]
                ?: chapterContexts.values.firstOrNull {
                    it.url == chapterId ||
                    it.url.trimEnd('/') == chapterId.trimEnd('/') ||
                    it.url == decodedId ||
                    it.url.trimEnd('/') == decodedId.trimEnd('/')
                }
                ?: SChapter.create().apply { url = chapterId }
            val pages = try {
                source.getPageList(chapter)
            } catch (u: UnsupportedOperationException) {
                val method = source.javaClass.methods.firstOrNull { it.name == "getPageList" && it.parameterTypes.size == 1 }
                @Suppress("UNCHECKED_CAST")
                method?.invoke(source, chapter) as? List<eu.kanade.tachiyomi.source.model.Page> ?: throw u
            }

            // Resolve page image URLs when the source leaves them blank.
            coroutineScope {
                val semaphore = Semaphore(6)
                val deferreds = pages.filter { it.imageUrl.isNullOrBlank() }.map { page ->
                    async {
                        semaphore.withPermit {
                            val resolvedUrl = if (source is PageImageUrlResolver) {
                                try {
                                    source.getImageUrl(page)
                                } catch (_: Throwable) {
                                    null
                                }
                            } else {
                                try {
                                    val method = source.javaClass.methods.firstOrNull { it.name == "getImageUrl" && it.parameterTypes.size == 1 }
                                    method?.invoke(source, page) as? String
                                } catch (_: Throwable) {
                                    null
                                }
                            }
                            if (!resolvedUrl.isNullOrBlank()) {
                                page.imageUrl = resolvedUrl
                            }
                        }
                    }
                }
                deferreds.awaitAll()
            }
            ProviderResult.Success(pages)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            println("CrimsonExtension: page load failed for ${source.name}: ${error.describeForLog()}")
            ProviderResult.Failure(ProviderError.NetworkFailure(manifest.id))
        }
    }

    override suspend fun getPageHeaders(chapterId: String): Map<String, String> {
        return (source as? PageRequestHeadersProvider)?.pageRequestHeaders().orEmpty()
    }

    /**
     * Prefer the current Mihon update contract. Extensions compiled against the
     * legacy API still inherit Source's default implementation, which delegates
     * to getMangaDetails/getChapterList.
     */
    private suspend fun getMangaUpdateCompat(
        manga: SManga,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ) = source.getMangaUpdate(
        manga = manga,
        chapters = emptyList(),
        fetchDetails = fetchDetails,
        fetchChapters = fetchChapters,
    )

    private fun SManga.toMedia(): Media = Media(
        id = url,
        type = MediaType.MANGA,
        title = MediaTitle(userPreferred = title, english = title),
        coverImage = MediaCoverImage(extraLarge = thumbnail_url, large = thumbnail_url, medium = thumbnail_url),
        description = description,
        genres = getGenres().orEmpty()
    )


    /**
     * Some valid sources only populate a human-readable chapter name. Preserve
     * its numeric identity instead of displaying every unset number as chapter 1.
     */
    private fun SChapter.displayNumber(): Float {
        if (chapter_number >= 0f) return chapter_number
        val chapterName = name.trim()
        val explicitChapter = Regex("""(?i)\b(?:chapter|ch\.?)\s*([0-9]+(?:\.[0-9]+)?)""")
            .find(chapterName)
            ?.groupValues
            ?.getOrNull(1)
            ?.toFloatOrNull()
        val firstNumber = Regex("""\b([0-9]+(?:\.[0-9]+)?)\b""")
            .find(chapterName)
            ?.groupValues
            ?.getOrNull(1)
            ?.toFloatOrNull()
        return explicitChapter ?: firstNumber ?: 1f
    }
}

private fun Throwable.describeForLog(): String {
    fun Throwable.safeDescription(): String {
        val message = message.orEmpty()
        val safeMessage = if (message.contains("Invalid URL host", ignoreCase = true)) {
            "Invalid request URL"
        } else {
            message.replace(Regex("(?i)https?://\\S+"), "<url>")
        }
        return "${this::class.simpleName}: ${safeMessage.ifBlank { "no message" }}"
    }

    // RxJava appends the emitted value to the cause chain when an onNext mapper
    // fails. Logging only the deepest cause hides the actual parser/network error.
    val chain = generateSequence(this) { it.cause }.take(6).toList()
    return chain.joinToString(" <- ") { it.safeDescription() }
}
