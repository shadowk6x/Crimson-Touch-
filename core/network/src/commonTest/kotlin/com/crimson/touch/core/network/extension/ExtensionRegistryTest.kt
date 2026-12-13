package com.crimson.touch.core.network.extension

import com.crimson.touch.core.model.Extension
import com.crimson.touch.core.model.ExtensionType
import com.crimson.touch.core.model.ExternalMediaId
import com.crimson.touch.core.model.Media
import com.crimson.touch.core.model.MediaIdProvider
import com.crimson.touch.core.model.Chapter
import com.crimson.touch.core.model.Episode
import com.crimson.touch.core.model.ProviderMediaReference
import com.crimson.touch.core.model.ResolvedMediaSource
import com.crimson.touch.core.network.ProviderError
import com.crimson.touch.core.network.ProviderResult
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ExtensionRegistryTest {
    @Test
    fun searchKeepsPartialResultsAndProviderScopedIdsSeparate() = runTest {
        val registry = ExtensionRegistry(listOf(
            FakeExtension("anilist", ProviderResult.Success(listOf(media(123, MediaIdProvider.ANILIST)))),
            FakeExtension("mal", ProviderResult.Success(listOf(media(123, MediaIdProvider.MYANIMELIST)))),
            FakeExtension("offline", ProviderResult.Failure(ProviderError.NetworkFailure("offline")))
        ))

        val report = registry.searchAnime("Example")
        assertEquals(2, report.results.size)
        assertEquals(setOf(MediaIdProvider.ANILIST, MediaIdProvider.MYANIMELIST), report.results.map {
            it.externalIds.single().provider
        }.toSet())
        assertEquals(setOf("offline"), report.failures.keys)
        assertEquals(true, registry.extensions().all { it.isInstalled })
    }

    @Test
    fun capabilityContractCoversEpisodesChaptersAndSourceResolution() = runTest {
        val extension = TestContentExtension()
        assertEquals(listOf(Episode("s1e1", 1f)), (extension.getEpisodes("show-1") as ProviderResult.Success).value)
        assertEquals(listOf(Chapter("c1", 1f)), (extension.getChapters("manga-1") as ProviderResult.Success).value)
        val sources = extension.resolveSource(ProviderMediaReference("test", "show-1", "s1e1"))
        assertIs<ProviderResult.Success<List<ResolvedMediaSource>>>(sources)
        assertEquals("https://media.example/episode-1.m3u8", sources.value.single().uri)
    }

    @Test
    fun unsupportedSourceResolutionIsAnExplicitFailure() = runTest {
        val result = FakeExtension("metadata-only", ProviderResult.Success(emptyList()))
            .resolveSource(ProviderMediaReference("metadata-only", "123"))
        assertIs<ProviderResult.Failure>(result)
        assertIs<ProviderError.InvalidRequest>(result.error)
    }

    @Test
    fun metadataOnlyProviderDoesNotPretendToSupportMangaOrDetails() = runTest {
        val provider = FakeExtension("metadata-only", ProviderResult.Success(emptyList()))
        assertIs<ProviderResult.Failure>(provider.searchManga("query"))
        assertIs<ProviderResult.Failure>(provider.getMangaDetails("10"))
        assertIs<ProviderResult.Failure>(provider.getAnimeDetails("10"))
    }

    @Test
    fun disabledProviderIsRemovedFromRuntimeUntilEnabledAgain() = runTest {
        val registry = ExtensionRegistry(listOf(
            FakeExtension("toggle-test", ProviderResult.Success(listOf(media(1, MediaIdProvider.ANILIST))))
        ))
        val revision = registry.revision.value
        registry.setEnabled("toggle-test", false)
        assertTrue(registry.revision.value > revision)
        assertTrue(registry.enabledExtensions().isEmpty())
        assertIs<ProviderResult.Failure>(registry.searchAnime("toggle-test", "query"))

        registry.setEnabled("toggle-test", true)
        assertEquals(listOf("toggle-test"), registry.enabledExtensions().map { it.id })
        assertIs<ProviderResult.Success<List<Media>>>(registry.searchAnime("toggle-test", "query"))
    }

    private fun media(id: Long, provider: MediaIdProvider) = Media(
        id = id.toString(),
        externalIds = setOf(ExternalMediaId(provider, id))
    )

    private class FakeExtension(
        override val manifest: Extension,
        private val result: ProviderResult<List<Media>>
    ) : MediaExtension {
        constructor(id: String, result: ProviderResult<List<Media>>) : this(
            Extension(id, id, "1", type = ExtensionType.ANIME), result
        )

        override val capabilities = setOf(ExtensionCapability.SEARCH_ANIME)
        override suspend fun searchAnime(query: String): ProviderResult<List<Media>> = result
    }

    private class TestContentExtension : MediaExtension {
        override val manifest = Extension("test-content", "Test Content", "1", type = ExtensionType.ANIME)
        override val capabilities = setOf(
            ExtensionCapability.EPISODES,
            ExtensionCapability.CHAPTERS,
            ExtensionCapability.SOURCE_RESOLUTION
        )
        override suspend fun getEpisodes(mediaId: String) = ProviderResult.Success(listOf(Episode("s1e1", 1f)))
        override suspend fun getChapters(mediaId: String) = ProviderResult.Success(listOf(Chapter("c1", 1f)))
        override suspend fun resolveSource(reference: ProviderMediaReference) =
            ProviderResult.Success(listOf(ResolvedMediaSource("https://media.example/episode-1.m3u8", "application/vnd.apple.mpegurl")))
    }
}


