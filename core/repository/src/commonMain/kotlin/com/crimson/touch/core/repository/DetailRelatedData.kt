package com.crimson.touch.core.repository

import com.crimson.touch.core.network.anilist.AniListApi
import com.crimson.touch.core.network.anilist.AniListCharacter
import com.crimson.touch.core.network.anilist.AniListRecommendation
import com.crimson.touch.core.network.anilist.AniListRelatedMedia
import com.crimson.touch.core.network.anilist.AniListResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DetailCharacter(
    val id: Long, val name: String, val imageUrl: String?, val role: String,
    val voiceActorName: String? = null, val voiceActorImageUrl: String? = null
)
data class DetailRelatedMedia(val item: HomeMediaItem, val relationType: String?)

sealed interface LazyDetailSection<out T> {
    data object NotRequested : LazyDetailSection<Nothing>
    data object Loading : LazyDetailSection<Nothing>
    data class Success<T>(val data: T) : LazyDetailSection<T>
    data class Error(val message: String) : LazyDetailSection<Nothing>
}

interface DetailSupplementCatalog {
    suspend fun characters(id: Long, anime: Boolean): AniListResult<List<AniListCharacter>>
    suspend fun relations(id: Long): AniListResult<List<AniListRelatedMedia>>
    suspend fun recommendations(id: Long): AniListResult<List<AniListRecommendation>>
}

class AniListDetailSupplementCatalog(private val api: AniListApi) : DetailSupplementCatalog {
    override suspend fun characters(id: Long, anime: Boolean) = api.getCharactersResult(id, anime)
    override suspend fun relations(id: Long) = api.getRelatedMediaResult(id)
    override suspend fun recommendations(id: Long) = api.getRecommendationsResult(id)
}

