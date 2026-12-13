package com.crimson.touch.core.network.extension

import com.crimson.touch.core.model.Chapter
import com.crimson.touch.core.model.Episode
import com.crimson.touch.core.model.Extension
import com.crimson.touch.core.model.ExtensionType
import com.crimson.touch.core.model.Media
import com.crimson.touch.core.model.MediaStatus
import com.crimson.touch.core.model.MediaTitle
import com.crimson.touch.core.model.MediaType
import com.crimson.touch.core.model.ProviderMediaReference
import com.crimson.touch.core.model.ResolvedMediaSource
import com.crimson.touch.core.model.ResolvedAudioTrack
import com.crimson.touch.core.network.ProviderError
import com.crimson.touch.core.network.ProviderResult
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Data-only provider package: operations are HTTPS GET requests, never downloaded code. */
@Serializable
data class DeclarativeExtensionPackage(
    val schemaVersion: Int,
    val id: String,
    val name: String,
    val version: String,
    val type: ExtensionType,
    val baseUrl: String,
    val operations: Map<PackageOperation, PackageEndpoint>
)

@Serializable
enum class PackageOperation {
    SEARCH_ANIME, ANIME_DETAILS, EPISODES, SEARCH_MANGA, MANGA_DETAILS, CHAPTERS, RESOLVE_SOURCE, SEARCH_TORRENT
}

@Serializable
data class PackageEndpoint(val path: String, val parameter: String = "q")

object ExtensionPackageValidator {
    const val MAX_PACKAGE_BYTES = 256 * 1024
    private val format = Json { ignoreUnknownKeys = false; isLenient = false }
    private val idPattern = Regex("[a-z0-9][a-z0-9._-]{1,63}")
    private val versionPattern = Regex("[0-9]{1,9}\\.[0-9]{1,9}\\.[0-9]{1,9}")
    private val parameterPattern = Regex("[A-Za-z][A-Za-z0-9_]{0,39}")
    private val hostPattern = Regex("(?i)([a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,63}")

    fun validateHttpsUrl(url: String, allowLoopbackHttp: Boolean = false) {
        if (allowLoopbackHttp && url.startsWith("http://", ignoreCase = true)) {
            validateDebugLoopbackHttpUrl(url)
            return
        }
        require(url.startsWith("https://", ignoreCase = true)) { "URL must use HTTPS." }
        require('@' !in url && '?' !in url && '#' !in url && '\\' !in url) { "URL must not contain credentials, query, fragment, or backslash data." }
        val authority = url.substringAfter("https://", "").substringBefore('/')
        val host = authority.substringBefore(':').lowercase()
        require(hostPattern.matches(host)) { "URL must use a public DNS host name." }
        require(host != "localhost" && !host.endsWith(".local") && !host.endsWith(".internal")) {
            "Local network hosts are not supported for extension packages."
        }
    }

    private fun validateDebugLoopbackHttpUrl(url: String) {
        require(url.none(Char::isWhitespace) && '@' !in url && '?' !in url && '#' !in url && '\\' !in url) {
            "Loopback URL must not contain credentials, query, fragment, or backslash data."
        }
        val authority = url.substringAfter("http://", "").substringBefore('/')
        val match = Regex("(?i)(localhost|127\\.0\\.0\\.1|\\[::1\\])(?::([0-9]{1,5}))?").matchEntire(authority)
            ?: throw IllegalArgumentException("Debug HTTP is allowed only for localhost or loopback URLs.")
        val port = match.groupValues[2].takeIf(String::isNotEmpty)?.toIntOrNull()
        require(port == null || port in 1..65535) { "Loopback URL has an invalid port." }
    }

    fun parseAndValidate(json: String): DeclarativeExtensionPackage {
        require(json.encodeToByteArray().size <= MAX_PACKAGE_BYTES) { "Extension package exceeds the size limit." }
        val packageDefinition = try {
            format.decodeFromString<DeclarativeExtensionPackage>(json)
        } catch (error: SerializationException) {
            throw IllegalArgumentException("Invalid extension package schema.", error)
        }
        require(packageDefinition.schemaVersion == 1) { "Unsupported extension package schema version." }
        require(idPattern.matches(packageDefinition.id)) { "Invalid extension ID." }
        require(packageDefinition.name.isNotBlank() && packageDefinition.name.length <= 120) { "Invalid extension name." }
        require(versionPattern.matches(packageDefinition.version)) { "Invalid extension version." }
        validateHttpsUrl(packageDefinition.baseUrl)
        require(packageDefinition.operations.isNotEmpty()) { "Extension package must declare at least one operation." }
        val animeOperations = setOf(PackageOperation.SEARCH_ANIME, PackageOperation.ANIME_DETAILS, PackageOperation.EPISODES)
        val mangaOperations = setOf(PackageOperation.SEARCH_MANGA, PackageOperation.MANGA_DETAILS, PackageOperation.CHAPTERS)
        require(packageDefinition.type == ExtensionType.ANIME || packageDefinition.operations.keys.none { it in animeOperations }) {
            "Non-anime packages cannot declare anime operations."
        }
        require(packageDefinition.type == ExtensionType.MANGA || packageDefinition.operations.keys.none { it in mangaOperations }) {
            "Non-manga packages cannot declare manga operations."
        }
        packageDefinition.operations.forEach { (_, endpoint) ->
            require(endpoint.path.startsWith('/') && !endpoint.path.startsWith("//")) {
                "Endpoint paths must be relative to the package host."
            }
            require('\\' !in endpoint.path && endpoint.path.split('/').none { it == ".." || it == "." }) {
                "Endpoint path contains an unsafe path segment."
            }
            require('?' !in endpoint.path && '#' !in endpoint.path) { "Endpoint paths must not include query or fragment data." }
            require(parameterPattern.matches(endpoint.parameter)) { "Invalid endpoint parameter name." }
        }
        return packageDefinition
    }
}

