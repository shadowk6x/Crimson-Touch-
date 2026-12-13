package com.crimson.touch.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAddAlt1
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import android.graphics.Color as AndroidColor
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.crimson.touch.AndroidMediaReleaseHistory
import com.crimson.touch.AndroidMediaReleaseUpdate
import com.crimson.touch.core.network.anilist.AniListApi
import com.crimson.touch.core.ui.theme.rememberReducedMotionFloat
import com.crimson.touch.core.network.anilist.AniListNotification
import com.crimson.touch.core.network.anilist.AniListNotificationFeed
import com.crimson.touch.core.network.anilist.AniListOfficialNewsItem
import com.crimson.touch.core.network.anilist.AniListResult
import com.crimson.touch.ui.auth.toDisplayMessage
import com.crimson.touch.ui.theme.rememberSubtleSilverShimmer
import com.crimson.touch.ui.theme.Silver
import com.crimson.touch.ui.theme.SilverBright
import com.crimson.touch.ui.settings.appearanceScrollbar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

private val Ink = Color.Black
private val Line = Color(0xFF252930)
private val Muted = Color(0xFF9A9EA5)
private val Surface = Color(0xFF090A0D)
private val SurfaceRaised = Color(0xFF121419)
private val White = Color.White

private enum class NotificationSection(val label: String, val icon: ImageVector) {
    FOLLOWING("Following", ProfileVectorIcons.ViewProfile),
    MEDIA("Media", Icons.Rounded.Movie),
    NEWS("News", Icons.Rounded.Campaign),
    COMMENTS("Comments", ProfileVectorIcons.Activities)
}

private class NotificationFeedState<T> {
    var items by mutableStateOf<List<T>>(emptyList())
    var nextPage by mutableIntStateOf(1)
    var hasNextPage by mutableStateOf(true)
    var isLoading by mutableStateOf(false)
    var isLoaded by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
}

