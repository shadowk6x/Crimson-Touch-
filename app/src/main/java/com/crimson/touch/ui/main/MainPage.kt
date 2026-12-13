package com.crimson.touch.ui.main

import android.webkit.WebView
import android.webkit.WebResourceRequest
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.compose.AsyncImage
import com.crimson.touch.R
import com.crimson.touch.core.model.MediaType
import com.crimson.touch.core.model.ActivityType
import com.crimson.touch.core.model.User
import com.crimson.touch.core.model.UserActivity
import com.crimson.touch.core.network.anilist.AniListApi
import com.crimson.touch.core.network.anilist.AniListConnectionDirection
import com.crimson.touch.core.network.anilist.AniListActivityEngagement
import com.crimson.touch.core.network.anilist.AniListActivityReply
import com.crimson.touch.core.network.anilist.AniListAiringScheduleEntry
import com.crimson.touch.core.network.anilist.AniListBrowseQuery
import com.crimson.touch.core.network.anilist.AniListResult
import com.crimson.touch.core.network.anilist.AniListUserProfileData
import com.crimson.touch.core.network.extension.ExtensionRegistry
import com.crimson.touch.core.repository.LibraryStateHolder
import com.crimson.touch.core.repository.SearchProviderRegistry
import com.crimson.touch.core.ui.shell.LibraryScreen
import com.crimson.touch.core.ui.theme.rememberReducedMotionFloat
import com.crimson.touch.ui.auth.toDisplayMessage
import com.crimson.touch.ui.components.DiscoverVectorIcons
import com.crimson.touch.ui.components.PageTitle
import com.crimson.touch.ui.components.SilverPullToRefreshBox
import com.crimson.touch.ui.detail.ListEntryEditorSheet
import com.crimson.touch.ui.model.MediaKind
import com.crimson.touch.ui.model.TitleCard
import com.crimson.touch.ui.model.toTitleCard
import com.crimson.touch.ui.settings.InfoPanel
import com.crimson.touch.ui.settings.ProfileHero
import com.crimson.touch.ui.settings.ProfileTabs
import com.crimson.touch.ui.settings.SettingRow
import com.crimson.touch.ui.settings.StatsRow
import com.crimson.touch.ui.theme.Ink
import com.crimson.touch.ui.theme.AccentBase
import com.crimson.touch.ui.theme.AccentBright
import com.crimson.touch.ui.theme.AccentShadow
import com.crimson.touch.ui.theme.Line
import com.crimson.touch.ui.theme.Muted
import com.crimson.touch.ui.theme.Silver
import com.crimson.touch.ui.theme.SilverBright
import com.crimson.touch.ui.theme.reducedMotionEnabled
import com.crimson.touch.ui.theme.Surface
import com.crimson.touch.ui.theme.SurfaceRaised
import com.crimson.touch.ui.theme.White
import com.crimson.touch.ui.theme.rememberSubtleSilverShimmer
import com.crimson.touch.ui.settings.appearanceScrollbar
import kotlinx.coroutines.delay
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.jsoup.Jsoup
import org.jsoup.safety.Safelist
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val CATEGORY_RAIL_ITEM_LIMIT = 35

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MainPage(
    tab: String,
    searchVisible: Boolean,
    onToggleSearch: () -> Unit,
    animeTitles: List<TitleCard>,
    mangaTitles: List<TitleCard>,
    animeTrendingTitles: List<TitleCard> = animeTitles,
    animePopularTitles: List<TitleCard> = animeTitles,
    animeTopRatedTitles: List<TitleCard> = animeTitles,
    animeFavouriteTitles: List<TitleCard> = animeTitles,
    animeNewReleaseTitles: List<TitleCard> = emptyList(),
    mangaTrendingTitles: List<TitleCard> = mangaTitles,
    mangaPopularTitles: List<TitleCard> = mangaTitles,
    mangaTopRatedTitles: List<TitleCard> = mangaTitles,
    mangaFavouriteTitles: List<TitleCard> = mangaTitles,
    mangaNewReleaseTitles: List<TitleCard> = emptyList(),
    catalogueLoading: Boolean,
    animeCatalogueError: String?,
    mangaCatalogueError: String?,
    onRetryCatalogue: () -> Unit,
    search: String,
    onSearch: (String) -> Unit,
    anilistUser: User? = null,
    unreadNotificationCount: Int = 0,
    profileUser: User? = null,
    anilistToken: String? = null,
    incognitoMode: Boolean = false,
    offlineMode: Boolean = false,
    adultContentFilter: Boolean? = false,
    showAdultContentInList: Boolean = true,
    onGoOnline: () -> Unit = {},
    initialProfileSection: String = "Overview",
    onOpenForums: () -> Unit = {},
    onConnectAniList: () -> Unit = {},
    onManageAniListBanner: () -> Unit = {},
    onSelect: (TitleCard) -> Unit,
    onOpenListEditor: (TitleCard) -> Unit = {},
    onOpenProfileLibrary: (User, MediaType?) -> Unit = { _, _ -> },
    onOpenProfileConnections: (User, Boolean) -> Unit = { _, _ -> },
    libraryStateHolder: LibraryStateHolder,
    searchProviders: SearchProviderRegistry,
    extensionRegistry: ExtensionRegistry,
    onSettings: () -> Unit,
    onExtensions: () -> Unit,
    onOpenCategoryViewAll: (CategoryViewRequest) -> Unit,
    modifier: Modifier,
) {
    val libraryState by libraryStateHolder.state.collectAsState()
    val notificationAccent = rememberSubtleSilverShimmer()
    var pullRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(catalogueLoading, pullRefreshing) {
        if (pullRefreshing && !catalogueLoading) {
            delay(450)
            if (!catalogueLoading) pullRefreshing = false
        }
    }
    val allCatalogue = remember(
        animeTitles, mangaTitles, animeTrendingTitles, mangaTrendingTitles,
        animePopularTitles, mangaPopularTitles, animeNewReleaseTitles, mangaNewReleaseTitles
    ) {
        (animeTitles + mangaTitles + animeTrendingTitles + mangaTrendingTitles + animePopularTitles + mangaPopularTitles + animeNewReleaseTitles + mangaNewReleaseTitles)
            .distinctBy { it.anilistId ?: it.title }
    }
    val continueEntryOrder = remember {
        compareByDescending<com.crimson.touch.core.repository.LibraryEntry> {
            maxOf(it.lastConsumedAtEpoch ?: 0L, it.media.userProgress?.updatedAtEpochMillis ?: 0L)
                .takeIf { activityAt -> activityAt > 0L } ?: it.lastUpdatedEpoch
        }.thenBy { it.media.title.userPreferred.lowercase() }
            .thenBy { it.media.anilistId ?: Long.MAX_VALUE }
            .thenBy { it.media.id }
    }

    val rawContinueAnime = remember(libraryState.allEntries, showAdultContentInList, continueEntryOrder) {
        libraryState.allEntries
            .filter { entry ->
                (showAdultContentInList || !entry.media.isAdult) &&
                entry.media.type == MediaType.ANIME &&
                !entry.hideInHomeScreen &&
                (entry.status == com.crimson.touch.core.model.MediaListStatus.CURRENT ||
                    entry.status == com.crimson.touch.core.model.MediaListStatus.REPEATING ||
                    entry.media.userProgress?.status == com.crimson.touch.core.model.MediaListStatus.CURRENT ||
                    entry.media.userProgress?.status == com.crimson.touch.core.model.MediaListStatus.REPEATING)
            }
            .sortedWith(continueEntryOrder)
            .distinctBy { it.media.anilistId ?: it.media.id }
            .map { it.media.toTitleCard() }
    }

    val rawContinueManga = remember(libraryState.allEntries, showAdultContentInList, continueEntryOrder) {
        libraryState.allEntries
            .filter { entry ->
                (showAdultContentInList || !entry.media.isAdult) &&
                entry.media.type == MediaType.MANGA &&
                !entry.hideInHomeScreen &&
                (entry.status == com.crimson.touch.core.model.MediaListStatus.CURRENT ||
                    entry.status == com.crimson.touch.core.model.MediaListStatus.REPEATING ||
                    entry.media.userProgress?.status == com.crimson.touch.core.model.MediaListStatus.CURRENT ||
                    entry.media.userProgress?.status == com.crimson.touch.core.model.MediaListStatus.REPEATING)
            }
            .sortedWith(continueEntryOrder)
            .distinctBy { it.media.anilistId ?: it.media.id }
            .map { it.media.toTitleCard() }
    }

    // These rails represent actual local/tracker progress. Falling back to the
    // catalogue made unrelated titles appear as if they were in progress.
    val continueAnime = rawContinueAnime
    val continueManga = rawContinueManga

    val continueClick: (TitleCard) -> Unit = { card -> onSelect(card) }

    if (tab == "Library") {
        var editingLibraryCard by remember { mutableStateOf<TitleCard?>(null) }
        var libraryPullRefreshing by remember { mutableStateOf(false) }
        LaunchedEffect(libraryState.isLoading, libraryPullRefreshing) {
            if (libraryPullRefreshing && !libraryState.isLoading) {
                delay(450)
                if (!libraryState.isLoading) libraryPullRefreshing = false
            }
        }
        SilverPullToRefreshBox(
            isRefreshing = libraryPullRefreshing,
            completionRequested = libraryPullRefreshing,
            onRefresh = {
                libraryPullRefreshing = true
                libraryStateHolder.refreshFromAniList()
            },
            modifier = modifier.fillMaxSize()
        ) {
            Box(Modifier.fillMaxSize()) {
                LibraryScreen(
                    stateHolder = libraryStateHolder,
                    onMediaSelect = { targetId ->
                        val match = libraryState.allEntries.firstOrNull { it.media.anilistId == targetId || it.media.id == targetId.toString() }?.media?.toTitleCard()
                            ?: allCatalogue.firstOrNull { it.anilistId == targetId || it.rawMedia?.id == targetId.toString() }
                            ?: TitleCard(title = "Media #$targetId", info = "", genres = "", description = "", mark = "✦", colors = listOf(Color(0xFF172744), Color(0xFF405D91)), anilistId = targetId)
                        onSelect(match)
                    },
                    onOpenEditor = { entry ->
                        if (anilistToken.isNullOrBlank()) onConnectAniList()
                        else if (entry.media.anilistId != null) editingLibraryCard = entry.media.toTitleCard()
                    },
                    onProfileClick = onSettings,
                    notificationCount = unreadNotificationCount,
                    notificationAccent = notificationAccent,
                userAvatar = anilistUser?.avatar,
                    includeAdultContent = showAdultContentInList
                )

                if (editingLibraryCard != null && !anilistToken.isNullOrBlank()) {
                    ListEntryEditorSheet(
                        title = editingLibraryCard!!,
                        anilistToken = anilistToken,
                        libraryStateHolder = libraryStateHolder,
                        onDismiss = { editingLibraryCard = null },
                        onSaveSuccess = { libraryStateHolder.refreshFromAniList() }
                    )
                }
            }
        }
        return
    }

    if (offlineMode) {
        if (tab == "Home" || tab == "Anime" || tab == "Manga") {
            OfflineLibraryScreen(
                tab = tab,
                onGoOnline = onGoOnline,
                modifier = modifier
            )
            return
        }
        Column(modifier.fillMaxSize()) {
            AppHeader(tab = tab, user = anilistUser, incognitoMode = incognitoMode, unreadNotificationCount = unreadNotificationCount, onProfileClick = onSettings, onSearch = onToggleSearch)
            Column(
                Modifier.fillMaxWidth().weight(1f).padding(horizontal = 22.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Offline Mode", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("Browsing and AniList sync are paused. Your last synced list may be out of date.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
                Spacer(Modifier.height(18.dp))
                Text(
                    "Go Online",
                    Modifier.clip(CircleShape).background(SurfaceRaised).border(1.dp, SilverBright, CircleShape)
                        .clickable(onClick = onGoOnline).padding(horizontal = 20.dp, vertical = 11.dp),
                    color = SilverBright,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        return
    }

    // Top Right Search Button opens Discover layout for Home, Anime, and Manga screens only
    if (searchVisible && (tab == "Home" || tab == "Anime" || tab == "Manga")) {
        DiscoverScreen(
            searchQuery = search,
            onSearchQueryChange = onSearch,
            animeTitles = animeTitles,
            mangaTitles = mangaTitles,
            onSelect = onSelect,
            onViewAll = onOpenCategoryViewAll,
            onClose = onToggleSearch,
            searchProviders = searchProviders,
            extensionRegistry = extensionRegistry,
            onOpenExtensions = onExtensions,
            onOpenListEditor = onOpenListEditor,
            includeAdultContent = adultContentFilter,
            modifier = modifier
        )
        return
    }

    val searchApi = remember { AniListApi() }
    val releaseCalendarApi = remember { AniListApi() }
    var releaseCalendarOpen by remember { mutableStateOf(false) }
    var releaseCalendarMonth by remember { mutableStateOf(firstDayOfCurrentMonth()) }
    var releaseCalendarSelectedDay by remember { mutableStateOf(startOfLocalDay()) }
    var releaseCalendarSchedules by remember { mutableStateOf<List<AniListAiringScheduleEntry>>(emptyList()) }
    var releaseCalendarLoading by remember { mutableStateOf(false) }
    var releaseCalendarError by remember { mutableStateOf<String?>(null) }
    var releaseCalendarRefreshKey by remember { mutableIntStateOf(0) }
    LaunchedEffect(tab) {
        if (tab != "Home") releaseCalendarOpen = false
    }
    LaunchedEffect(tab, releaseCalendarOpen, releaseCalendarMonth, offlineMode, adultContentFilter, releaseCalendarRefreshKey) {
        if (tab != "Home" || !releaseCalendarOpen) return@LaunchedEffect
        if (offlineMode) {
            releaseCalendarSchedules = emptyList()
            releaseCalendarLoading = false
            releaseCalendarError = null
            return@LaunchedEffect
        }
        val (startAt, endAt) = monthBoundsEpochSeconds(releaseCalendarMonth)
        releaseCalendarSchedules = emptyList()
        releaseCalendarError = null
        releaseCalendarLoading = true
        val loaded = mutableListOf<AniListAiringScheduleEntry>()
        var page = 1
        var hasNextPage = true
        while (hasNextPage && page <= 20) {
            when (val result = releaseCalendarApi.getAiringSchedulesResult(
                startAt = startAt,
                endAt = endAt,
                page = page,
                perPage = 50,
                includeAdult = adultContentFilter != false
            )) {
                is AniListResult.Success -> {
                    loaded += result.value.schedules
                    hasNextPage = result.value.hasNextPage
                    page++
                }
                is AniListResult.Failure -> {
                    releaseCalendarError = result.error.toDisplayMessage()
                    hasNextPage = false
                }
            }
        }
        releaseCalendarSchedules = loaded.distinctBy { "${it.media.anilistId}:${it.episode}:${it.airingAt}" }.sortedBy { it.airingAt }
        releaseCalendarLoading = false
    }
    var profileSection by remember(initialProfileSection) { mutableStateOf(initialProfileSection) }
    var profileRefreshKey by remember { mutableIntStateOf(0) }
    val viewedProfileUserId = profileUser?.id?.takeIf { it > 0L } ?: anilistUser?.id
    var profileData by remember(viewedProfileUserId, anilistToken) { mutableStateOf<AniListUserProfileData?>(null) }
    val displayedProfileUser = profileData?.user ?: profileUser ?: anilistUser
    var profileLoading by remember(viewedProfileUserId, anilistToken) { mutableStateOf(false) }
    var profileError by remember(viewedProfileUserId, anilistToken) { mutableStateOf<String?>(null) }
    val profileApi = remember { AniListApi() }
    var activityItems by remember(viewedProfileUserId) { mutableStateOf<List<UserActivity>>(emptyList()) }
    var activityLoading by remember(viewedProfileUserId) { mutableStateOf(false) }
    var activityError by remember(viewedProfileUserId) { mutableStateOf<String?>(null) }
    var activityHasNextPage by remember(viewedProfileUserId) { mutableStateOf(false) }
    var activityPage by remember(viewedProfileUserId) { mutableIntStateOf(1) }
    var activityActionError by remember { mutableStateOf<String?>(null) }
    var activityActionId by remember { mutableStateOf<Long?>(null) }
    var selectedActivity by remember { mutableStateOf<UserActivity?>(null) }
    var activityEngagement by remember { mutableStateOf<AniListActivityEngagement?>(null) }
    var activityEngagementLoading by remember { mutableStateOf(false) }
    var activityEngagementError by remember { mutableStateOf<String?>(null) }
    var activityReplyDraft by remember { mutableStateOf("") }
    var activityReplySubmitting by remember { mutableStateOf(false) }
    var pendingActivityDelete by remember { mutableStateOf<UserActivity?>(null) }
    val activityApi = remember { AniListApi() }
    val activityScope = rememberCoroutineScope()
    LaunchedEffect(tab, viewedProfileUserId, anilistToken, offlineMode, profileRefreshKey) {
        if (tab != "Profile") return@LaunchedEffect
        val userId = viewedProfileUserId ?: 0L
        val token = anilistToken
        if (offlineMode || token.isNullOrBlank() || userId <= 0L) {
            profileData = null
            profileLoading = false
            return@LaunchedEffect
        }
        profileLoading = true
        profileError = null
        when (val result = profileApi.getUserProfileDetails(token, userId)) {
            is AniListResult.Success -> {
                val (followersResult, followingResult) = coroutineScope {
                    val followers = async {
                        profileApi.getUserConnections(token, userId, AniListConnectionDirection.FOLLOWERS, perPage = 1)
                    }
                    val following = async {
                        profileApi.getUserConnections(token, userId, AniListConnectionDirection.FOLLOWING, perPage = 1)
                    }
                    followers.await() to following.await()
                }
                profileData = result.value.copy(
                    user = result.value.user.copy(
                        followersCount = (followersResult as? AniListResult.Success)?.value?.total ?: result.value.user.followersCount,
                        followingCount = (followingResult as? AniListResult.Success)?.value?.total ?: result.value.user.followingCount
                    )
                )
            }
            is AniListResult.Failure -> {
                profileData = null
                profileError = result.error.toDisplayMessage()
            }
        }
        profileLoading = false
    }
    LaunchedEffect(tab, profileSection, viewedProfileUserId, anilistToken, offlineMode, profileRefreshKey) {
        if (tab != "Profile" || profileSection !in setOf("Overview", "Activity")) return@LaunchedEffect
        activityItems = emptyList()
        activityError = null
        activityPage = 1
        activityHasNextPage = false
        val userId = viewedProfileUserId ?: 0L
        if (offlineMode || userId <= 0L) {
            activityLoading = false
            return@LaunchedEffect
        }
        activityLoading = true
        when (val result = activityApi.getUserActivityResult(userId, page = 1, accessToken = anilistToken)) {
            is AniListResult.Success -> {
                activityItems = result.value.activities
                activityHasNextPage = result.value.hasNextPage
            }
            is AniListResult.Failure -> activityError = result.error.toDisplayMessage()
        }
        activityLoading = false
    }
    val loadMoreActivity: () -> Unit = {
        val userId = viewedProfileUserId ?: 0L
        if (!activityLoading && activityHasNextPage && userId > 0L && !offlineMode) {
            activityLoading = true
            val nextPage = activityPage + 1
            activityScope.launch {
                when (val result = activityApi.getUserActivityResult(userId, page = nextPage, accessToken = anilistToken)) {
                    is AniListResult.Success -> {
                        activityItems = activityItems + result.value.activities
                        activityPage = nextPage
                        activityHasNextPage = result.value.hasNextPage
                        activityError = null
                    }
                    is AniListResult.Failure -> activityError = result.error.toDisplayMessage()
                }
                activityLoading = false
            }
        }
    }
    val openActivityConversation: (UserActivity) -> Unit = { activity ->
        val token = anilistToken
        if (token.isNullOrBlank() || offlineMode) {
            onConnectAniList()
        } else {
            selectedActivity = activity
            activityEngagement = null
            activityEngagementError = null
            activityEngagementLoading = true
            activityReplyDraft = ""
            activityScope.launch {
                when (val result = activityApi.getActivityEngagementResult(activity.id, token)) {
                    is AniListResult.Success -> {
                        if (selectedActivity?.id == activity.id) {
                            activityEngagement = result.value
                            activityItems = activityItems.map { current ->
                                if (current.id == activity.id) current.copy(
                                    likeCount = result.value.likeCount,
                                    replyCount = result.value.replyCount,
                                    isLiked = result.value.isLiked
                                ) else current
                            }
                        }
                    }
                    is AniListResult.Failure -> activityEngagementError = result.error.toDisplayMessage()
                }
                if (selectedActivity?.id == activity.id) activityEngagementLoading = false
            }
        }
    }
    val toggleActivityLike: (UserActivity) -> Unit = { activity ->
        val token = anilistToken
        if (token.isNullOrBlank() || offlineMode) {
            onConnectAniList()
        } else if (activityActionId == null) {
            activityActionId = activity.id
            activityActionError = null
            activityScope.launch {
                when (val result = activityApi.toggleActivityLike(token, activity.id)) {
                    is AniListResult.Success -> {
                        val liked = !activity.isLiked
                        activityItems = activityItems.map { current ->
                            if (current.id == activity.id) current.copy(
                                isLiked = liked,
                                likeCount = (current.likeCount + if (liked) 1 else -1).coerceAtLeast(0)
                            ) else current
                        }
                        if (selectedActivity?.id == activity.id) {
                            activityEngagement = activityEngagement?.copy(
                                isLiked = liked,
                                likeCount = (activityEngagement?.likeCount ?: activity.likeCount) + if (liked) 1 else -1
                            )
                        }
                    }
                    is AniListResult.Failure -> activityActionError = result.error.toDisplayMessage()
                }
                activityActionId = null
            }
        }
    }
    val submitActivityReply: () -> Unit = {
        val activity = selectedActivity
        val token = anilistToken
        if (activity != null && !token.isNullOrBlank() && !activityReplySubmitting) {
            activityReplySubmitting = true
            activityEngagementError = null
            activityScope.launch {
                when (val result = activityApi.saveActivityReply(token, activity.id, activityReplyDraft)) {
                    is AniListResult.Success -> {
                        val engagement = activityEngagement
                        if (selectedActivity?.id == activity.id && engagement != null) {
                            activityEngagement = engagement.copy(
                                replies = engagement.replies + result.value,
                                replyCount = engagement.replyCount + 1
                            )
                        }
                        activityItems = activityItems.map { current ->
                            if (current.id == activity.id) current.copy(replyCount = current.replyCount + 1) else current
                        }
                        activityReplyDraft = ""
                    }
                    is AniListResult.Failure -> activityEngagementError = result.error.toDisplayMessage()
                }
                activityReplySubmitting = false
            }
        }
    }
    val confirmDeleteActivity: () -> Unit = {
        val activity = pendingActivityDelete
        val token = anilistToken
        if (activity != null && activity.userId == anilistUser?.id && !token.isNullOrBlank() && activityActionId == null) {
            activityActionId = activity.id
            activityActionError = null
            activityScope.launch {
                when (val result = activityApi.deleteActivity(token, activity.id)) {
                    is AniListResult.Success -> {
                        activityItems = activityItems.filterNot { it.id == activity.id }
                        pendingActivityDelete = null
                        if (selectedActivity?.id == activity.id) selectedActivity = null
                    }
                    is AniListResult.Failure -> activityActionError = result.error.toDisplayMessage()
                }
                activityActionId = null
            }
        }
    }
    var remoteResults by remember { mutableStateOf<List<TitleCard>>(emptyList()) }
    var searchError by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(tab, search, searchVisible, offlineMode, adultContentFilter) {
        searchError = null
        if (offlineMode) {
            remoteResults = emptyList()
            return@LaunchedEffect
        }
        val kind = when (tab) { "Anime" -> MediaKind.Anime; "Manga" -> MediaKind.Manga; else -> null }
        if ((kind == null && !(tab == "Home" && searchVisible)) || search.isBlank()) {
            remoteResults = emptyList()
        } else {
            delay(350)
            val types = if (kind == null) listOf(MediaType.ANIME, MediaType.MANGA) else listOf(if (kind == MediaKind.Anime) MediaType.ANIME else MediaType.MANGA)
            val matches = mutableListOf<TitleCard>()
            types.forEach { type ->
                when (val result = searchApi.getBrowseMediaResult(AniListBrowseQuery(type = type, search = search, perPage = 20, includeAdult = adultContentFilter))) {
                    is AniListResult.Success -> matches += result.value.media.map { it.toTitleCard() }
                    is AniListResult.Failure -> {
                        val catalogue = if (type == MediaType.ANIME) animeTitles else mangaTitles
                        matches += catalogue.filter { it.title.contains(search, true) }
                        searchError = result.error.toDisplayMessage()
                    }
                }
            }
            remoteResults = matches
        }
    }
    if (releaseCalendarOpen && tab == "Home") {
        BackHandler(enabled = true) { releaseCalendarOpen = false }
        val calendarListState = rememberLazyListState()
        LazyColumn(
            state = calendarListState,
            modifier = modifier.fillMaxSize().appearanceScrollbar(calendarListState),
            contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ReleaseCalendarSection(
                    onBack = { releaseCalendarOpen = false },
                    monthAnchorMillis = releaseCalendarMonth,
                    selectedDayMillis = releaseCalendarSelectedDay,
                    schedules = releaseCalendarSchedules,
                    isLoading = releaseCalendarLoading,
                    offlineMode = offlineMode,
                    error = releaseCalendarError,
                    onChangeMonth = { offset ->
                        val nextMonth = Calendar.getInstance().apply {
                            timeInMillis = releaseCalendarMonth
                            add(Calendar.MONTH, offset)
                            set(Calendar.DAY_OF_MONTH, 1)
                            set(Calendar.HOUR_OF_DAY, 0)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        releaseCalendarMonth = nextMonth.timeInMillis
                        releaseCalendarSelectedDay = startOfLocalDay(nextMonth.timeInMillis)
                    },
                    onSelectDay = { day ->
                        if (!day.isInDisplayedMonth) {
                            val dayMonth = Calendar.getInstance().apply {
                                timeInMillis = day.epochMillis
                                set(Calendar.DAY_OF_MONTH, 1)
                                set(Calendar.HOUR_OF_DAY, 0)
                                set(Calendar.MINUTE, 0)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            releaseCalendarMonth = dayMonth.timeInMillis
                        }
                        releaseCalendarSelectedDay = startOfLocalDay(day.epochMillis)
                    },
                    onRetry = { releaseCalendarRefreshKey++ },
                    onSelectMedia = { onSelect(it.media.toTitleCard()) }
                )
            }
        }
        return
    }

    SilverPullToRefreshBox(
        isRefreshing = pullRefreshing,
        completionRequested = pullRefreshing,
        onRefresh = {
            pullRefreshing = true
            onRetryCatalogue()
        },
        modifier = modifier.fillMaxSize()
    ) {
    val homeListState = rememberLazyListState()
    LazyColumn(
        state = homeListState,
        modifier = Modifier.fillMaxSize().appearanceScrollbar(homeListState),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header") { AppHeader(tab = tab, user = anilistUser, incognitoMode = incognitoMode, searchVisible = searchVisible, unreadNotificationCount = unreadNotificationCount, onProfileClick = onSettings, onSearch = onToggleSearch) }
        when (tab) {
            "Home" -> {
                val featuredCards = selectFeaturedCards(
                    (animeTrendingTitles + mangaTrendingTitles + animePopularTitles + mangaPopularTitles).distinctBy { it.anilistId ?: it.title },
                    limit = 11
                )
                if (featuredCards.isNotEmpty()) {
                    item(key = "hero_carousel") { HeroBannerCarousel(featuredCards, onSelect = onSelect, onLongPress = onOpenListEditor) }
                }
                item(key = "release_calendar_shortcut") { ReleaseCalendarShortcut(onClick = { releaseCalendarOpen = true }) }
                if (catalogueLoading && animeTitles.isEmpty() && mangaTitles.isEmpty()) item(key = "msg_loading") { CatalogueMessage("Loading AniList titles…") }
                if (!catalogueLoading && animeTitles.isEmpty() && animeCatalogueError != null) item(key = "retry_anime") { CatalogueRetry("Anime: $animeCatalogueError", onRetryCatalogue) }
                if (!catalogueLoading && mangaTitles.isEmpty() && mangaCatalogueError != null) item(key = "retry_manga") { CatalogueRetry("Manga: $mangaCatalogueError", onRetryCatalogue) }
                if (!catalogueLoading && animeTitles.isEmpty() && mangaTitles.isEmpty() && animeCatalogueError == null && mangaCatalogueError == null) item(key = "msg_empty") { CatalogueMessage("AniList returned no titles.") }
                if (animeNewReleaseTitles.isNotEmpty()) {
                    item(key = "heading_releasing_anime") {
                        SectionHeading("Releasing Now", "View All", sparkle = true, onAction = {
                            onOpenCategoryViewAll(CategoryViewRequest("Releasing Now", MediaType.ANIME, "START_DATE_DESC", "RELEASING"))
                        })
                    }
                    item(key = "rail_releasing_anime") { PosterRail(animeNewReleaseTitles.take(CATEGORY_RAIL_ITEM_LIMIT), "Releasing", onSelect, onOpenListEditor) }
                }
                item(key = "heading_continue_anime") {
                    SectionHeading("Continue Watching", "View All", onAction = {
                        onOpenCategoryViewAll(CategoryViewRequest("Continue Watching", MediaType.ANIME, localItems = continueAnime))
                    })
                }
                if (continueAnime.isNotEmpty()) {
                    item(key = "rail_continue_anime") { PosterRail(continueAnime, "Continue", continueClick, onOpenListEditor) }
                } else if (libraryState.isLoading) {
                    item(key = "msg_syncing_anime") { ContinueEmptyMessage("Syncing your AniList watching list…") }
                } else {
                    item(key = "msg_empty_anime") { ContinueEmptyMessage("Start watching an anime to see it here.") }
                }
                item(key = "heading_continue_manga") {
                    SectionHeading("Continue Reading", "View All", onAction = {
                        onOpenCategoryViewAll(CategoryViewRequest("Continue Reading", MediaType.MANGA, localItems = continueManga))
                    })
                }
                if (continueManga.isNotEmpty()) {
                    item(key = "rail_continue_manga") { PosterRail(continueManga, "Continue", continueClick, onOpenListEditor) }
                } else if (libraryState.isLoading) {
                    item(key = "msg_syncing_manga") { ContinueEmptyMessage("Syncing your AniList reading list…") }
                } else {
                    item(key = "msg_empty_manga") { ContinueEmptyMessage("Start reading a manga to see it here.") }
                }
                item(key = "heading_trending_anime") {
                    SectionHeading("Trending Anime Now", "View All", sparkle = true, onAction = {
                        onOpenCategoryViewAll(CategoryViewRequest("Trending Anime", MediaType.ANIME, "TRENDING_DESC"))
                    })
                }
                item(key = "rail_trending_anime") { PosterRail(animeTrendingTitles.take(CATEGORY_RAIL_ITEM_LIMIT), "Trending", onSelect, onOpenListEditor) }
                item(key = "heading_trending_manga") {
                    SectionHeading("Trending Manga Now", "View All", sparkle = true, onAction = {
                        onOpenCategoryViewAll(CategoryViewRequest("Trending Manga", MediaType.MANGA, "TRENDING_DESC"))
                    })
                }
                item(key = "rail_trending_manga") { PosterRail(mangaTrendingTitles.take(CATEGORY_RAIL_ITEM_LIMIT), "Trending", onSelect, onOpenListEditor) }
            }
            "Anime", "Manga" -> {
                val kind = if (tab == "Anime") MediaKind.Anime else MediaKind.Manga
                val catalogue = if (kind == MediaKind.Anime) animeTitles else mangaTitles
                val categoryItems = if (kind == MediaKind.Anime) {
                    (animeTrendingTitles + animePopularTitles + animeTopRatedTitles)
                } else {
                    (mangaTrendingTitles + mangaPopularTitles + mangaTopRatedTitles)
                }
                val featured = selectFeaturedCards(categoryItems.ifEmpty { catalogue }, limit = 11)
                if (featured.isNotEmpty()) item(key = "hero_carousel_${tab}") { HeroBannerCarousel(featured, onSelect = onSelect, onLongPress = onOpenListEditor) }
                val catalogueError = if (kind == MediaKind.Anime) animeCatalogueError else mangaCatalogueError
                if (catalogueLoading && catalogue.isEmpty()) item(key = "msg_loading_${tab}") { CatalogueMessage("Loading AniList titles…") }
                if (!catalogueLoading && catalogue.isEmpty() && catalogueError != null) item(key = "retry_${tab}") { CatalogueRetry(catalogueError, onRetryCatalogue) }
                if (!catalogueLoading && catalogue.isEmpty() && catalogueError == null) item(key = "msg_empty_${tab}") { CatalogueMessage("AniList returned no titles.") }
                val continueItems = if (kind == MediaKind.Anime) continueAnime else continueManga
                item(key = "heading_continue_${tab}") {
                    val continueTitle = if (kind == MediaKind.Anime) "Continue Watching" else "Continue Reading"
                    SectionHeading(continueTitle, "View All", onAction = {
                        onOpenCategoryViewAll(CategoryViewRequest(continueTitle, if (kind == MediaKind.Anime) MediaType.ANIME else MediaType.MANGA, localItems = continueItems))
                    })
                }
                if (continueItems.isNotEmpty()) {
                    item(key = "rail_continue_${tab}") { PosterRail(continueItems, "Continue", continueClick, onOpenListEditor) }
                } else if (libraryState.isLoading) {
                    item(key = "msg_syncing_${tab}") { ContinueEmptyMessage("Syncing your AniList list…") }
                } else {
                    item(key = "msg_empty_${tab}") {
                        ContinueEmptyMessage(
                            if (kind == MediaKind.Anime) "Start watching an anime to see it here."
                            else "Start reading a manga to see it here."
                        )
                    }
                }
                val categories = if (kind == MediaKind.Anime) {
                    listOf(
                        "Releasing Now" to animeNewReleaseTitles,
                        "Trending Now" to animeTrendingTitles,
                        "Most Popular" to animePopularTitles,
                        "Top Rated" to animeTopRatedTitles,
                        "Most Favourited" to animeFavouriteTitles
                    )
                } else {
                    listOf(
                        "Releasing Now" to mangaNewReleaseTitles,
                        "Trending Now" to mangaTrendingTitles,
                        "Most Popular" to mangaPopularTitles,
                        "Top Rated" to mangaTopRatedTitles,
                        "Most Favourited" to mangaFavouriteTitles
                    )
                }
                categories.forEach { (categoryTitle, itemsForCategory) ->
                    if (itemsForCategory.isNotEmpty()) {
                        val categoryType = if (kind == MediaKind.Anime) MediaType.ANIME else MediaType.MANGA
                        val sort = when (categoryTitle) {
                            "Releasing Now" -> "START_DATE_DESC"
                            "Most Popular" -> "POPULARITY_DESC"
                            "Top Rated" -> "SCORE_DESC"
                            "Most Favourited" -> "FAVOURITES_DESC"
                            else -> "TRENDING_DESC"
                        }
                        val status = "RELEASING".takeIf { categoryTitle == "Releasing Now" }
                        item(key = "heading_${tab}_${categoryTitle}") {
                            SectionHeading(categoryTitle, "View All", sparkle = categoryTitle == "Trending Now", onAction = {
                                onOpenCategoryViewAll(CategoryViewRequest(categoryTitle, categoryType, sort, status))
                            })
                        }
                        item(key = "rail_${tab}_${categoryTitle}") { PosterRail(itemsForCategory.take(CATEGORY_RAIL_ITEM_LIMIT), categoryTitle, onSelect, onOpenListEditor) }
                    }
                }
            }
            "Profile" -> {
                val visibleActivityItems = activityItems.filter { showAdultContentInList || !it.mediaIsAdult }
                val anilistListCount = profileData?.user?.stats?.let { stats ->
                    if (stats.animeCount != null || stats.mangaCount != null) {
                        (stats.animeCount ?: 0) + (stats.mangaCount ?: 0)
                    } else null
                }
                val viewingOwnProfile = displayedProfileUser?.id == anilistUser?.id
                item {
                    ProfileHero(
                        anilistListCount ?: if (viewingOwnProfile) libraryState.allEntries.size else 0,
                        user = displayedProfileUser,
                        isCurrentUser = viewingOwnProfile,
                        countCaption = if (anilistListCount != null || displayedProfileUser != null) "AniList entries" else "Connect AniList",
                        onConnect = onConnectAniList,
                        onEntriesClick = {
                            displayedProfileUser?.let { onOpenProfileLibrary(it, null) } ?: onConnectAniList()
                        },
                        onOpenConnections = onOpenProfileConnections,
                        onManageBanner = onManageAniListBanner,
                        onRefresh = { profileRefreshKey++ }
                    )
                }
                item { ProfileTabs(profileSection, { profileSection = it }) }
                when (profileSection) {
                    "Overview" -> {
                        item { SectionHeading("About", "", leadingIcon = Icons.Rounded.PersonOutline) }
                        item {
                            val about = displayedProfileUser?.about?.takeIf(String::isNotBlank)
                            if (about.isNullOrBlank()) {
                                InfoPanel(if (displayedProfileUser != null) "No profile bio is set on AniList yet." else "Connect AniList to load your profile details.")
                            } else {
                                AniListBioCard(about)
                            }
                        }
                        item { SectionHeading("Statistics", "All", onAction = { profileSection = "Stats" }, leadingIcon = Icons.Rounded.BarChart) }
                        item {
                            val localCount = if (viewedProfileUserId == anilistUser?.id) libraryState.allEntries.size else 0
                            StatsRow(anilistListCount ?: localCount, profileData?.user?.stats) {
                                displayedProfileUser?.let { onOpenProfileLibrary(it, null) } ?: onConnectAniList()
                            }
                        }
                        item {
                            InfoPanel(
                                when {
                                    profileLoading -> "Syncing profile details from AniList…"
                                    profileError != null -> "AniList profile sync failed: $profileError"
                                    profileData != null -> profileData!!.user.stats?.let { stats ->
                                        val days = stats.daysWatched?.let { "${"%.1f".format(it)} days watched" }
                                        val animeScore = stats.animeMeanScore?.let { "anime average ${"%.1f".format(it)}" }
                                        listOfNotNull(days, animeScore).joinToString(" · ").ifBlank { "Stats synced from AniList." }
                                    } ?: "Stats synced from AniList."
                                    displayedProfileUser == null -> "Connect AniList to sync this profile’s list totals and favourites."
                                    else -> "AniList statistics are not available right now."
                                }
                            )
                        }
                        item { SectionHeading("Recent Activity", "View All", onAction = { profileSection = "Activity" }, leadingIcon = Icons.Rounded.Timeline) }
                        if (visibleActivityItems.isEmpty()) {
                            item {
                                InfoPanel(
                                    when {
                                        activityLoading -> "Loading your AniList activity…"
                                        offlineMode -> "Go online to load your AniList activity."
                                        displayedProfileUser == null -> "Connect AniList to see this profile’s activity."
                                        activityError != null -> "Activity could not be loaded: $activityError"
                                        else -> "No recent activity is available yet."
                                    }
                                )
                            }
                        } else {
                            itemsIndexed(visibleActivityItems.take(3), key = { _, activity -> "profile-preview-${activity.id}" }) { _, activity ->
                                ProfileActivityCard(
                                    activity = activity,
                                    onMediaClick = { activityMediaCard(activity, libraryState.allEntries)?.let(onSelect) }
                                )
                            }
                        }
                        item {
                            SectionHeading(
                                "AniList Favourites",
                                "View All",
                                onAction = { profileSection = "Favourites" },
                                leadingIcon = Icons.Rounded.Favorite
                            )
                        }
                        val favourites = profileData?.let { data ->
                            (data.favouriteAnime + data.favouriteManga)
                                .filter { showAdultContentInList || !it.isAdult }
                                .map { it.toTitleCard() }
                        }.orEmpty()
                        if (favourites.isNotEmpty()) {
                            item { PosterRail(favourites.take(10), "Favourite", onSelect, onOpenListEditor) }
                        } else {
                            item {
                                InfoPanel(
                                    when {
                                        profileLoading -> "Loading your AniList favourites…"
                                        profileError != null -> "Favourites could not be loaded: $profileError"
                                        displayedProfileUser == null -> "Connect AniList to show this profile’s favourites here."
                                        profileData != null -> "No anime or manga favourites are set on AniList yet."
                                        else -> "AniList favourites are not available right now."
                                    }
                                )
                            }
                        }
                    }
                    "Stats" -> {
                        item {
                            ProfileStatsDashboard(
                                stats = profileData?.user?.stats,
                                userName = displayedProfileUser?.name,
                                loading = profileLoading,
                                error = profileError,
                                offlineMode = offlineMode,
                                libraryEntries = libraryState.allEntries,
                                showAdultContent = showAdultContentInList,
                                onSelect = onSelect,
                                onOpenLibrary = { kind ->
                                    displayedProfileUser?.let { onOpenProfileLibrary(it, kind) } ?: onConnectAniList()
                                }
                            )
                        }
                    }
                    "Activity" -> {
                        item { SectionHeading("Recent Activity", "", leadingIcon = Icons.Rounded.Timeline) }
                        if (activityActionError != null) {
                            item { InfoPanel("Activity action failed: $activityActionError") }
                        }
                        if (visibleActivityItems.isEmpty()) {
                            item {
                                InfoPanel(
                                    when {
                                        activityLoading -> "Loading recent activity from AniList…"
                                        offlineMode -> "Go online to load your AniList activity."
                                        displayedProfileUser == null -> "Connect AniList to see this profile’s activity."
                                        activityError != null -> "Activity could not be loaded: $activityError"
                                        else -> "No recent activity is available yet."
                                    }
                                )
                            }
                        } else {
                            itemsIndexed(visibleActivityItems, key = { _, activity -> "activity-${activity.id}" }) { _, activity ->
                                ProfileActivityCard(
                                    activity = activity,
                                    onMediaClick = { activityMediaCard(activity, libraryState.allEntries)?.let(onSelect) },
                                    showActions = true,
                                    actionLoading = activityActionId == activity.id,
                                    onLike = { toggleActivityLike(activity) },
                                    onReplies = { openActivityConversation(activity) },
                                    onHoldDelete = if (activity.userId == anilistUser?.id) {
                                        { pendingActivityDelete = activity; activityActionError = null }
                                    } else null
                                )
                                if (selectedActivity?.id == activity.id) {
                                    ActivityEngagementDialog(
                                        activity = activity,
                                        engagement = activityEngagement,
                                        loading = activityEngagementLoading,
                                        submitting = activityReplySubmitting,
                                        replyDraft = activityReplyDraft,
                                        error = activityEngagementError,
                                        onReplyDraftChange = { activityReplyDraft = it.take(8000) },
                                        onSubmitReply = submitActivityReply,
                                        onDismiss = {
                                            if (!activityReplySubmitting) {
                                                selectedActivity = null
                                                activityEngagement = null
                                            }
                                        }
                                    )
                                }
                                if (pendingActivityDelete?.id == activity.id) {
                                    AlertDialog(
                                        onDismissRequest = { if (activityActionId != activity.id) pendingActivityDelete = null },
                                        containerColor = Color(0xFF111315),
                                        title = { Text("Delete activity?", color = White, fontWeight = FontWeight.SemiBold) },
                                        text = {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text("This removes the activity from your AniList profile.", color = Muted, fontSize = 13.sp)
                                                if (activityActionError != null) Text(activityActionError!!, color = SilverBright, fontSize = 12.sp)
                                            }
                                        },
                                        confirmButton = {
                                            TextButton(onClick = confirmDeleteActivity, enabled = activityActionId != activity.id) {
                                                Text(if (activityActionId == activity.id) "Deleting…" else "Delete", color = SilverBright)
                                            }
                                        },
                                        dismissButton = {
                                            TextButton(onClick = { pendingActivityDelete = null }, enabled = activityActionId != activity.id) {
                                                Text("Cancel", color = Muted)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                        if (activityError != null && activityItems.isNotEmpty()) {
                            item { InfoPanel("More activity could not be loaded: $activityError") }
                        }
                        if (activityHasNextPage) {
                            item { ProfileActivityLoadMore(activityLoading, loadMoreActivity) }
                        }
                        if (!offlineMode) item { SettingRow("AniList Forums", "Open public community discussions", "↗", onOpenForums) }
                    }
                    else -> {
                    item { SectionHeading("Favourite Anime", "", leadingIcon = Icons.Rounded.Movie) }
                        val animeFavourites = profileData?.favouriteAnime
                            ?.filter { showAdultContentInList || !it.isAdult }
                            ?.map { it.toTitleCard() }
                            .orEmpty()
                        if (animeFavourites.isNotEmpty()) item { PosterRail(animeFavourites, "AniList favourite", onSelect, onOpenListEditor) }
                        else item {
                            InfoPanel(
                                when {
                                    profileLoading -> "Loading favourites from AniList…"
                                    profileError != null -> "Anime favourites could not be loaded: $profileError"
                                    displayedProfileUser == null -> "Connect AniList to show this user's favourite anime."
                                    profileData != null -> "No favourite anime is set on AniList."
                                    else -> "AniList favourites are not available right now."
                                }
                            )
                        }
                    item { SectionHeading("Favourite Manga", "", leadingIcon = Icons.AutoMirrored.Rounded.MenuBook) }
                        val mangaFavourites = profileData?.favouriteManga
                            ?.filter { showAdultContentInList || !it.isAdult }
                            ?.map { it.toTitleCard() }
                            .orEmpty()
                        if (mangaFavourites.isNotEmpty()) item { PosterRail(mangaFavourites, "AniList favourite", onSelect, onOpenListEditor) }
                        else item {
                            InfoPanel(
                                when {
                                    profileLoading -> "Loading favourites from AniList…"
                                    profileError != null -> "Manga favourites could not be loaded: $profileError"
                                    displayedProfileUser == null -> "Connect AniList to show this user's favourite manga."
                                    profileData != null -> "No favourite manga is set on AniList."
                                    else -> "AniList favourites are not available right now."
                                }
                            )
                        }
                    }
                }
                if (viewingOwnProfile) {
                    item { SectionHeading("Quick Links", "") }
                    item { SettingRow("Extensions", "Install and manage anime and manga sources", "▧", onExtensions) }
                    item { SettingRow("Settings", "Account, appearance, playback and more", "⚙", onSettings) }
                }
            }
        }
    }
    }
}

@Composable
private fun ActivityEngagementDialog(
    activity: UserActivity,
    engagement: AniListActivityEngagement?,
    loading: Boolean,
    submitting: Boolean,
    replyDraft: String,
    error: String?,
    onReplyDraftChange: (String) -> Unit,
    onSubmitReply: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF111315),
        title = { Text("Activity conversation", color = White, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("@${activity.userName}", color = SilverBright, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                if (loading) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = SilverBright,
                        trackColor = SurfaceRaised
                    )
                }
                if (error != null) Text(error, color = SilverBright, fontSize = 12.sp)
                if (!loading && engagement != null) {
                    Text("LIKES  ·  ${engagement.likeCount}", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    if (engagement.likes.isEmpty()) {
                        Text("No likes yet.", color = Muted, fontSize = 12.sp)
                    } else {
                        engagement.likes.take(30).forEach { user ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!user.avatar.isNullOrBlank()) {
                                    AsyncImage(
                                        model = user.avatar,
                                        contentDescription = null,
                                        modifier = Modifier.size(25.dp).clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                Text(user.name, color = Color(0xFFE2E5E9), fontSize = 12.sp)
                            }
                        }
                        if (engagement.likes.size > 30) Text("And ${engagement.likes.size - 30} more…", color = Muted, fontSize = 10.sp)
                    }
                    Text("REPLIES  ·  ${engagement.replyCount}", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    if (engagement.replies.isEmpty()) {
                        Text("Start the conversation.", color = Muted, fontSize = 12.sp)
                    } else {
                        engagement.replies.forEach { reply ->
                            Column(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.045f)).padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("${reply.user.name}  ·  ${formatActivityTime(reply.createdAt)}", color = SilverBright, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                Text(reply.text, color = Color(0xFFE2E5E9), fontSize = 12.sp, lineHeight = 17.sp)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = replyDraft,
                    onValueChange = onReplyDraftChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Write a reply…", color = Muted, fontSize = 12.sp) },
                    enabled = !submitting,
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = Line,
                        focusedBorderColor = SilverBright,
                        unfocusedContainerColor = Color(0xFF090A0C),
                        focusedContainerColor = Color(0xFF090A0C),
                        focusedTextColor = White,
                        unfocusedTextColor = White
                    )
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onSubmitReply,
                enabled = !submitting && replyDraft.trim().length in 2..8000
            ) { Text(if (submitting) "Posting…" else "Reply", color = SilverBright) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !submitting) { Text("Close", color = Muted) }
        }
    )
}

@Composable
private fun ContinueEmptyMessage(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .background(Surface, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("＋", color = SilverBright, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(10.dp))
        Text(message, color = Muted, fontSize = 12.sp)
    }
}

internal fun selectFeaturedCards(cards: List<TitleCard>, limit: Int = 11): List<TitleCard> {
    if (cards.isEmpty()) return emptyList()
    val uniqueCards = cards.distinctBy { it.anilistId ?: it.title }
    val withBanners = uniqueCards.filter { !it.bannerUrl.isNullOrBlank() }
    return if (withBanners.size < limit) {
        val remaining = uniqueCards.filter { it.bannerUrl.isNullOrBlank() }
        (withBanners + remaining).take(limit)
    } else {
        withBanners.take(limit)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun HeroBannerCarousel(
    cards: List<TitleCard>,
    onSelect: (TitleCard) -> Unit,
    onLongPress: (TitleCard) -> Unit = {}
) {
    if (cards.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { cards.size })
    val scope = rememberCoroutineScope()
    val borderOffset = rememberReducedMotionFloat(
        initialValue = -300f,
        targetValue = 1200f,
        durationMillis = 2400,
        easing = LinearEasing,
        repeatMode = RepeatMode.Restart,
        label = "hero-watch-button-border-offset",
    )
    val silverBorderBrush = remember(borderOffset) {
        Brush.linearGradient(
            colors = listOf(
                AccentShadow, AccentBase, AccentBright, Color.White, AccentBright, AccentBase, AccentShadow
            ),
            start = Offset(borderOffset - 250f, borderOffset - 250f),
            end = Offset(borderOffset, borderOffset)
        )
    }

    LaunchedEffect(pagerState, cards.size, reducedMotionEnabled) {
        if (cards.size <= 1 || reducedMotionEnabled) return@LaunchedEffect
        while (true) {
            delay(6000)
            if (!pagerState.isScrollInProgress) {
                val nextPage = (pagerState.currentPage + 1) % cards.size
                pagerState.animateScrollToPage(nextPage, animationSpec = tween(durationMillis = 600, easing = LinearEasing))
            }
        }
    }

    Box(
        Modifier
            .padding(horizontal = 18.dp)
            .fillMaxWidth()
            .height(310.dp)
            .clip(RoundedCornerShape(22.dp))
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            key = { page -> cards.getOrNull(page)?.anilistId ?: page }
        ) { page ->
            val card = cards[page]
            val imageUrl = card.bannerUrl ?: card.coverUrl
            Box(
                Modifier
                    .fillMaxSize()
                    .combinedClickable(onClick = { onSelect(card) }, onLongClick = { onLongPress(card) })
            ) {
                if (imageUrl.isNullOrBlank()) {
                    Box(Modifier.fillMaxSize().background(Brush.linearGradient(card.colors)))
                }
                AsyncImage(
                    model = imageUrl,
                    contentDescription = card.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    colorFilter = imageUrl?.let {
                        ColorFilter.tint(Color.Black.copy(alpha = 0.38f), BlendMode.Multiply)
                    }
                )

                Column(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    Text(
                        if (card.kind == MediaKind.Anime) "ANIME  •  TRENDING" else "MANGA  •  ONGOING",
                        Modifier
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        color = SilverBright,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        card.title,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (card.genres.isNotBlank()) {
                        Text(
                            card.genres,
                            color = Silver,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (card.description.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            card.description,
                            color = Color(0xFFC7CBD1),
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            Modifier
                                .clip(CircleShape)
                                .background(Color(0xFFE2E6EE))
                                .border(1.5.dp, silverBorderBrush, CircleShape)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text("▶", color = Color(0xFF0F1115), fontSize = 10.sp)
                            Text(
                                if (card.kind == MediaKind.Anime) "Watch Now" else "Read Now",
                                color = Color(0xFF0F1115),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }

        if (cards.size > 1) {
            Row(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                cards.indices.forEach { index ->
                    val isCurrent = index == pagerState.currentPage
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                scope.launch {
                                    pagerState.animateScrollToPage(index)
                                }
                            }
                            .padding(2.dp)
                    ) {
                        Box(
                            Modifier
                                .width(if (isCurrent) 22.dp else 8.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(if (isCurrent) SilverBright else Color.White.copy(alpha = 0.35f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CatalogueMessage(message: String) {
    Text(message, Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 20.dp), color = Muted, fontSize = 12.sp)
}

@Composable
internal fun CatalogueRetry(message: String, onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Couldn’t load AniList titles: $message", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
        Text("Retry", Modifier.clip(CircleShape).background(SurfaceRaised).border(1.dp, Silver, CircleShape).clickable(onClick = onRetry).padding(horizontal = 16.dp, vertical = 8.dp), color = SilverBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun AppHeader(
    tab: String,
    user: User? = null,
    incognitoMode: Boolean = false,
    searchVisible: Boolean = false,
    unreadNotificationCount: Int = 0,
    onProfileClick: () -> Unit,
    onSearch: () -> Unit
) {
    val notificationPulse = rememberReducedMotionFloat(
        initialValue = 0.48f,
        targetValue = 1f,
        durationMillis = 950,
        label = "profile-notification-pulse",
        repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
    )
    val brandShimmer = rememberSubtleSilverShimmer()
    val brandMotion = rememberReducedMotionFloat(
        initialValue = 0f,
        targetValue = 1f,
        durationMillis = 2800,
        repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
        label = "brand-logo-breathe"
    )
    val brandScale = if (reducedMotionEnabled) 1f else 0.99f + brandMotion * 0.02f
    val brandRotation = if (reducedMotionEnabled) 0f else (brandMotion - 0.5f) * 1.4f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(42.dp)
                .height(32.dp)
                .graphicsLayer {
                    scaleX = brandScale
                    scaleY = brandScale
                    rotationZ = brandRotation
                },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.crimson_touch_logo),
                contentDescription = "Crimson Touch",
                modifier = Modifier
                    .width(38.dp)
                    .height(26.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            if (incognitoMode) {
                Icon(
                    imageVector = com.crimson.touch.ui.components.ProfileVectorIcons.Incognito,
                    contentDescription = "Incognito mode is on",
                    tint = AccentBright,
                    modifier = Modifier.align(Alignment.BottomEnd).size(13.dp)
                        .clip(CircleShape).background(Ink)
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = "CRIMSON TOUCH",
            modifier = Modifier.weight(1f),
            style = TextStyle(
                brush = brandShimmer,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.35.sp
            )
        )

        // Only show Search button on Home, Anime, and Manga screens
        if (tab == "Home" || tab == "Anime" || tab == "Manga") {
            val scale by animateFloatAsState(
                targetValue = if (searchVisible) 1.25f else 1.0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                label = "search-scale"
            )
            val rotation by animateFloatAsState(
                targetValue = if (searchVisible) 90f else 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                label = "search-rotation"
            )

            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSearch)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        rotationZ = rotation
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = DiscoverVectorIcons.SearchLens,
                    contentDescription = "Search",
                    tint = if (searchVisible) White else SilverBright,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(Modifier.width(4.dp))

        // Profile Avatar Button with Silver Ring Accent
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(SurfaceRaised)
                .border(
                    androidx.compose.foundation.BorderStroke(
                        1.2.dp,
                        Brush.linearGradient(listOf(SilverBright, Silver))
                    ),
                    CircleShape
                )
                .clickable(onClick = onProfileClick),
            contentAlignment = Alignment.Center
        ) {
            if (!user?.avatar.isNullOrBlank()) {
                AsyncImage(
                    model = user.avatar,
                    contentDescription = user.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                androidx.compose.material3.Icon(
                    imageVector = com.crimson.touch.ui.components.ProfileVectorIcons.ViewProfile,
                    contentDescription = "Profile",
                    tint = SilverBright,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (unreadNotificationCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 1.dp, end = 1.dp)
                        .size(9.dp)
                        .graphicsLayer { alpha = notificationPulse }
                        .clip(CircleShape)
                        .background(brandShimmer)
                        .border(1.dp, SurfaceRaised, CircleShape)
                )
            }
        }
    }
}

@Composable
internal fun SectionHeading(
    title: String,
    action: String,
    sparkle: Boolean = false,
    onAction: () -> Unit = {},
    leadingIcon: ImageVector? = null
) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, tint = SilverBright, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
        } else if (sparkle) {
            Icon(
                imageVector = DiscoverVectorIcons.SparkleIcon,
                contentDescription = null,
                tint = SilverBright,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(title, Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = White)
        if (action.isNotBlank()) Text(
            "$action  ›",
            Modifier.clip(CircleShape).clickable(onClick = onAction).padding(horizontal = 5.dp, vertical = 7.dp),
            color = SilverBright,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
internal fun PosterRail(
    cards: List<TitleCard>,
    subtitle: String,
    onSelect: (TitleCard) -> Unit,
    onLongPress: (TitleCard) -> Unit = {}
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        items(cards, key = { it.anilistId ?: it.title }) { card ->
            PosterTile(card, subtitle, Modifier.width(118.dp), onClick = { onSelect(card) }, onLongClick = { onLongPress(card) })
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
internal fun PosterTile(
    card: TitleCard,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    Column(modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        Box(Modifier.fillMaxWidth().height(155.dp).clip(RoundedCornerShape(12.dp))) {
            if (card.coverUrl.isNullOrBlank()) {
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(card.colors)))
            } else {
                AsyncImage(model = card.coverUrl, contentDescription = card.title, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(card.title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        val subtitleText = when {
            card.info.isNotBlank() && subtitle.isNotBlank() -> "${card.info}  •  $subtitle"
            card.info.isNotBlank() -> card.info
            else -> subtitle
        }
        Text(subtitleText, color = Muted, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun SearchBox(value: String, onValue: (String) -> Unit, hint: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
        placeholder = { Text(hint, color = Muted, fontSize = 12.sp) },
        leadingIcon = {
            Icon(
                imageVector = DiscoverVectorIcons.SearchLens,
                contentDescription = "Search",
                tint = SilverBright,
                modifier = Modifier.size(18.dp)
            )
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = Line,
            focusedBorderColor = SilverBright,
            unfocusedContainerColor = Surface,
            focusedContainerColor = Surface,
            focusedTextColor = White,
            unfocusedTextColor = White
        )
    )
}

@Composable
internal fun LibraryRow(card: TitleCard, onClick: () -> Unit) {
    val currentProgress = card.rawMedia?.userProgress?.progress
    val totalCount = card.count ?: card.rawMedia?.episodes ?: card.rawMedia?.chapters
    val progressRatio = if (currentProgress != null && totalCount != null && totalCount > 0) {
        (currentProgress.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
    } else null

    Row(
        Modifier.padding(horizontal = 18.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Surface).border(1.dp, Line, RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(64.dp, 76.dp).clip(RoundedCornerShape(10.dp)).background(Brush.linearGradient(card.colors)), contentAlignment = Alignment.Center) {
            AsyncImage(model = card.coverUrl, contentDescription = card.title, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(card.title, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(card.info, color = Muted, fontSize = 10.sp)
            if (progressRatio != null) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(progress = { progressRatio }, modifier = Modifier.fillMaxWidth().height(3.5.dp).clip(CircleShape), color = SilverBright, trackColor = Line)
            }
        }
        Spacer(Modifier.width(10.dp)); Text("›", color = SilverBright, fontSize = 20.sp)
    }
}

@Composable
private fun AniListBioCard(about: String) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier
            .padding(horizontal = 18.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF14161A), Color(0xFF070809))))
            .border(1.dp, rememberSubtleSilverShimmer(), shape)
    ) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(rememberSubtleSilverShimmer()))
        AndroidView(
            modifier = Modifier.fillMaxWidth().height(320.dp),
            factory = { context ->
                WebView(context).apply {
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    settings.javaScriptEnabled = false
                    settings.javaScriptCanOpenWindowsAutomatically = false
                    settings.domStorageEnabled = false
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.setSupportMultipleWindows(false)
                    settings.mediaPlaybackRequiresUserGesture = true
                    settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    settings.setSupportZoom(false)
                    settings.builtInZoomControls = false
                    isVerticalScrollBarEnabled = true
                    overScrollMode = android.view.View.OVER_SCROLL_IF_CONTENT_SCROLLS
                    setOnTouchListener { view, event ->
                        when (event.actionMasked) {
                            android.view.MotionEvent.ACTION_DOWN,
                            android.view.MotionEvent.ACTION_MOVE -> view.parent?.requestDisallowInterceptTouchEvent(true)
                            android.view.MotionEvent.ACTION_UP,
                            android.view.MotionEvent.ACTION_CANCEL -> view.parent?.requestDisallowInterceptTouchEvent(false)
                        }
                        false
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            val uri = request?.url
                            if (uri != null && uri.scheme in setOf("http", "https")) {
                                runCatching {
                                    view?.context?.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, uri))
                                }
                            }
                            return true
                        }
                    }
                }
            },
            update = { webView ->
                if (webView.tag != about) {
                    webView.tag = about
                    val document = buildAniListBioHtml(about)
                    webView.settings.javaScriptEnabled = document.contains("<iframe", ignoreCase = true)
                    webView.loadDataWithBaseURL(
                        "https://anilist.co/",
                        document,
                        "text/html",
                        "UTF-8",
                        null
                    )
                    webView.post { webView.scrollTo(0, 0) }
                }
            }
        )
    }
}

private fun buildAniListBioHtml(about: String): String {
    val safeContent = sanitizeAniListBio(about)
    return """
        <!doctype html>
        <html><head>
          <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
          <style>
            html, body { margin: 0; padding: 0; background: transparent; color: #F4F5F7; }
            body { padding: 14px 16px 20px; font: 15px/1.65 Roboto, Arial, sans-serif; overflow-wrap: anywhere; }
            a { color: #D8DDE4; }
            img { max-width: 100% !important; height: auto !important; border-radius: 14px; }
            video { display: block; width: 100%; max-height: 340px; background: #000; border-radius: 14px; }
            iframe { display: block; width: 100% !important; max-width: 100%; aspect-ratio: 16 / 9; border: 0; border-radius: 14px; }
            table { max-width: 100%; display: block; overflow-x: auto; }
            blockquote { margin-left: 0; padding-left: 14px; border-left: 2px solid #AEB4BD; color: #C5CAD2; }
          </style>
        </head><body>$safeContent</body></html>
    """.trimIndent()
}

private fun sanitizeAniListBio(about: String): String {
    val parsed = Jsoup.parseBodyFragment(about, "https://anilist.co/")
    val supportedVideoHosts = setOf(
        "youtube.com",
        "www.youtube.com",
        "youtube-nocookie.com",
        "www.youtube-nocookie.com",
        "player.vimeo.com"
    )
    parsed.select("iframe").forEach { frame ->
        val host = runCatching { android.net.Uri.parse(frame.absUrl("src")).host?.lowercase() }.getOrNull()
        if (host !in supportedVideoHosts) frame.remove()
    }
    val bioSafelist = Safelist.relaxed()
        .addTags("video", "source", "iframe")
        .addAttributes("video", "src", "controls", "loop", "muted", "autoplay", "poster", "width", "height", "playsinline")
        .addAttributes("source", "src", "type")
        .addAttributes("iframe", "src", "width", "height", "frameborder", "allowfullscreen", "title")
        .addProtocols("img", "src", "https")
        .addProtocols("video", "src", "https")
        .addProtocols("video", "poster", "https")
        .addProtocols("source", "src", "https")
        .addProtocols("iframe", "src", "https")
    return Jsoup.clean(parsed.body().html(), "https://anilist.co/", bioSafelist)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ProfileActivityCard(
    activity: UserActivity,
    onMediaClick: () -> Unit,
    showActions: Boolean = false,
    actionLoading: Boolean = false,
    onLike: () -> Unit = {},
    onReplies: () -> Unit = {},
    onHoldDelete: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(20.dp)
    val listActivity = activity.type == ActivityType.ANIME_LIST || activity.type == ActivityType.MANGA_LIST
    val mediaTitle = activity.mediaTitle?.takeIf(String::isNotBlank)
    val summary = if (listActivity) {
        listOfNotNull(
            activity.status?.replace('_', ' ')?.replaceFirstChar { it.uppercase() },
            activity.progress?.takeIf(String::isNotBlank)
        ).joinToString(" · ").ifBlank { "Updated their list" }
    } else {
        activity.text.ifBlank { "Shared an update" }
    }
    Column(
        Modifier
            .padding(horizontal = 18.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF17191D), Color(0xFF090A0C))))
            .border(1.dp, rememberSubtleSilverShimmer(), shape)
            .combinedClickable(
                enabled = activity.mediaId != null || onHoldDelete != null,
                onClick = { if (activity.mediaId != null) onMediaClick() },
                onLongClick = onHoldDelete
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(rememberSubtleSilverShimmer()))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!activity.userAvatar.isNullOrBlank()) {
                AsyncImage(
                    model = activity.userAvatar,
                    contentDescription = "AniList avatar for ${activity.userName}",
                    modifier = Modifier.size(38.dp).clip(CircleShape).border(1.dp, Silver.copy(alpha = 0.65f), CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(SurfaceRaised).border(1.dp, Silver.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(activity.userName.firstOrNull()?.uppercase() ?: "A", color = White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
            Column(Modifier.weight(1f)) {
                Text("@${activity.userName.ifBlank { "AniList member" }}", color = White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(formatActivityTime(activity.createdAt), color = Muted, fontSize = 10.sp)
            }
            Text(if (listActivity) "LIST UPDATE" else "STATUS", color = SilverBright, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        }
        Text(summary, color = Color(0xFFE2E5E9), fontSize = 13.sp, lineHeight = 19.sp, maxLines = 5, overflow = TextOverflow.Ellipsis)
        if (mediaTitle != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.045f))
                    .border(1.dp, White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                    .padding(9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!activity.mediaCover.isNullOrBlank()) {
                    AsyncImage(
                        model = activity.mediaCover,
                        contentDescription = mediaTitle,
                        modifier = Modifier.size(48.dp, 62.dp).clip(RoundedCornerShape(9.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(activity.mediaType?.let { if (it == MediaType.MANGA) "MANGA" else "ANIME" } ?: "ANILIST TITLE", color = Muted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    Text(mediaTitle, color = White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (activity.mediaId != null) Text("Open title  ›", color = SilverBright, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
        if (showActions) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.clip(CircleShape).clickable(enabled = !actionLoading, onClick = onLike)
                        .background(if (activity.isLiked) Silver.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.045f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        Icons.Rounded.Favorite,
                        contentDescription = if (activity.isLiked) "Unlike activity" else "Like activity",
                        tint = if (activity.isLiked) SilverBright else Muted,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(activity.likeCount.toString(), color = if (activity.isLiked) SilverBright else Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(
                    modifier = Modifier.clip(CircleShape).clickable(enabled = !actionLoading, onClick = onReplies)
                        .background(Color.White.copy(alpha = 0.045f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = "Open replies", tint = Muted, modifier = Modifier.size(15.dp))
                    Text(activity.replyCount.toString(), color = Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                if (actionLoading) {
                    Text("SYNCING", color = SilverBright, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
                if (onHoldDelete != null) {
                    Spacer(Modifier.weight(1f))
                    Text("HOLD TO DELETE", color = Muted.copy(alpha = 0.72f), fontSize = 8.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp)
                }
            }
        } else if (activity.likeCount > 0 || activity.replyCount > 0) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                if (activity.likeCount > 0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Favorite, contentDescription = "Likes", tint = Muted, modifier = Modifier.size(13.dp))
                        Text(activity.likeCount.toString(), color = Muted, fontSize = 10.sp)
                    }
                }
                if (activity.replyCount > 0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = "Replies", tint = Muted, modifier = Modifier.size(13.dp))
                        Text(activity.replyCount.toString(), color = Muted, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileActivityLoadMore(loading: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .padding(horizontal = 18.dp)
            .fillMaxWidth()
            .clip(CircleShape)
            .background(Surface)
            .border(1.dp, rememberSubtleSilverShimmer(), CircleShape)
            .clickable(enabled = !loading, onClick = onClick)
            .padding(vertical = 13.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(if (loading) "Loading more activity…" else "Load more activity  ↓", color = SilverBright, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

private fun activityMediaCard(
    activity: UserActivity,
    libraryEntries: List<com.crimson.touch.core.repository.LibraryEntry>
): TitleCard? {
    val mediaId = activity.mediaId ?: return null
    libraryEntries.firstOrNull { it.media.anilistId == mediaId }?.media?.let { return it.toTitleCard() }
    val title = activity.mediaTitle?.takeIf(String::isNotBlank) ?: "AniList title #$mediaId"
    val manga = activity.mediaType == MediaType.MANGA
    return TitleCard(
        title = title,
        info = "",
        genres = "",
        description = "",
        mark = title.firstOrNull()?.uppercase() ?: "✦",
        colors = listOf(Color(0xFF17191D), Color(0xFF3B414A)),
        kind = if (manga) MediaKind.Manga else MediaKind.Anime,
        coverUrl = activity.mediaCover,
        anilistId = mediaId
    )
}

private fun formatActivityTime(createdAt: Long): String {
    if (createdAt <= 0L) return "Recently"
    val elapsed = (System.currentTimeMillis() - createdAt * 1000L).coerceAtLeast(0L)
    return when {
        elapsed < 60_000L -> "Just now"
        elapsed < 3_600_000L -> "${elapsed / 60_000L}m ago"
        elapsed < 86_400_000L -> "${elapsed / 3_600_000L}h ago"
        elapsed < 604_800_000L -> "${elapsed / 86_400_000L}d ago"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(createdAt * 1000L))
    }
}
