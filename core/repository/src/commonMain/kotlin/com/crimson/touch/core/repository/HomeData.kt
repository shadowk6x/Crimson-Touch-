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
import kotlinx.coroutines.joinAll

data class HomeCalendarDate(val year: Int, val month: Int, val day: Int)
enum class AniListSeason { WINTER, SPRING, SUMMER, FALL }
data class SeasonYear(val season: AniListSeason, val year: Int)

fun currentAniListSeason(date: HomeCalendarDate): SeasonYear = when (date.month) {
    1, 2 -> SeasonYear(AniListSeason.WINTER, date.year)
    3, 4, 5 -> SeasonYear(AniListSeason.SPRING, date.year)
    6, 7, 8 -> SeasonYear(AniListSeason.SUMMER, date.year)
    9, 10, 11 -> SeasonYear(AniListSeason.FALL, date.year)
    12 -> SeasonYear(AniListSeason.WINTER, date.year + 1)
    else -> SeasonYear(AniListSeason.WINTER, date.year)
}

data class HomeNextAiring(val episode: Int, val airTimeEpoch: Long)
data class HomeMediaItem(
    val anilistId: Long,
    val titleEnglish: String?,
    val titleRomaji: String?,
    val titleNative: String?,
    val format: String?,
    val episodes: Int?,
    val seasonYear: Int?,
    val score: Float?,
    val coverImageUrl: String?,
    val bannerImageUrl: String?,
    val genres: List<String>,
    val description: String,
    val nextAiring: HomeNextAiring?
) {
    val displayTitle: String get() = titleEnglish?.takeIf(String::isNotBlank)
        ?: titleRomaji?.takeIf(String::isNotBlank) ?: titleNative?.takeIf(String::isNotBlank) ?: "Untitled"
}

data class HomeHero(val media: HomeMediaItem, val imageUrl: String?)
const val HOME_HERO_COUNT = 6
data class HomeQuote(val text: String, val character: String, val series: String)
enum class HomeSection { Hero, Trending, PopularManga }

sealed interface HomeSectionState<out T> {
    data object Loading : HomeSectionState<Nothing>
    data class Success<T>(val data: T) : HomeSectionState<T>
    data class Error(val message: String, val retry: HomeSection) : HomeSectionState<Nothing>
}

data class HomeUiState(
    val hero: HomeSectionState<List<HomeHero>> = HomeSectionState.Loading,
    val trending: HomeSectionState<List<HomeMediaItem>> = HomeSectionState.Loading,
    val popularManga: HomeSectionState<List<HomeMediaItem>> = HomeSectionState.Loading,
    val quote: HomeQuote = homeQuotes.first()
)

interface HomeCatalog {
    suspend fun featuredTrending(): AniListResult<List<Media>>
    suspend fun trendingThisSeason(season: AniListSeason, year: Int): AniListResult<List<Media>>
    suspend fun popularManga(): AniListResult<List<Media>>
}

class AniListHomeCatalog(private val api: AniListApi) : HomeCatalog {
    override suspend fun featuredTrending() = api.getHomeTrendingResult(perPage = 50)
    override suspend fun trendingThisSeason(season: AniListSeason, year: Int) =
        api.getHomeTrendingThisSeasonResult(season.name, year, perPage = 20)
    override suspend fun popularManga() = api.getHomePopularMangaResult(perPage = 20)
}