@Composable
fun AniListNotificationsScreen(
    api: AniListApi,
    accessToken: String?,
    notificationAccountId: Long? = null,
    unreadNotificationCount: Int = 0,
    offlineMode: Boolean,
    showAdultContent: Boolean,
    onDismiss: () -> Unit,
    onConnectAniList: () -> Unit,
    onOpenMedia: (Long) -> Unit,
    onOpenUser: (AniListNotification) -> Unit,
    onOpenSocial: (AniListNotification) -> Unit,
    onOpenNews: (AniListOfficialNewsItem) -> Unit,
    onUnreadCountReset: () -> Unit = {},
    onLocalUnreadCountChanged: (Int) -> Unit = {}
) {
    var selectedSection by remember { mutableStateOf(NotificationSection.FOLLOWING) }
    val following = remember(api, accessToken) { NotificationFeedState<AniListNotification>() }
    val media = remember(api, accessToken) { NotificationFeedState<AniListNotification>() }
    val news = remember(api) { NotificationFeedState<AniListOfficialNewsItem>() }
    val context = LocalContext.current
    val notificationPreferences = remember(context) {
        context.getSharedPreferences("crimson_touch_ui", android.content.Context.MODE_PRIVATE)
    }
    val accountKey = notificationAccountId?.toString() ?: "${accessToken?.hashCode() ?: 0}"
    val followingUnreadKey = "notification_following_unread_$accountKey"
    val mediaUnreadKey = "notification_media_unread_$accountKey"
    val newsUnreadKey = "notification_news_unread_$accountKey"
    val newsSeenKey = "notification_news_seen_at_$accountKey"
    var initialUnreadSnapshot by remember(accessToken) { mutableIntStateOf(unreadNotificationCount) }
    var initialUnreadAllocationDone by remember(accessToken) { mutableStateOf(false) }
    var notificationCountResetAttempted by remember(accessToken) { mutableStateOf(false) }
    var followingUnreadCount by remember(accessToken, notificationAccountId) {
        mutableIntStateOf(notificationPreferences.getInt(followingUnreadKey, 0))
    }
    var mediaUnreadCount by remember(accessToken, notificationAccountId) {
        mutableIntStateOf(notificationPreferences.getInt(mediaUnreadKey, 0))
    }
    var newsUnreadCount by remember(accessToken, notificationAccountId) {
        mutableIntStateOf(notificationPreferences.getInt(newsUnreadKey, 0))
    }
    var releaseUpdates by remember(context) { mutableStateOf(AndroidMediaReleaseHistory.read(context)) }
    val scope = rememberCoroutineScope()

    suspend fun loadNotifications(
        state: NotificationFeedState<AniListNotification>,
        feed: AniListNotificationFeed,
        replace: Boolean,
        perPage: Int = 20
    ) {
        if (state.isLoading || offlineMode) return
        val token = accessToken?.takeIf(String::isNotBlank) ?: return
        val page = if (replace) 1 else state.nextPage
        state.isLoading = true
        state.error = null
        try {
            when (val result = api.getNotificationsResult(
                token,
                feed,
                page = page,
                perPage = perPage,
                resetNotificationCount = false
            )) {
                is AniListResult.Success -> {
                    state.items = if (replace) result.value.notifications else state.items + result.value.notifications
                    state.nextPage = page + 1
                    state.hasNextPage = result.value.hasNextPage
                    state.isLoaded = true
                }
                is AniListResult.Failure -> {
                    state.error = result.error.toDisplayMessage()
                    state.isLoaded = true
                }
            }
        } finally {
            state.isLoading = false
        }
    }

    suspend fun loadNews(replace: Boolean) {
        if (news.isLoading || offlineMode) return
        val page = if (replace) 1 else news.nextPage
        news.isLoading = true
        news.error = null
        try {
            when (val result = api.getOfficialNewsResult(page = page)) {
                is AniListResult.Success -> {
                    news.items = if (replace) result.value.items else news.items + result.value.items
                    news.nextPage = page + 1
                    news.hasNextPage = result.value.hasNextPage
                    news.isLoaded = true
                }
                is AniListResult.Failure -> {
                    news.error = result.error.toDisplayMessage()
                    news.isLoaded = true
                }
            }
        } finally {
            news.isLoading = false
        }
    }

    LaunchedEffect(selectedSection, accessToken, offlineMode) {
        if (offlineMode) return@LaunchedEffect
        when (selectedSection) {
            NotificationSection.NEWS -> if (!news.isLoaded) loadNews(replace = true)
            else -> Unit
        }
    }

    LaunchedEffect(accessToken, offlineMode) {
        if (offlineMode || accessToken.isNullOrBlank()) return@LaunchedEffect
        loadNotifications(
            following,
            AniListNotificationFeed.FOLLOWING,
            replace = true,
            perPage = 50
        )
        loadNotifications(media, AniListNotificationFeed.MEDIA, replace = true, perPage = 50)
    }

    LaunchedEffect(following.items, media.items, following.isLoaded, media.isLoaded, initialUnreadSnapshot) {
        if (!following.isLoaded || !media.isLoaded || initialUnreadAllocationDone ||
            following.error != null || media.error != null
        ) return@LaunchedEffect
        initialUnreadAllocationDone = true
        var newFollowingUnreadCount = 0
        var newMediaUnreadCount = 0
        if (initialUnreadSnapshot > 0) {
            val unreadIds = (following.items + media.items)
                .distinctBy { it.id }
                .sortedByDescending { it.createdAt }
                .take(initialUnreadSnapshot)
                .mapTo(mutableSetOf()) { it.id }
            newFollowingUnreadCount = following.items.count { it.id in unreadIds }
            newMediaUnreadCount = media.items.count { it.id in unreadIds }
        }
        if (!notificationCountResetAttempted) {
            notificationCountResetAttempted = true
            val token = accessToken?.takeIf(String::isNotBlank) ?: return@LaunchedEffect
            if (api.getNotificationsResult(
                    token,
                    AniListNotificationFeed.FOLLOWING,
                    page = 1,
                    perPage = 1,
                    resetNotificationCount = true
                ) is AniListResult.Success
            ) {
                followingUnreadCount += newFollowingUnreadCount
                mediaUnreadCount += newMediaUnreadCount
                notificationPreferences.edit()
                    .putInt(followingUnreadKey, followingUnreadCount)
                    .putInt(mediaUnreadKey, mediaUnreadCount)
                    .apply()
                onLocalUnreadCountChanged(followingUnreadCount + mediaUnreadCount + newsUnreadCount)
                onUnreadCountReset()
            }
        }
    }

    LaunchedEffect(news.items, news.isLoaded) {
        if (!news.isLoaded || news.items.isEmpty()) return@LaunchedEffect
        val latestCreatedAt = news.items.maxOfOrNull { it.createdAt } ?: return@LaunchedEffect
        val previousSeenAt = notificationPreferences.getLong(newsSeenKey, 0L)
        if (previousSeenAt == 0L) {
            notificationPreferences.edit().putLong(newsSeenKey, latestCreatedAt).apply()
        } else {
            newsUnreadCount = news.items.count { it.createdAt > previousSeenAt }
            notificationPreferences.edit().putInt(newsUnreadKey, newsUnreadCount).apply()
            onLocalUnreadCountChanged(followingUnreadCount + mediaUnreadCount + newsUnreadCount)
        }
    }

    fun acknowledgeSection(section: NotificationSection) {
        when (section) {
            NotificationSection.FOLLOWING -> {
                followingUnreadCount = 0
                notificationPreferences.edit().putInt(followingUnreadKey, 0).apply()
            }
            NotificationSection.MEDIA -> {
                mediaUnreadCount = 0
                notificationPreferences.edit().putInt(mediaUnreadKey, 0).apply()
            }
            NotificationSection.NEWS -> {
                newsUnreadCount = 0
                notificationPreferences.edit()
                    .putInt(newsUnreadKey, 0)
                    .putLong(newsSeenKey, news.items.maxOfOrNull { it.createdAt } ?: System.currentTimeMillis() / 1000L)
                    .apply()
            }
            NotificationSection.COMMENTS -> Unit
        }
        onLocalUnreadCountChanged(followingUnreadCount + mediaUnreadCount + newsUnreadCount)
    }

    val silverShimmer = rememberSubtleSilverShimmer()
    val headerGlow = rememberReducedMotionFloat(
        initialValue = 0.32f,
        targetValue = 0.88f,
        durationMillis = 1500,
        easing = LinearEasing,
        repeatMode = RepeatMode.Reverse,
        label = "notifications-header-glow",
    )
    val headerSparkle = rememberReducedMotionFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        durationMillis = 2100,
        repeatMode = RepeatMode.Reverse,
        label = "notifications-header-sparkle",
    )
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Ink)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 16.dp, top = 8.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(42.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = White)
                }
                Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("Notifications", color = White, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "✦",
                            color = SilverBright,
                            fontSize = 15.sp,
                            modifier = Modifier.graphicsLayer {
                                alpha = headerSparkle
                                translationY = (1f - headerSparkle) * 5f
                            }
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(5.dp).clip(CircleShape).background(SilverBright.copy(alpha = headerGlow)))
                        Text("ANILIST  ·  YOUR INBOX", color = Muted, fontSize = 9.sp, letterSpacing = 1.1.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                IconButton(
                    onClick = {
                        scope.launch {
                            when (selectedSection) {
                                NotificationSection.FOLLOWING -> loadNotifications(following, AniListNotificationFeed.FOLLOWING, replace = true)
                                NotificationSection.MEDIA -> {
                                    releaseUpdates = AndroidMediaReleaseHistory.read(context)
                                    loadNotifications(media, AniListNotificationFeed.MEDIA, replace = true)
                                }
                                NotificationSection.NEWS -> loadNews(replace = true)
                                NotificationSection.COMMENTS -> Unit
                            }
                        }
                    },
                    enabled = selectedSection != NotificationSection.COMMENTS && !offlineMode &&
                        (selectedSection == NotificationSection.NEWS || selectedSection == NotificationSection.MEDIA || !accessToken.isNullOrBlank()),
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Surface)
                        .border(1.dp, Line, CircleShape)
                ) {
                    Icon(Icons.Rounded.Refresh, "Refresh notifications", tint = SilverBright, modifier = Modifier.size(20.dp))
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .padding(horizontal = 22.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, Silver.copy(alpha = 0.36f), Color.Transparent)))
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NotificationSection.entries.forEach { section ->
                    val isSelected = section == selectedSection
                    val sectionUnreadCount = when (section) {
                        NotificationSection.FOLLOWING -> followingUnreadCount
                        NotificationSection.MEDIA -> mediaUnreadCount
                        NotificationSection.NEWS -> newsUnreadCount
                        NotificationSection.COMMENTS -> 0
                    }
                    val labelColor by animateColorAsState(
                        targetValue = if (isSelected) White else Muted,
                        animationSpec = tween(180),
                        label = "notification-tab-color"
                    )
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isSelected) SurfaceRaised else Ink)
                            .border(BorderStroke(1.dp, if (isSelected) Silver.copy(alpha = 0.8f) else Line), CircleShape)
                            .clickable {
                                selectedSection = section
                                acknowledgeSection(section)
                            }
                            .padding(horizontal = 15.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(section.icon, null, tint = labelColor, modifier = Modifier.size(17.dp))
                        Text(section.label, color = labelColor, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium)
                        if (sectionUnreadCount > 0) {
                            Text(
                                text = if (sectionUnreadCount > 99) "99+" else sectionUnreadCount.toString(),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isSelected) Silver.copy(alpha = 0.25f) else SurfaceRaised)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                color = SilverBright,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 11.sp
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .padding(start = 22.dp, bottom = 10.dp)
                    .width(58.dp)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(silverShimmer)
            )

            when (selectedSection) {
                NotificationSection.FOLLOWING -> {
                    when {
                        offlineMode -> StatusPanel("You’re offline", "Go online to load AniList notifications.", null)
                        accessToken.isNullOrBlank() -> ConnectAniListPanel(onConnectAniList)
                        else -> NotificationItemsList(
                            items = following.items,
                            isLoading = following.isLoading,
                            error = following.error,
                            hasNextPage = following.hasNextPage,
                            showAdultContent = showAdultContent,
                            emptyTitle = "You’re all caught up",
                            emptySubtitle = "New activity from people you follow will appear here.",
                            onRetry = { scope.launch { loadNotifications(following, AniListNotificationFeed.FOLLOWING, replace = true) } },
                            onLoadMore = { scope.launch { loadNotifications(following, AniListNotificationFeed.FOLLOWING, replace = false) } },
                            onOpenMedia = onOpenMedia,
                            onOpenUser = onOpenUser,
                            onOpenSocial = onOpenSocial
                        )
                    }
                }
                NotificationSection.MEDIA -> {
                    MediaTimelineList(
                        notifications = media.items,
                        releaseUpdates = releaseUpdates,
                        isLoading = media.isLoading,
                        error = if (offlineMode) null else media.error,
                        hasNextPage = media.hasNextPage && !offlineMode && !accessToken.isNullOrBlank(),
                        showAdultContent = showAdultContent,
                        canConnect = accessToken.isNullOrBlank(),
                        offlineMode = offlineMode,
                        onConnect = onConnectAniList,
                        onRetry = { scope.launch { loadNotifications(media, AniListNotificationFeed.MEDIA, replace = true) } },
                        onLoadMore = { scope.launch { loadNotifications(media, AniListNotificationFeed.MEDIA, replace = false) } },
                        onOpenMedia = onOpenMedia,
                        onOpenUser = onOpenUser,
                        onOpenSocial = onOpenSocial
                    )
                }
                NotificationSection.NEWS -> {
                    if (offlineMode) {
                        StatusPanel("You’re offline", "Go online to load official AniList announcements.", null)
                    } else {
                        OfficialNewsList(
                            items = news.items,
                            isLoading = news.isLoading,
                            error = news.error,
                            hasNextPage = news.hasNextPage,
                            onRetry = { scope.launch { loadNews(replace = true) } },
                            onLoadMore = { scope.launch { loadNews(replace = false) } },
                            onOpenNews = onOpenNews
                        )
                    }
                }
                NotificationSection.COMMENTS -> ComingSoonPanel()
            }
        }
    }
}

