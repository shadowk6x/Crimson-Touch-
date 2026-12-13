package com.crimson.touch.core.network.anilist

import com.crimson.touch.core.model.AiringSchedule
import com.crimson.touch.core.model.FilterOptions
import com.crimson.touch.core.model.ExternalMediaId
import com.crimson.touch.core.model.FuzzyDate
import com.crimson.touch.core.model.MediaIdProvider
import com.crimson.touch.core.model.Media
import com.crimson.touch.core.model.MediaCoverImage
import com.crimson.touch.core.model.MediaListEntry
import com.crimson.touch.core.model.MediaRelation
import com.crimson.touch.core.model.MediaRelationTarget
import com.crimson.touch.core.model.MediaRelationType
import com.crimson.touch.core.model.MediaStatus
import com.crimson.touch.core.model.MediaTag
import com.crimson.touch.core.model.MediaTitle
import com.crimson.touch.core.model.MediaType
import com.crimson.touch.core.model.MediaListStatus
import com.crimson.touch.core.model.User
import com.crimson.touch.core.model.UserStats
import com.crimson.touch.core.model.AniListMediaStatistics
import com.crimson.touch.core.model.FormatBreakdown
import com.crimson.touch.core.model.UserActivityHistoryPoint
import com.crimson.touch.core.model.UserGenreStatistic
import com.crimson.touch.core.model.UserScoreStatistic
import com.crimson.touch.core.model.UserStatusStatistic
import com.crimson.touch.core.model.UserProgress
import com.crimson.touch.core.model.UserActivity
import com.crimson.touch.core.model.ActivityType
import com.crimson.touch.core.network.createHttpClient
import com.crimson.touch.core.network.model.GraphQLRequest
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.client.request.header
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.Clock
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlin.math.roundToInt

data class AniListCharacter(
    val id: Long,
    val name: String,
    val imageUrl: String?,
    val role: String,
    val voiceActorName: String? = null,
    val voiceActorImageUrl: String? = null
)

data class AniListUserListOptions(
    val animeCustomLists: List<String> = emptyList(),
    val mangaCustomLists: List<String> = emptyList(),
    val animeAdvancedScoring: List<String> = emptyList(),
    val mangaAdvancedScoring: List<String> = emptyList(),
    val animeAdvancedScoringEnabled: Boolean = false,
    val mangaAdvancedScoringEnabled: Boolean = false
)

data class AniListRelatedMedia(
    val anilistId: Long,
    val relationType: String?,
    val titleEnglish: String?,
    val titleRomaji: String?,
    val titleNative: String?,
    val format: String?,
    val score: Float?,
    val coverImageUrl: String?
) {
    val title: String get() = titleEnglish?.takeIf(String::isNotBlank)
        ?: titleRomaji?.takeIf(String::isNotBlank) ?: titleNative?.takeIf(String::isNotBlank) ?: "Untitled"
}

data class AniListRecommendation(
    val anilistId: Long,
    val titleEnglish: String?,
    val titleRomaji: String?,
    val titleNative: String?,
    val format: String?,
    val score: Float?,
    val coverImageUrl: String?
) {
    val title: String get() = titleEnglish?.takeIf(String::isNotBlank)
        ?: titleRomaji?.takeIf(String::isNotBlank) ?: titleNative?.takeIf(String::isNotBlank) ?: "Untitled"
}

data class AniListStaffMember(
    val id: Long,
    val name: String,
    val role: String,
    val imageUrl: String?
)

data class AniListMediaExtras(
    val trailerId: String? = null,
    val trailerSite: String? = null,
    val startYear: Int? = null,
    val startMonth: Int? = null,
    val startDay: Int? = null,
    val countryOfOrigin: String? = null,
    val staff: List<AniListStaffMember> = emptyList()
)

data class AniListMediaPage(val media: List<Media>, val hasNextPage: Boolean, val totalPages: Int? = null)
data class AniListAiringScheduleEntry(
    val media: Media,
    val airingAt: Long,
    val episode: Int?
)
data class AniListAiringSchedulePage(
    val schedules: List<AniListAiringScheduleEntry>,
    val hasNextPage: Boolean
)
data class AniListUserProfileData(
    val user: User,
    val favouriteAnime: List<Media>,
    val favouriteManga: List<Media>
)
data class AniListConnectionUser(
    val id: Long,
    val name: String,
    val avatar: String? = null,
    val isFollowing: Boolean = false,
    val isFollower: Boolean = false,
    val isFollowRequested: Boolean = false
)
enum class AniListConnectionDirection { FOLLOWING, FOLLOWERS }
data class AniListConnectionsPage(
    val users: List<AniListConnectionUser>,
    val total: Int?,
    val hasNextPage: Boolean
)
data class AniListUserSearchPage(val users: List<AniListConnectionUser>, val hasNextPage: Boolean)
data class AniListUserActivityPage(
    val activities: List<UserActivity>,
    val hasNextPage: Boolean
)
data class AniListActivityUser(val id: Long, val name: String, val avatar: String? = null)
data class AniListActivityReply(val id: Long, val text: String, val createdAt: Long, val user: AniListActivityUser)
data class AniListActivityEngagement(
    val likes: List<AniListActivityUser>,
    val replies: List<AniListActivityReply>,
    val likeCount: Int,
    val replyCount: Int,
    val isLiked: Boolean
)
enum class AniListNotificationFeed { FOLLOWING, MEDIA }
data class AniListNotification(
    val id: Long,
    val type: String,
    val context: String,
    val createdAt: Long,
    val userId: Long? = null,
    val userName: String? = null,
    val userAvatar: String? = null,
    val mediaId: Long? = null,
    val mediaTitle: String? = null,
    val mediaCover: String? = null,
    val mediaType: MediaType? = null,
    val mediaIsAdult: Boolean = false,
    val episode: Int? = null,
    val reason: String? = null,
    val deletedMediaTitle: String? = null,
    val activityId: Long? = null
)
data class AniListNotificationPage(
    val notifications: List<AniListNotification>,
    val hasNextPage: Boolean
)
data class AniListOfficialNewsItem(
    val id: Long,
    val title: String,
    val body: String,
    val createdAt: Long,
    val updatedAt: Long,
    val replyCount: Int,
    val isSticky: Boolean,
    val siteUrl: String?,
    val authorName: String?
)
data class AniListOfficialNewsPage(val items: List<AniListOfficialNewsItem>, val hasNextPage: Boolean)
data class AniListFavorites(val anime: List<Media>, val manga: List<Media>)

data class AniListBrowseQuery(
    val type: MediaType,
    val search: String? = null,
    val genres: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val year: Int? = null,
    val season: String? = null,
    val format: String? = null,
    val status: String? = null,
    val sort: String = "TRENDING_DESC",
    val page: Int = 1,
    val perPage: Int = 30,
    /** `true` returns adult titles, `false` non-adult titles, and `null` both. */
    val includeAdult: Boolean? = false
)

private class AniListBrowseResultCache {
    private companion object {
        const val TTL_MILLIS = 5 * 60_000L
        const val MAX_ENTRIES = 80
    }

    private data class Entry(val savedAtMillis: Long, val page: AniListMediaPage)

    private val mutex = Mutex()
    private val entries = linkedMapOf<AniListBrowseQuery, Entry>()

    suspend fun get(query: AniListBrowseQuery): AniListMediaPage? = mutex.withLock {
        val now = Clock.System.now().toEpochMilliseconds()
        val entry = entries[query] ?: return@withLock null
        if (now - entry.savedAtMillis >= TTL_MILLIS) {
            entries.remove(query)
            null
        } else {
            entry.page
        }
    }

    suspend fun put(query: AniListBrowseQuery, page: AniListMediaPage) = mutex.withLock {
        val now = Clock.System.now().toEpochMilliseconds()
        entries.entries.removeAll { now - it.value.savedAtMillis >= TTL_MILLIS }
        entries.remove(query)
        entries[query] = Entry(now, page)
        while (entries.size > MAX_ENTRIES) {
            val oldestKey = entries.keys.firstOrNull() ?: break
            entries.remove(oldestKey)
        }
    }
}

data class AniListTagOption(
    val name: String,
    val category: String? = null,
    val isAdult: Boolean = false
)