/** Shared StateFlow holder. Independent jobs keep section failures isolated. */
class HomeDataStateHolder(
    private val scope: CoroutineScope,
    private val catalog: HomeCatalog,
    private val today: () -> HomeCalendarDate,
    private val nowMillis: () -> Long,
    private val cacheMillis: Long = 120_000L
) {
    private val _state = MutableStateFlow(HomeUiState(quote = quoteFor(today())))
    val state: StateFlow<HomeUiState> = _state.asStateFlow()
    private val jobs = mutableMapOf<HomeSection, Job>()
    private val loadedAt = mutableMapOf<HomeSection, Long>()

    init { loadAll() }

    fun loadAll(force: Boolean = false) {
        load(HomeSection.Hero, force)
        load(HomeSection.Trending, force)
        load(HomeSection.PopularManga, force)
    }

    fun retry(section: HomeSection): Job? {
        load(section, force = true)
        return jobs[section]
    }

    suspend fun awaitSections() {
        jobs.values.toList().joinAll()
    }

    private fun load(section: HomeSection, force: Boolean) {
        if (!force && isFresh(section)) return
        jobs[section]?.cancel()
        setLoading(section)
        jobs[section] = scope.launch {
            when (section) {
                HomeSection.Hero -> loadSection(section, { catalog.featuredTrending().mapSuccess(::selectFeaturedHeroes) }) {
                    _state.value = _state.value.copy(hero = it)
                }
                HomeSection.Trending -> loadSection(section, {
                    val season = currentAniListSeason(today())
                    catalog.trendingThisSeason(season.season, season.year).mapSuccess { media -> media.filterNot(Media::isAdult).map(Media::toHomeItem) }
                }) { _state.value = _state.value.copy(trending = it) }
                HomeSection.PopularManga -> loadSection(section, {
                    catalog.popularManga().mapSuccess { media ->
                        media.filterNot(Media::isAdult).sortedByDescending { it.popularity ?: 0 }.map(Media::toHomeItem)
                    }
                }) { _state.value = _state.value.copy(popularManga = it) }
            }
        }
    }

    private suspend fun <T> loadSection(
        section: HomeSection,
        fetch: suspend () -> AniListResult<T>,
        publish: (HomeSectionState<T>) -> Unit
    ) {
        try {
            when (val result = fetch()) {
                is AniListResult.Success -> {
                    publish(HomeSectionState.Success(result.value))
                    loadedAt[section] = nowMillis()
                }
                is AniListResult.Failure -> publish(HomeSectionState.Error(result.error.message(), section))
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Throwable) {
            publish(HomeSectionState.Error(failure.message?.takeIf(String::isNotBlank) ?: "Unable to load this section.", section))
        }
    }

    private fun isFresh(section: HomeSection): Boolean {
        val loaded = loadedAt[section] ?: return false
        val age = nowMillis() - loaded
        if (age in 0..cacheMillis) return true
        loadedAt.remove(section)
        return false
    }

    private fun setLoading(section: HomeSection) {
        _state.value = when (section) {
            HomeSection.Hero -> _state.value.copy(hero = HomeSectionState.Loading)
            HomeSection.Trending -> _state.value.copy(trending = HomeSectionState.Loading)
            HomeSection.PopularManga -> _state.value.copy(popularManga = HomeSectionState.Loading)
        }
    }
}

private fun <T, R> AniListResult<T>.mapSuccess(transform: (T) -> R): AniListResult<R> = when (this) {
    is AniListResult.Success -> AniListResult.Success(transform(value))
    is AniListResult.Failure -> this
}

private fun AniListError.message(): String = when (this) {
    AniListError.AuthenticationRequired -> "Authentication is required."
    is AniListError.ApiError -> messages.firstOrNull() ?: "AniList returned an error${httpStatus?.let { " ($it)" } ?: ""}."
    AniListError.NetworkFailure -> "Unable to reach AniList."
    AniListError.Timeout -> "AniList request timed out."
    is AniListError.MalformedResponse -> detail
    is AniListError.InvalidRequest -> detail
}

fun Media.toHomeItem() = HomeMediaItem(
    anilistId = anilistId ?: id.toLongOrNull() ?: 0L,
    titleEnglish = title.english,
    titleRomaji = title.romaji,
    titleNative = title.native,
    format = format,
    episodes = episodes,
    seasonYear = seasonYear,
    score = (meanScore ?: averageScore)?.let { it.coerceIn(0, 100) / 10f },
    coverImageUrl = coverUrl(this),
    bannerImageUrl = bannerImage?.takeIf(String::isNotBlank),
    genres = genres,
    description = description.orEmpty().htmlToPlainText(),
    nextAiring = nextAiringEpisode?.let { airing ->
        val episode = airing.episode
        val airTime = airing.airingAt
        if (episode != null && airTime != null) HomeNextAiring(episode, airTime) else null
    }
)

fun selectFeaturedHeroes(items: List<Media>): List<HomeHero> {
    val eligible = items.filterNot(Media::isAdult)
    val banners = eligible.filter { !it.bannerImage.isNullOrBlank() }.take(HOME_HERO_COUNT)
    val selected = if (banners.size < 3) {
        val needed = 3 - banners.size
        banners + eligible.asSequence()
            .filter { it.bannerImage.isNullOrBlank() && !coverUrl(it).isNullOrBlank() }
            .take(needed)
            .toList()
    } else {
        banners
    }
    return selected.map { media ->
        HomeHero(media.toHomeItem(), media.bannerImage?.takeIf(String::isNotBlank) ?: coverUrl(media))
    }
}

private fun coverUrl(media: Media): String? = media.coverImage.extraLarge
    ?.takeIf(String::isNotBlank) ?: media.coverImage.large?.takeIf(String::isNotBlank)
    ?: media.coverImage.medium?.takeIf(String::isNotBlank)

fun String.htmlToPlainText(): String = replace(Regex("(?i)<br\\s*/?>"), "\n")
    .replace(Regex("(?i)</p\\s*>"), "\n\n")
    .replace(Regex("<[^>]*>"), "")
    .replace("&nbsp;", " ").replace("&#160;", " ")
    .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
    .replace("&quot;", "\"").replace("&#39;", "'").replace("&apos;", "'")
    .replace(Regex("&#(\\d+);")) { match -> match.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: match.value }
    .replace(Regex("&#x([0-9a-fA-F]+);")) { match -> match.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: match.value }
    .replace(Regex("[ \\t]+\\n"), "\n").trim()

private val homeQuotes = listOf(
    HomeQuote("Believe it!", "Naruto Uzumaki", "Naruto"),
    HomeQuote("I want to live!", "Nico Robin", "One Piece"),
    HomeQuote("Plus Ultra!", "All Might", "My Hero Academia"),
    HomeQuote("Tatakae.", "Eren Yeager", "Attack on Titan"),
    HomeQuote("I am a hero.", "Saitama", "One-Punch Man"),
    HomeQuote("Set your heart ablaze.", "Kyojuro Rengoku", "Demon Slayer"),
    HomeQuote("I will become the Wizard King!", "Asta", "Black Clover"),
    HomeQuote("I have no enemies.", "Thorfinn", "Vinland Saga"),
    HomeQuote("I am atomic.", "Cid Kagenou", "The Eminence in Shadow"),
    HomeQuote("Yare yare daze.", "Jotaro Kujo", "JoJo's Bizarre Adventure"),
    HomeQuote("I choose you!", "Ash Ketchum", "Pokémon"),
    HomeQuote("I'll take a potato chip... and eat it!", "Light Yagami", "Death Note"),
    HomeQuote("The world is not beautiful, therefore it is.", "Kino", "Kino's Journey"),
    HomeQuote("I am going to be King of the Pirates!", "Monkey D. Luffy", "One Piece"),
    HomeQuote("I'll leave tomorrow's problems to tomorrow's me.", "Saitama", "One-Punch Man"),
    HomeQuote("It's not the face that makes someone a monster.", "Lao G", "One Piece"),
    HomeQuote("Whatever happens, happens.", "Spike Spiegel", "Cowboy Bebop"),
    HomeQuote("I am mad scientist. It's so cool!", "Rintaro Okabe", "Steins;Gate")
)

private fun quoteFor(date: HomeCalendarDate): HomeQuote {
    val daysBeforeMonth = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
    val dayOfYear = daysBeforeMonth.getOrElse((date.month - 1).coerceIn(0, 11)) { 0 } + date.day
    return homeQuotes[((date.year * 367 + dayOfYear) % homeQuotes.size).let { if (it < 0) it + homeQuotes.size else it }]
}