/** Lazy, independently cached supplementary data for the Detail tabs. */
class DetailSupplementStateHolder(
    private val scope: CoroutineScope,
    private val catalog: DetailSupplementCatalog,
    private val nowMillis: () -> Long,
    private val cacheMillis: Long = 120_000L
) {
    private data class Cached<T>(val value: T, val at: Long)
    private val _characters = MutableStateFlow<LazyDetailSection<List<DetailCharacter>>>(LazyDetailSection.NotRequested)
    private val _relations = MutableStateFlow<LazyDetailSection<List<DetailRelatedMedia>>>(LazyDetailSection.NotRequested)
    private val _recommendations = MutableStateFlow<LazyDetailSection<List<HomeMediaItem>>>(LazyDetailSection.NotRequested)
    val characters: StateFlow<LazyDetailSection<List<DetailCharacter>>> = _characters.asStateFlow()
    val relations: StateFlow<LazyDetailSection<List<DetailRelatedMedia>>> = _relations.asStateFlow()
    val recommendations: StateFlow<LazyDetailSection<List<HomeMediaItem>>> = _recommendations.asStateFlow()
    private val characterCache = mutableMapOf<Pair<Long, Boolean>, Cached<List<DetailCharacter>>>()
    private val relationCache = mutableMapOf<Long, Cached<List<DetailRelatedMedia>>>()
    private val recommendationCache = mutableMapOf<Long, Cached<List<HomeMediaItem>>>()
    private var id: Long? = null
    private var anime = true
    private var characterJob: Job? = null
    private var relationJob: Job? = null
    private var recommendationJob: Job? = null

    fun selectMedia(mediaId: Long, isAnime: Boolean) {
        if (id == mediaId && anime == isAnime) return
        characterJob?.cancel(); relationJob?.cancel(); recommendationJob?.cancel()
        id = mediaId; anime = isAnime
        _characters.value = LazyDetailSection.NotRequested
        _relations.value = LazyDetailSection.NotRequested
        _recommendations.value = LazyDetailSection.NotRequested
    }

    fun loadCharacters(force: Boolean = false) {
        val current = id ?: return
        val key = current to anime
        if (!force) characterCache[key]?.takeIf { nowMillis() - it.at in 0..cacheMillis }?.let { _characters.value = LazyDetailSection.Success(it.value); return }
        characterJob?.cancel(); _characters.value = LazyDetailSection.Loading
        characterJob = scope.launch {
            try { when (val result = catalog.characters(current, anime)) {
                is AniListResult.Success -> result.value.map { it.toDetailCharacter() }.let { data -> if (id == current) { characterCache[key] = Cached(data, nowMillis()); _characters.value = LazyDetailSection.Success(data) } }
                is AniListResult.Failure -> if (id == current) _characters.value = LazyDetailSection.Error(result.error.message())
            } } catch (cancelled: CancellationException) { throw cancelled } catch (failure: Throwable) { if (id == current) _characters.value = LazyDetailSection.Error(failure.message ?: "Unable to load characters.") }
        }
    }

    fun loadRelated(force: Boolean = false) {
        val current = id ?: return
        val cachedRelations = if (!force) relationCache[current]?.takeIf { nowMillis() - it.at in 0..cacheMillis } else null
        if (cachedRelations != null) _relations.value = LazyDetailSection.Success(cachedRelations.value) else {
            relationJob?.cancel(); _relations.value = LazyDetailSection.Loading
            relationJob = scope.launch {
                try { when (val result = catalog.relations(current)) {
                    is AniListResult.Success -> result.value.map { it.toDetailRelated() }.let { data -> if (id == current) { relationCache[current] = Cached(data, nowMillis()); _relations.value = LazyDetailSection.Success(data) } }
                    is AniListResult.Failure -> if (id == current) _relations.value = LazyDetailSection.Error(result.error.message())
                } } catch (cancelled: CancellationException) { throw cancelled } catch (failure: Throwable) { if (id == current) _relations.value = LazyDetailSection.Error(failure.message ?: "Unable to load relations.") }
            }
        }
        loadRecommendations(force)
    }

    fun retryCharacters() = loadCharacters(force = true)
    fun retryRelations() = loadRelated(force = true)
    fun retryRecommendations() = loadRecommendations(force = true)

    private fun loadRecommendations(force: Boolean) {
        val current = id ?: return
        val cached = if (!force) recommendationCache[current]?.takeIf { nowMillis() - it.at in 0..cacheMillis } else null
        if (cached != null) { _recommendations.value = LazyDetailSection.Success(cached.value); return }
        recommendationJob?.cancel(); _recommendations.value = LazyDetailSection.Loading
        recommendationJob = scope.launch {
            try { when (val result = catalog.recommendations(current)) {
                is AniListResult.Success -> result.value.take(12).map { it.toHomeItem() }.let { data -> if (id == current) { recommendationCache[current] = Cached(data, nowMillis()); _recommendations.value = LazyDetailSection.Success(data) } }
                is AniListResult.Failure -> if (id == current) _recommendations.value = LazyDetailSection.Error(result.error.message())
            } } catch (cancelled: CancellationException) { throw cancelled } catch (failure: Throwable) { if (id == current) _recommendations.value = LazyDetailSection.Error(failure.message ?: "Unable to load recommendations.") }
        }
    }
    suspend fun awaitLoaded() { listOfNotNull(characterJob, relationJob, recommendationJob).forEach { it.join() } }
}

private fun AniListCharacter.toDetailCharacter() = DetailCharacter(id, name, imageUrl, role, voiceActorName, voiceActorImageUrl)
private fun AniListRelatedMedia.toDetailRelated() = DetailRelatedMedia(toHomeItem(), relationType)
private fun AniListRelatedMedia.toHomeItem() = HomeMediaItem(anilistId, titleEnglish, titleRomaji, titleNative, format, null, null, score, coverImageUrl, null, emptyList(), "", null)
private fun AniListRecommendation.toHomeItem() = HomeMediaItem(anilistId, titleEnglish, titleRomaji, titleNative, format, null, null, score, coverImageUrl, null, emptyList(), "", null)

private fun com.crimson.touch.core.network.anilist.AniListError.message(): String = when (this) {
    com.crimson.touch.core.network.anilist.AniListError.AuthenticationRequired -> "Authentication is required."
    is com.crimson.touch.core.network.anilist.AniListError.ApiError -> messages.firstOrNull() ?: "AniList returned an error."
    com.crimson.touch.core.network.anilist.AniListError.NetworkFailure -> "Unable to reach AniList."
    com.crimson.touch.core.network.anilist.AniListError.Timeout -> "AniList request timed out."
    is com.crimson.touch.core.network.anilist.AniListError.MalformedResponse -> detail
    is com.crimson.touch.core.network.anilist.AniListError.InvalidRequest -> detail
}
