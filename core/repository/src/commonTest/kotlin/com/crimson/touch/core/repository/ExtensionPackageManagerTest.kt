package com.crimson.touch.core.repository

import com.crimson.touch.core.model.ManagementSettings
import com.crimson.touch.core.network.ProviderResult
import com.crimson.touch.core.network.extension.ExtensionRegistry
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ExtensionPackageManagerTest {
    @Test
    fun repositoryDiscoveryAndPackageInstallUpdateActivationAndRemoval() = runTest {
        val packages = FakePackageStore()
        val settings = FakeSettingsStore()
        val client = HttpClient(MockEngine { request ->
            when (request.url.encodedPath) {
                "/index.json" -> respond(
                    """{"schemaVersion":1,"extensions":[{"id":"sample.provider","name":"Sample","version":"1.0.0","packageUrl":"https://repo.example/sample.json"},{"id":"metadata.only","name":"Metadata only","version":"1.0.0"}]}""",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                )
                "/sample.json" -> respond(packageJson("1.0.0"), HttpStatusCode.OK)
                "/search" -> respond("""{"results":[{"id":7,"title":"Sample Anime"}]}""", HttpStatusCode.OK)
                else -> error("Unexpected URL ${request.url}")
            }
        })
        try {
            val manager = ExtensionPackageManager(client, settings, packages)
            val listing = assertIs<ProviderResult.Success<List<ExtensionPackageListing>>>(manager.discover("https://repo.example/index.json"))
            assertEquals("https://repo.example/sample.json", listing.value.first { it.id == "sample.provider" }.packageUrl)
            assertEquals(null, listing.value.last().packageUrl)
            assertIs<ProviderResult.Success<InstalledExtensionPackage>>(
                manager.installFromUrl(listing.value.first { it.id == "sample.provider" }.packageUrl!!, "sample.provider", "1.0.0")
            )
            assertEquals(setOf("sample.provider"), settings.settings.installedProviderIds)

            val registry = ExtensionRegistry()
            assertIs<ProviderResult.Success<List<InstalledExtensionPackage>>>(manager.activateInstalled(registry))
            val search = registry.searchAnime("sample")
            assertEquals("Sample Anime", search.results.single().title.userPreferred)

            val update = manager.installPackage(packageJson("2.0.0"))
            assertIs<ProviderResult.Success<InstalledExtensionPackage>>(update)
            manager.activateInstalled(registry)
            assertEquals("2.0.0", registry.extensions().single().version)
            assertIs<ProviderResult.Success<Boolean>>(manager.uninstall("sample.provider", registry))
            assertEquals(emptyMap(), packages.readAll())
            assertEquals(emptySet(), settings.settings.installedProviderIds)
            assertTrue(registry.extensions().isEmpty())
        } finally {
            client.close()
        }
    }

    @Test
    fun protobufRepositoryDiscoveryAndPackageInstall() = runTest {
        val packages = FakePackageStore()
        val settings = FakeSettingsStore()
        val protoCatalog = LegacyExtensionCatalogProto(
            extensions = listOf(
                LegacyExtensionItemProto(
                    name = "PB Sample",
                    pkg = "sample.pb.provider",
                    version = "1.0.0",
                    code = 1L,
                    lang = "en",
                    isNsfw = false,
                    hasReadme = false,
                    icon = "",
                    apk = "sample.json",
                    type = "ANIME"
                )
            )
        )
        @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
        val protoBytes = kotlinx.serialization.protobuf.ProtoBuf.encodeToByteArray(LegacyExtensionCatalogProto.serializer(), protoCatalog)

        val client = HttpClient(MockEngine { request ->
            when (request.url.encodedPath) {
                "/index.pb" -> respond(
                    protoBytes,
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, ContentType.Application.OctetStream.toString())
                )
                "/sample.json" -> respond(packageJson("1.0.0"), HttpStatusCode.OK)
                else -> error("Unexpected URL ${request.url}")
            }
        })
        try {
            val manager = ExtensionPackageManager(client, settings, packages)
            val listing = assertIs<ProviderResult.Success<List<ExtensionPackageListing>>>(manager.discover("https://repo.example"))
            assertEquals("sample.pb.provider", listing.value.first().id)
            assertEquals("PB Sample", listing.value.first().name)
        } finally {
            client.close()
        }
    }

    @Test
    fun updateRejectsSameOrOlderVersionAndInvalidPackage() = runTest {
        val client = HttpClient(MockEngine { respond("{}") })
        val manager = ExtensionPackageManager(client, FakeSettingsStore(), FakePackageStore())
        try {
            assertIs<ProviderResult.Success<InstalledExtensionPackage>>(manager.installPackage(packageJson("2.0.0")))
            assertIs<ProviderResult.Failure>(manager.installPackage(packageJson("1.0.0")))
            assertIs<ProviderResult.Failure>(manager.installPackage("{\"schemaVersion\":1}"))
        } finally {
            client.close()
        }
    }

    @Test
    fun invalidJsonPackageIsRejectedInsteadOfStoredAsAnExtension() = runTest {
        val packages = FakePackageStore()
        val settings = FakeSettingsStore()
        val client = HttpClient(MockEngine { request ->
            if (request.url.encodedPath == "/invalid.json") respond("{}", HttpStatusCode.OK)
            else error("Unexpected URL ${request.url}")
        })
        try {
            val manager = ExtensionPackageManager(client, settings, packages)
            assertIs<ProviderResult.Failure>(manager.installFromUrl(
                "https://repo.example/invalid.json",
                expectedId = "sample.invalid"
            ))
            assertEquals(emptyMap(), packages.readAll())
            assertEquals(emptyMap(), packages.readAllBytes())
            assertEquals(emptySet(), settings.settings.installedProviderIds)
        } finally {
            client.close()
        }
    }

    @Test
    fun apkUrlRejectsQueryParametersAndStoresValidArchive() = runTest {
        val packages = FakePackageStore()
        val settings = FakeSettingsStore()
        val apkBytes = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 1, 2)
        val client = HttpClient(MockEngine { request ->
            assertEquals("/sample.apk", request.url.encodedPath)
            assertEquals(null, request.url.parameters["token"])
            respond(apkBytes, HttpStatusCode.OK)
        })
        try {
            val manager = ExtensionPackageManager(client, settings, packages)
            assertIs<ProviderResult.Failure>(manager.installFromUrl(
                "https://repo.example/sample.apk?token=temporary",
                expectedId = "sample.extension",
                expectedVersion = "1.0.0"
            ))
            assertTrue(packages.readAllBytes().isEmpty())

            val result = manager.installFromUrl(
                "https://repo.example/sample.apk",
                expectedId = "sample.extension",
                expectedVersion = "1.0.0"
            )
            assertIs<ProviderResult.Success<InstalledExtensionPackage>>(result)
            assertEquals(setOf("sample.extension"), packages.readAllBytes().keys)
            assertEquals(apkBytes.toList(), packages.readAllBytes().getValue("sample.extension").toList())
        } finally {
            client.close()
        }
    }

    private class FakePackageStore : InstalledExtensionPackageStore {
        private val values = linkedMapOf<String, String>()
        private val binaryValues = linkedMapOf<String, ByteArray>()
        override suspend fun readAll() = values.toMap()
        override suspend fun readAllBytes() = binaryValues.toMap()
        override suspend fun write(id: String, packageJson: String) { values[id] = packageJson }
        override suspend fun writeBytes(id: String, bytes: ByteArray) { binaryValues[id] = bytes }
        override suspend fun delete(id: String) { values.remove(id); binaryValues.remove(id) }
    }

    private class FakeSettingsStore : ManagementSettingsStore {
        var settings = ManagementSettings()
        override suspend fun readSettings() = settings
        override suspend fun writeSettings(settings: ManagementSettings) { this.settings = settings }
        override suspend fun readTorznabApiKey(): String? = null
        override suspend fun writeTorznabApiKey(apiKey: String?) = Unit
    }

    private companion object {
        fun packageJson(version: String) = """
            {
              "schemaVersion":1,
              "id":"sample.provider",
              "name":"Sample Provider",
              "version":"$version",
              "type":"ANIME",
              "baseUrl":"https://api.example",
              "operations":{"SEARCH_ANIME":{"path":"/search","parameter":"q"}}
            }
        """.trimIndent()
    }
}
