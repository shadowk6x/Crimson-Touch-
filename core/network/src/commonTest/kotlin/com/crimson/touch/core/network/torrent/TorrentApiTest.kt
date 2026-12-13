package com.crimson.touch.core.network.torrent

import com.crimson.touch.core.network.ProviderError
import com.crimson.touch.core.network.ProviderResult
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class TorrentApiTest {
    @Test
    fun parsesTorznabResultsAndKeepsMissingMetadataEmpty() = runTest {
        val api = api("""<rss><channel><item>
            <title><![CDATA[Example S01E03 1080p]]></title>
            <link>magnet:?xt=urn:btih:0123456789abcdef0123456789abcdef01234567&amp;dn=Example</link>
            <torznab:attr name="seeders" value="17"/><torznab:attr name="leechers" value="2"/>
            <torznab:attr name="size" value="1048576"/><pubDate>Mon, 19 Oct 2026 10:00:00 GMT</pubDate>
        </item><item><title>Example 720p duplicate</title>
            <link>magnet:?xt=urn:btih:0123456789abcdef0123456789abcdef01234567</link>
            <torznab:attr value="3" name="seeders"/>
        </item></channel></rss>""")
        val item = assertIs<ProviderResult.Success<List<com.crimson.touch.core.model.Torrent>>>(
            api.searchTorrentsResult("Example")
        ).value.single()
        assertEquals(17, item.seeders)
        assertEquals(2, item.leechers)
        assertEquals("1080p", item.quality)
        assertEquals("1048576 bytes", item.size)
        assertEquals(true, item.magnetUrl.startsWith("magnet:?"))
    }

    @Test
    fun missingOptionalReleaseFieldsStayAbsent() = runTest {
        val item = assertIs<ProviderResult.Success<List<com.crimson.touch.core.model.Torrent>>>(
            api("""<rss><channel><item><title>Untyped release</title>
                <link>magnet:?xt=urn:btih:0123456789abcdef0123456789abcdef01234567</link>
            </item></channel></rss>""").searchTorrentsResult("Untyped")
        ).value.single()
        assertEquals(null, item.seeders)
        assertEquals(null, item.leechers)
        assertEquals(null, item.size)
        assertEquals(null, item.quality)
        assertEquals(null, item.date)
    }

    @Test
    fun emptyApiFailureAndMalformedResponseAreDistinct() = runTest {
        assertEquals(
            ProviderResult.Success(emptyList()),
            api("<rss><channel></channel></rss>").searchTorrentsResult("missing")
        )
        assertIs<ProviderError.ApiError>(
            assertIs<ProviderResult.Failure>(api("", HttpStatusCode.Unauthorized).searchTorrentsResult("x")).error
        )
        assertIs<ProviderError.MalformedResponse>(
            assertIs<ProviderResult.Failure>(api("not rss").searchTorrentsResult("x")).error
        )
        assertIs<ProviderError.InvalidRequest>(
            assertIs<ProviderResult.Failure>(TorrentApi().searchTorrentsResult("x")).error
        )
    }

    @Test
    fun connectionCheckUsesCapabilitiesAndFindsIndexerErrors() = runTest {
        val connected = TorrentApi(
            client = HttpClient(MockEngine { request ->
                assertEquals("caps", request.url.parameters["t"])
                assertEquals("test-only", request.url.parameters["apikey"])
                respond("<caps><searching><search available=\"yes\" /></searching></caps>", HttpStatusCode.OK)
            }),
            config = TorznabConfig("https://indexer.example/api", apiKey = "test-only")
        )
        assertIs<ProviderResult.Success<Unit>>(connected.testConnectionResult())

        val denied = api("<error code=\"100\" description=\"Invalid API key\" />").testConnectionResult()
        assertEquals(
            "Invalid API key",
            assertIs<ProviderError.ApiError>(assertIs<ProviderResult.Failure>(denied).error).message
        )
    }

    private fun api(xml: String, status: HttpStatusCode = HttpStatusCode.OK): TorrentApi = TorrentApi(
        client = HttpClient(MockEngine { respond(xml, status, headersOf("Content-Type", "application/rss+xml")) }),
        config = TorznabConfig("https://indexer.example/api", apiKey = "test-only")
    )
}