@Composable
private fun NotificationItemsList(
    items: List<AniListNotification>,
    isLoading: Boolean,
    error: String?,
    hasNextPage: Boolean,
    showAdultContent: Boolean,
    emptyTitle: String,
    emptySubtitle: String,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenMedia: (Long) -> Unit,
    onOpenUser: (AniListNotification) -> Unit,
    onOpenSocial: (AniListNotification) -> Unit
) {
    val visibleItems = remember(items, showAdultContent) { items.filter { showAdultContent || !it.mediaIsAdult } }
    val listState = rememberLazyListState()
    when {
        isLoading && items.isEmpty() -> LoadingPanel()
        error != null && items.isEmpty() -> StatusPanel("Couldn’t load notifications", error, onRetry)
        visibleItems.isEmpty() && !isLoading -> StatusPanel(
            title = if (items.isNotEmpty()) "No visible updates" else emptyTitle,
            subtitle = if (items.isNotEmpty() && hasNextPage) "Load the next page to check for more updates." else emptySubtitle,
            onAction = when {
                hasNextPage -> onLoadMore
                error != null -> onRetry
                else -> null
            },
            actionLabel = if (hasNextPage) "Load more" else "Try again"
        )
        else -> LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().appearanceScrollbar(listState),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 2.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (error != null) item { InlineError(error, onRetry) }
            items(visibleItems, key = { "notification-${it.id}-${it.type}" }) { item ->
                NotificationRow(item, onOpenUser = { onOpenUser(item) }) {
                    val mediaId = item.mediaId
                    if (mediaId != null && mediaId > 0L) onOpenMedia(mediaId) else onOpenSocial(item)
                }
            }
            if (hasNextPage) item {
                LoadMoreRow(isLoading, onLoadMore)
            }
        }
    }
}