/** Shared Ktor runtime for data-only packages with a normalized JSON response contract. */
class DeclarativeMediaExtension(
    private val definition: DeclarativeExtensionPackage,
    private val client: HttpClient
) : MediaExtension {
    override val manifest = Extension(
        id = definition.id, name = definition.name, version = definition.version,
        type = definition.type, repoUrl = definition.baseUrl
    )
    override val capabilities = definition.operations.keys.mapNotNull {
        when (it) {
            PackageOperation.SEARCH_ANIME -> ExtensionCapability.SEARCH_ANIME
            PackageOperation.ANIME_DETAILS -> ExtensionCapability.ANIME_DETAILS
            PackageOperation.EPISODES -> ExtensionCapability.EPISODES
            PackageOperation.SEARCH_MANGA -> ExtensionCapability.SEARCH_MANGA
            PackageOperation.MANGA_DETAILS -> ExtensionCapability.MANGA_DETAILS
            PackageOperation.CHAPTERS -> ExtensionCapability.CHAPTERS
            PackageOperation.RESOLVE_SOURCE -> ExtensionCapability.SOURCE_RESOLUTION
            PackageOperation.SEARCH_TORRENT -> ExtensionCapability.TORRENT_SEARCH
        }
    }.toSet()

    override suspend fun searchAnime(query: String) = fetchList(PackageOperation.SEARCH_ANIME, query, ::parseMediaList)
    override suspend fun getAnimeDetails(id: String) = fetchDetails(PackageOperation.ANIME_DETAILS, id)
    override suspend fun getEpisodes(mediaId: String) = fetchList(PackageOperation.EPISODES, mediaId, ::parseEpisodes)
    override suspend fun searchManga(query: String) = fetchList(PackageOperation.SEARCH_MANGA, query, ::parseMediaList)
    override suspend fun getMangaDetails(id: String) = fetchDetails(PackageOperation.MANGA_DETAILS, id)
    override suspend fun getChapters(mediaId: String) = fetchList(PackageOperation.CHAPTERS, mediaId, ::parseChapters)
    override suspend fun searchTorrents(query: String) = fetchList(PackageOperation.SEARCH_TORRENT, query, ::parseTorrents)

    override suspend fun resolveSource(reference: ProviderMediaReference): ProviderResult<List<ResolvedMediaSource>> {
        val itemId = reference.itemId
        if (reference.providerId != definition.id || itemId.isNullOrBlank()) {
            return ProviderResult.Failure(ProviderError.InvalidRequest(definition.id, "A matching provider and item ID are required."))
        }
        return fetchList(PackageOperation.RESOLVE_SOURCE, itemId, ::parseSources)
    }

    private suspend fun <T> fetchList(
        operation: PackageOperation,
        value: String,
        parser: (JsonObject) -> List<T>
    ): ProviderResult<List<T>> {
        val endpoint = definition.operations[operation]
            ?: return ProviderResult.Failure(ProviderError.InvalidRequest(definition.id, "Operation is not declared by this package."))
        if (value.isBlank()) return ProviderResult.Failure(ProviderError.InvalidRequest(definition.id, "Request value must not be blank."))
        return request(endpoint, value, parser)
    }

    private suspend fun fetchDetails(operation: PackageOperation, id: String): ProviderResult<Media?> {
        if (id.isBlank()) return ProviderResult.Failure(ProviderError.InvalidRequest(definition.id, "Media ID must not be blank."))
        val endpoint = definition.operations[operation]
            ?: return ProviderResult.Failure(ProviderError.InvalidRequest(definition.id, "Operation is not declared by this package."))
        return request(endpoint, id) { root -> (root["media"] as? JsonObject ?: root).let(::parseMedia) }
    }

    private suspend fun <T> request(endpoint: PackageEndpoint, value: String, parser: (JsonObject) -> T): ProviderResult<T> {
        return try {
            val response = client.get(definition.baseUrl.trimEnd('/') + endpoint.path) {
                parameter(endpoint.parameter, value)
            }
            if (!response.status.isSuccess()) ProviderResult.Failure(ProviderError.ApiError(definition.id, response.status.value))
            else ProviderResult.Success(parser(Json.parseToJsonElement(response.bodyAsText()).jsonObject))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: SerializationException) {
            ProviderResult.Failure(ProviderError.MalformedResponse(definition.id, "Response did not match the package data contract."))
        } catch (error: IllegalArgumentException) {
            ProviderResult.Failure(ProviderError.MalformedResponse(definition.id, error.message ?: "Provider response is incomplete."))
        } catch (_: Exception) {
            ProviderResult.Failure(ProviderError.NetworkFailure(definition.id))
        }
    }

    private fun parseMediaList(root: JsonObject): List<Media> = root.array("results").map { parseMedia(it.jsonObject) }

    private fun parseMedia(value: JsonObject): Media {
        val id = value.string("id") ?: throw IllegalArgumentException("Media entry has no ID.")
        val titleObject = value["title"] as? JsonObject
        val title = titleObject?.string("userPreferred") ?: titleObject?.string("english") ?: value.string("title")
            ?: throw IllegalArgumentException("Media entry has no title.")
        return Media(
            id = id,
            anilistId = value.long("anilistId"),
            type = if (definition.type == ExtensionType.MANGA) MediaType.MANGA else MediaType.ANIME,
            title = MediaTitle(title, titleObject?.string("english"), titleObject?.string("romaji"), titleObject?.string("native")),
            format = value.string("format"),
            status = value.string("status")?.let { raw -> MediaStatus.entries.firstOrNull { it.name == raw.uppercase() } },
            description = value.string("description"),
            genres = value.stringList("genres"),
            episodes = value.int("episodes"),
            chapters = value.int("chapters"),
            seasonYear = value.int("seasonYear")
        )
    }

    private fun parseEpisodes(root: JsonObject): List<Episode> = root.array("items").map { element ->
        val item = element.jsonObject
        Episode(
            id = item.string("id") ?: throw IllegalArgumentException("Episode entry has no ID."),
            number = item.float("number") ?: throw IllegalArgumentException("Episode entry has no number."),
            title = item.string("title"), airDate = item.string("airDate"), streamUrl = item.string("streamUrl")
        )
    }

    private fun parseChapters(root: JsonObject): List<Chapter> = root.array("items").map { element ->
        val item = element.jsonObject
        Chapter(
            id = item.string("id") ?: throw IllegalArgumentException("Chapter entry has no ID."),
            number = item.float("number") ?: throw IllegalArgumentException("Chapter entry has no number."),
            title = item.string("title"), scanlationGroup = item.string("scanlationGroup"),
            pagesCount = item.int("pagesCount"), releaseDate = item.string("releaseDate")
        )
    }

    private fun parseSources(root: JsonObject): List<ResolvedMediaSource> = root.array("sources").map { element ->
        val item = element.jsonObject
        val uri = item.string("uri") ?: throw IllegalArgumentException("Source entry has no URI.")
        require(uri.startsWith("https://", ignoreCase = true)) { "Resolved source URI must use HTTPS." }
        val headers = (item["headers"] as? JsonObject)?.mapValues { (_, value) -> value.jsonPrimitive.content }
            .orEmpty()
        ResolvedMediaSource(
            uri = uri,
            mimeType = item.string("mimeType"),
            quality = item.string("quality"),
            headers = headers,
            audioMode = item.string("audioMode")?.uppercase(),
            audioTracks = (item["audioTracks"] as? JsonArray).orEmpty().mapNotNull { audio ->
                val track = audio.jsonObject
                val trackUrl = track.string("url") ?: return@mapNotNull null
                val language = track.string("language") ?: track.string("lang") ?: "und"
                ResolvedAudioTrack(trackUrl, language, track.string("title") ?: language)
            }
        )
    }

    private fun parseTorrents(root: JsonObject): List<com.crimson.touch.core.model.Torrent> = root.array("torrents").map { element ->
        val item = element.jsonObject
        val hash = item.string("infoHash") ?: item.string("hash") ?: throw IllegalArgumentException("Torrent entry has no infoHash.")
        com.crimson.touch.core.model.Torrent(
            name = item.string("name") ?: item.string("title") ?: throw IllegalArgumentException("Torrent entry has no name."),
            infoHash = hash,
            magnetUrl = item.string("magnetUrl") ?: "magnet:?xt=urn:btih:$hash",
            size = item.string("size"),
            seeders = item.int("seeders"),
            leechers = item.int("leechers"),
            quality = item.string("quality")
        )
    }
}

private fun JsonObject.array(key: String): JsonArray = this[key]?.jsonArray
    ?: throw IllegalArgumentException("Provider response is missing '$key'.")
private fun JsonObject.stringList(key: String): List<String> = when (val value = this[key]) {
    is JsonArray -> value.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf(String::isNotEmpty) }
    is JsonPrimitive -> value.contentOrNull.orEmpty().split(',').map(String::trim).filter(String::isNotEmpty)
    else -> emptyList()
}.distinct()
private fun JsonObject.string(key: String): String? = this[key]?.jsonPrimitive?.contentOrNull
private fun JsonObject.long(key: String): Long? = this[key]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
private fun JsonObject.int(key: String): Int? = this[key]?.jsonPrimitive?.contentOrNull?.toIntOrNull()
private fun JsonObject.float(key: String): Float? = this[key]?.jsonPrimitive?.contentOrNull?.toFloatOrNull()
