package com.crimson.touch.core.repository

import com.crimson.touch.core.model.Media
import com.crimson.touch.core.model.MediaType
import com.crimson.touch.core.network.anilist.AniListApi
import com.crimson.touch.core.network.anilist.AniListError
import com.crimson.touch.core.network.anilist.AniListResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DetailMedia(
    val anilistId: Long,
    val type: MediaType,
    val titleEnglish: String?,
    val titleRomaji: String?,
    val titleNative: String?,
    val synonyms: List<String> = emptyList(),
    val format: String?,
    val status: String?,
    val episodes: Int?,
    val chapters: Int?,
    val volumes: Int?,
    val season: String?,
    val seasonYear: Int?,
    val studios: List<String>,
    val genres: List<String>,
    val score: Float?,
    val popularity: Int?,
    val description: String,
    val coverImageUrl: String?,
    val bannerImageUrl: String?,
    val nextAiring: HomeNextAiring?,
    val sourceMaterial: String?
) {
    val isManga: Boolean get() = type == MediaType.MANGA || type == MediaType.NOVEL
    val displayTitle: String
        get() = titleEnglish?.takeIf(String::isNotBlank)
            ?: titleRomaji?.takeIf(String::isNotBlank)
            ?: titleNative?.takeIf(String::isNotBlank)
            ?: "Untitled"

    fun toMedia(): com.crimson.touch.core.model.Media = com.crimson.touch.core.model.Media(
        id = anilistId.toString(),
        anilistId = anilistId,
        type = type,
        title = com.crimson.touch.core.model.MediaTitle(english = titleEnglish, romaji = titleRomaji, native = titleNative),
        coverImage = com.crimson.touch.core.model.MediaCoverImage(large = coverImageUrl),
        bannerImage = bannerImageUrl,
        format = format,
        episodes = episodes,
        chapters = chapters,
        volumes = volumes,
        description = description
    )
}

sealed interface DetailUiState {
    data object Loading : DetailUiState
    data class Success(val media: DetailMedia) : DetailUiState
    data class Error(val message: String, val retry: Boolean = true) : DetailUiState
}

fun interface DetailCatalog {
    suspend fun getDetails(anilistId: Long): AniListResult<Media?>
}

class AniListDetailCatalog(private val api: AniListApi) : DetailCatalog {
    override suspend fun getDetails(anilistId: Long) = api.getMediaDetailsResult(anilistId)
}

/** Shared state holder with a per-ID in-memory success cache and cancellation-safe updates. */
class DetailDataStateHolder(
    private val scope: CoroutineScope,
    private val catalog: DetailCatalog,
    private val nowMillis: () -> Long,
    private val cacheMillis: Long = 120_000L
) {
    private data class Cached(val media: DetailMedia, val loadedAt: Long)

    private val _state = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
    val state: StateFlow<DetailUiState> = _state.asStateFlow()
    private val cache = mutableMapOf<Long, Cached>()
    private var currentId: Long? = null
    private var job: Job? = null

    fun load(anilistId: Long, force: Boolean = false): Job? {
        if (anilistId <= 0L) {
            _state.value = DetailUiState.Error("Invalid AniList ID.")
            return null
        }
        currentId = anilistId
        val cached = cache[anilistId]
        if (!force && cached != null && nowMillis() - cached.loadedAt in 0..cacheMillis) {
            _state.value = DetailUiState.Success(cached.media)
            return null
        }
        if (cached != null) cache.remove(anilistId)
        job?.cancel()
        _state.value = DetailUiState.Loading
        job = scope.launch {
            try {
                when (val result = catalog.getDetails(anilistId)) {
                    is AniListResult.Success -> {
                        val media = result.value
                        val detail = when {
                            media == null -> null
                            media.isAdult -> null
                            else -> media.toDetailMedia()
                        }
                        if (currentId == anilistId) {
                            if (detail == null) {
                                _state.value = DetailUiState.Error("This title is not available.")
                            } else {
                                cache[anilistId] = Cached(detail, nowMillis())
                                _state.value = DetailUiState.Success(detail)
                            }
                        }
                    }
                    is AniListResult.Failure -> if (currentId == anilistId) {
                        _state.value = DetailUiState.Error(result.error.message())
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Throwable) {
                if (currentId == anilistId) {
                    _state.value = DetailUiState.Error(failure.message?.takeIf(String::isNotBlank) ?: "Unable to load this title.")
                }
            }
        }
        return job
    }

    fun retry(): Job? = currentId?.let { load(it, force = true) }
}

private fun Media.toDetailMedia() = DetailMedia(
    anilistId = anilistId ?: id.toLongOrNull() ?: 0L,
    type = type,
    titleEnglish = title.english,
    titleRomaji = title.romaji,
    titleNative = title.native,
    synonyms = synonyms,
    format = format,
    status = status?.name?.replace('_', ' '),
    episodes = episodes,
    chapters = chapters,
    volumes = volumes,
    season = season,
    seasonYear = seasonYear,
    studios = studios,
    genres = genres,
    score = (meanScore ?: averageScore)?.coerceIn(0, 100)?.div(10f),
    popularity = popularity,
    description = description.orEmpty().htmlToPlainText().replace(Regex("\\n{3,}"), "\n\n").trim(),
    coverImageUrl = coverImage.extraLarge?.takeIf(String::isNotBlank)
        ?: coverImage.large?.takeIf(String::isNotBlank) ?: coverImage.medium?.takeIf(String::isNotBlank),
    bannerImageUrl = bannerImage?.takeIf(String::isNotBlank),
    nextAiring = nextAiringEpisode?.let { airing ->
        val episode = airing.episode
        val airTime = airing.airingAt
        if (episode != null && airTime != null) HomeNextAiring(episode, airTime) else null
    },
    sourceMaterial = sourceMaterial
)

private fun AniListError.message(): String = when (this) {
    AniListError.AuthenticationRequired -> "Authentication is required."
    is AniListError.ApiError -> messages.firstOrNull() ?: "AniList returned an error${httpStatus?.let { " ($it)" } ?: ""}."
    AniListError.NetworkFailure -> "Unable to reach AniList."
    AniListError.Timeout -> "AniList request timed out."
    is AniListError.MalformedResponse -> detail
    is AniListError.InvalidRequest -> detail
}