private sealed interface MediaTimelineEntry {
    val key: String
    val timestampMillis: Long

    data class AniList(val notification: AniListNotification) : MediaTimelineEntry {
        override val key: String = "anilist-${notification.type}-${notification.id}"
        override val timestampMillis: Long = notification.createdAt * 1000L
    }

    data class Release(val update: AndroidMediaReleaseUpdate) : MediaTimelineEntry {
        override val key: String = "release-${update.id}"
        override val timestampMillis: Long = update.createdAtEpochMillis
    }
}

@Composable
private fun MediaTimelineList(
    notifications: List<AniListNotification>,
    releaseUpdates: List<AndroidMediaReleaseUpdate>,
    isLoading: Boolean,
    error: String?,
    hasNextPage: Boolean,
    showAdultContent: Boolean,
    canConnect: Boolean,
    offlineMode: Boolean,
    onConnect: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenMedia: (Long) -> Unit,
    onOpenUser: (AniListNotification) -> Unit,
    onOpenSocial: (AniListNotification) -> Unit
) {
    val entries = remember(notifications, releaseUpdates, showAdultContent) {
        buildList {
            notifications.filter { showAdultContent || !it.mediaIsAdult }
                .forEach { add(MediaTimelineEntry.AniList(it)) }
            releaseUpdates.forEach { add(MediaTimelineEntry.Release(it)) }
        }.sortedByDescending(MediaTimelineEntry::timestampMillis)
    }
    val emptyMessage = when {
        offlineMode -> "Go online to load AniList media notifications. Saved episode and chapter releases remain available here."
        canConnect -> "Connect AniList to sync your list and see its airing updates."
        else -> "New airing alerts and releases for anime and manga in your list will appear here."
    }
    val listState = rememberLazyListState()
    when {
        isLoading && entries.isEmpty() -> LoadingPanel()
        error != null && entries.isEmpty() -> StatusPanel("Couldn’t load media updates", error, onRetry)
        entries.isEmpty() && !isLoading -> StatusPanel(
            title = if (offlineMode) "You’re offline" else "No media updates yet",
            subtitle = emptyMessage,
            onAction = when {
                offlineMode -> null
                canConnect -> onConnect
                hasNextPage -> onLoadMore
                error != null -> onRetry
                else -> null
            },
            actionLabel = when {
                canConnect -> "Connect AniList"
                hasNextPage -> "Load more"
                else -> "Try again"
            }
        )
        else -> LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().appearanceScrollbar(listState),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 2.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (error != null) item { InlineError(error, onRetry) }
            items(entries, key = { it.key }) { entry ->
                when (entry) {
                    is MediaTimelineEntry.AniList -> NotificationRow(entry.notification, onOpenUser = { onOpenUser(entry.notification) }) {
                        val mediaId = entry.notification.mediaId
                        if (mediaId != null && mediaId > 0L) onOpenMedia(mediaId)
                        else onOpenSocial(entry.notification)
                    }
                    is MediaTimelineEntry.Release -> ReleaseHistoryRow(entry.update) {
                        entry.update.anilistId?.let(onOpenMedia)
                    }
                }
            }
            if (hasNextPage) item { LoadMoreRow(isLoading, onLoadMore) }
        }
    }
}