class AniListApi(
    private val client: HttpClient = createHttpClient()
) {
    private val endpoint = "https://graphql.anilist.co"
    private val browseResultCache = AniListBrowseResultCache()

    suspend fun getMediaExtrasResult(id: Long): AniListResult<AniListMediaExtras> {
        if (id <= 0L || id > Int.MAX_VALUE) return AniListResult.Failure(AniListError.InvalidRequest("id must be a positive AniList media ID."))
        val query = """query { Media(id: $id, isAdult: false) {
            trailer { id site }
            startDate { year month day }
            countryOfOrigin
            staff(sort: RELEVANCE, perPage: 12) { edges { role node { id name { full } image { large medium } } } }
        } }"""
        val data = when (val result = executeQuery(GraphQLRequest(query, buildJsonObject {}))) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val media = data["Media"] as? JsonObject ?: return malformed("AniList extras response is missing media details.")
        val trailer = media["trailer"] as? JsonObject
        val startDate = media["startDate"] as? JsonObject
        val staffEdges = (((media["staff"] as? JsonObject)?.get("edges")) as? JsonArray).orEmpty()
        val staff = staffEdges.mapNotNull { raw ->
            val edge = raw as? JsonObject ?: return@mapNotNull null
            val node = edge["node"] as? JsonObject ?: return@mapNotNull null
            val staffId = (node["id"] as? JsonPrimitive)?.longOrNull ?: return@mapNotNull null
            val name = ((node["name"] as? JsonObject)?.get("full")).stringOrNull() ?: return@mapNotNull null
            AniListStaffMember(staffId, name, edge["role"].stringOrNull().orEmpty(), node.imageUrl())
        }
        return AniListResult.Success(
            AniListMediaExtras(
                trailerId = trailer?.get("id").stringOrNull(),
                trailerSite = trailer?.get("site").stringOrNull(),
                startYear = (startDate?.get("year") as? JsonPrimitive)?.intOrNull,
                startMonth = (startDate?.get("month") as? JsonPrimitive)?.intOrNull,
                startDay = (startDate?.get("day") as? JsonPrimitive)?.intOrNull,
                countryOfOrigin = media["countryOfOrigin"].stringOrNull(),
                staff = staff
            )
        )
    }

    suspend fun getBrowseMediaResult(filters: AniListBrowseQuery): AniListResult<AniListMediaPage> {
        if (filters.page < 1 || filters.perPage !in 1..50) return AniListResult.Failure(AniListError.InvalidRequest("page must be positive and perPage must be 1..50."))
        browseResultCache.get(filters)?.let { return AniListResult.Success(it) }
        val variables = buildJsonObject {
            put("type", JsonPrimitive(filters.type.name))
            put("page", JsonPrimitive(filters.page))
            put("perPage", JsonPrimitive(filters.perPage))
            filters.includeAdult?.let { put("isAdult", JsonPrimitive(it)) }
            filters.search?.takeIf(String::isNotBlank)?.let { put("search", JsonPrimitive(it)) }
            filters.genres.takeIf(List<String>::isNotEmpty)?.let { put("genreIn", JsonArray(it.map(::JsonPrimitive))) }
            filters.tags.takeIf(List<String>::isNotEmpty)?.let { put("tagIn", JsonArray(it.map(::JsonPrimitive))) }
            filters.year?.let { put("year", JsonPrimitive(it)) }
            filters.season?.let { put("season", JsonPrimitive(it)) }
            filters.format?.let { put("format", JsonPrimitive(it)) }
            filters.status?.let { put("status", JsonPrimitive(it)) }
            put("sort", JsonArray(listOf(JsonPrimitive(filters.sort))))
        }
        val data = when (val result = executeQuery(GraphQLRequest(AniListQueries.BROWSE_MEDIA_QUERY, variables))) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val pageObject = data["Page"] as? JsonObject ?: return malformed("AniList browse response is missing the Page object.")
        val rawItems = pageObject["media"] as? JsonArray ?: return malformed("AniList browse response is missing the media list.")
        val pageInfo = pageObject["pageInfo"] as? JsonObject
        val hasNext = (pageInfo?.get("hasNextPage") as? JsonPrimitive)?.booleanOrNull
            ?: return malformed("AniList browse response is missing page information.")
        val totalPages = (pageInfo?.get("lastPage") as? JsonPrimitive)?.intOrNull?.takeIf { it > 0 }
        val parsedResult = try {
            val media = rawItems.mapNotNull { raw ->
                val item = raw as? JsonObject ?: return@mapNotNull null
                filters.includeAdult?.let { adultOnly ->
                    val isAdult = (item["isAdult"] as? JsonPrimitive)?.booleanOrNull ?: false
                    if (isAdult != adultOnly) return@mapNotNull null
                }
                if ((item["id"] as? JsonPrimitive)?.longOrNull?.let { it > 0 } != true) return@mapNotNull null
                parseMediaItem(item)
            }
            AniListResult.Success(AniListMediaPage(media, hasNext, totalPages))
        } catch (cancelled: CancellationException) { throw cancelled } catch (_: Exception) {
            malformed("AniList returned malformed browse media.")
        }
        if (parsedResult is AniListResult.Success) {
            browseResultCache.put(filters, parsedResult.value)
        }
        return parsedResult
    }

    /** Loads AniList's scheduled anime episodes for a Unix-time range. */
    suspend fun getAiringSchedulesResult(
        startAt: Long,
        endAt: Long,
        page: Int = 1,
        perPage: Int = 50,
        includeAdult: Boolean = true
    ): AniListResult<AniListAiringSchedulePage> {
        if (startAt < 0L || endAt < startAt || page < 1 || perPage !in 1..50) {
            return AniListResult.Failure(AniListError.InvalidRequest("Airing schedule dates or pagination are invalid."))
        }
        val variables = buildJsonObject {
            put("page", JsonPrimitive(page))
            put("perPage", JsonPrimitive(perPage))
            put("startAt", JsonPrimitive(startAt))
            put("endAt", JsonPrimitive(endAt))
        }
        val data = when (val result = executeQuery(GraphQLRequest(AniListQueries.AIRING_SCHEDULES_QUERY, variables))) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val pageObject = data["Page"] as? JsonObject
            ?: return malformed("AniList airing schedule response is missing the Page object.")
        val pageInfo = pageObject["pageInfo"] as? JsonObject
            ?: return malformed("AniList airing schedule response is missing page information.")
        val hasNextPage = (pageInfo["hasNextPage"] as? JsonPrimitive)?.booleanOrNull
            ?: return malformed("AniList airing schedule response is missing page information.")
        val rawSchedules = pageObject["airingSchedules"] as? JsonArray
            ?: return malformed("AniList airing schedule response is missing the schedule list.")
        return try {
            val schedules = rawSchedules.mapNotNull { raw ->
                val item = raw as? JsonObject ?: return@mapNotNull null
                val airingAt = (item["airingAt"] as? JsonPrimitive)?.longOrNull ?: return@mapNotNull null
                val mediaObject = item["media"] as? JsonObject ?: return@mapNotNull null
                val media = parseMediaItem(mediaObject)
                if (media.anilistId == null || (!includeAdult && media.isAdult)) return@mapNotNull null
                AniListAiringScheduleEntry(
                    media = media,
                    airingAt = airingAt,
                    episode = (item["episode"] as? JsonPrimitive)?.intOrNull
                )
            }
            AniListResult.Success(AniListAiringSchedulePage(schedules, hasNextPage))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            malformed("AniList returned a malformed airing schedule.")
        }
    }

    suspend fun getGenreCollectionResult(includeAdult: Boolean = false): AniListResult<List<String>> {
        val data = when (val result = executeQuery(GraphQLRequest(AniListQueries.GENRE_COLLECTION_QUERY, buildJsonObject {}))) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val genres = data["GenreCollection"] as? JsonArray ?: return malformed("AniList genre collection is missing.")
        return AniListResult.Success(genres.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
            .filterNot { !includeAdult && it.equals("Hentai", ignoreCase = true) })
    }

    suspend fun getMediaTagCollectionResult(): AniListResult<List<AniListTagOption>> {
        val data = when (val result = executeQuery(GraphQLRequest(AniListQueries.MEDIA_TAG_COLLECTION_QUERY, buildJsonObject {}))) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val tags = data["MediaTagCollection"] as? JsonArray
            ?: return malformed("AniList media tag collection is missing.")
        return AniListResult.Success(tags.mapNotNull { raw ->
            val tag = raw as? JsonObject ?: return@mapNotNull null
            val name = tag["name"].stringOrNull()?.trim()?.takeIf(String::isNotEmpty) ?: return@mapNotNull null
            AniListTagOption(
                name = name,
                category = tag["category"].stringOrNull(),
                isAdult = (tag["isAdult"] as? JsonPrimitive)?.booleanOrNull ?: false
            )
        }.distinctBy { it.name.lowercase() }.sortedBy { it.name.lowercase() })
    }

    suspend fun getCharactersResult(id: Long, includeVoiceActors: Boolean): AniListResult<List<AniListCharacter>> {
        if (id <= 0L || id > Int.MAX_VALUE) return AniListResult.Failure(AniListError.InvalidRequest("id must be a positive AniList media ID."))
        val voiceActors = if (includeVoiceActors) "voiceActors(language: JAPANESE) { name { full } image { large medium } }" else ""
        val query = """query { Media(id: $id, isAdult: false) { characters(sort: [ROLE, RELEVANCE], perPage: 24) { edges { role node { id name { full } image { large medium } } $voiceActors } } } }"""
        val data = when (val result = executeQuery(GraphQLRequest(query, buildJsonObject {}))) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val edges = (((data["Media"] as? JsonObject)?.get("characters") as? JsonObject)?.get("edges") as? JsonArray)
            ?: return malformed("AniList characters response is missing the character list.")
        return try {
            AniListResult.Success(edges.mapNotNull { raw ->
                val edge = raw as? JsonObject ?: return@mapNotNull null
                val character = edge["node"] as? JsonObject ?: return@mapNotNull null
                val charId = (character["id"] as? JsonPrimitive)?.longOrNull ?: return@mapNotNull null
                val name = (character["name"] as? JsonObject)?.get("full").stringOrNull() ?: return@mapNotNull null
                val role = edge["role"].stringOrNull() ?: "BACKGROUND"
                val actors = (edge["voiceActors"] as? JsonArray).orEmpty()
                val actor = if (includeVoiceActors) actors.firstOrNull() as? JsonObject else null
                AniListCharacter(charId, name, character.imageUrl(), role,
                    (actor?.get("name") as? JsonObject)?.get("full").stringOrNull(), actor?.imageUrl())
            })
        } catch (cancelled: CancellationException) { throw cancelled } catch (_: Exception) {
            malformed("AniList returned malformed characters.")
        }
    }

    suspend fun getRelatedMediaResult(id: Long): AniListResult<List<AniListRelatedMedia>> {
        if (id <= 0L || id > Int.MAX_VALUE) return AniListResult.Failure(AniListError.InvalidRequest("id must be a positive AniList media ID."))
        val query = """query { Media(id: $id, isAdult: false) { relations { edges { relationType node { id isAdult type title { english romaji native } format meanScore averageScore coverImage { large medium } } } } } }"""
        val data = when (val result = executeQuery(GraphQLRequest(query, buildJsonObject {}))) { is AniListResult.Success -> result.value; is AniListResult.Failure -> return result }
        val edges = (((data["Media"] as? JsonObject)?.get("relations") as? JsonObject)?.get("edges") as? JsonArray)
            ?: return malformed("AniList relations response is missing the relations list.")
        return try { AniListResult.Success(edges.mapNotNull { raw ->
            val edge = raw as? JsonObject ?: return@mapNotNull null
            val node = edge["node"] as? JsonObject ?: return@mapNotNull null
            if ((node["isAdult"] as? JsonPrimitive)?.booleanOrNull == true) return@mapNotNull null
            node.toRelated(edge["relationType"].stringOrNull())
        }) } catch (cancelled: CancellationException) { throw cancelled } catch (_: Exception) { malformed("AniList returned malformed relations.") }
    }

    suspend fun getRecommendationsResult(id: Long): AniListResult<List<AniListRecommendation>> {
        if (id <= 0L || id > Int.MAX_VALUE) return AniListResult.Failure(AniListError.InvalidRequest("id must be a positive AniList media ID."))
        val query = """query { Media(id: $id, isAdult: false) { recommendations(sort: RATING_DESC, perPage: 12) { nodes { mediaRecommendation { id isAdult title { english romaji native } format meanScore averageScore coverImage { large medium } } } } } }"""
        val data = when (val result = executeQuery(GraphQLRequest(query, buildJsonObject {}))) { is AniListResult.Success -> result.value; is AniListResult.Failure -> return result }
        val nodes = (((data["Media"] as? JsonObject)?.get("recommendations") as? JsonObject)?.get("nodes") as? JsonArray)
            ?: return malformed("AniList recommendations response is missing the recommendations list.")
        return try { AniListResult.Success(nodes.mapNotNull { raw ->
            val node = raw as? JsonObject ?: return@mapNotNull null
            val item = node["mediaRecommendation"] as? JsonObject ?: return@mapNotNull null
            if ((item["isAdult"] as? JsonPrimitive)?.booleanOrNull == true) return@mapNotNull null
            item.toRelated(null)?.let { AniListRecommendation(it.anilistId, it.titleEnglish, it.titleRomaji, it.titleNative, it.format, it.score, it.coverImageUrl) }
        }.take(12)) } catch (cancelled: CancellationException) { throw cancelled } catch (_: Exception) { malformed("AniList returned malformed recommendations.") }
    }

    suspend fun getHomeTrendingThisSeasonResult(
        season: String,
        seasonYear: Int,
        page: Int = 1,
        perPage: Int = 20
    ): AniListResult<List<Media>> = queryHomeMedia(
        AniListQueries.HOME_TRENDING_SEASON_QUERY,
        page,
        perPage
    ) { put("season", JsonPrimitive(season)); put("seasonYear", JsonPrimitive(seasonYear)) }

    suspend fun getHomeTrendingResult(page: Int = 1, perPage: Int = 50): AniListResult<List<Media>> =
        queryHomeMedia(AniListQueries.HOME_TRENDING_QUERY, page, perPage)

    suspend fun getHomePopularMangaResult(page: Int = 1, perPage: Int = 20): AniListResult<List<Media>> =
        queryHomeMedia(AniListQueries.HOME_POPULAR_MANGA_QUERY, page, perPage)

    suspend fun getTrending(type: MediaType = MediaType.ANIME, page: Int = 1, perPage: Int = 20): List<Media> {
        return queryMediaList(AniListQueries.TRENDING_MEDIA_QUERY, type, page, perPage)
    }

    suspend fun getPopular(type: MediaType = MediaType.ANIME, page: Int = 1, perPage: Int = 20): List<Media> {
        return queryMediaList(AniListQueries.POPULAR_MEDIA_QUERY, type, page, perPage)
    }

    suspend fun getTopRated(type: MediaType = MediaType.ANIME, page: Int = 1, perPage: Int = 20): List<Media> {
        return queryMediaList(AniListQueries.TOP_RATED_MEDIA_QUERY, type, page, perPage)
    }

    suspend fun getMostFavourite(type: MediaType = MediaType.ANIME, page: Int = 1, perPage: Int = 20): List<Media> {
        return queryMediaList(AniListQueries.MOST_FAVOURITE_MEDIA_QUERY, type, page, perPage)
    }

    suspend fun searchMedia(
        query: String = "",
        type: MediaType = MediaType.ANIME,
        options: FilterOptions = FilterOptions(),
        page: Int = 1,
        perPage: Int = 20
    ): List<Media> {
        val variables = buildJsonObject {
            if (query.isNotBlank()) put("search", JsonPrimitive(query))
            put("type", JsonPrimitive(type.name))
            options.genre?.let { put("genre", JsonPrimitive(it)) }
            options.status?.let { put("status", JsonPrimitive(it.name)) }
            options.format?.let { put("format", JsonPrimitive(it)) }
            put("sort", JsonPrimitive(options.sortBy.name))
            put("page", JsonPrimitive(page))
            put("perPage", JsonPrimitive(perPage))
            put("isAdult", JsonPrimitive(false))
        }

        val request = GraphQLRequest(
            query = AniListQueries.SEARCH_MEDIA_QUERY,
            variables = variables
        )

        return executeAndParseMediaList(request)
    }

    /** Result-preserving catalog search for shared repository callers. */
    suspend fun searchAnimeResult(query: String, page: Int = 1, perPage: Int = 20, includeAdult: Boolean? = false): AniListResult<List<Media>> =
        searchCatalogResult(query, MediaType.ANIME, page, perPage, includeAdult)

    /** Result-preserving manga catalog search for shared repository callers. */
    suspend fun searchMangaResult(query: String, page: Int = 1, perPage: Int = 20, includeAdult: Boolean? = false): AniListResult<List<Media>> =
        searchCatalogResult(query, MediaType.MANGA, page, perPage, includeAdult)

    private suspend fun searchCatalogResult(query: String, type: MediaType, page: Int, perPage: Int, includeAdult: Boolean?): AniListResult<List<Media>> {
        if (page < 1 || perPage !in 1..50) {
            return AniListResult.Failure(AniListError.InvalidRequest("page must be positive and perPage must be 1..50."))
        }
        val variables = buildJsonObject {
            put("search", JsonPrimitive(query))
            put("type", JsonPrimitive(type.name))
            put("sort", JsonPrimitive("SEARCH_MATCH"))
            put("page", JsonPrimitive(page))
            put("perPage", JsonPrimitive(perPage))
            includeAdult?.let { put("isAdult", JsonPrimitive(it)) }
        }
        val data = when (val result = executeQuery(
            GraphQLRequest(AniListQueries.SEARCH_MEDIA_QUERY, variables)
        )) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val pageObject = data["Page"] as? JsonObject
            ?: return malformed("AniList search response is missing the Page object.")
        val media = pageObject["media"] as? JsonArray
            ?: return malformed("AniList search response is missing the media list.")
        return try {
            AniListResult.Success(media.mapNotNull { value ->
                val item = value as? JsonObject ?: return malformed("AniList returned a malformed media item.")
                if ((item["id"] as? JsonPrimitive)?.longOrNull?.let { it > 0L } != true) {
                    return malformed("AniList returned a media item without a valid ID.")
                }
                val isAdult = (item["isAdult"] as? JsonPrimitive)?.booleanOrNull ?: false
                if (includeAdult != null && isAdult != includeAdult) return@mapNotNull null
                parseMediaItem(item)
            })
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            malformed("AniList returned a malformed media item.")
        }
    }

    /** Mixed anime/manga quick search, ordered by AniList search relevance. */
    suspend fun searchMediaResult(query: String, perPage: Int = 8, includeAdult: Boolean? = false): AniListResult<List<Media>> {
        if (query.trim().length < 2 || perPage !in 1..8) {
            return AniListResult.Failure(AniListError.InvalidRequest("search must contain at least two characters and perPage must be 1..8."))
        }
        val variables = buildJsonObject {
            put("search", JsonPrimitive(query.trim()))
            put("sort", JsonArray(listOf(JsonPrimitive("SEARCH_MATCH"))))
            put("page", JsonPrimitive(1))
            put("perPage", JsonPrimitive(perPage))
            includeAdult?.let { put("isAdult", JsonPrimitive(it)) }
        }
        val data = when (val result = executeQuery(GraphQLRequest(AniListQueries.SEARCH_MEDIA_QUERY, variables))) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val pageObject = data["Page"] as? JsonObject ?: return malformed("AniList search response is missing the Page object.")
        val rawItems = pageObject["media"] as? JsonArray ?: return malformed("AniList search response is missing the media list.")
        return try {
            AniListResult.Success(rawItems.mapNotNull { raw ->
                val item = raw as? JsonObject ?: return@mapNotNull null
                val isAdult = (item["isAdult"] as? JsonPrimitive)?.booleanOrNull ?: false
                if (includeAdult != null && isAdult != includeAdult) return@mapNotNull null
                if ((item["id"] as? JsonPrimitive)?.longOrNull?.let { it > 0 } != true) return@mapNotNull null
                val mapped = parseMediaItem(item)
                if (mapped.type == MediaType.ANIME || mapped.type == MediaType.MANGA) mapped else null
            })
        } catch (cancelled: CancellationException) { throw cancelled } catch (_: Exception) {
            malformed("AniList returned malformed search media.")
        }
    }

    /** A null success means AniList returned no media for this ID; failures remain distinguishable. */
    suspend fun getMediaDetailsResult(id: Long, accessToken: String? = null): AniListResult<Media?> {
        if (id <= 0L || id > Int.MAX_VALUE) {
            return AniListResult.Failure(AniListError.InvalidRequest("id must be a positive AniList media ID."))
        }
        val request = GraphQLRequest(
            AniListQueries.MEDIA_DETAILS_QUERY,
            buildJsonObject { put("id", JsonPrimitive(id)) }
        )
        val result = if (accessToken.isNullOrBlank()) executeQuery(request)
        else executeAuthenticatedQuery(request, accessToken)
        val data = when (result) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val mediaValue = data["Media"] ?: return malformed("AniList details response is missing the Media field.")
        if (mediaValue is JsonNull) return AniListResult.Success(null)
        val mediaObject = mediaValue as? JsonObject
            ?: return malformed("AniList details response contains an invalid Media field.")
        if ((mediaObject["id"] as? JsonPrimitive)?.longOrNull?.let { it > 0L } != true) {
            return malformed("AniList returned media details without a valid ID.")
        }
        return try {
            AniListResult.Success(parseMediaItem(mediaObject))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            malformed("AniList returned malformed media details.")
        }
    }

    suspend fun getMediaDetails(id: Long): Media? {
        return when (val result = getMediaDetailsResult(id)) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> null
        }
    }

    /**
     * Retrieves the authenticated user profile using the provided access token.
     */
    suspend fun getAuthenticatedUser(accessToken: String): AniListResult<User> {
        if (accessToken.isBlank()) {
            return AniListResult.Failure(AniListError.AuthenticationRequired)
        }
        val result = executeAuthenticatedQuery(
            GraphQLRequest(query = AniListQueries.AUTHENTICATED_VIEWER_QUERY),
            accessToken = accessToken
        )
        return when (result) {
            is AniListResult.Success -> {
                val viewerObj = result.value["Viewer"] as? JsonObject
                    ?: return AniListResult.Failure(AniListError.MalformedResponse("Viewer object missing."))
                val user = parseUserProfile(viewerObj).copy(isLoggedIn = true)
                AniListResult.Success(user)
            }
            is AniListResult.Failure -> AniListResult.Failure(result.error)
        }
    }

    /** Loads an authenticated user's real following or follower list from AniList. */
    suspend fun getUserConnections(
        accessToken: String,
        userId: Long,
        direction: AniListConnectionDirection,
        page: Int = 1,
        perPage: Int = 30
    ): AniListResult<AniListConnectionsPage> {
        if (accessToken.isBlank()) return AniListResult.Failure(AniListError.AuthenticationRequired)
        if (userId !in 1..Int.MAX_VALUE.toLong()) {
            return AniListResult.Failure(AniListError.InvalidRequest("A valid AniList user ID is required."))
        }
        if (page < 1 || perPage !in 1..50) {
            return AniListResult.Failure(AniListError.InvalidRequest("page must be positive and perPage must be 1..50."))
        }
        val variables = buildJsonObject {
            put("userId", JsonPrimitive(userId.toInt()))
            put("page", JsonPrimitive(page))
            put("perPage", JsonPrimitive(perPage))
        }
        val query = when (direction) {
            AniListConnectionDirection.FOLLOWING -> AniListQueries.USER_FOLLOWING_QUERY
            AniListConnectionDirection.FOLLOWERS -> AniListQueries.USER_FOLLOWERS_QUERY
        }
        val data = when (val result = executeAuthenticatedQuery(GraphQLRequest(query, variables), accessToken)) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val pageObject = data["Page"] as? JsonObject
            ?: return malformed("AniList did not return a connections page.")
        val usersArray = pageObject["users"] as? JsonArray
            ?: return malformed("AniList did not return connection users.")
        val users = usersArray.mapNotNull { raw ->
            val user = raw as? JsonObject ?: return@mapNotNull null
            val id = user["id"]?.jsonPrimitive?.longOrNull?.takeIf { it > 0L } ?: return@mapNotNull null
            val name = user["name"].stringOrNull()?.takeIf(String::isNotBlank) ?: return@mapNotNull null
            AniListConnectionUser(
                id = id,
                name = name,
                avatar = (user["avatar"] as? JsonObject)?.get("large").stringOrNull(),
                isFollowing = (user["isFollowing"] as? JsonPrimitive)?.booleanOrNull ?: false,
                isFollower = (user["isFollower"] as? JsonPrimitive)?.booleanOrNull ?: false,
                isFollowRequested = (user["isFollowRequested"] as? JsonPrimitive)?.booleanOrNull ?: false
            )
        }
        val pageInfo = pageObject["pageInfo"] as? JsonObject
            ?: return malformed("AniList did not return connection pagination data.")
        val hasNextPage = (pageInfo["hasNextPage"] as? JsonPrimitive)?.booleanOrNull
            ?: return malformed("AniList returned invalid connection pagination data.")
        val total = (pageInfo["total"] as? JsonPrimitive)?.intOrNull
        return AniListResult.Success(AniListConnectionsPage(users, total, hasNextPage))
    }

    /** Searches AniList users and returns their relationship to the authenticated viewer. */
    suspend fun searchUsers(
        accessToken: String,
        search: String,
        page: Int = 1,
        perPage: Int = 20
    ): AniListResult<AniListUserSearchPage> {
        val normalizedSearch = search.trim()
        if (accessToken.isBlank()) return AniListResult.Failure(AniListError.AuthenticationRequired)
        if (normalizedSearch.length < 2) {
            return AniListResult.Failure(AniListError.InvalidRequest("Search must contain at least 2 characters."))
        }
        if (page < 1 || perPage !in 1..50) {
            return AniListResult.Failure(AniListError.InvalidRequest("page must be positive and perPage must be 1..50."))
        }

        val variables = buildJsonObject {
            put("search", JsonPrimitive(normalizedSearch.take(64)))
            put("page", JsonPrimitive(page))
            put("perPage", JsonPrimitive(perPage))
        }
        val data = when (val result = executeAuthenticatedQuery(
            GraphQLRequest(AniListQueries.USER_SEARCH_QUERY, variables), accessToken
        )) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val pageObject = data["Page"] as? JsonObject
            ?: return malformed("AniList did not return a user search page.")
        val usersArray = pageObject["users"] as? JsonArray
            ?: return malformed("AniList did not return user search results.")
        val users = usersArray.mapNotNull { raw ->
            val user = raw as? JsonObject ?: return@mapNotNull null
            val id = user["id"]?.jsonPrimitive?.longOrNull?.takeIf { it > 0L } ?: return@mapNotNull null
            val name = user["name"].stringOrNull()?.takeIf(String::isNotBlank) ?: return@mapNotNull null
            val avatar = (user["avatar"] as? JsonObject)?.get("large").stringOrNull()
            AniListConnectionUser(
                id = id,
                name = name,
                avatar = avatar,
                isFollowing = (user["isFollowing"] as? JsonPrimitive)?.booleanOrNull ?: false,
                isFollower = (user["isFollower"] as? JsonPrimitive)?.booleanOrNull ?: false,
                isFollowRequested = (user["isFollowRequested"] as? JsonPrimitive)?.booleanOrNull ?: false
            )
        }
        val hasNextPage = ((pageObject["pageInfo"] as? JsonObject)?.get("hasNextPage") as? JsonPrimitive)?.booleanOrNull
            ?: return malformed("AniList returned invalid user pagination data.")
        return AniListResult.Success(AniListUserSearchPage(users, hasNextPage))
    }

    /** Toggles following an AniList user and returns the updated relationship state. */
    suspend fun toggleFollowUser(
        accessToken: String,
        userId: Long
    ): AniListResult<AniListConnectionUser> {
        if (accessToken.isBlank()) return AniListResult.Failure(AniListError.AuthenticationRequired)
        if (userId !in 1..Int.MAX_VALUE.toLong()) {
            return AniListResult.Failure(AniListError.InvalidRequest("A valid AniList user ID is required."))
        }
        val variables = buildJsonObject { put("userId", JsonPrimitive(userId.toInt())) }
        val data = when (val result = executeAuthenticatedQuery(
            GraphQLRequest(AniListQueries.TOGGLE_FOLLOW_USER_MUTATION, variables), accessToken
        )) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val user = data["ToggleFollow"] as? JsonObject
            ?: return malformed("AniList did not return the updated follow state.")
        val id = user["id"]?.jsonPrimitive?.longOrNull?.takeIf { it > 0L }
            ?: return malformed("AniList returned an invalid user ID.")
        val name = user["name"].stringOrNull()?.takeIf(String::isNotBlank)
            ?: return malformed("AniList returned an invalid username.")
        return AniListResult.Success(
            AniListConnectionUser(
                id = id,
                name = name,
                avatar = (user["avatar"] as? JsonObject)?.get("large").stringOrNull(),
                isFollowing = (user["isFollowing"] as? JsonPrimitive)?.booleanOrNull ?: false,
                isFollower = (user["isFollower"] as? JsonPrimitive)?.booleanOrNull ?: false,
                isFollowRequested = (user["isFollowRequested"] as? JsonPrimitive)?.booleanOrNull ?: false
            )
        )
    }

    /** Cancels a pending request to follow a private AniList account. */
    suspend fun cancelFollowRequest(
        accessToken: String,
        userId: Long
    ): AniListResult<AniListConnectionUser> {
        if (accessToken.isBlank()) return AniListResult.Failure(AniListError.AuthenticationRequired)
        if (userId !in 1..Int.MAX_VALUE.toLong()) {
            return AniListResult.Failure(AniListError.InvalidRequest("A valid AniList user ID is required."))
        }
        val variables = buildJsonObject { put("userId", JsonPrimitive(userId.toInt())) }
        val data = when (val result = executeAuthenticatedQuery(
            GraphQLRequest(AniListQueries.CANCEL_FOLLOW_REQUEST_MUTATION, variables), accessToken
        )) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val user = data["CancelFollowRequest"] as? JsonObject
            ?: return malformed("AniList did not return the updated follow request state.")
        val id = user["id"]?.jsonPrimitive?.longOrNull?.takeIf { it > 0L }
            ?: return malformed("AniList returned an invalid user ID.")
        val name = user["name"].stringOrNull()?.takeIf(String::isNotBlank)
            ?: return malformed("AniList returned an invalid username.")
        return AniListResult.Success(
            AniListConnectionUser(
                id = id,
                name = name,
                avatar = (user["avatar"] as? JsonObject)?.get("large").stringOrNull(),
                isFollowing = (user["isFollowing"] as? JsonPrimitive)?.booleanOrNull ?: false,
                isFollower = (user["isFollower"] as? JsonPrimitive)?.booleanOrNull ?: false,
                isFollowRequested = (user["isFollowRequested"] as? JsonPrimitive)?.booleanOrNull ?: false
            )
        )
    }

    suspend fun getAuthenticatedListOptions(accessToken: String): AniListResult<AniListUserListOptions> {
        if (accessToken.isBlank()) return AniListResult.Failure(AniListError.AuthenticationRequired)
        val data = when (val result = executeAuthenticatedQuery(
            GraphQLRequest(query = AniListQueries.AUTHENTICATED_LIST_OPTIONS_QUERY), accessToken
        )) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val viewer = data["Viewer"] as? JsonObject
            ?: return malformed("The authenticated Viewer field is missing.")
        val mediaListOptions = viewer["mediaListOptions"] as? JsonObject
        val anime = mediaListOptions?.get("animeList") as? JsonObject
        val manga = mediaListOptions?.get("mangaList") as? JsonObject
        fun names(list: JsonObject?, key: String): List<String> =
            (list?.get(key) as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf(String::isNotBlank) }
                ?.distinct().orEmpty()
        fun enabled(list: JsonObject?): Boolean =
            (list?.get("advancedScoringEnabled") as? JsonPrimitive)?.booleanOrNull ?: false
        return AniListResult.Success(
            AniListUserListOptions(
                animeCustomLists = names(anime, "customLists"),
                mangaCustomLists = names(manga, "customLists"),
                animeAdvancedScoring = names(anime, "advancedScoring"),
                mangaAdvancedScoring = names(manga, "advancedScoring"),
                animeAdvancedScoringEnabled = enabled(anime),
                mangaAdvancedScoringEnabled = enabled(manga)
            )
        )
    }

    suspend fun updateDisplayAdultContent(accessToken: String, enabled: Boolean): AniListResult<Boolean> {
        if (accessToken.isBlank()) return AniListResult.Failure(AniListError.AuthenticationRequired)
        val variables = buildJsonObject { put("displayAdultContent", JsonPrimitive(enabled)) }
        val data = when (val result = executeAuthenticatedQuery(
            GraphQLRequest(AniListQueries.UPDATE_DISPLAY_ADULT_CONTENT_MUTATION, variables), accessToken
        )) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val user = data["UpdateUser"] as? JsonObject
            ?: return malformed("AniList did not return the updated account settings.")
        val options = user["options"] as? JsonObject
            ?: return malformed("AniList did not return the updated content setting.")
        val returned = (options["displayAdultContent"] as? JsonPrimitive)?.booleanOrNull
            ?: return malformed("AniList returned an invalid adult-content setting.")
        return AniListResult.Success(returned)
    }

    /** Loads all of the authenticated viewer's anime and manga favourites. */
    suspend fun getAuthenticatedFavorites(
        accessToken: String,
        perPage: Int = 50
    ): AniListResult<AniListFavorites> {
        if (accessToken.isBlank()) return AniListResult.Failure(AniListError.AuthenticationRequired)
        if (perPage !in 1..50) return AniListResult.Failure(AniListError.InvalidRequest("perPage must be between 1 and 50."))

        val favouriteAnime = mutableListOf<Media>()
        val favouriteManga = mutableListOf<Media>()
        var hasNextAnime = true
        var hasNextManga = true
        var page = 1

        while (hasNextAnime || hasNextManga) {
            val variables = buildJsonObject {
                put("page", JsonPrimitive(page))
                put("perPage", JsonPrimitive(perPage))
            }
            val data = when (val result = executeAuthenticatedQuery(
                GraphQLRequest(AniListQueries.AUTHENTICATED_FAVOURITES_QUERY, variables), accessToken
            )) {
                is AniListResult.Success -> result.value
                is AniListResult.Failure -> return result
            }
            val viewer = data["Viewer"] as? JsonObject
                ?: return malformed("AniList did not return the authenticated viewer.")
            val favourites = viewer["favourites"] as? JsonObject
                ?: return malformed("AniList did not return the viewer's favourites.")
            val anime = favourites["anime"] as? JsonObject
                ?: return malformed("AniList did not return favourite anime.")
            val manga = favourites["manga"] as? JsonObject
                ?: return malformed("AniList did not return favourite manga.")

            fun appendPage(connection: JsonObject, destination: MutableList<Media>): Boolean? {
                val nodes = connection["nodes"] as? JsonArray ?: return null
                try {
                    nodes.forEach { value ->
                        val mediaObject = value as? JsonObject ?: return null
                        destination += parseMediaItem(mediaObject).copy(isFavourite = true)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    return null
                }
                return (connection["pageInfo"] as? JsonObject)
                    ?.get("hasNextPage")
                    ?.let { (it as? JsonPrimitive)?.booleanOrNull }
            }

            hasNextAnime = appendPage(anime, favouriteAnime)
                ?: return malformed("AniList returned invalid favourite anime pagination data.")
            hasNextManga = appendPage(manga, favouriteManga)
                ?: return malformed("AniList returned invalid favourite manga pagination data.")
            if (hasNextAnime || hasNextManga) {
                if (page >= 200) return malformed("AniList favourites exceeded the supported page range.")
                page++
            }
        }

        return AniListResult.Success(AniListFavorites(favouriteAnime, favouriteManga))
    }

    /** Loads public profile data by the explicit AniList user ID, including that user's favorites. */
    suspend fun getUserProfileDetails(accessToken: String, userId: Long): AniListResult<AniListUserProfileData> {
        if (accessToken.isBlank()) return AniListResult.Failure(AniListError.AuthenticationRequired)
        if (userId !in 1..Int.MAX_VALUE.toLong()) {
            return AniListResult.Failure(AniListError.InvalidRequest("A valid AniList user ID is required."))
        }

        val favouriteAnime = mutableListOf<Media>()
        val favouriteManga = mutableListOf<Media>()
        var profile: User? = null
        var hasNextAnime = true
        var hasNextManga = true
        var page = 1

        while (hasNextAnime || hasNextManga) {
            val variables = buildJsonObject {
                put("userId", JsonPrimitive(userId.toInt()))
                put("page", JsonPrimitive(page))
                put("perPage", JsonPrimitive(25))
            }
            val data = when (val result = executeAuthenticatedQuery(
                GraphQLRequest(AniListQueries.USER_PROFILE_DETAILS_QUERY, variables), accessToken
            )) {
                is AniListResult.Success -> result.value
                is AniListResult.Failure -> return result
            }
            val userObject = data["User"] as? JsonObject
                ?: return malformed("AniList did not return the requested user profile.")
            if (profile == null) profile = parseUserProfile(userObject)

            val favourites = userObject["favourites"] as? JsonObject
                ?: return malformed("AniList profile is missing its favourites section.")
            val animeConnection = favourites["anime"] as? JsonObject
                ?: return malformed("AniList profile is missing favourite anime.")
            val mangaConnection = favourites["manga"] as? JsonObject
                ?: return malformed("AniList profile is missing favourite manga.")
            fun appendPage(connection: JsonObject, destination: MutableList<Media>): Boolean? {
                val nodes = connection["nodes"] as? JsonArray ?: return null
                destination += nodes.mapNotNull { value ->
                    (value as? JsonObject)?.let(::parseMediaItem)
                }
                val pageInfo = connection["pageInfo"] as? JsonObject
                return (pageInfo?.get("hasNextPage") as? JsonPrimitive)?.booleanOrNull
            }
            hasNextAnime = appendPage(animeConnection, favouriteAnime)
                ?: return malformed("AniList returned invalid favourite anime pagination data.")
            hasNextManga = appendPage(mangaConnection, favouriteManga)
                ?: return malformed("AniList returned invalid favourite manga pagination data.")
            if (hasNextAnime || hasNextManga) {
                if (page >= 200) return malformed("AniList favourites exceeded the supported page range.")
                page++
            }
        }

        val user = profile ?: return malformed("AniList did not return the requested user profile.")
        return AniListResult.Success(
            AniListUserProfileData(
                user = user,
                favouriteAnime = favouriteAnime,
                favouriteManga = favouriteManga
            )
        )
    }

    /** Loads a page of public activity for an AniList user. */
    suspend fun getUserActivityResult(
        userId: Long,
        page: Int = 1,
        perPage: Int = 20,
        accessToken: String? = null
    ): AniListResult<AniListUserActivityPage> {
        if (userId !in 1..Int.MAX_VALUE.toLong()) {
            return AniListResult.Failure(AniListError.InvalidRequest("A valid AniList user ID is required."))
        }
        if (page < 1 || perPage !in 1..50) {
            return AniListResult.Failure(AniListError.InvalidRequest("page must be positive and perPage must be 1..50."))
        }
        val variables = buildJsonObject {
            put("userId", JsonPrimitive(userId.toInt()))
            put("page", JsonPrimitive(page))
            put("perPage", JsonPrimitive(perPage))
        }
        val data = when (val result = executeQuery(GraphQLRequest(AniListQueries.USER_ACTIVITY_QUERY, variables), accessToken?.takeIf(String::isNotBlank))) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val pageObject = data["Page"] as? JsonObject
            ?: return malformed("AniList activity response is missing the Page object.")
        val activities = pageObject["activities"] as? JsonArray
            ?: return malformed("AniList activity response is missing the activity list.")
        val hasNextPage = ((pageObject["pageInfo"] as? JsonObject)?.get("hasNextPage") as? JsonPrimitive)?.booleanOrNull
            ?: return malformed("AniList activity response is missing pagination data.")

        val mapped = activities.mapNotNull { raw ->
            val activity = raw as? JsonObject ?: return@mapNotNull null
            val id = (activity["id"] as? JsonPrimitive)?.longOrNull?.takeIf { it > 0L } ?: return@mapNotNull null
            val rawType = activity["type"].stringOrNull()?.uppercase().orEmpty()
            val type = when (rawType) {
                "ANIME_LIST" -> ActivityType.ANIME_LIST
                "MANGA_LIST" -> ActivityType.MANGA_LIST
                "MESSAGE" -> ActivityType.MESSAGE
                else -> ActivityType.TEXT
            }
            val media = activity["media"] as? JsonObject
            val user = (activity["user"] as? JsonObject) ?: (activity["messenger"] as? JsonObject)
            val avatar = (user?.get("avatar") as? JsonObject)?.get("large").stringOrNull()
            val mediaType = when (media?.get("type").stringOrNull()?.uppercase()) {
                "ANIME" -> MediaType.ANIME
                "MANGA" -> MediaType.MANGA
                else -> null
            }
            val mediaTitle = ((media?.get("title") as? JsonObject)?.get("userPreferred")).stringOrNull()
            val mediaCover = ((media?.get("coverImage") as? JsonObject)?.get("large")).stringOrNull()
            UserActivity(
                id = id,
                userId = (user?.get("id") as? JsonPrimitive)?.longOrNull ?: userId,
                userName = user?.get("name").stringOrNull().orEmpty(),
                userAvatar = avatar,
                type = type,
                text = activity["text"].stringOrNull() ?: activity["message"].stringOrNull().orEmpty(),
                mediaTitle = mediaTitle,
                mediaCover = mediaCover,
                mediaId = (media?.get("id") as? JsonPrimitive)?.longOrNull,
                mediaType = mediaType,
                mediaIsAdult = (media?.get("isAdult") as? JsonPrimitive)?.booleanOrNull ?: false,
                progress = activity["progress"].stringOrNull(),
                status = activity["status"].stringOrNull(),
                likeCount = (activity["likeCount"] as? JsonPrimitive)?.intOrNull ?: 0,
                replyCount = (activity["replyCount"] as? JsonPrimitive)?.intOrNull ?: 0,
                isLiked = (activity["isLiked"] as? JsonPrimitive)?.booleanOrNull ?: false,
                isPinned = (activity["isPinned"] as? JsonPrimitive)?.booleanOrNull ?: false,
                createdAt = (activity["createdAt"] as? JsonPrimitive)?.longOrNull ?: 0L
            )
        }
        return AniListResult.Success(AniListUserActivityPage(mapped, hasNextPage))
    }

    /** Loads authenticated AniList notifications for the social or media feed. */
    suspend fun getNotificationsResult(
        accessToken: String,
        feed: AniListNotificationFeed,
        page: Int = 1,
        perPage: Int = 20,
        resetNotificationCount: Boolean = false
    ): AniListResult<AniListNotificationPage> {
        if (accessToken.isBlank()) return AniListResult.Failure(AniListError.AuthenticationRequired)
        if (page < 1 || perPage !in 1..50) {
            return AniListResult.Failure(AniListError.InvalidRequest("page must be positive and perPage must be 1..50."))
        }
        val notificationTypes = when (feed) {
            AniListNotificationFeed.FOLLOWING -> listOf(
                "FOLLOWING",
                "ACTIVITY_MESSAGE",
                "ACTIVITY_MENTION",
                "ACTIVITY_REPLY",
                "ACTIVITY_REPLY_SUBSCRIBED",
                "ACTIVITY_LIKE",
                "ACTIVITY_REPLY_LIKE"
            )
            AniListNotificationFeed.MEDIA -> listOf(
                "AIRING",
                "RELATED_MEDIA_ADDITION",
                "MEDIA_DATA_CHANGE",
                "MEDIA_MERGE",
                "MEDIA_DELETION"
            )
        }
        val variables = buildJsonObject {
            put("page", JsonPrimitive(page))
            put("perPage", JsonPrimitive(perPage))
            put("typeIn", JsonArray(notificationTypes.map { JsonPrimitive(it) }))
            put("resetNotificationCount", JsonPrimitive(resetNotificationCount))
        }
        val data = when (val result = executeAuthenticatedQuery(
            GraphQLRequest(AniListQueries.NOTIFICATIONS_QUERY, variables), accessToken
        )) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val pageObject = data["Page"] as? JsonObject
            ?: return malformed("AniList notification response is missing the Page object.")
        val rawNotifications = pageObject["notifications"] as? JsonArray
            ?: return malformed("AniList notification response is missing the notification list.")
        val pageInfo = pageObject["pageInfo"] as? JsonObject
            ?: return malformed("AniList notification response is missing pagination data.")
        val hasNextPage = (pageInfo["hasNextPage"] as? JsonPrimitive)?.booleanOrNull
            ?: return malformed("AniList notification response is missing pagination data.")

        val notifications = rawNotifications.mapNotNull { raw ->
            val notification = raw as? JsonObject ?: return@mapNotNull null
            val id = (notification["id"] as? JsonPrimitive)?.longOrNull?.takeIf { it > 0L }
                ?: return@mapNotNull null
            val typename = notification["__typename"].stringOrNull().orEmpty()
            val type = notification["type"].stringOrNull().orEmpty()
            val user = notification["user"] as? JsonObject
            val avatar = (user?.get("avatar") as? JsonObject)?.get("large").stringOrNull()
            val media = notification["media"] as? JsonObject
            val title = (media?.get("title") as? JsonObject)?.get("userPreferred").stringOrNull()
            val mediaType = when (media?.get("type").stringOrNull()?.uppercase()) {
                "ANIME" -> MediaType.ANIME
                "MANGA" -> MediaType.MANGA
                "NOVEL" -> MediaType.NOVEL
                else -> null
            }
            AniListNotification(
                id = id,
                type = type.ifBlank { typename.removeSuffix("Notification").uppercase() },
                context = notification["context"].stringOrNull()
                    ?: (notification["contexts"] as? JsonArray)?.mapNotNull { it.stringOrNull() }?.joinToString(" · ").orEmpty(),
                createdAt = (notification["createdAt"] as? JsonPrimitive)?.longOrNull ?: 0L,
                userId = (notification["userId"] as? JsonPrimitive)?.longOrNull,
                userName = user?.get("name").stringOrNull(),
                userAvatar = avatar,
                mediaId = (media?.get("id") as? JsonPrimitive)?.longOrNull
                    ?: (notification["mediaId"] as? JsonPrimitive)?.longOrNull
                    ?: (notification["animeId"] as? JsonPrimitive)?.longOrNull,
                mediaTitle = title,
                mediaCover = (media?.get("coverImage") as? JsonObject)?.get("large").stringOrNull(),
                mediaType = mediaType,
                mediaIsAdult = (media?.get("isAdult") as? JsonPrimitive)?.booleanOrNull ?: false,
                episode = (notification["episode"] as? JsonPrimitive)?.intOrNull,
                reason = notification["reason"].stringOrNull(),
                deletedMediaTitle = notification["deletedMediaTitle"].stringOrNull(),
                activityId = (notification["activityId"] as? JsonPrimitive)?.longOrNull
            )
        }
        return AniListResult.Success(
            AniListNotificationPage(
                notifications = notifications,
                hasNextPage = hasNextPage
            )
        )
    }

    /** Loads official AniList Site Announcements forum posts. */
    suspend fun getOfficialNewsResult(page: Int = 1, perPage: Int = 20): AniListResult<AniListOfficialNewsPage> {
        if (page < 1 || perPage !in 1..50) {
            return AniListResult.Failure(AniListError.InvalidRequest("page must be positive and perPage must be 1..50."))
        }
        val variables = buildJsonObject {
            put("page", JsonPrimitive(page))
            put("perPage", JsonPrimitive(perPage))
        }
        val data = when (val result = executeQuery(GraphQLRequest(AniListQueries.OFFICIAL_NEWS_QUERY, variables))) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val pageObject = data["Page"] as? JsonObject
            ?: return malformed("AniList news response is missing the Page object.")
        val rawThreads = pageObject["threads"] as? JsonArray
            ?: return malformed("AniList news response is missing the thread list.")
        val pageInfo = pageObject["pageInfo"] as? JsonObject
            ?: return malformed("AniList news response is missing pagination data.")
        val hasNextPage = (pageInfo["hasNextPage"] as? JsonPrimitive)?.booleanOrNull
            ?: return malformed("AniList news response is missing pagination data.")
        val items = rawThreads.mapNotNull { raw ->
            val thread = raw as? JsonObject ?: return@mapNotNull null
            val id = (thread["id"] as? JsonPrimitive)?.longOrNull?.takeIf { it > 0L }
                ?: return@mapNotNull null
            val author = thread["user"] as? JsonObject
            AniListOfficialNewsItem(
                id = id,
                title = thread["title"].stringOrNull().orEmpty(),
                body = thread["body"].stringOrNull().orEmpty(),
                createdAt = (thread["createdAt"] as? JsonPrimitive)?.longOrNull ?: 0L,
                updatedAt = (thread["updatedAt"] as? JsonPrimitive)?.longOrNull ?: 0L,
                replyCount = (thread["replyCount"] as? JsonPrimitive)?.intOrNull ?: 0,
                isSticky = (thread["isSticky"] as? JsonPrimitive)?.booleanOrNull ?: false,
                siteUrl = thread["siteUrl"].stringOrNull(),
                authorName = author?.get("name").stringOrNull()
            )
        }
        return AniListResult.Success(AniListOfficialNewsPage(items, hasNextPage))
    }

    suspend fun getActivityEngagementResult(
        activityId: Long,
        accessToken: String
    ): AniListResult<AniListActivityEngagement> {
        if (accessToken.isBlank()) return AniListResult.Failure(AniListError.AuthenticationRequired)
        if (activityId <= 0L || activityId > Int.MAX_VALUE) {
            return AniListResult.Failure(AniListError.InvalidRequest("Activity ID must be a valid AniList ID."))
        }
        val variables = buildJsonObject { put("activityId", JsonPrimitive(activityId.toInt())) }
        val data = when (val result = executeAuthenticatedQuery(GraphQLRequest(AniListQueries.ACTIVITY_ENGAGEMENT_QUERY, variables), accessToken)) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val activity = data["Activity"] as? JsonObject
            ?: return malformed("AniList did not return activity engagement details.")
        fun parseUser(raw: JsonElement?): AniListActivityUser? {
            val user = raw as? JsonObject ?: return null
            val id = (user["id"] as? JsonPrimitive)?.longOrNull ?: return null
            return AniListActivityUser(
                id = id,
                name = user["name"].stringOrNull().orEmpty(),
                avatar = ((user["avatar"] as? JsonObject)?.get("large")).stringOrNull()
            )
        }
        val likes = (activity["likes"] as? JsonArray).orEmpty().mapNotNull(::parseUser)
        val replies = (activity["replies"] as? JsonArray).orEmpty().mapNotNull { raw ->
            val reply = raw as? JsonObject ?: return@mapNotNull null
            val id = (reply["id"] as? JsonPrimitive)?.longOrNull ?: return@mapNotNull null
            val user = parseUser(reply["user"]) ?: return@mapNotNull null
            AniListActivityReply(
                id = id,
                text = reply["text"].stringOrNull().orEmpty(),
                createdAt = (reply["createdAt"] as? JsonPrimitive)?.longOrNull ?: 0L,
                user = user
            )
        }
        return AniListResult.Success(
            AniListActivityEngagement(
                likes = likes,
                replies = replies,
                likeCount = (activity["likeCount"] as? JsonPrimitive)?.intOrNull ?: likes.size,
                replyCount = (activity["replyCount"] as? JsonPrimitive)?.intOrNull ?: replies.size,
                isLiked = (activity["isLiked"] as? JsonPrimitive)?.booleanOrNull ?: false
            )
        )
    }

    suspend fun toggleActivityLike(accessToken: String, activityId: Long): AniListResult<Unit> =
        performActivityMutation(accessToken, activityId, AniListQueries.TOGGLE_ACTIVITY_LIKE_MUTATION)

    suspend fun deleteActivity(accessToken: String, activityId: Long): AniListResult<Unit> {
        if (accessToken.isBlank()) return AniListResult.Failure(AniListError.AuthenticationRequired)
        if (activityId <= 0L || activityId > Int.MAX_VALUE) {
            return AniListResult.Failure(AniListError.InvalidRequest("Activity ID must be a valid AniList ID."))
        }
        val variables = buildJsonObject { put("id", JsonPrimitive(activityId.toInt())) }
        val data = when (val result = executeAuthenticatedQuery(GraphQLRequest(AniListQueries.DELETE_ACTIVITY_MUTATION, variables), accessToken)) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val deleted = ((data["DeleteActivity"] as? JsonObject)?.get("deleted") as? JsonPrimitive)?.booleanOrNull
            ?: return malformed("AniList did not confirm that the activity was deleted.")
        if (!deleted) {
            return AniListResult.Failure(AniListError.ApiError(listOf("AniList did not delete this activity.")))
        }
        return AniListResult.Success(Unit)
    }

    suspend fun saveActivityReply(
        accessToken: String,
        activityId: Long,
        text: String
    ): AniListResult<AniListActivityReply> {
        if (accessToken.isBlank()) return AniListResult.Failure(AniListError.AuthenticationRequired)
        if (activityId <= 0L || activityId > Int.MAX_VALUE) {
            return AniListResult.Failure(AniListError.InvalidRequest("Activity ID must be a valid AniList ID."))
        }
        val trimmedText = text.trim()
        if (trimmedText.length !in 2..8000) {
            return AniListResult.Failure(AniListError.InvalidRequest("Replies must contain 2 to 8000 characters."))
        }
        val variables = buildJsonObject {
            put("activityId", JsonPrimitive(activityId.toInt()))
            put("text", JsonPrimitive(trimmedText))
        }
        val data = when (val result = executeAuthenticatedQuery(GraphQLRequest(AniListQueries.SAVE_ACTIVITY_REPLY_MUTATION, variables), accessToken)) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val reply = data["SaveActivityReply"] as? JsonObject
            ?: return malformed("AniList did not return the posted reply.")
        val id = (reply["id"] as? JsonPrimitive)?.longOrNull
            ?: return malformed("AniList returned an invalid activity reply ID.")
        val user = reply["user"] as? JsonObject
            ?: return malformed("AniList did not return the reply author.")
        val authorId = (user["id"] as? JsonPrimitive)?.longOrNull ?: 0L
        val avatar = ((user["avatar"] as? JsonObject)?.get("large")).stringOrNull()
        return AniListResult.Success(
            AniListActivityReply(
                id = id,
                text = reply["text"].stringOrNull().orEmpty(),
                createdAt = (reply["createdAt"] as? JsonPrimitive)?.longOrNull ?: 0L,
                user = AniListActivityUser(authorId, user["name"].stringOrNull().orEmpty(), avatar)
            )
        )
    }

    private suspend fun performActivityMutation(
        accessToken: String,
        activityId: Long,
        mutation: String
    ): AniListResult<Unit> {
        if (accessToken.isBlank()) return AniListResult.Failure(AniListError.AuthenticationRequired)
        if (activityId <= 0L || activityId > Int.MAX_VALUE) {
            return AniListResult.Failure(AniListError.InvalidRequest("Activity ID must be a valid AniList ID."))
        }
        val variables = buildJsonObject { put("id", JsonPrimitive(activityId.toInt())) }
        when (val result = executeAuthenticatedQuery(GraphQLRequest(mutation, variables), accessToken)) {
            is AniListResult.Success -> Unit
            is AniListResult.Failure -> return result
        }
        return AniListResult.Success(Unit)
    }

    /**
     * Retrieves every chunk of the authenticated viewer's anime list.
     * The access token is supplied per call and is never retained or logged.
     */
    suspend fun getAuthenticatedAnimeLibrary(
        accessToken: String,
        perChunk: Int = 500
    ): AniListResult<List<Media>> {
        return getAuthenticatedLibrary(accessToken, MediaType.ANIME, perChunk, AniListQueries.AUTHENTICATED_ANIME_LIBRARY_QUERY)
    }

    suspend fun getAuthenticatedMangaLibrary(
        accessToken: String,
        perChunk: Int = 500
    ): AniListResult<List<Media>> {
        return getAuthenticatedLibrary(accessToken, MediaType.MANGA, perChunk, AniListQueries.AUTHENTICATED_MANGA_LIBRARY_QUERY)
    }

    /** Loads a public user's AniList entries in the requested anime or manga section. */
    suspend fun getUserMediaLibraryResult(
        userId: Long,
        type: MediaType,
        perChunk: Int = 500
    ): AniListResult<List<Media>> {
        val expectedType = if (type == MediaType.ANIME) MediaType.ANIME else MediaType.MANGA
        if (userId !in 1..Int.MAX_VALUE.toLong()) {
            return AniListResult.Failure(AniListError.InvalidRequest("A valid AniList user ID is required."))
        }
        if (perChunk !in 1..500) {
            return AniListResult.Failure(AniListError.InvalidRequest("perChunk must be between 1 and 500."))
        }

        val query = if (expectedType == MediaType.ANIME) {
            AniListQueries.PUBLIC_USER_ANIME_LIBRARY_QUERY
        } else {
            AniListQueries.PUBLIC_USER_MANGA_LIBRARY_QUERY
        }
        val entries = mutableListOf<Media>()
        var chunk = 1
        while (true) {
            val variables = buildJsonObject {
                put("userId", JsonPrimitive(userId.toInt()))
                put("chunk", JsonPrimitive(chunk))
                put("perChunk", JsonPrimitive(perChunk))
            }
            val data = when (val result = executeQuery(GraphQLRequest(query, variables))) {
                is AniListResult.Success -> result.value
                is AniListResult.Failure -> return result
            }
            val collection = data["MediaListCollection"] as? JsonObject
                ?: return malformed("AniList did not return this user's media list.")
            val page = when (val result = parseLibraryChunk(collection, expectedType)) {
                is AniListResult.Success -> result.value
                is AniListResult.Failure -> return result
            }
            entries += page.entries
            if (!page.hasNextChunk) break
            if (page.entries.isEmpty() || chunk >= 200) {
                return malformed("AniList reported another list chunk but returned no usable entries.")
            }
            chunk++
        }
        return deduplicateLibrary(entries)
    }

    suspend fun updateMediaProgress(
        accessToken: String,
        anilistId: Long,
        progress: Int
    ): AniListResult<Int> {
        if (accessToken.isBlank()) return AniListResult.Failure(AniListError.AuthenticationRequired)
        if (anilistId <= 0L || progress < 0) return AniListResult.Failure(AniListError.InvalidRequest("Media ID and progress must be valid."))
        val variables = buildJsonObject {
            put("mediaId", JsonPrimitive(anilistId))
            put("progress", JsonPrimitive(progress))
        }
        val data = when (val result = executeAuthenticatedQuery(GraphQLRequest(AniListQueries.SAVE_MEDIA_PROGRESS_MUTATION, variables), accessToken)) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val entry = data["SaveMediaListEntry"] as? JsonObject
            ?: return malformed("AniList did not return the updated media list entry.")
        val savedProgress = (entry["progress"] as? JsonPrimitive)?.intOrNull
            ?: return malformed("AniList returned an invalid progress value.")
        return AniListResult.Success(savedProgress)
    }

    suspend fun saveMediaListEntry(
        accessToken: String,
        anilistId: Long,
        status: String? = null,
        progress: Int? = null
    ): AniListResult<Unit> {
        if (accessToken.isBlank()) return AniListResult.Failure(AniListError.AuthenticationRequired)
        if (anilistId <= 0L) return AniListResult.Failure(AniListError.InvalidRequest("Media ID must be valid."))
        val variables = buildJsonObject {
            put("mediaId", JsonPrimitive(anilistId))
            status?.takeIf(String::isNotBlank)?.let { put("status", JsonPrimitive(it)) }
            progress?.let { put("progress", JsonPrimitive(it)) }
        }
        when (val result = executeAuthenticatedQuery(GraphQLRequest(AniListQueries.SAVE_MEDIA_LIST_ENTRY_MUTATION, variables), accessToken)) {
            is AniListResult.Success -> Unit
            is AniListResult.Failure -> return result
        }
        return AniListResult.Success(Unit)
    }

    suspend fun toggleMediaFavourite(
        accessToken: String,
        anilistId: Long,
        isAnime: Boolean
    ): AniListResult<Unit> {
        if (accessToken.isBlank()) return AniListResult.Failure(AniListError.AuthenticationRequired)
        if (anilistId <= 0L || anilistId > Int.MAX_VALUE) {
            return AniListResult.Failure(AniListError.InvalidRequest("Media ID must be a valid AniList ID."))
        }
        val query = if (isAnime) AniListQueries.TOGGLE_ANIME_FAVOURITE_MUTATION
        else AniListQueries.TOGGLE_MANGA_FAVOURITE_MUTATION
        val variables = buildJsonObject { put("mediaId", JsonPrimitive(anilistId)) }
        when (val result = executeAuthenticatedQuery(
            GraphQLRequest(query, variables),
            accessToken
        )) {
            is AniListResult.Success -> Unit
            is AniListResult.Failure -> return result
        }
        return AniListResult.Success(Unit)
    }

    suspend fun getMediaListEntry(
        accessToken: String,
        mediaId: Long
    ): AniListResult<MediaListEntry?> {
        if (accessToken.isBlank()) return AniListResult.Failure(AniListError.AuthenticationRequired)
        if (mediaId <= 0L) return AniListResult.Failure(AniListError.InvalidRequest("Media ID must be valid."))

        val viewerData = when (val result = executeAuthenticatedQuery(
            GraphQLRequest(AniListQueries.VIEWER_ID_QUERY), accessToken
        )) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val viewer = viewerData["Viewer"] as? JsonObject
            ?: return malformed("The authenticated Viewer field is missing.")
        val userId = (viewer["id"] as? JsonPrimitive)?.intOrNull
            ?: return malformed("The authenticated Viewer ID is missing or invalid.")
        val variables = buildJsonObject {
            put("mediaId", JsonPrimitive(mediaId))
            put("userId", JsonPrimitive(userId))
        }
        val data = when (val result = executeAuthenticatedQuery(GraphQLRequest(AniListQueries.GET_MEDIA_LIST_ENTRY_QUERY, variables), accessToken)) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> {
                if (result.error is AniListError.ApiError && result.error.messages.any { it.contains("Not Found", ignoreCase = true) }) {
                    return AniListResult.Success(null)
                }
                return result
            }
        }
        val entryObj = data["MediaList"] as? JsonObject ?: return AniListResult.Success(null)
        return try {
            AniListResult.Success(parseMediaListEntry(entryObj))
        } catch (cancelled: CancellationException) { throw cancelled } catch (_: Exception) {
            malformed("AniList returned malformed MediaList entry.")
        }
    }

    suspend fun saveFullMediaListEntry(
        accessToken: String,
        entry: MediaListEntry
    ): AniListResult<MediaListEntry> {
        if (accessToken.isBlank()) return AniListResult.Failure(AniListError.AuthenticationRequired)
        if (entry.mediaId !in 1..Int.MAX_VALUE.toLong()) {
            return AniListResult.Failure(AniListError.InvalidRequest("Media ID must be valid."))
        }
        if (entry.id < 0L || entry.id > Int.MAX_VALUE.toLong()) {
            return AniListResult.Failure(AniListError.InvalidRequest("List entry ID must be valid."))
        }
        val variables = buildJsonObject {
            entry.id.takeIf { it > 0L }?.let { put("id", JsonPrimitive(it.toInt())) }
            put("mediaId", JsonPrimitive(entry.mediaId.toInt()))
            entry.status?.let { put("status", JsonPrimitive(it.name)) }
            // scoreRaw is a stable 0–100 value regardless of the user's AniList
            // display scale (POINT_5, POINT_10, POINT_100, and so on).
            put("scoreRaw", entry.score?.coerceIn(0f, 100f)?.roundToInt()?.let(::JsonPrimitive) ?: JsonNull)
            put("progress", JsonPrimitive(entry.progress))
            put("progressVolumes", entry.progressVolumes?.let(::JsonPrimitive) ?: JsonNull)
            put("repeat", JsonPrimitive(entry.repeat))
            put("private", JsonPrimitive(entry.isPrivate))
            put("notes", entry.notes?.let(::JsonPrimitive) ?: JsonNull)
            put("hiddenFromStatusLists", JsonPrimitive(entry.hiddenFromStatusLists))
            put("priority", JsonPrimitive(entry.priority.coerceIn(0, 255)))
            put("customLists", JsonArray(entry.customLists.map { JsonPrimitive(it) }))
            put("advancedScores", JsonArray(entry.advancedScores.values.map { JsonPrimitive(it.coerceIn(0f, 100f)) }))

            put("startedAt", entry.startedAt?.takeIf { it.year != null || it.month != null || it.day != null }?.let { date ->
                buildJsonObject {
                    date.year?.let { put("year", JsonPrimitive(it)) }
                    date.month?.let { put("month", JsonPrimitive(it)) }
                    date.day?.let { put("day", JsonPrimitive(it)) }
                }
            } ?: JsonNull)

            put("completedAt", entry.completedAt?.takeIf { it.year != null || it.month != null || it.day != null }?.let { date ->
                buildJsonObject {
                    date.year?.let { put("year", JsonPrimitive(it)) }
                    date.month?.let { put("month", JsonPrimitive(it)) }
                    date.day?.let { put("day", JsonPrimitive(it)) }
                }
            } ?: JsonNull)
        }

        val data = when (val result = executeAuthenticatedQuery(GraphQLRequest(AniListQueries.SAVE_MEDIA_LIST_ENTRY_FULL_MUTATION, variables), accessToken)) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val returnedObj = data["SaveMediaListEntry"] as? JsonObject
            ?: return malformed("AniList did not return the updated MediaList entry.")
        return try {
            AniListResult.Success(parseMediaListEntry(returnedObj))
        } catch (cancelled: CancellationException) { throw cancelled } catch (_: Exception) {
            malformed("AniList returned malformed MediaList entry.")
        }
    }

    suspend fun deleteMediaListEntry(
        accessToken: String,
        entryId: Long
    ): AniListResult<Boolean> {
        if (accessToken.isBlank()) return AniListResult.Failure(AniListError.AuthenticationRequired)
        if (entryId <= 0L) return AniListResult.Failure(AniListError.InvalidRequest("Entry ID must be valid."))
        val variables = buildJsonObject { put("id", JsonPrimitive(entryId)) }
        val data = when (val result = executeAuthenticatedQuery(GraphQLRequest(AniListQueries.DELETE_MEDIA_LIST_ENTRY_MUTATION, variables), accessToken)) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val deletedObj = data["DeleteMediaListEntry"] as? JsonObject
        val isDeleted = (deletedObj?.get("deleted") as? JsonPrimitive)?.booleanOrNull ?: true
        return AniListResult.Success(isDeleted)
    }

    private suspend fun getAuthenticatedLibrary(
        accessToken: String,
        type: MediaType,
        perChunk: Int,
        query: String
    ): AniListResult<List<Media>> {
        if (accessToken.isBlank()) {
            return AniListResult.Failure(AniListError.AuthenticationRequired)
        }
        if (perChunk !in 1..500) {
            return AniListResult.Failure(
                AniListError.InvalidRequest("perChunk must be between 1 and 500.")
            )
        }

        val viewerData = when (val result = executeAuthenticatedQuery(
            GraphQLRequest(query = AniListQueries.VIEWER_ID_QUERY), accessToken
        )) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val viewer = viewerData["Viewer"] as? JsonObject
            ?: return malformed("The authenticated Viewer field is missing.")
        val userId = (viewer["id"] as? JsonPrimitive)?.intOrNull
            ?: return malformed("The authenticated Viewer ID is missing or invalid.")

        val entries = mutableListOf<Media>()
        var chunk = 1
        while (true) {
            val variables = buildJsonObject {
                put("userId", JsonPrimitive(userId))
                put("chunk", JsonPrimitive(chunk))
                put("perChunk", JsonPrimitive(perChunk))
            }
            val data = when (val result = executeAuthenticatedQuery(
                GraphQLRequest(query, variables), accessToken
            )) {
                is AniListResult.Success -> result.value
                is AniListResult.Failure -> return result
            }
            val collection = data["MediaListCollection"] as? JsonObject
                ?: return malformed("The MediaListCollection field is missing.")
            val page = when (val result = parseLibraryChunk(collection, type)) {
                is AniListResult.Success -> result.value
                is AniListResult.Failure -> return result
            }
            entries += page.entries

            if (!page.hasNextChunk) break
            if (page.entries.isEmpty() || chunk == Int.MAX_VALUE) {
                return malformed("AniList reported another chunk but returned no usable entries.")
            }
            chunk += 1
        }

        return deduplicateLibrary(entries)
    }

    suspend fun getUserProfile(username: String): User? {
        val variables = buildJsonObject {
            put("name", JsonPrimitive(username))
        }

        val request = GraphQLRequest(
            query = AniListQueries.USER_PROFILE_QUERY,
            variables = variables
        )

        val data = when (val result = executeQuery(request)) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return null
        }
        val userObj = data["User"] as? JsonObject ?: return null
        return try {
            parseUserProfile(userObj)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun queryMediaList(
        queryStr: String,
        type: MediaType,
        page: Int,
        perPage: Int
    ): List<Media> {
        val variables = buildJsonObject {
            put("type", JsonPrimitive(type.name))
            put("page", JsonPrimitive(page))
            put("perPage", JsonPrimitive(perPage))
        }

        val request = GraphQLRequest(query = queryStr, variables = variables)
        return executeAndParseMediaList(request)
    }

    private suspend fun queryHomeMedia(
        query: String,
        page: Int,
        perPage: Int,
        extraVariables: kotlinx.serialization.json.JsonObjectBuilder.() -> Unit = {}
    ): AniListResult<List<Media>> {
        if (page < 1 || perPage !in 1..50) {
            return AniListResult.Failure(AniListError.InvalidRequest("page must be positive and perPage must be 1..50."))
        }
        val variables = buildJsonObject {
            put("page", JsonPrimitive(page))
            put("perPage", JsonPrimitive(perPage))
            extraVariables()
        }
        val data = when (val result = executeQuery(GraphQLRequest(query, variables))) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return result
        }
        val pageObject = data["Page"] as? JsonObject
            ?: return malformed("AniList home response is missing the Page object.")
        val media = pageObject["media"] as? JsonArray
            ?: return malformed("AniList home response is missing the media list.")
        return try {
            AniListResult.Success(media.map { value ->
                val item = value as? JsonObject ?: return malformed("AniList returned a malformed media item.")
                val id = (item["id"] as? JsonPrimitive)?.longOrNull
                if (id == null || id <= 0L) return malformed("AniList returned a media item without a valid ID.")
                parseMediaItem(item)
            })
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            malformed("AniList returned a malformed media item.")
        }
    }

    private suspend fun executeAndParseMediaList(request: GraphQLRequest): List<Media> {
        val data = when (val result = executeQuery(request)) {
            is AniListResult.Success -> result.value
            is AniListResult.Failure -> return emptyList()
        }
        val mediaList = data["Page"]?.jsonObject
            ?.get("media")?.jsonArray ?: return emptyList()
        return try {
            mediaList.mapNotNull { it.jsonObject.let(::parseMediaItem) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun executeAuthenticatedQuery(
        request: GraphQLRequest,
        accessToken: String
    ): AniListResult<JsonObject> = executeQuery(request, accessToken)

    private suspend fun executeQuery(
        request: GraphQLRequest,
        accessToken: String? = null
    ): AniListResult<JsonObject> = AniListRateLimitCooldown.withRequestPermit {
        executeQueryInsideRequestSlot(request, accessToken)
    }

    private suspend fun executeQueryInsideRequestSlot(
        request: GraphQLRequest,
        accessToken: String?
    ): AniListResult<JsonObject> {
        val cooldownSeconds = AniListRateLimitCooldown.secondsRemaining()
        if (cooldownSeconds > 0L) {
            return AniListResult.Failure(
                AniListError.ApiError(
                    messages = listOf("Too Many Requests."),
                    httpStatus = 429,
                    retryAfterSeconds = cooldownSeconds
                )
            )
        }

        val response = try {
            client.post(endpoint) {
                accessToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: HttpRequestTimeoutException) {
            return AniListResult.Failure(AniListError.Timeout)
        } catch (_: Exception) {
            return AniListResult.Failure(AniListError.NetworkFailure)
        }

        var retryAfterSeconds = if (response.status.value == 429) {
            AniListRateLimitCooldown.recordRateLimit(
                retryAfterHeader = response.headers[HttpHeaders.RetryAfter],
                resetHeader = response.headers["X-RateLimit-Reset"]
            )
        } else {
            null
        }

        if (response.status.value == 401 || response.status.value == 403) {
            return AniListResult.Failure(AniListError.AuthenticationRequired)
        }

        val payload = try {
            response.body<JsonObject>()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: HttpRequestTimeoutException) {
            return AniListResult.Failure(AniListError.Timeout)
        } catch (_: Exception) {
            if (response.status.value !in 200..299) {
                return AniListResult.Failure(
                    AniListError.ApiError(emptyList(), response.status.value, retryAfterSeconds)
                )
            }
            return malformed("AniList returned an unreadable JSON response.")
        }

        val errorsValue = payload["errors"]
        if (errorsValue != null && errorsValue !is JsonNull) {
            val errors = errorsValue as? JsonArray
                ?: return malformed("The GraphQL errors field has an invalid shape.")
            if (errors.isNotEmpty()) {
                val errorObjects = errors.mapNotNull { it as? JsonObject }
                if (errorObjects.size != errors.size) {
                    return malformed("A GraphQL error entry has an invalid shape.")
                }
                if (errorObjects.any(::isAuthenticationError)) {
                    return AniListResult.Failure(AniListError.AuthenticationRequired)
                }
                val rateLimited = errorObjects.any(::isRateLimitError)
                if (rateLimited && retryAfterSeconds == null) {
                    retryAfterSeconds = AniListRateLimitCooldown.recordRateLimit(
                        retryAfterHeader = response.headers[HttpHeaders.RetryAfter],
                        resetHeader = response.headers["X-RateLimit-Reset"]
                    )
                }
                val messages = errorObjects.mapNotNull {
                    it["message"].stringOrNull()
                }
                return AniListResult.Failure(
                    AniListError.ApiError(
                        messages = messages,
                        httpStatus = if (rateLimited) 429 else response.status.value.takeIf { it !in 200..299 },
                        retryAfterSeconds = retryAfterSeconds
                    )
                )
            }
        }

        if (response.status.value !in 200..299) {
            return AniListResult.Failure(
                AniListError.ApiError(emptyList(), response.status.value, retryAfterSeconds)
            )
        }

        val data = payload["data"] as? JsonObject
            ?: return malformed("AniList response is missing the data object.")
        return AniListResult.Success(data)
    }
}

/** Maps a public AniList profile without inferring authenticated state or unavailable statistics. */
internal fun parseUserProfile(userObj: JsonObject): User = User(
    id = userObj["id"]?.jsonPrimitive?.longOrNull ?: 0L,
    name = userObj["name"].stringOrNull().orEmpty(),
    avatar = (userObj["avatar"] as? JsonObject)?.get("large").stringOrNull(),
    banner = userObj["bannerImage"].stringOrNull(),
    about = userObj["about"].stringOrNull(),
    followersCount = userObj["followers"]?.jsonPrimitive?.intOrNull ?: 0,
    followingCount = userObj["following"]?.jsonPrimitive?.intOrNull ?: 0,
    unreadNotificationCount = userObj["unreadNotificationCount"]?.jsonPrimitive?.intOrNull ?: 0,
    displayAdultContent = ((userObj["options"] as? JsonObject)?.get("displayAdultContent") as? JsonPrimitive)?.booleanOrNull,
    isLoggedIn = false,
    stats = parseUserStatistics(userObj)
)

private fun parseUserStatistics(userObj: JsonObject): UserStats? {
    val statistics = userObj["statistics"] as? JsonObject
    val legacyStats = userObj["stats"] as? JsonObject
    if (statistics == null && legacyStats == null) return null
    val anime = statistics?.get("anime") as? JsonObject
    val manga = statistics?.get("manga") as? JsonObject
    fun parseMediaStats(source: JsonObject?): AniListMediaStatistics? {
        source ?: return null
        val formats = (source["formats"] as? JsonArray).orEmpty().mapNotNull { raw ->
            val format = raw as? JsonObject ?: return@mapNotNull null
            val name = format["format"].stringOrNull() ?: return@mapNotNull null
            val amount = (format["count"] as? JsonPrimitive)?.intOrNull ?: return@mapNotNull null
            val total = (source["count"] as? JsonPrimitive)?.intOrNull ?: 0
            FormatBreakdown(name, amount, if (total > 0) amount.toFloat() / total else 0f)
        }
        val statuses = (source["statuses"] as? JsonArray).orEmpty().mapNotNull { raw ->
            val value = raw as? JsonObject ?: return@mapNotNull null
            val status = value["status"].stringOrNull() ?: return@mapNotNull null
            val count = (value["count"] as? JsonPrimitive)?.intOrNull ?: return@mapNotNull null
            UserStatusStatistic(status, count)
        }
        val scores = (source["scores"] as? JsonArray).orEmpty().mapNotNull { raw ->
            val value = raw as? JsonObject ?: return@mapNotNull null
            val score = (value["score"] as? JsonPrimitive)?.intOrNull ?: return@mapNotNull null
            val count = (value["count"] as? JsonPrimitive)?.intOrNull ?: return@mapNotNull null
            UserScoreStatistic(score, count)
        }
        val genres = (source["genres"] as? JsonArray).orEmpty().mapNotNull { raw ->
            val value = raw as? JsonObject ?: return@mapNotNull null
            val genre = value["genre"].stringOrNull() ?: return@mapNotNull null
            UserGenreStatistic(
                genre = genre,
                count = (value["count"] as? JsonPrimitive)?.intOrNull ?: 0,
                meanScore = (value["meanScore"] as? JsonPrimitive)?.floatOrNull ?: 0f,
                minutesWatched = (value["minutesWatched"] as? JsonPrimitive)?.intOrNull ?: 0,
                chaptersRead = (value["chaptersRead"] as? JsonPrimitive)?.intOrNull ?: 0
            )
        }
        return AniListMediaStatistics(
            count = (source["count"] as? JsonPrimitive)?.intOrNull,
            meanScore = (source["meanScore"] as? JsonPrimitive)?.floatOrNull,
            minutesWatched = (source["minutesWatched"] as? JsonPrimitive)?.intOrNull,
            episodesWatched = (source["episodesWatched"] as? JsonPrimitive)?.intOrNull,
            chaptersRead = (source["chaptersRead"] as? JsonPrimitive)?.intOrNull,
            volumesRead = (source["volumesRead"] as? JsonPrimitive)?.intOrNull,
            formats = formats,
            statuses = statuses,
            scores = scores,
            genres = genres
        )
    }
    val animeStats = parseMediaStats(anime)
    val mangaStats = parseMediaStats(manga)
    val minutesWatched = animeStats?.minutesWatched
    val activityHistory = (legacyStats?.get("activityHistory") as? JsonArray).orEmpty().mapNotNull { raw ->
        val value = raw as? JsonObject ?: return@mapNotNull null
        val date = (value["date"] as? JsonPrimitive)?.longOrNull ?: return@mapNotNull null
        UserActivityHistoryPoint(
            date = date,
            amount = (value["amount"] as? JsonPrimitive)?.intOrNull ?: 0,
            level = (value["level"] as? JsonPrimitive)?.intOrNull ?: 0
        )
    }
    return UserStats(
        episodesWatched = animeStats?.episodesWatched,
        daysWatched = minutesWatched?.div(1440f),
        animeMeanScore = animeStats?.meanScore,
        animeCount = animeStats?.count,
        chaptersRead = mangaStats?.chaptersRead,
        volumesRead = mangaStats?.volumesRead,
        mangaMeanScore = mangaStats?.meanScore,
        mangaCount = mangaStats?.count,
        anime = animeStats,
        manga = mangaStats,
        activityHistory = activityHistory
    )
}

internal data class AnimeLibraryChunk(
    val entries: List<Media>,
    val hasNextChunk: Boolean
)

internal fun parseLibraryChunk(collection: JsonObject, expectedType: MediaType): AniListResult<AnimeLibraryChunk> {
    val hasNextChunk = (collection["hasNextChunk"] as? JsonPrimitive)?.booleanOrNull
        ?: return malformed("The hasNextChunk field is missing or invalid.")
    val lists = collection["lists"] as? JsonArray
        ?: return malformed("The MediaListCollection lists field is missing or invalid.")
    val entries = mutableListOf<Media>()

    for (listValue in lists) {
        val list = listValue as? JsonObject
            ?: return malformed("A MediaListGroup has an invalid shape.")
        val listEntries = list["entries"] as? JsonArray
            ?: return malformed("A MediaListGroup entries field is missing or invalid.")

        for (entryValue in listEntries) {
            val entry = entryValue as? JsonObject
                ?: return malformed("A MediaList entry has an invalid shape.")
            val mediaObject = entry["media"] as? JsonObject
                ?: return malformed("A MediaList entry is missing its media object.")
            val mediaId = (mediaObject["id"] as? JsonPrimitive)?.longOrNull
                ?: return malformed("A MediaList entry has a missing or invalid media ID.")
            if (mediaId <= 0L) return malformed("A MediaList entry has an invalid media ID.")
            val mediaType = mediaObject["type"].stringOrNull()
                ?: return malformed("A MediaList entry is missing its media type.")
            if (mediaType != expectedType.name) {
                return malformed("The authenticated library response contained unexpected media type.")
            }

            val status = when (val value = entry["status"]) {
                null, JsonNull -> null
                is JsonPrimitive -> MediaListStatus.entries.firstOrNull { it.name == value.content }
                    ?: return malformed("A MediaList entry has an unrecognized status.")
                else -> return malformed("A MediaList entry status has an invalid shape.")
            }
            val progress = when (val value = entry["progress"]) {
                null, JsonNull -> null
                is JsonPrimitive -> value.intOrNull
                    ?: return malformed("A MediaList entry progress value is invalid.")
                else -> return malformed("A MediaList entry progress has an invalid shape.")
            }
            val updatedAtEpochMillis = (entry["updatedAt"] as? JsonPrimitive)
                ?.longOrNull
                ?.takeIf { it > 0L }
                ?.let { it * 1_000L }
            val score = (entry["score"] as? JsonPrimitive)?.contentOrNull?.toFloatOrNull()
            val customLists = parseCustomListNames(entry["customLists"])

            val media = try {
                parseMediaItem(mediaObject).copy(
                    userProgress = UserProgress(
                        progress = progress,
                        status = status,
                        score = score,
                        customLists = customLists,
                        updatedAtEpochMillis = updatedAtEpochMillis
                    )
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                return malformed("A MediaList entry contains malformed media metadata.")
            }
            entries += media
        }
    }

    return AniListResult.Success(AnimeLibraryChunk(entries, hasNextChunk))
}

internal fun parseAnimeLibraryChunk(collection: JsonObject): AniListResult<AnimeLibraryChunk> =
    parseLibraryChunk(collection, MediaType.ANIME)

private fun deduplicateLibrary(entries: List<Media>): AniListResult<List<Media>> {
    val byId = linkedMapOf<Long, Media>()
    for (entry in entries) {
        val anilistId = entry.anilistId
            ?: return malformed("AniList library entry is missing its AniList ID.")
        val existing = byId[anilistId]
        if (existing == null) {
            byId[anilistId] = entry
            continue
        }

        val oldProgress = existing.userProgress
        val newProgress = entry.userProgress
        if (oldProgress?.progress != null && newProgress?.progress != null &&
            oldProgress.progress != newProgress.progress
        ) {
            return malformed("Duplicate library entries disagree on progress for media ${entry.id}.")
        }
        if (oldProgress?.status != null && newProgress?.status != null &&
            oldProgress.status != newProgress.status
        ) {
            return malformed("Duplicate library entries disagree on status for media ${entry.id}.")
        }

        val progress = oldProgress ?: newProgress ?: UserProgress()
        byId[anilistId] = existing.copy(
            userProgress = progress.copy(
                progress = oldProgress?.progress ?: newProgress?.progress,
                status = oldProgress?.status ?: newProgress?.status
            )
        )
    }
    return AniListResult.Success(byId.values.toList())
}

private fun isAuthenticationError(error: JsonObject): Boolean {
    val message = error["message"].stringOrNull().orEmpty().lowercase()
    val status = (error["status"] as? JsonPrimitive)?.intOrNull
    val code = ((error["extensions"] as? JsonObject)?.get("code") as? JsonPrimitive)
        .stringOrNull()?.uppercase()
    return status == 401 || status == 403 || code in setOf("UNAUTHENTICATED", "UNAUTHORIZED", "FORBIDDEN") ||
        "unauthorized" in message || "unauthenticated" in message || "authentication required" in message ||
        "must be authenticated" in message
}

private fun isRateLimitError(error: JsonObject): Boolean {
    val status = (error["status"] as? JsonPrimitive)?.intOrNull
    val message = error["message"].stringOrNull().orEmpty()
    return status == 429 || message.contains("too many requests", ignoreCase = true) ||
        message.contains("rate limit", ignoreCase = true)
}

private fun <T> malformed(detail: String): AniListResult<T> =
    AniListResult.Failure(AniListError.MalformedResponse(detail))

/** Shared parser kept internal so its API mapping can be covered by offline common tests. */
private fun JsonElement?.stringOrNull(): String? = (this as? JsonPrimitive)?.contentOrNull

private fun JsonObject.imageUrl(): String? = (this["image"] as? JsonObject)?.let { image ->
    image["large"].stringOrNull() ?: image["medium"].stringOrNull()
}

private fun JsonObject.toRelated(relationType: String?): AniListRelatedMedia? {
    val id = (this["id"] as? JsonPrimitive)?.longOrNull?.takeIf { it > 0L } ?: return null
    val title = this["title"] as? JsonObject
    val english = title?.get("english").stringOrNull()
    val romaji = title?.get("romaji").stringOrNull()
    val native = title?.get("native").stringOrNull()
    val score = ((this["meanScore"] as? JsonPrimitive)?.intOrNull
        ?: (this["averageScore"] as? JsonPrimitive)?.intOrNull)?.div(10f)
    val cover = (this["coverImage"] as? JsonObject)?.let { image ->
        image["large"].stringOrNull() ?: image["medium"].stringOrNull()
    }
    return AniListRelatedMedia(id, relationType, english, romaji, native,
        this["format"].stringOrNull(), score, cover)
}

internal fun parseMediaListEntry(obj: JsonObject): MediaListEntry {
    val id = (obj["id"] as? JsonPrimitive)?.longOrNull ?: 0L
    val mediaId = (obj["mediaId"] as? JsonPrimitive)?.longOrNull ?: 0L
    val statusStr = obj["status"].stringOrNull()
    val status = statusStr?.let { raw -> MediaListStatus.entries.firstOrNull { it.name == raw } }
    val score = (obj["score"] as? JsonPrimitive)?.contentOrNull?.toFloatOrNull()
    val progress = (obj["progress"] as? JsonPrimitive)?.intOrNull ?: 0
    val progressVolumes = (obj["progressVolumes"] as? JsonPrimitive)?.intOrNull
    val repeat = (obj["repeat"] as? JsonPrimitive)?.intOrNull ?: 0
    val isPrivate = (obj["private"] as? JsonPrimitive)?.booleanOrNull ?: false
    val notes = obj["notes"].stringOrNull()
    val hiddenFromStatusLists = (obj["hiddenFromStatusLists"] as? JsonPrimitive)?.booleanOrNull ?: false
    val priority = (obj["priority"] as? JsonPrimitive)?.intOrNull ?: 0
    val customLists = parseCustomListNames(obj["customLists"])
    val advancedScores = parseAdvancedScores(obj["advancedScores"])

    val parseDate = { dateObj: JsonObject? ->
        if (dateObj == null) null
        else {
            val y = (dateObj["year"] as? JsonPrimitive)?.intOrNull
            val m = (dateObj["month"] as? JsonPrimitive)?.intOrNull
            val d = (dateObj["day"] as? JsonPrimitive)?.intOrNull
            if (y != null || m != null || d != null) FuzzyDate(y, m, d) else null
        }
    }

    val startedAt = parseDate(obj["startedAt"] as? JsonObject)
    val completedAt = parseDate(obj["completedAt"] as? JsonObject)

    return MediaListEntry(
        id = id,
        mediaId = mediaId,
        status = status,
        score = score,
        progress = progress,
        progressVolumes = progressVolumes,
        repeat = repeat,
        isPrivate = isPrivate,
        notes = notes,
        hiddenFromStatusLists = hiddenFromStatusLists,
        priority = priority,
        customLists = customLists,
        advancedScores = advancedScores,
        startedAt = startedAt,
        completedAt = completedAt
    )
}

private fun parseCustomListNames(value: JsonElement?): List<String> = when (value) {
    is JsonObject -> value.entries.mapNotNull { (name, enabled) ->
        name.takeIf { (enabled as? JsonPrimitive)?.booleanOrNull == true }
    }
    is JsonArray -> value.mapNotNull { item ->
        when (item) {
            is JsonPrimitive -> item.contentOrNull
            is JsonObject -> {
                val name = item["name"].stringOrNull() ?: item["customList"].stringOrNull()
                val enabled = (item["enabled"] as? JsonPrimitive)?.booleanOrNull
                name?.takeIf { enabled != false }
            }
            else -> null
        }
    }.distinct()
    else -> emptyList()
}

private fun parseAdvancedScores(value: JsonElement?): Map<String, Float> = when (value) {
    is JsonObject -> value.mapNotNull { (name, score) ->
        (score as? JsonPrimitive)?.floatOrNull?.let { name to it }
    }.toMap()
    is JsonArray -> value.mapIndexedNotNull { index, score ->
        (score as? JsonPrimitive)?.floatOrNull?.let { index.toString() to it }
    }.toMap()
    else -> emptyMap()
}

internal fun parseMediaItem(obj: JsonObject): Media {
        val id = obj["id"]?.jsonPrimitive?.longOrNull ?: 0L
        val malId = obj["idMal"]?.jsonPrimitive?.longOrNull
        val typeStr = obj["type"].stringOrNull() ?: "ANIME"
        val type = try { MediaType.valueOf(typeStr) } catch (e: Exception) { MediaType.ANIME }

        val titleObj = obj["title"] as? JsonObject
        val title = MediaTitle(
            userPreferred = titleObj?.get("userPreferred").stringOrNull() ?: titleObj?.get("english").stringOrNull()
                ?: titleObj?.get("romaji").stringOrNull() ?: titleObj?.get("native").stringOrNull() ?: "Untitled",
            english = titleObj?.get("english").stringOrNull(),
            romaji = titleObj?.get("romaji").stringOrNull(),
            native = titleObj?.get("native").stringOrNull()
        )
        val synonyms = (obj["synonyms"] as? JsonArray)?.mapNotNull { it.stringOrNull() }.orEmpty()

        val coverObj = obj["coverImage"] as? JsonObject
        val coverImage = MediaCoverImage(
            extraLarge = coverObj?.get("extraLarge").stringOrNull(),
            large = coverObj?.get("large").stringOrNull(),
            medium = coverObj?.get("medium").stringOrNull(),
            color = coverObj?.get("color").stringOrNull()
        )

        val bannerImage = obj["bannerImage"].stringOrNull()
        val format = obj["format"].stringOrNull()
        val statusStr = obj["status"].stringOrNull()
        val status = statusStr?.let { value -> MediaStatus.entries.firstOrNull { it.name == value } }

        val description = obj["description"].stringOrNull()
        val averageScore = obj["averageScore"]?.jsonPrimitive?.intOrNull
        val meanScore = obj["meanScore"]?.jsonPrimitive?.intOrNull
        val popularity = obj["popularity"]?.jsonPrimitive?.intOrNull
        val favourites = obj["favourites"]?.jsonPrimitive?.intOrNull
        val trending = obj["trending"]?.jsonPrimitive?.intOrNull
        val episodes = obj["episodes"]?.jsonPrimitive?.intOrNull
        val chapters = obj["chapters"]?.jsonPrimitive?.intOrNull
        val volumes = obj["volumes"]?.jsonPrimitive?.intOrNull

        val genres = (obj["genres"] as? JsonArray)?.mapNotNull { it.stringOrNull() } ?: emptyList()

        val tagsObj = obj["tags"] as? JsonArray
        val tags = tagsObj?.mapNotNull { tagVal ->
            val tag = tagVal as? JsonObject ?: return@mapNotNull null
            val tagName = tag["name"].stringOrNull() ?: return@mapNotNull null
            MediaTag(
                id = (tag["id"] as? JsonPrimitive)?.intOrNull ?: 0,
                name = tagName,
                rank = (tag["rank"] as? JsonPrimitive)?.intOrNull,
                isMediaSpoiler = (tag["isMediaSpoiler"] as? JsonPrimitive)?.booleanOrNull ?: false,
                isGeneralSpoiler = (tag["isGeneralSpoiler"] as? JsonPrimitive)?.booleanOrNull ?: false,
                isAdult = (tag["isAdult"] as? JsonPrimitive)?.booleanOrNull ?: false
            )
        } ?: emptyList()

        val studios = (obj["studios"] as? JsonObject)
            ?.get("nodes")?.let { it as? JsonArray }?.mapNotNull { (it as? JsonObject)?.get("name").stringOrNull() }
            ?: emptyList()

        val season = obj["season"].stringOrNull()
        val seasonYear = obj["seasonYear"]?.jsonPrimitive?.intOrNull
        val sourceMaterial = obj["source"].stringOrNull()

        val airingObj = obj["nextAiringEpisode"] as? JsonObject
        val nextAiring = airingObj?.let {
            AiringSchedule(
                airingAt = (it["airingAt"] as? JsonPrimitive)?.longOrNull,
                timeUntilAiring = (it["timeUntilAiring"] as? JsonPrimitive)?.longOrNull,
                episode = (it["episode"] as? JsonPrimitive)?.intOrNull
            )
        }

        val isFavourite = (obj["isFavourite"] as? JsonPrimitive)?.booleanOrNull ?: false
        val isAdult = (obj["isAdult"] as? JsonPrimitive)?.booleanOrNull ?: false

        return Media(
            id = id.toString(),
            anilistId = id.takeIf { it > 0L },
            malId = malId,
            externalIds = buildSet {
                id.takeIf { it > 0L }?.let { add(ExternalMediaId(MediaIdProvider.ANILIST, it)) }
                malId?.takeIf { it > 0L }?.let { add(ExternalMediaId(MediaIdProvider.MYANIMELIST, it)) }
            },
            type = type,
            title = title,
            synonyms = synonyms,
            coverImage = coverImage,
            bannerImage = bannerImage,
            format = format,
            status = status,
            description = description,
            averageScore = averageScore,
            meanScore = meanScore,
            popularity = popularity,
            favourites = favourites,
            trending = trending,
            episodes = episodes,
            chapters = chapters,
            volumes = volumes,
            genres = genres,
            tags = tags,
            studios = studios,
            season = season,
            seasonYear = seasonYear,
            sourceMaterial = sourceMaterial,
            nextAiringEpisode = nextAiring,
            relations = parseRelations(obj),
            isFavourite = isFavourite,
            isAdult = isAdult
        )
    }

private fun parseRelations(obj: JsonObject): List<MediaRelation> {
    val edges = (obj["relations"] as? JsonObject)?.get("edges") as? JsonArray
        ?: return emptyList()

    return edges.mapNotNull { edgeValue ->
        val edge = edgeValue as? JsonObject ?: return@mapNotNull null
        val node = edge["node"] as? JsonObject ?: return@mapNotNull null
        val rawRelationType = edge["relationType"].stringOrNull()
        val relationType = rawRelationType?.let { raw ->
            MediaRelationType.entries.firstOrNull { it.name == raw } ?: MediaRelationType.UNKNOWN
        }
        val rawStatus = node["status"].stringOrNull()
        val status = rawStatus?.let { raw ->
            MediaStatus.entries.firstOrNull { it.name == raw }
        }

        MediaRelation(
            relationType = relationType,
            relationTypeRaw = rawRelationType,
            media = MediaRelationTarget(
                id = (node["id"] as? JsonPrimitive)?.longOrNull,
                format = node["format"].stringOrNull(),
                status = status
            )
        )
    }
}
