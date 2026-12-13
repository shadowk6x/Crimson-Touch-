package com.crimson.touch.core.network.torrent

import com.crimson.touch.core.model.Torrent
import com.crimson.touch.core.network.ProviderError
import com.crimson.touch.core.network.ProviderResult
import com.crimson.touch.core.network.createHttpClient
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException

/** A user-configured Torznab endpoint (for example, an indexer exposed by Prowlarr). */
data class TorznabConfig(
    val endpoint: String,
    val apiKey: String? = null,
    val category: String? = null,
    val resultLimit: Int = 100
) {
    init {
        require(
            endpoint.startsWith("https://", ignoreCase = true) ||
                endpoint.startsWith("http://", ignoreCase = true)
        )
        require(resultLimit in 1..500)
    }
}

class TorrentApi(
    private val client: HttpClient = createHttpClient(),
    private val config: TorznabConfig? = null
) {
    /** Compatibility method for older callers. Prefer [searchTorrentsResult] to observe errors. */
    suspend fun searchTorrents(query: String): List<Torrent> =
        (searchTorrentsResult(query) as? ProviderResult.Success)?.value.orEmpty()

    suspend fun searchTorrentsResult(query: String): ProviderResult<List<Torrent>> {
        val settings = config ?: return ProviderResult.Failure(
            ProviderError.InvalidRequest(PROVIDER, "Configure a Torznab endpoint before searching.")
        )
        if (query.isBlank()) return ProviderResult.Failure(
            ProviderError.InvalidRequest(PROVIDER, "Search query must not be blank.")
        )

        return try {
            val response = client.get(settings.endpoint) {
                parameter("t", "search")
                parameter("q", query)
                parameter("limit", settings.resultLimit)
                settings.category?.let { parameter("cat", it) }
                settings.apiKey?.let { parameter("apikey", it) }
            }
            if (!response.status.isSuccess()) {
                return ProviderResult.Failure(ProviderError.ApiError(PROVIDER, response.status.value))
            }
            val body = response.bodyAsText()
            parseTorznab(body)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: HttpRequestTimeoutException) {
            ProviderResult.Failure(ProviderError.Timeout(PROVIDER))
        } catch (_: Exception) {
            ProviderResult.Failure(ProviderError.NetworkFailure(PROVIDER))
        }
    }

    /** Checks the standard Torznab capabilities endpoint and reports API-level errors. */
    suspend fun testConnectionResult(): ProviderResult<Unit> {
        val settings = config ?: return ProviderResult.Failure(
            ProviderError.InvalidRequest(PROVIDER, "Configure a Torznab endpoint before testing the connection.")
        )
        return try {
            val response = client.get(settings.endpoint) {
                parameter("t", "caps")
                settings.apiKey?.let { parameter("apikey", it) }
            }
            if (!response.status.isSuccess()) {
                return ProviderResult.Failure(ProviderError.ApiError(PROVIDER, response.status.value))
            }
            val body = response.bodyAsText()
            parseApiError(body)?.let { return ProviderResult.Failure(it) }
            if (CAPS_REGEX.containsMatchIn(body)) ProviderResult.Success(Unit)
            else ProviderResult.Failure(ProviderError.MalformedResponse(PROVIDER, "Response did not contain Torznab capabilities."))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: HttpRequestTimeoutException) {
            ProviderResult.Failure(ProviderError.Timeout(PROVIDER))
        } catch (_: Exception) {
            ProviderResult.Failure(ProviderError.NetworkFailure(PROVIDER))
        }
    }

    private fun parseTorznab(xml: String): ProviderResult<List<Torrent>> {
        parseApiError(xml)?.let { return ProviderResult.Failure(it) }
        if (!xml.contains("<rss", ignoreCase = true) || !xml.contains("<channel", ignoreCase = true)) {
            return ProviderResult.Failure(ProviderError.MalformedResponse(PROVIDER, "Response is not Torznab RSS."))
        }
        val itemMatches = ITEM_REGEX.findAll(xml).toList()
        // A well-formed RSS response without item elements is a successful empty search.
        if (itemMatches.isEmpty() && !ITEM_OPEN_REGEX.containsMatchIn(xml)) {
            return ProviderResult.Success(emptyList())
        }
        val results = mutableListOf<Torrent>()
        for (match in itemMatches) {
            val item = match.groupValues[1]
            val title = tagValue(item, "title") ?: continue
            val attrs = ATTRIBUTE_ELEMENT_REGEX.findAll(item).mapNotNull { element ->
                val values = ATTRIBUTE_REGEX.findAll(element.value).associate {
                    it.groupValues[1].lowercase() to decodeXml(it.groupValues[2])
                }
                val name = values["name"] ?: return@mapNotNull null
                val value = values["value"] ?: return@mapNotNull null
                name.lowercase() to value
            }.toMap()
            val magnetFromSource = attrs["magneturl"] ?: MAGNET_REGEX.find(item)?.value?.let(::decodeXml)
            val infoHash = attrs["infohash"] ?: magnetFromSource?.let(::hashFromMagnet) ?: continue
            if (!VALID_HASH_REGEX.matches(infoHash)) continue
            val magnet = magnetFromSource ?: "magnet:?xt=urn:btih:$infoHash"
            val size = attrs["size"]?.toLongOrNull()?.takeIf { it >= 0L }?.let { "$it bytes" }
            val seeders = attrs["seeders"]?.toIntOrNull()?.takeIf { it >= 0 }
            val leechers = attrs["leechers"]?.toIntOrNull()?.takeIf { it >= 0 }
            val uploader = tagValue(item, "author") ?: attrs["uploader"]
            val quality = QUALITY_REGEX.find(title)?.value
            val date = tagValue(item, "pubDate")
            results += Torrent(
                name = title,
                infoHash = infoHash.lowercase(),
                magnetUrl = magnet,
                size = size,
                seeders = seeders,
                leechers = leechers,
                date = date,
                quality = quality,
                uploader = uploader
            )
        }
        return if (itemMatches.isEmpty()) {
            ProviderResult.Failure(ProviderError.MalformedResponse(PROVIDER, "RSS items could not be parsed."))
        } else if (results.isEmpty()) {
            ProviderResult.Failure(ProviderError.MalformedResponse(PROVIDER, "RSS items did not contain a valid title and torrent hash."))
        } else ProviderResult.Success(
            results.groupBy { it.infoHash.lowercase() }.values.map { duplicates ->
                duplicates.maxBy { it.seeders ?: -1 }
            }.sortedByDescending { it.seeders ?: -1 }
        )
    }

    private fun tagValue(xml: String, name: String): String? {
        val match = Regex("(?is)<(?:[\\w.-]+:)?${Regex.escape(name)}\\b[^>]*>(.*?)</(?:[\\w.-]+:)?${Regex.escape(name)}\\s*>")
            .find(xml)?.groupValues?.get(1) ?: return null
        val cdata = Regex("(?is)^\\s*<!\\[CDATA\\[(.*?)]]>\\s*$").matchEntire(match)?.groupValues?.get(1) ?: match
        return decodeXml(cdata.replace(Regex("(?is)<[^>]+>"), "").trim()).takeIf(String::isNotBlank)
    }

    private fun parseApiError(xml: String): ProviderError.ApiError? {
        val element = ERROR_REGEX.find(xml) ?: return null
        val attributes = ERROR_ATTRIBUTE_REGEX.findAll(element.groupValues[1]).associate {
            it.groupValues[1].lowercase() to decodeXml(it.groupValues[2])
        }
        val code = attributes["code"]?.toIntOrNull()?.takeIf { it in 100..599 } ?: 400
        val description = attributes["description"]?.takeIf(String::isNotBlank)
        return ProviderError.ApiError(PROVIDER, code, description)
    }

    private fun hashFromMagnet(magnet: String): String? =
        Regex("(?i)xt=urn:btih:([a-f0-9]{40}|[a-z2-7]{32})(?:&|$)").find(magnet)?.groupValues?.get(1)

    private fun decodeXml(value: String): String = value
        .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
        .replace("&quot;", "\"").replace("&apos;", "'")
        .replace("&#39;", "'")

    private companion object {
        const val PROVIDER = "Torznab"
        val ITEM_REGEX = Regex("(?is)<item\\b[^>]*>(.*?)</item\\s*>")
        val ITEM_OPEN_REGEX = Regex("(?is)<item\\b")
        val ATTRIBUTE_ELEMENT_REGEX = Regex("(?is)<(?:[\\w.-]+:)?attr\\b[^>]*?/?>")
        val ATTRIBUTE_REGEX = Regex("(?is)(name|value)=[\"']([^\"']*)[\"']")
        val MAGNET_REGEX = Regex("(?is)magnet:\\?[^\\s<\"']+")
        val VALID_HASH_REGEX = Regex("(?i)([a-f0-9]{40}|[a-z2-7]{32})")
        val QUALITY_REGEX = Regex("(?i)\\b(2160p|1080p|720p|480p)\\b")
        val CAPS_REGEX = Regex("(?is)<(?:[\\w.-]+:)?caps\\b")
        val ERROR_REGEX = Regex("(?is)<(?:[\\w.-]+:)?error\\b([^>]*)/?>")
        val ERROR_ATTRIBUTE_REGEX = Regex("(?is)(code|description)=[\"']([^\"']*)[\"']")
    }
}