@Composable
private fun OfficialNewsList(
    items: List<AniListOfficialNewsItem>,
    isLoading: Boolean,
    error: String?,
    hasNextPage: Boolean,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenNews: (AniListOfficialNewsItem) -> Unit
) {
    val listState = rememberLazyListState()
    when {
        isLoading && items.isEmpty() -> LoadingPanel()
        error != null && items.isEmpty() -> StatusPanel("Couldn’t load AniList news", error, onRetry)
        items.isEmpty() && !isLoading -> StatusPanel("No announcements yet", "Official AniList site announcements will appear here.", if (error != null) onRetry else null)
        else -> LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().appearanceScrollbar(listState),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 2.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (error != null) item { InlineError(error, onRetry) }
            items(items, key = { "news-${it.id}" }) { item -> OfficialNewsRow(item) { onOpenNews(item) } }
            if (hasNextPage) item { LoadMoreRow(isLoading, onLoadMore) }
        }
    }
}

@Composable
private fun NotificationRow(item: AniListNotification, onOpenUser: () -> Unit, onClick: () -> Unit) {
    val isMedia = item.mediaId != null || item.mediaCover != null
    val image = if (isMedia) item.mediaCover else item.userAvatar
    val fallbackIcon = when (item.type) {
        "FOLLOWING" -> Icons.Rounded.PersonAddAlt1
        "ACTIVITY_LIKE", "ACTIVITY_REPLY_LIKE" -> Icons.Rounded.Favorite
        "ACTIVITY_REPLY", "ACTIVITY_REPLY_SUBSCRIBED" -> Icons.AutoMirrored.Rounded.Reply
        "AIRING", "RELATED_MEDIA_ADDITION" -> Icons.Rounded.Movie
        else -> Icons.Rounded.Notifications
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Surface)
            .border(1.dp, Line, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(if (isMedia) RoundedCornerShape(13.dp) else CircleShape)
                .background(SurfaceRaised)
                .border(1.dp, Line, if (isMedia) RoundedCornerShape(13.dp) else CircleShape)
                .clickable(enabled = !isMedia && item.userId != null, onClick = onOpenUser),
            contentAlignment = Alignment.Center
        ) {
            if (!image.isNullOrBlank()) {
                AsyncImage(
                    model = image,
                    contentDescription = item.mediaTitle ?: item.userName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(if (isMedia) RoundedCornerShape(13.dp) else CircleShape)
                )
            } else {
                Icon(
                    fallbackIcon,
                    null,
                    tint = SilverBright,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f).padding(start = 13.dp, end = 8.dp)) {
            Text(
                notificationHeadline(item),
                color = White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 18.sp
            )
            val detail = notificationDetail(item)
            if (detail.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(detail, color = Muted, fontSize = 11.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 16.sp)
            }
            Spacer(Modifier.height(6.dp))
            Text(relativeTime(item.createdAt), color = Silver, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
        }
        Text("›", color = Muted, fontSize = 25.sp, lineHeight = 26.sp)
    }
}

@Composable
private fun ReleaseHistoryRow(item: AndroidMediaReleaseUpdate, onClick: () -> Unit) {
    val title = if (item.mediaType.name == "MANGA") "chapter" else "episode"
    val release = if (item.releaseNumber % 1f == 0f) item.releaseNumber.toInt().toString() else item.releaseNumber.toString()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Surface)
            .border(1.dp, Line, RoundedCornerShape(18.dp))
            .clickable(enabled = item.anilistId != null, onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(SurfaceRaised)
                .border(1.dp, Line, RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (!item.coverUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.coverUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    if (item.mediaType.name == "MANGA") Icons.AutoMirrored.Rounded.MenuBook else Icons.Rounded.Movie,
                    null,
                    tint = SilverBright,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f).padding(start = 13.dp, end = 8.dp)) {
            Text(item.title, color = White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(3.dp))
            Text("New $title $release is available", color = Muted, fontSize = 11.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Text(relativeTime(item.createdAtEpochMillis / 1000L), color = Silver, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
        }
        Text("›", color = Muted, fontSize = 25.sp, lineHeight = 26.sp)
    }
}

@Composable
private fun OfficialNewsRow(item: AniListOfficialNewsItem, onClick: () -> Unit) {
    val excerpt = remember(item.body) { plainExcerpt(item.body) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Surface)
            .border(1.dp, Line, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(15.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(SurfaceRaised)
                    .border(1.dp, Silver.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("A", color = SilverBright, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
            Column(modifier = Modifier.weight(1f).padding(start = 10.dp, end = 6.dp)) {
                Text(item.authorName?.takeIf(String::isNotBlank)?.let { "AniList · $it" } ?: "AniList", color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(relativeTime(item.createdAt), color = Muted, fontSize = 10.5.sp)
            }
            if (item.isSticky) {
                Text(
                    "PINNED",
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(SurfaceRaised)
                        .border(1.dp, Line, CircleShape)
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    color = SilverBright,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }
        }
        Spacer(Modifier.height(13.dp))
        Text(item.title, color = White, fontSize = 15.sp, fontWeight = FontWeight.Bold, lineHeight = 20.sp)
        if (excerpt.isNotBlank()) {
            Spacer(Modifier.height(5.dp))
            Text(excerpt, color = Muted, fontSize = 12.sp, maxLines = 3, overflow = TextOverflow.Ellipsis, lineHeight = 17.sp)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "${item.replyCount} replies  ·  Read on AniList  ›",
            color = Silver,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun AniListNewsArticleDialog(item: AniListOfficialNewsItem, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val articleUrl = remember(item.id, item.siteUrl) {
        val candidate = item.siteUrl?.takeIf(String::isNotBlank)
        val parsed = candidate?.let { runCatching { android.net.Uri.parse(it) }.getOrNull() }
        val host = parsed?.host
        if (parsed != null && parsed.scheme in setOf("https", "http") &&
            (host == "anilist.co" || host?.endsWith(".anilist.co") == true)
        ) {
            parsed.toString()
        } else {
            "https://anilist.co/forum/thread/${item.id}"
        }
    }
    val webView = remember(context, articleUrl) {
        WebView(context).apply {
            setBackgroundColor(AndroidColor.BLACK)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = WebViewClient()
            loadUrl(articleUrl)
        }
    }
    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.destroy()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(Modifier.fillMaxSize().background(Ink)) {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(SurfaceRaised)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close news article", tint = White)
                }
                Text(
                    text = item.title,
                    modifier = Modifier.weight(1f),
                    color = White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            AndroidView(
                factory = { webView },
                modifier = Modifier.fillMaxWidth().weight(1f)
            )
        }
    }
}

@Composable
private fun ConnectAniListPanel(onConnectAniList: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Rounded.Notifications, null, tint = SilverBright, modifier = Modifier.size(32.dp))
        Spacer(Modifier.height(12.dp))
        Text("Connect AniList", color = White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text("Sign in to see your follows and media notifications.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
        Spacer(Modifier.height(16.dp))
        ActionPill("Connect account", onClick = onConnectAniList)
    }
}

@Composable
private fun ComingSoonPanel() {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(ProfileVectorIcons.Activities, null, tint = SilverBright, modifier = Modifier.size(34.dp))
        Spacer(Modifier.height(12.dp))
        Text("Comments", color = White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            "COMING SOON",
            modifier = Modifier
                .clip(CircleShape)
                .background(Surface)
                .border(1.dp, Line, CircleShape)
                .padding(horizontal = 14.dp, vertical = 7.dp),
            color = SilverBright,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        Spacer(Modifier.height(9.dp))
        Text("Comment activity will be available here in a future update.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun LoadingPanel() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = SilverBright, strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
    }
}

@Composable
private fun StatusPanel(title: String, subtitle: String, onAction: (() -> Unit)?, actionLabel: String = "Try again") {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 26.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, color = White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
        if (onAction != null) {
            Spacer(Modifier.height(14.dp))
            ActionPill(actionLabel, onAction)
        }
    }
}

@Composable
private fun InlineError(message: String, onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Surface)
            .border(1.dp, Line, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(message, modifier = Modifier.weight(1f), color = Muted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text("Retry", modifier = Modifier.clickable(onClick = onRetry).padding(8.dp), color = SilverBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun LoadMoreRow(isLoading: Boolean, onLoadMore: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
        if (isLoading) {
            CircularProgressIndicator(color = SilverBright, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
        } else {
            ActionPill("Load more", onClick = onLoadMore)
        }
    }
}

@Composable
private fun ActionPill(label: String, onClick: () -> Unit) {
    Text(
        label,
        modifier = Modifier
            .clip(CircleShape)
            .background(SurfaceRaised)
            .border(1.dp, Silver.copy(alpha = 0.55f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        color = White,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold
    )
}

private fun notificationHeadline(item: AniListNotification): String {
    val actor = item.userName?.takeIf(String::isNotBlank) ?: "Someone"
    val media = item.mediaTitle?.takeIf(String::isNotBlank) ?: item.deletedMediaTitle?.takeIf(String::isNotBlank)
    return when (item.type) {
        "FOLLOWING" -> "$actor followed you"
        "ACTIVITY_MESSAGE" -> "$actor sent you a message"
        "ACTIVITY_MENTION" -> "$actor mentioned you in an activity"
        "ACTIVITY_REPLY" -> "$actor replied to your activity"
        "ACTIVITY_REPLY_SUBSCRIBED" -> "$actor replied to an activity you follow"
        "ACTIVITY_LIKE" -> "$actor liked your activity"
        "ACTIVITY_REPLY_LIKE" -> "$actor liked your reply"
        "AIRING" -> if (media != null && item.episode != null) "$media · episode ${item.episode} is airing" else media ?: "A new episode is airing"
        "RELATED_MEDIA_ADDITION" -> media?.let { "$it was added to AniList" } ?: "Related media was added"
        "MEDIA_DATA_CHANGE" -> media?.let { "$it has updated information" } ?: "An AniList entry was updated"
        "MEDIA_MERGE" -> media?.let { "$it was merged into another entry" } ?: "AniList merged media entries"
        "MEDIA_DELETION" -> media?.let { "$it was removed from AniList" } ?: "An AniList media entry was removed"
        else -> item.context.ifBlank { "AniList notification" }
    }
}

private fun notificationDetail(item: AniListNotification): String {
    if (item.type.startsWith("ACTIVITY_") || item.type == "FOLLOWING") return item.context
    val context = item.context.trim()
    val reason = item.reason?.takeIf(String::isNotBlank)
    return when {
        item.type == "AIRING" && context.isNotBlank() -> context
        reason != null -> reason
        context.isNotBlank() -> context
        else -> ""
    }
}

private fun relativeTime(timestampSeconds: Long): String {
    if (timestampSeconds <= 0L) return ""
    val age = (System.currentTimeMillis() / 1000L - timestampSeconds).coerceAtLeast(0L)
    return when {
        age < 60 -> "Just now"
        age < 3_600 -> "${age / 60}m ago"
        age < 86_400 -> "${age / 3_600}h ago"
        age < 604_800 -> "${age / 86_400}d ago"
        else -> SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(timestampSeconds * 1000L))
    }
}

private fun plainExcerpt(body: String): String = body
    .replace(Regex("<[^>]*>"), " ")
    .replace(Regex("!\\[[^]]*]\\([^)]*\\)"), " ")
    .replace(Regex("\\[([^]]+)]\\([^)]*\\)"), "$1")
    .replace(Regex("[#*_`>]"), "")
    .replace(Regex("\\s+"), " ")
    .trim()
