package com.crimson.touch.ui.detail

import java.text.DateFormat
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import com.crimson.touch.core.model.FuzzyDate
import com.crimson.touch.core.model.MediaListEntry
import com.crimson.touch.core.model.MediaListStatus
import com.crimson.touch.core.network.anilist.AniListApi
import com.crimson.touch.core.network.anilist.AniListCharacter
import com.crimson.touch.core.network.anilist.AniListMediaExtras
import com.crimson.touch.core.network.anilist.AniListRelatedMedia
import com.crimson.touch.core.network.anilist.AniListRecommendation
import com.crimson.touch.core.network.anilist.AniListStaffMember
import com.crimson.touch.core.network.anilist.AniListResult
import com.crimson.touch.core.repository.LibraryStateHolder
import com.crimson.touch.ui.auth.toDisplayMessage
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.async
import com.crimson.touch.core.model.Chapter
import com.crimson.touch.core.model.Episode
import com.crimson.touch.core.model.Extension
import com.crimson.touch.core.model.Media
import com.crimson.touch.core.model.MediaTitle
import com.crimson.touch.core.model.ProviderMediaReference
import com.crimson.touch.core.model.ResolvedMediaSource
import com.crimson.touch.media.CrimsonMediaBridge
import com.crimson.touch.core.network.ProviderResult
import com.crimson.touch.core.network.ProviderError
import com.crimson.touch.core.network.extension.ExtensionCapability
import com.crimson.touch.core.network.extension.ExtensionRegistry
import com.crimson.touch.core.repository.ProviderMediaMappingStore
import com.crimson.touch.core.repository.ScoredProviderMedia
import com.crimson.touch.core.repository.ProviderMatchDecision
import com.crimson.touch.core.repository.decideProviderMatch
import com.crimson.touch.AndroidMediaDownloadManager
import com.crimson.touch.core.repository.providerSearchQueries
import com.crimson.touch.core.ui.shell.DetailIcons
import com.crimson.touch.ui.model.MediaKind
import com.crimson.touch.ui.model.TitleCard
import com.crimson.touch.ui.model.toMedia
import com.crimson.touch.ui.components.SilverPullToRefreshBox
import com.crimson.touch.ui.theme.Ink
import com.crimson.touch.ui.theme.Line
import com.crimson.touch.ui.theme.Muted
import com.crimson.touch.ui.theme.Silver
import com.crimson.touch.ui.theme.SilverBright
import com.crimson.touch.ui.theme.SilverAccent
import com.crimson.touch.ui.theme.AccentBase
import com.crimson.touch.ui.theme.AccentBright
import com.crimson.touch.ui.theme.AccentShadow
import com.crimson.touch.ui.theme.rememberSubtleSilverShimmer
import com.crimson.touch.core.ui.theme.rememberReducedMotionFloat
import com.crimson.touch.ui.theme.reducedMotionEnabled
import com.crimson.touch.ui.settings.appearanceScrollbar
import com.crimson.touch.ui.theme.Surface
import com.crimson.touch.ui.theme.SurfaceRaised
import com.crimson.touch.ui.theme.White
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.datetime.Clock

private sealed interface PendingExtensionDownload {
    data class EpisodeItem(val episode: Episode) : PendingExtensionDownload
    data class ChapterItem(val chapter: Chapter) : PendingExtensionDownload
}

private const val DOWNLOAD_PREPARATION_TIMEOUT_MS = 45_000L

@Composable
private fun rememberDetailSilverShimmer(label: String): Brush {
    val shimmerOffset = rememberReducedMotionFloat(
        initialValue = if (reducedMotionEnabled) 0f else -500f,
        targetValue = 1300f,
        durationMillis = 5000,
        easing = LinearEasing,
        repeatMode = RepeatMode.Restart,
        label = label
    )
    return Brush.linearGradient(
        colors = listOf(AccentShadow, AccentBase, AccentBright, AccentBase, AccentShadow),
        start = Offset(shimmerOffset, 0f),
        end = Offset(shimmerOffset + 180f, 0f)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DetailPage(
    title: TitleCard,
    saved: Boolean,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onWatch: () -> Unit,
    onRead: () -> Unit,
    registry: ExtensionRegistry? = null,
    providerMappings: ProviderMediaMappingStore? = null,
    onExtensions: () -> Unit = {},
    onOpenExtensionBrowse: (String) -> Unit = {},
    anilistToken: String? = null,
    libraryStateHolder: LibraryStateHolder? = null,
    onOpenRelatedMedia: (Long) -> Unit = {},
    onListEntrySaved: () -> Unit = {}
) {
    val androidContext = LocalContext.current
    BackHandler(enabled = true) { onBack() }
    val libraryState by libraryStateHolder?.state?.collectAsState() ?: remember { mutableStateOf(null) }
    val localTitleId = CrimsonMediaBridge.stableLocalId(title)
    val trackedEntry = libraryState?.allEntries?.firstOrNull { entry ->
        entry.media.id == localTitleId || (title.anilistId != null && entry.media.anilistId == title.anilistId)
    }
    val trackedProgress = trackedEntry?.currentProgress ?: title.rawMedia?.userProgress?.progress ?: 0
    val trackedStatus = trackedEntry?.status ?: title.rawMedia?.userProgress?.status
    val resumeOnOpen = trackedProgress > 0 && trackedStatus in setOf(MediaListStatus.CURRENT, MediaListStatus.REPEATING)
    var selectedTab by remember(title) {
        mutableStateOf(if (resumeOnOpen) if (title.kind == MediaKind.Anime) "Episodes" else "Chapters" else "Overview")
    }
    LaunchedEffect(resumeOnOpen) {
        if (resumeOnOpen && selectedTab == "Overview") {
            selectedTab = if (title.kind == MediaKind.Anime) "Episodes" else "Chapters"
        }
    }
    var synopsisExpanded by remember { mutableStateOf(false) }
    var showListEntryEditor by remember { mutableStateOf(false) }
    var extensionRefreshKey by remember(title) { mutableIntStateOf(0) }
    var detailRefreshKey by remember(title) { mutableIntStateOf(0) }
    var sourceLoading by remember(title) { mutableStateOf(false) }
    var detailRefreshing by remember(title) { mutableStateOf(false) }
    var pullRefreshRequested by remember(title) { mutableStateOf(false) }

    LaunchedEffect(selectedTab) {
        if (selectedTab != "Episodes" && selectedTab != "Chapters") sourceLoading = false
    }
    LaunchedEffect(pullRefreshRequested, sourceLoading, detailRefreshing) {
        if (pullRefreshRequested && !sourceLoading && !detailRefreshing) {
            delay(450)
            if (!sourceLoading && !detailRefreshing) pullRefreshRequested = false
        }
    }

    var liveMedia by remember(title) { mutableStateOf(title.rawMedia) }
    var favoriteStateReady by remember(title.anilistId, anilistToken) {
        mutableStateOf(anilistToken.isNullOrBlank())
    }
    var favoriteSaving by remember(title.anilistId, anilistToken) { mutableStateOf(false) }
    val favoriteScope = rememberCoroutineScope()
    LaunchedEffect(title, detailRefreshKey, anilistToken) {
        if (detailRefreshKey > 0) detailRefreshing = true
        try {
            val id = title.anilistId ?: title.rawMedia?.anilistId
            if (id != null) {
                when (val res = AniListApi().getMediaDetailsResult(id, anilistToken)) {
                    is AniListResult.Success -> {
                        if (res.value != null) liveMedia = res.value
                    }
                    else -> Unit
                }
            }
        } finally {
            favoriteStateReady = true
            if (detailRefreshKey > 0) detailRefreshing = false
        }
    }
    val rawMedia = liveMedia ?: title.rawMedia
    val userProgress: Int = maxOf(trackedProgress, rawMedia?.userProgress?.progress ?: 0)
    val hasUserStarted = userProgress > 0 || saved
    val nextEpNum: Int = if (userProgress > 0) userProgress + 1 else 1

    val silverShimmerBrush = rememberSubtleSilverShimmer()

    // AniList publishes airing schedules for anime episodes. It does not provide manga chapter release times.
    val nextAiring = rawMedia?.nextAiringEpisode?.takeIf { title.kind == MediaKind.Anime }
    val airingAtEpoch = remember(title, nextAiring) {
        nextAiring?.airingAt
            ?: nextAiring?.timeUntilAiring?.let { Clock.System.now().epochSeconds + it }
    }
    LaunchedEffect(title.anilistId, airingAtEpoch) {
        val scheduledAt = airingAtEpoch ?: return@LaunchedEffect
        val secondsUntilRelease = (scheduledAt - Clock.System.now().epochSeconds).coerceAtLeast(0L)
        // Re-fetch AniList once at release so the card can move to its next schedule.
        delay((secondsUntilRelease * 1_000L).coerceAtLeast(1_000L))
        detailRefreshKey++
    }

    val (topTimerSubhead, topTimerMain, topTimerFootnote) = remember(rawMedia, nextAiring, nextEpNum, title.kind, airingAtEpoch) {
        val isAnime = title.kind == MediaKind.Anime
        val nextNumber = nextAiring?.episode ?: nextEpNum
        when {
            airingAtEpoch != null -> Triple(
                "Next Episode",
                "Episode $nextNumber",
                "Episode $nextNumber · AniList schedule"
            )
            !isAnime && rawMedia?.status == com.crimson.touch.core.model.MediaStatus.RELEASING -> Triple(
                "Next Chapter",
                "No schedule",
                "No chapter release time on AniList"
            )
            isAnime && rawMedia?.status == com.crimson.touch.core.model.MediaStatus.RELEASING -> Triple(
                "Next Episode",
                "No schedule",
                "AniList has not listed an air time"
            )
            else -> {
                val statusLabel = when (rawMedia?.status) {
                    com.crimson.touch.core.model.MediaStatus.FINISHED -> "Finished"
                    com.crimson.touch.core.model.MediaStatus.RELEASING -> "Releasing"
                    com.crimson.touch.core.model.MediaStatus.NOT_YET_RELEASED -> "Upcoming"
                    com.crimson.touch.core.model.MediaStatus.CANCELLED -> "Cancelled"
                    com.crimson.touch.core.model.MediaStatus.HIATUS -> "Hiatus"
                    null -> "Status unavailable"
                }
                val totalCount = if (isAnime) rawMedia?.episodes else rawMedia?.chapters
                val countLabel = totalCount?.takeIf { it > 0 }?.let {
                    "$it ${if (isAnime) "Episodes" else "Chapters"}"
                } ?: if (isAnime) "Anime" else "Manga"
                Triple("Status", statusLabel, countLabel)
            }
        }
    }

    SilverPullToRefreshBox(
        isRefreshing = sourceLoading || detailRefreshing || pullRefreshRequested,
        completionRequested = pullRefreshRequested,
        onRefresh = {
            pullRefreshRequested = true
            if (selectedTab == "Episodes" || selectedTab == "Chapters") extensionRefreshKey++
            else detailRefreshKey++
        },
        modifier = Modifier.fillMaxSize()
    ) {
    val detailListState = rememberLazyListState()
    LazyColumn(
        state = detailListState,
        modifier = Modifier.fillMaxSize().appearanceScrollbar(detailListState),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            ) {
                AsyncImage(
                    model = title.bannerUrl ?: title.coverUrl,
                    contentDescription = title.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    colorFilter = ColorFilter.tint(Color.Black.copy(alpha = 0.42f), BlendMode.Multiply)
                )

                // Fade the artwork into the page so the banner doesn't end like a framed image.
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(96.dp)
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0f to Color.Transparent,
                                    0.45f to Color.Black.copy(alpha = 0.42f),
                                    1f to Color.Black
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = DetailIcons.Back,
                            contentDescription = "Back",
                            tint = White,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                }
            }
        }

        item {
            val detailShimmer = rememberDetailSilverShimmer("detail-thumbnail-and-watch-button")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .offset(y = (-32).dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Box(
                    modifier = Modifier
                        .size(82.dp, 118.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.5.dp, detailShimmer, RoundedCornerShape(12.dp))
                ) {
                    AsyncImage(
                        model = title.coverUrl ?: title.bannerUrl,
                        contentDescription = title.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    if (title.coverUrl.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.linearGradient(title.colors))
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title.title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val kindStr = if (title.kind == MediaKind.Anime) "Anime" else "Manga"
                    val yearStr = remember(title, rawMedia) {
                        rawMedia?.seasonYear?.toString()
                            ?: rawMedia?.season
                            ?: title.info.split("·", " ").firstOrNull { it.trim().toIntOrNull() != null }
                    }
                    val statusStr = remember(rawMedia) {
                        when (rawMedia?.status) {
                            com.crimson.touch.core.model.MediaStatus.FINISHED -> "Completed"
                            com.crimson.touch.core.model.MediaStatus.RELEASING -> "Releasing"
                            com.crimson.touch.core.model.MediaStatus.NOT_YET_RELEASED -> "Upcoming"
                            com.crimson.touch.core.model.MediaStatus.CANCELLED -> "Cancelled"
                            com.crimson.touch.core.model.MediaStatus.HIATUS -> "Hiatus"
                            null -> null
                        }
                    }
                    val headerSubtitle = remember(kindStr, yearStr, statusStr) {
                        listOfNotNull(kindStr, yearStr, statusStr).filter { it.isNotBlank() }.joinToString(" · ")
                    }
                    if (headerSubtitle.isNotBlank()) {
                        Text(
                            text = headerSubtitle,
                            color = Muted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    val genreList = remember(title, rawMedia) {
                        val rawGenres = rawMedia?.genres?.filter { it.isNotBlank() }
                        if (!rawGenres.isNullOrEmpty()) rawGenres
                        else title.genres.split("•", ",").map { it.trim() }.filter { it.isNotBlank() }
                    }

                    if (genreList.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            genreList.forEach { genre ->
                                val cleanGenre = genre.trim().uppercase()
                                if (cleanGenre.isNotBlank()) {
                                    val genreIcon = when {
                                        cleanGenre.contains("ACTION") -> DetailIcons.Flame
                                        cleanGenre.contains("ADVENTURE") -> DetailIcons.Compass
                                        cleanGenre.contains("COMEDY") -> DetailIcons.Smile
                                        cleanGenre.contains("ROMANCE") || cleanGenre.contains("DRAMA") || cleanGenre.contains("SLICE OF LIFE") -> DetailIcons.Heart
                                        cleanGenre.contains("FANTASY") || cleanGenre.contains("MAGIC") -> DetailIcons.Wand
                                        cleanGenre.contains("SCI-FI") || cleanGenre.contains("MECHA") || cleanGenre.contains("MYSTERY") || cleanGenre.contains("PSYCHOLOGICAL") -> DetailIcons.Shield
                                        cleanGenre.contains("MUSIC") -> DetailIcons.Volume
                                        else -> DetailIcons.Sparkles
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color.Black)
                                            .border(1.dp, Line, CircleShape)
                                            .padding(horizontal = 9.dp, vertical = 4.5.dp)
                                    ) {
                                        Icon(
                                            imageVector = genreIcon,
                                            contentDescription = cleanGenre,
                                            tint = SilverBright,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = cleanGenre,
                                            color = White,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val displayTags = remember(rawMedia) {
                        rawMedia?.tags
                            ?.filter { !it.isMediaSpoiler && !it.isGeneralSpoiler && !it.isAdult }
                            ?.sortedByDescending { it.rank ?: 0 }
                            ?.take(4)
                            ?.map { it.name }
                            ?: emptyList()
                    }

                    if (displayTags.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            displayTags.forEach { tagName ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Surface)
                                        .border(1.dp, Line, CircleShape)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "#",
                                        color = SilverBright,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = tagName.lowercase(),
                                        color = Color(0xFFB8C0D0),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    val scoreVal = remember(title, rawMedia) {
                        rawMedia?.averageScore ?: rawMedia?.meanScore ?: title.rating
                    }
                    val popularityVal = remember(rawMedia) {
                        val pop = rawMedia?.popularity
                        if (pop != null && pop > 0) {
                            when {
                                pop >= 1_000_000 -> String.format(Locale.getDefault(), "%.1fM", pop / 1_000_000f)
                                pop >= 1_000 -> String.format(Locale.getDefault(), "%.1fK", pop / 1_000f)
                                else -> "$pop"
                            }
                        } else null
                    }

                    if (scoreVal != null || popularityVal != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (scoreVal != null) {
                                Icon(
                                    imageVector = DetailIcons.Star,
                                    contentDescription = "Rating",
                                    tint = Color(0xFFFFC107),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "$scoreVal/100",
                                    color = White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (popularityVal != null) {
                                Text(
                                    text = "($popularityVal)",
                                    color = Muted,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            val shimmerOffset = rememberReducedMotionFloat(
                initialValue = if (reducedMotionEnabled) 0f else -300f,
                targetValue = 1200f,
                durationMillis = 2400,
                easing = LinearEasing,
                repeatMode = RepeatMode.Restart,
                label = "detail-timer-silver-offset"
            )
            val pulseAlpha = rememberReducedMotionFloat(
                initialValue = if (reducedMotionEnabled) 1f else 0.4f,
                targetValue = 1f,
                durationMillis = 1100,
                easing = FastOutSlowInEasing,
                repeatMode = RepeatMode.Reverse,
                label = "detail-timer-pulse-alpha"
            )
            val timerShape = RoundedCornerShape(14.dp)
            val timerGlassBrush = remember(shimmerOffset, AccentBase, AccentBright) {
                Brush.linearGradient(
                    colorStops = arrayOf(
                        0f to Color.Transparent,
                        0.38f to Color.Transparent,
                        0.5f to AccentBright.copy(alpha = 0.13f),
                        0.62f to AccentBase.copy(alpha = 0.10f),
                        0.76f to Color.Transparent,
                        1f to Color.Transparent
                    ),
                    start = Offset(shimmerOffset - 350f, shimmerOffset - 160f),
                    end = Offset(shimmerOffset + 180f, shimmerOffset + 210f)
                )
            }
            val timerBorderBrush = remember(shimmerOffset, AccentShadow, AccentBase, AccentBright) {
                Brush.linearGradient(
                    colors = listOf(AccentShadow, AccentBase, AccentBright),
                    start = Offset(shimmerOffset - 250f, 0f),
                    end = Offset(shimmerOffset + 180f, 150f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .offset(y = (-18).dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.1f)
                        .clip(timerShape)
                        .background(Color(0xFF0D1015))
                        .background(timerGlassBrush)
                        .border(1.dp, timerBorderBrush, timerShape)
                        .padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1B2029))
                                .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = DetailIcons.Clock,
                                contentDescription = null,
                                tint = AccentBright.copy(alpha = pulseAlpha),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.Center) {
                            Text(topTimerSubhead, color = Color(0xFFADB5C1), fontSize = 9.sp, fontWeight = FontWeight.Medium)
                            Text(
                                text = topTimerMain,
                                color = White,
                                fontSize = if (topTimerMain.length > 12) 12.sp else 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = topTimerFootnote,
                                color = Color(0xFF8B95A3),
                                fontSize = 8.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(0.9f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val watchNowShimmer = rememberDetailSilverShimmer("detail-watch-now-button")
                    val libraryState by libraryStateHolder?.state?.collectAsState() ?: remember { mutableStateOf(null) }
                    val userEntry = libraryState?.allEntries?.firstOrNull { it.media.anilistId == title.anilistId || it.media.id == title.anilistId?.toString() }
                    val userStatus = userEntry?.status ?: title.rawMedia?.userProgress?.status
                    val isAnime = title.kind == MediaKind.Anime

                    val (actionLabel, actionIcon) = when (userStatus) {
                        MediaListStatus.CURRENT -> (if (isAnime) "Cont. Watching" else "Cont. Reading") to DetailIcons.PlayDark
                        MediaListStatus.COMPLETED -> "Completed" to DetailIcons.CheckCircle
                        MediaListStatus.PLANNING -> "Planning" to DetailIcons.Plus
                        MediaListStatus.PAUSED -> "Paused" to DetailIcons.Pause
                        MediaListStatus.DROPPED -> "Dropped" to DetailIcons.Close
                        MediaListStatus.REPEATING -> (if (isAnime) "Rewatching" else "Rereading") to DetailIcons.PlayDark
                        null -> (if (isAnime) "Watch Now" else "Read Now") to DetailIcons.PlayDark
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(CircleShape)
                        .background(SilverBright)
                            .border(1.5.dp, watchNowShimmer, CircleShape)
                            .clickable {
                                if (userStatus == null || userStatus == MediaListStatus.CURRENT || userStatus == MediaListStatus.REPEATING) {
                                    selectedTab = if (isAnime) "Episodes" else "Chapters"
                                } else {
                                    if (!anilistToken.isNullOrBlank()) showListEntryEditor = true
                                    else selectedTab = if (isAnime) "Episodes" else "Chapters"
                                }
                            }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = actionIcon,
                                contentDescription = null,
                                tint = Color(0xFF0F1115),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = actionLabel,
                                color = Color(0xFF0F1115),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Surface)
                                .border(1.dp, Line, CircleShape)
                                .clickable {
                                    if (!anilistToken.isNullOrBlank()) showListEntryEditor = true else onSave()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = DetailIcons.Plus,
                                contentDescription = "Add to list",
                                tint = White,
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Surface)
                                .border(1.dp, Line, CircleShape)
                                .clickable(enabled = !favoriteSaving && favoriteStateReady) {
                                    val mediaId = title.anilistId ?: rawMedia?.anilistId
                                    if (anilistToken.isNullOrBlank()) {
                                        android.widget.Toast.makeText(androidContext, "Connect AniList to manage favourites", android.widget.Toast.LENGTH_SHORT).show()
                                    } else if (mediaId == null) {
                                        android.widget.Toast.makeText(androidContext, "AniList favourite is unavailable for this title", android.widget.Toast.LENGTH_SHORT).show()
                                    } else {
                                        favoriteScope.launch {
                                            favoriteSaving = true
                                            when (val result = AniListApi().toggleMediaFavourite(
                                                accessToken = anilistToken,
                                                anilistId = mediaId,
                                                isAnime = title.kind == MediaKind.Anime
                                            )) {
                                                is AniListResult.Success -> {
                                                    val nowFavourite = !(rawMedia?.isFavourite ?: false)
                                                    liveMedia = (liveMedia ?: rawMedia)?.copy(isFavourite = nowFavourite)
                                                    android.widget.Toast.makeText(
                                                        androidContext,
                                                        if (nowFavourite) "Added to AniList favourites" else "Removed from AniList favourites",
                                                        android.widget.Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                                is AniListResult.Failure -> android.widget.Toast.makeText(
                                                    androidContext,
                                                    result.error.toDisplayMessage(),
                                                    android.widget.Toast.LENGTH_LONG
                                                ).show()
                                            }
                                            favoriteSaving = false
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (rawMedia?.isFavourite == true) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (rawMedia?.isFavourite == true) "Remove from AniList favourites" else "Add to AniList favourites",
                                tint = if (rawMedia?.isFavourite == true) Color(0xFFE84A68) else Color(0xFFB8C0CC),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Surface)
                                .border(1.dp, Line, CircleShape)
                                .clickable {
                                    val mediaId = title.anilistId ?: rawMedia?.anilistId
                                    if (mediaId == null) {
                                        android.widget.Toast.makeText(androidContext, "AniList link is unavailable for this title", android.widget.Toast.LENGTH_SHORT).show()
                                        return@clickable
                                    }
                                    val mediaPath = if (title.kind == MediaKind.Anime) "anime" else "manga"
                                    val anilistUrl = "https://anilist.co/$mediaPath/$mediaId"
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        putExtra(Intent.EXTRA_TEXT, "Check out ${title.title} on AniList: $anilistUrl")
                                        type = "text/plain"
                                    }
                                    androidContext.startActivity(Intent.createChooser(sendIntent, "Share AniList title"))
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = DetailIcons.Share,
                                contentDescription = "Share",
                                tint = White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            DetailTabs(
                kind = title.kind,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                silverShimmerBrush = silverShimmerBrush
            )
        }

        if (selectedTab == "Overview") {
            item {
                SynopsisSection(
                    description = title.description,
                    expanded = synopsisExpanded,
                    onToggleExpand = { synopsisExpanded = !synopsisExpanded }
                )
            }

            item {
                MediaSpecsCard(
                    title = title,
                    silverShimmerBrush = silverShimmerBrush
                )
            }

            item {
                NextEpisodeBannerCard(
                    title = title,
                    nextEpNum = nextEpNum,
                    hasUserStarted = hasUserStarted,
                    airingAtEpoch = airingAtEpoch,
                    silverShimmerBrush = silverShimmerBrush,
                    onWatch = { selectedTab = if (title.kind == MediaKind.Anime) "Episodes" else "Chapters" },
                    onRead = { selectedTab = "Chapters" }
                )
            }

            item {
                MediaContinuationSections(
                    title = title.copy(rawMedia = rawMedia),
                    anilistId = title.anilistId ?: 0L,
                    kind = title.kind,
                    registry = registry,
                    providerMappings = providerMappings,
                    silverShimmerBrush = silverShimmerBrush,
                    onOpenList = { selectedTab = if (title.kind == MediaKind.Anime) "Episodes" else "Chapters" },
                    onOpenRelatedMedia = onOpenRelatedMedia
                )
            }
        } else if (selectedTab == "Episodes" || selectedTab == "Chapters") {
            item {
                ExtensionMediaSection(
                    title = title,
                    registry = registry,
                    providerMappings = providerMappings,
                    libraryStateHolder = libraryStateHolder,
                    silverShimmerBrush = silverShimmerBrush,
                    onWatch = onWatch,
                    onRead = onRead,
                    onExtensions = onExtensions,
                    onOpenExtensionBrowse = onOpenExtensionBrowse,
                    externalRefreshKey = extensionRefreshKey,
                    onLoadingChanged = { sourceLoading = it }
                )
            }
        } else if (selectedTab == "Characters") {
            item {
                CharactersSection(
                    anilistId = title.anilistId ?: 0L,
                    kind = title.kind,
                    silverShimmerBrush = silverShimmerBrush
                )
            }
        } else {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("$selectedTab section coming soon", color = Muted, fontSize = 12.sp)
                }
            }
        }
    }
    }

    if (showListEntryEditor && !anilistToken.isNullOrBlank()) {
        ListEntryEditorSheet(
            title = title,
            anilistToken = anilistToken,
            libraryStateHolder = libraryStateHolder,
            onDismiss = { showListEntryEditor = false },
            onSaveSuccess = onListEntrySaved
        )
    }
}

@Composable
internal fun ExtensionMediaSection(
    title: TitleCard,
    registry: ExtensionRegistry?,
    providerMappings: ProviderMediaMappingStore?,
    libraryStateHolder: LibraryStateHolder?,
    silverShimmerBrush: Brush,
    onWatch: () -> Unit,
    onRead: () -> Unit,
    onExtensions: () -> Unit,
    onOpenExtensionBrowse: (String) -> Unit,
    externalRefreshKey: Int,
    onLoadingChanged: (Boolean) -> Unit
) {
    val extensionShimmer = rememberDetailSilverShimmer("detail-extension-card-shimmer")
    val context = LocalContext.current
    val isAnime = title.kind == MediaKind.Anime
    val media = remember(title) { title.toMedia() }
    val anilistId = remember(title) { title.providerMappingId() }
    val coroutineScope = rememberCoroutineScope()
    val libraryState by libraryStateHolder?.state?.collectAsState() ?: remember { mutableStateOf(null) }
    val resumeMediaKey = remember(title) { CrimsonMediaBridge.stableLocalId(title) }
    val userEntry = libraryState?.allEntries?.firstOrNull {
        it.media.id == resumeMediaKey ||
            (title.anilistId != null && (it.media.anilistId == title.anilistId || it.media.id == title.anilistId.toString()))
    }
    val savedProgress = userEntry?.currentProgress ?: title.rawMedia?.userProgress?.progress ?: 0
    val savedStatus = userEntry?.status ?: title.rawMedia?.userProgress?.status
    var resumedProviderId by remember(anilistId) { mutableStateOf<String?>(null) }
    var episodePlaybackLocked by remember(anilistId) { mutableStateOf(false) }
    var episodeLaunchCooldown by remember(anilistId) { mutableStateOf(false) }
    var openingEpisodeId by remember(anilistId) { mutableStateOf<String?>(null) }

    val registryRevision by (registry?.revision?.collectAsState() ?: remember { mutableIntStateOf(0) })

    val providers = remember(registry, registryRevision, isAnime) {
        if (registry == null) emptyList()
        else registry.enabledExtensions().filter { ext ->
            if (isAnime) ExtensionCapability.EPISODES in registry.capabilities(ext.id)
            else ExtensionCapability.CHAPTERS in registry.capabilities(ext.id)
        }
    }
    var selectedProviderId by remember(anilistId, isAnime, providers.firstOrNull()?.id, title.sourceId) {
        mutableStateOf(title.sourceId?.takeIf { id -> providers.any { it.id == id } }.orEmpty())
    }
    val selectedProvider = remember(providers, selectedProviderId) {
        providers.firstOrNull { it.id == selectedProviderId } ?: providers.firstOrNull()
    }
    val selectedProviderKey = selectedProvider?.id.orEmpty()
    val selectedProviderRuntime = remember(registry, selectedProviderKey, registryRevision) {
        registry?.extension(selectedProviderKey)
    }
    var providerIconLoadFailed by remember(selectedProvider?.iconUrl) { mutableStateOf(false) }

    // A registry refresh can remove the selected source. Recover to the first
    // available source once, but never rotate sources because a search is empty.
    LaunchedEffect(providers, selectedProviderId) {
        if (providers.isNotEmpty() && providers.none { it.id == selectedProviderId }) {
            selectedProviderId = providers.first().id
        }
    }

    LaunchedEffect(anilistId, providers, title.sourceId, providerMappings) {
        val remembered = providerMappings?.getPreferredProvider(anilistId)
        val desired = remembered ?: title.sourceId
        when {
            desired != null && providers.any { it.id == desired } -> selectedProviderId = desired
            selectedProviderId.isBlank() && providers.isNotEmpty() -> selectedProviderId = providers.first().id
        }
    }

    var episodes by remember(anilistId, selectedProviderKey) { mutableStateOf<List<Episode>?>(null) }
    var chapters by remember(anilistId, selectedProviderKey) { mutableStateOf<List<Chapter>?>(null) }
    var candidates by remember(anilistId, selectedProviderKey) { mutableStateOf<List<ScoredProviderMedia>>(emptyList()) }
    var chosenMedia by remember(anilistId, selectedProviderKey) { mutableStateOf<Media?>(null) }
    var failure by remember(anilistId, selectedProviderKey) { mutableStateOf<String?>(null) }
    var loading by remember(anilistId, selectedProviderKey) { mutableStateOf(false) }
    var savedMapping by remember(anilistId, selectedProviderKey) { mutableStateOf<String?>(null) }

    var showManualSearchSheet by remember(anilistId, selectedProviderKey) { mutableStateOf(false) }

    var sortAscending by remember { mutableStateOf(true) }
    var filterQuery by remember { mutableStateOf("") }
    var retryKey by remember(anilistId, selectedProviderKey) { mutableIntStateOf(0) }
    var episodeReloadKey by remember(anilistId, selectedProviderKey) { mutableIntStateOf(0) }
    var providerMenu by remember { mutableStateOf(false) }
    var sourceError by remember(anilistId, selectedProviderKey) { mutableStateOf<String?>(null) }
    var selectedEpisodeTab by remember(episodes) { mutableIntStateOf(0) }
    var selectedChapterTab by remember(chapters) { mutableIntStateOf(0) }
    var serverSelectionDialogData by remember { mutableStateOf<Triple<Episode, List<ResolvedMediaSource>, List<com.crimson.touch.core.model.Episode>>?>(null) }
    var playbackIssue by remember(anilistId, selectedProviderKey) { mutableStateOf<Pair<Episode, String>?>(null) }
    var loadingChapterId by remember { mutableStateOf<String?>(null) }
    var availableAudioModes by remember(anilistId, selectedProviderKey) { mutableStateOf(emptySet<String>()) }
    val preferences = remember(context) { context.getSharedPreferences("crimson_touch_ui", android.content.Context.MODE_PRIVATE) }
    val initialAudioMode = remember(anilistId) {
        preferences.getString("anime_audio_mode_$anilistId", null)
            ?: preferences.getString("anime_global_audio_mode", "SUB")
            ?: "SUB"
    }
    var selectedAudioMode by remember(anilistId, selectedProviderKey) { mutableStateOf(initialAudioMode) }
    var manuallySelectedAudioMode by remember(anilistId, selectedProviderKey) { mutableStateOf(false) }
    var bulkDownloadConfirmation by remember { mutableStateOf(false) }
    var bulkDownloading by remember { mutableStateOf(false) }
    var bulkPreparationStatus by remember { mutableStateOf("Preparing downloads…") }
    var bulkDownloadJob by remember { mutableStateOf<Job?>(null) }
    var pendingDownload by remember(anilistId, selectedProviderKey) { mutableStateOf<PendingExtensionDownload?>(null) }
    var singleDownloadPreparing by remember(anilistId, selectedProviderKey) { mutableStateOf(false) }
    var singleDownloadStatus by remember { mutableStateOf("Preparing download…") }
    var singleDownloadJob by remember { mutableStateOf<Job?>(null) }

    fun startEpisodeLaunchCooldown() {
        episodeLaunchCooldown = true
        coroutineScope.launch {
            delay(1_000)
            episodeLaunchCooldown = false
        }
    }

    LaunchedEffect(loading) { onLoadingChanged(loading) }

    suspend fun enqueueEpisodeDownload(
        episode: Episode,
        onPreparation: (String) -> Unit = {},
    ): Boolean {
        val provider = selectedProvider ?: error("Select an episode source first.")
        val bound = chosenMedia ?: error("Choose the matching title for this source first.")
        val activeRegistry = registry ?: error("No episode source is available.")
        onPreparation("Finding a video stream…")
        val resolved = withTimeoutOrNull(DOWNLOAD_PREPARATION_TIMEOUT_MS) {
            activeRegistry.resolveSource(provider.id, ProviderMediaReference(provider.id, bound.id, episode.id))
        } ?: error("${provider.name} took too long to find a video stream. Check the source and try again.")
        val available = (resolved as? ProviderResult.Success)?.value.orEmpty()
        val qualityLimit = context.getSharedPreferences("crimson_touch_ui", android.content.Context.MODE_PRIVATE)
            .getString("downloads_quality_limit", "Highest available") ?: "Highest available"
        val heightLimit = qualityLimit.removeSuffix("p").toIntOrNull()
        val selectedSource = when {
            available.isEmpty() -> null
            qualityLimit == "Auto" -> available.first()
            else -> {
                val ranked = available.map { candidate ->
                    val height = Regex("(2160|1440|1080|720|540|480|360)").find(candidate.quality.orEmpty())?.value?.toIntOrNull() ?: 0
                    height to candidate
                }
                val eligible = if (heightLimit == null) ranked else ranked.filter { (height, _) -> height == 0 || height <= heightLimit }
                if (eligible.isNotEmpty()) eligible.maxByOrNull { it.first }?.second
                else ranked.filter { it.first > 0 }.minByOrNull { it.first }?.second ?: ranked.firstOrNull()?.second
            }
        }
        val source = selectedSource
            ?: episode.streamUrl?.takeIf(String::isNotBlank)?.let { ResolvedMediaSource(it) }
            ?: error("${provider.name} did not provide a downloadable video stream.")
        onPreparation("Adding the episode to Downloads…")
        return AndroidMediaDownloadManager.enqueueVideo(context, title, provider.id, bound.id, episode, source)
    }

    suspend fun enqueueChapterDownload(
        chapter: Chapter,
        onPreparation: (String) -> Unit = {},
    ): Boolean {
        val provider = selectedProvider ?: error("Select a chapter source first.")
        val bound = chosenMedia ?: error("Choose the matching title for this source first.")
        val activeRegistry = registry ?: error("No manga source is available.")
        onPreparation("Loading chapter pages…")
        val pagesResult = withTimeoutOrNull(DOWNLOAD_PREPARATION_TIMEOUT_MS) {
            activeRegistry.getPages(provider.id, chapter.id)
        } ?: error("${provider.name} took too long to load this chapter. Check the source and try again.")
        val pages = when (val result = pagesResult) {
            is ProviderResult.Success -> result.value
            is ProviderResult.Failure -> error("${provider.name} could not resolve the chapter pages.")
        }
        val headers = withTimeoutOrNull(DOWNLOAD_PREPARATION_TIMEOUT_MS) {
            activeRegistry.getPageHeaders(provider.id, chapter.id)
        } ?: error("${provider.name} took too long to prepare the chapter request. Try again.")
        onPreparation("Adding the chapter to Downloads…")
        return AndroidMediaDownloadManager.enqueueChapter(context, title, provider.id, bound.id, chapter, pages, headers)
    }

    // Search and bind only the selected provider. Source changes are explicit
    // so an empty result cannot bounce the screen through every extension.
    LaunchedEffect(anilistId, selectedProvider?.id, retryKey, externalRefreshKey) {
        val provider = selectedProvider ?: return@LaunchedEffect
        loading = true
        failure = null
        episodes = null
        chapters = null
        candidates = emptyList()
        chosenMedia = null
        savedMapping = null
        try {
            if (title.sourceId == provider.id && media.id.isNotBlank()) {
                chosenMedia = media
                savedMapping = media.id
                providerMappings?.save(provider.id, anilistId, media.id)
                return@LaunchedEffect
            }
            val mappedMediaId = providerMappings?.get(provider.id, anilistId)
            savedMapping = mappedMediaId
            if (mappedMediaId != null) {
                // Rehydrate the extension's original result model for sources
                // that need search metadata when resolving their episode list.
                val mappedResult = try {
                    withTimeoutOrNull(8_000L) {
                        val result = if (isAnime) registry?.searchAnime(provider.id, title.title)
                        else registry?.searchManga(provider.id, title.title)
                        (result as? ProviderResult.Success)?.value?.firstOrNull { it.id == mappedMediaId }
                    }
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (_: Throwable) {
                    null
                }
                chosenMedia = mappedResult ?: Media(id = mappedMediaId, title = MediaTitle(userPreferred = title.title))
                return@LaunchedEffect
            }
            val matches = linkedMapOf<String, Media>()
            val queries = providerSearchQueries(media)
            var searchFailures = 0
            val searchFinished = withTimeoutOrNull(45_000L) {
                for (query in queries) {
                    val searchResult = if (isAnime) registry?.searchAnime(provider.id, query)
                    else registry?.searchManga(provider.id, query)
                    when (searchResult) {
                        is ProviderResult.Success -> searchResult.value.forEach { matches[it.id] = it }
                        is ProviderResult.Failure -> searchFailures++
                        null -> Unit
                    }
                    val best = (decideProviderMatch(media, matches.values.toList()) as? ProviderMatchDecision.Automatic)?.match
                    if (best != null && best.score >= 0.90f) break
                }
                true
            }
            if (matches.isEmpty()) {
                if (searchFinished == null) {
                    failure = "Search is taking too long. Try searching ${provider.name} manually or select another extension."
                } else if (searchFailures == queries.size && queries.isNotEmpty()) {
                    failure = "Unable to search ${provider.name}. Try searching manually or selecting another extension."
                } else {
                    episodes = emptyList()
                    chapters = emptyList()
                    failure = "No matching title found in ${provider.name}. Choose another extension or search manually."
                }
            } else when (val decision = decideProviderMatch(media, matches.values.toList())) {
                ProviderMatchDecision.NoMatch -> {
                    episodes = emptyList()
                    chapters = emptyList()
                    failure = "No matching title found in ${provider.name}. Choose another extension or search manually."
                }
                is ProviderMatchDecision.Candidates -> {
                    candidates = decision.matches
                    episodes = emptyList()
                    chapters = emptyList()
                }
                is ProviderMatchDecision.Automatic -> {
                    chosenMedia = decision.match.media
                }
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            failure = error.message ?: "Unable to load sources."
        } finally {
            loading = false
        }
    }

    // Fetch Episode or Chapter details once provider media is bound
    LaunchedEffect(anilistId, selectedProvider?.id, chosenMedia?.id, episodeReloadKey) {
        val provider = selectedProvider ?: return@LaunchedEffect
        val boundMedia = chosenMedia ?: return@LaunchedEffect
        loading = true
        failure = null
        try {
            if (isAnime) {
                episodes = null
                when (val result = registry?.getEpisodes(provider.id, boundMedia.id)) {
                    is ProviderResult.Success -> episodes = result.value
                    is ProviderResult.Failure -> failure = result.error.toString()
                    null -> Unit
                }
            } else {
                when (val result = registry?.getChapters(provider.id, boundMedia.id)) {
                    is ProviderResult.Success -> chapters = result.value
                    is ProviderResult.Failure -> failure = result.error.toString()
                    null -> Unit
                }
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            failure = error.message ?: "Unable to load content."
        } finally {
            loading = false
        }
    }

    // Audio mode is not part of the episode list. Probe one episode after the
    // provider is bound so the toggle reflects what the extension really returns.
    LaunchedEffect(anilistId, selectedProvider?.id, chosenMedia?.id, episodes) {
        if (!isAnime) return@LaunchedEffect
        val providerManifest = selectedProvider ?: return@LaunchedEffect
        val provider = selectedProviderRuntime ?: return@LaunchedEffect
        val boundMedia = chosenMedia ?: return@LaunchedEffect
        val firstEpisode = episodes?.firstOrNull() ?: return@LaunchedEffect
        try {
            val providerModes = provider.selectableAudioModes(boundMedia.id).map { it.uppercase() }.toSet()
            if (!manuallySelectedAudioMode) provider.preferredAudioMode(boundMedia.id)?.let { selectedAudioMode = it.uppercase() }
            val resolved = registry?.resolveSource(
                providerManifest.id,
                ProviderMediaReference(providerManifest.id, boundMedia.id, firstEpisode.id)
            )
            val sources = when (resolved) {
                is ProviderResult.Success -> resolved.value
                else -> emptyList()
            }
            val modes = audioModesFor(sources) + providerModes
            availableAudioModes = modes
            if (modes.isNotEmpty() && selectedAudioMode !in modes) selectedAudioMode = modes.first()
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Keep the safe SUB default when a provider cannot be probed.
        }
    }

    // A tracked title resumes on its last opened episode/chapter. Completed
    // entries stay in the list; only active and repeating titles auto-resume.
    LaunchedEffect(anilistId, selectedProviderKey, chosenMedia?.id, episodes, chapters, savedProgress, savedStatus) {
        val provider = selectedProvider ?: return@LaunchedEffect
        val bound = chosenMedia ?: return@LaunchedEffect
        if (isAnime && (episodePlaybackLocked || episodeLaunchCooldown)) return@LaunchedEffect
        if (resumedProviderId == provider.id || savedProgress <= 0 ||
            savedStatus !in setOf(MediaListStatus.CURRENT, MediaListStatus.REPEATING)) return@LaunchedEffect
        val storedMapping = providerMappings?.get(provider.id, anilistId)
        if (storedMapping != null && storedMapping != bound.id) return@LaunchedEffect

        if (isAnime) {
            val availableEpisodes = episodes ?: return@LaunchedEffect
            val preferences = context.getSharedPreferences("crimson_touch_ui", android.content.Context.MODE_PRIVATE)
            val lastOpened = preferences.getString("player_last_episode_$resumeMediaKey", null)
            val resumeEpisode = availableEpisodes.firstOrNull { it.number.toString() == lastOpened }
                ?: availableEpisodes.filter { it.number > savedProgress }.minByOrNull(Episode::number)
                ?: availableEpisodes.filter { it.number <= savedProgress }.maxByOrNull(Episode::number)
                ?: return@LaunchedEffect
            val queue = availableEpisodes.sortedBy(Episode::number)
            episodePlaybackLocked = true
            openingEpisodeId = resumeEpisode.id
            try {
                CrimsonMediaBridge.setEpisodeSourceResolver { episodeId ->
                    when (val result = registry?.resolveSource(provider.id, ProviderMediaReference(provider.id, bound.id, episodeId))) {
                        is ProviderResult.Success -> result.value
                        else -> emptyList()
                    }
                }
                val result = registry?.resolveSource(provider.id, ProviderMediaReference(provider.id, bound.id, resumeEpisode.id))
                val sources = when (result) {
                    is ProviderResult.Success -> result.value
                    else -> emptyList()
                }.ifEmpty { resumeEpisode.streamUrl?.takeIf(String::isNotBlank)?.let { listOf(ResolvedMediaSource(it)) }.orEmpty() }
                val selected = selectPreferredSource(sources, selectedAudioMode) ?: sources.firstOrNull()
                if (selected == null) {
                    resumedProviderId = provider.id
                    sourceError = resumeEpisode.id
                    openingEpisodeId = null
                    playbackIssue = resumeEpisode to "No playable stream is available from ${provider.name} for Episode ${formatDetailNumber(resumeEpisode.number)}."
                    return@LaunchedEffect
                }
                val episodeNumber = resumeEpisode.number.let { if (it % 1f == 0f) it.toInt().toString() else it.toString() }
                resumedProviderId = provider.id
                CrimsonMediaBridge.launchPlayer(
                    context = context,
                    titleCard = title,
                    episodeNumber = episodeNumber,
                    resolvedSources = sources,
                    selectedSource = selected,
                    episodeQueue = queue,
                    sourceId = provider.id,
                    sourceMediaId = bound.id
                )
                onWatch()
                openingEpisodeId = null
                startEpisodeLaunchCooldown()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                sourceError = resumeEpisode.id
                openingEpisodeId = null
                playbackIssue = resumeEpisode to "Could not load a playable stream from ${provider.name} for Episode ${formatDetailNumber(resumeEpisode.number)}."
            } finally {
                if (playbackIssue == null) {
                    episodePlaybackLocked = false
                    openingEpisodeId = null
                }
            }
        } else {
            val availableChapters = chapters ?: return@LaunchedEffect
            val preferences = context.getSharedPreferences("crimson_touch_ui", android.content.Context.MODE_PRIVATE)
            val lastOpened = preferences.getString("reader_last_chapter_$resumeMediaKey", null)
            val ordered = availableChapters.sortedBy(Chapter::number)
            val resumeChapter = ordered.firstOrNull { it.number.toString() == lastOpened }
                ?: ordered.firstOrNull { it.number > savedProgress }
                ?: ordered.lastOrNull { it.number <= savedProgress }
                ?: return@LaunchedEffect
            val pages = when (val result = registry?.getPages(provider.id, resumeChapter.id)) {
                is ProviderResult.Success -> result.value
                else -> emptyList()
            }
            if (pages.isEmpty()) return@LaunchedEffect
            val headers = registry?.getPageHeaders(provider.id, resumeChapter.id).orEmpty()
            val queue = ordered
            val chapterNumber = resumeChapter.number.let { if (it % 1f == 0f) it.toInt().toString() else it.toString() }
            resumedProviderId = provider.id
            CrimsonMediaBridge.launchReader(
                context = context,
                titleCard = title,
                chapterNumber = chapterNumber,
                pages = pages,
                headers = headers,
                chapters = queue,
                loadChapter = { target ->
                    when (val next = registry?.getPages(provider.id, target.id)) {
                        is ProviderResult.Success -> next.value
                        else -> null
                    }
                },
                sourceId = provider.id,
                sourceMediaId = bound.id,
                sourceName = provider.name
            )
            onRead()
        }
    }

    fun selectMedia(match: Media) {
        val provider = selectedProvider ?: return
        savedMapping = match.id
        chosenMedia = match
        candidates = emptyList()
        showManualSearchSheet = false
        failure = null
        coroutineScope.launch {
            try {
                providerMappings?.saveManualSelection(provider.id, anilistId, match.id)
            } catch (error: Exception) {
                failure = error.message ?: "Could not save provider match."
            }
        }
    }

    fun switchProvider(providerId: String) {
        val provider = providers.firstOrNull { it.id == providerId } ?: return
        selectedProviderId = provider.id
        coroutineScope.launch {
            try {
                providerMappings?.savePreferredProvider(anilistId, provider.id)
            } catch (error: Exception) {
                failure = error.message ?: "Could not save the selected extension."
            }
        }
        resumedProviderId = provider.id
        chosenMedia = null
        episodes = null
        chapters = null
        playbackIssue = null
        episodePlaybackLocked = false
        openingEpisodeId = null
        retryKey++
    }

    Column(
        modifier = Modifier
            .padding(horizontal = 18.dp)
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Extension Header & Source Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color.Black)
                .border(1.dp, extensionShimmer, RoundedCornerShape(18.dp))
                .padding(15.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Extension", modifier = Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = White)
                if (selectedProvider != null && ExtensionCapability.POPULAR_CATALOGUE in registry?.capabilities(selectedProvider.id).orEmpty()) {
                    Row(
                        modifier = Modifier.clip(CircleShape).background(SurfaceRaised)
                            .border(1.dp, Line, CircleShape)
                            .clickable { onOpenExtensionBrowse(selectedProvider.id) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text("Browse", color = SilverBright, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        Icon(DetailIcons.ArrowRight, contentDescription = null, tint = SilverBright, modifier = Modifier.size(14.dp))
                    }
                }
            }
            Text(
                "Select a source to ${if (isAnime) "play" else "read"} this title",
                color = Muted,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(10.dp))

            if (providers.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(SurfaceRaised)
                        .clickable(onClick = onExtensions)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(SurfaceRaised),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = DetailIcons.Layers,
                            contentDescription = null,
                            tint = SilverBright,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("No installed extension", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = White)
                        Text("Tap to open extension manager", color = SilverBright, fontSize = 10.sp)
                    }
                    Icon(
                        imageVector = DetailIcons.ChevronRight,
                        contentDescription = "Open",
                        tint = SilverBright,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(SurfaceRaised)
                            .border(1.dp, extensionShimmer, RoundedCornerShape(13.dp))
                            .clickable { providerMenu = true }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(SurfaceRaised),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!selectedProvider?.iconUrl.isNullOrBlank() && !providerIconLoadFailed) {
                                AsyncImage(
                                    model = selectedProvider?.iconUrl,
                                    contentDescription = selectedProvider?.name,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop,
                                    onError = { providerIconLoadFailed = true }
                                )
                            } else {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    if (providerIconLoadFailed) {
                                        Text(selectedProvider?.name?.firstOrNull()?.uppercase() ?: "E", color = SilverBright, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                    } else {
                                        Icon(DetailIcons.Tv, contentDescription = null, tint = SilverBright, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                selectedProvider?.name ?: (if (isAnime) "Anime source" else "Manga source"),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = White
                            )
                            Text(
                                "${selectedProvider?.lang?.uppercase() ?: "EN"} · v${selectedProvider?.version ?: "1.0"}",
                                color = Muted,
                                fontSize = 10.sp
                            )
                        }
                        Icon(
                            imageVector = DetailIcons.ChevronDown,
                            contentDescription = "Select provider",
                            tint = SilverBright,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = providerMenu,
                        onDismissRequest = { providerMenu = false },
                        modifier = Modifier.background(SurfaceRaised)
                    ) {
                        providers.forEach { provider ->
                            DropdownMenuItem(
                                text = { Text(provider.name, color = White, fontSize = 12.sp) },
                                onClick = {
                                    selectedProviderId = provider.id
                                    coroutineScope.launch {
                                        try {
                                            providerMappings?.savePreferredProvider(anilistId, provider.id)
                                        } catch (error: Exception) {
                                            failure = error.message ?: "Could not save the selected extension."
                                        }
                                    }
                                    resumedProviderId = null
                                    providerMenu = false
                                    chosenMedia = null
                                    episodes = null
                                    chapters = null
                                    retryKey++
                                }
                            )
                        }
                    }
                }
            }

            // Quick Action Buttons
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Search manually",
                    color = SilverBright,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(SurfaceRaised)
                        .border(1.dp, Line, CircleShape)
                        .clickable { showManualSearchSheet = true }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (savedMapping != null) {
                        Text(
                            text = "Clear match",
                            color = Muted,
                            fontSize = 11.sp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Surface)
                                .clickable {
                                    coroutineScope.launch {
                                        try {
                                            selectedProvider?.let { providerMappings?.clear(it.id, anilistId) }
                                            savedMapping = null
                                            chosenMedia = null
                                            retryKey++
                                        } catch (e: Exception) { failure = e.message }
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    Text(
                        text = "Refresh",
                        color = White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(SurfaceRaised)
                            .clickable { retryKey++ }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        if (isAnime) {
            AudioModeToggle(
                selected = selectedAudioMode,
                available = availableAudioModes,
                onSelected = { mode ->
                    manuallySelectedAudioMode = true
                    selectedAudioMode = mode
                    preferences.edit()
                        .putString("anime_audio_mode_$anilistId", mode)
                        .putString("anime_global_audio_mode", mode)
                        .apply()
                    val provider = selectedProviderRuntime
                    val boundMedia = chosenMedia
                    if (provider != null && boundMedia != null) {
                        coroutineScope.launch {
                            if (provider.setAudioMode(boundMedia.id, mode)) {
                                availableAudioModes = provider.selectableAudioModes(boundMedia.id)
                                    .ifEmpty { availableAudioModes }
                                episodeReloadKey++
                            }
                        }
                    }
                }
            )
        }

        if (showManualSearchSheet) {
            DedicatedSourceSearchSheet(
                initialQuery = title.title,
                providerName = selectedProvider?.name ?: "Source",
                providerId = selectedProviderKey,
                isAnime = isAnime,
                registry = registry,
                onSelectMedia = { selectMedia(it) },
                onDismiss = { showManualSearchSheet = false }
            )
        }

        // Candidate Matches Picker
        if (candidates.isNotEmpty() && chosenMedia == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black)
                    .border(1.dp, Line, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Confirm matching title", color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                SourceSearchResultGrid(
                    items = candidates.map { it.media },
                    matchScores = candidates.associate { it.media.id to it.score },
                    onSelect = { selectMedia(it) }
                )
            }
        }

        // Episode/Chapter List Controls Bar
        val itemsList = if (isAnime) episodes else chapters
        if (!itemsList.isNullOrEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${itemsList.size} ${if (isAnime) "Episodes" else "Chapters"}",
                    color = White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (bulkDownloading) "Preparing…" else "Download all",
                        color = if (bulkDownloading || selectedProvider == null || loading) Muted else SilverBright,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Surface)
                            .clickable(enabled = !bulkDownloading && selectedProvider != null && !loading) { bulkDownloadConfirmation = true }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                    Text(
                        text = if (sortAscending) "Order: 1 → N" else "Order: N → 1",
                        color = SilverBright,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Surface)
                            .clickable { sortAscending = !sortAscending }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Items Rendering
        when {
            loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Surface),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Loading ${if (isAnime) "episodes" else "chapters"}…", color = Muted, fontSize = 12.sp)
                }
            }
            failure != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Surface)
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(failure ?: "Unable to load content.", color = Muted, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Retry",
                        color = SilverBright,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable { retryKey++ }
                            .padding(6.dp)
                    )
                }
            }
            isAnime -> {
                val animeEps = episodes.orEmpty().let { list ->
                    if (sortAscending) list.sortedBy { it.number } else list.sortedByDescending { it.number }
                }
                if (animeEps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (chosenMedia != null) {
                                "No episodes returned for ${chosenMedia?.title?.userPreferred ?: "this match"}. Try another title or extension."
                            } else {
                                "No episodes found. Search manually or choose another extension."
                            },
                            color = Muted,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    if (animeEps.size > 20) {
                        val tabCount = (animeEps.size + 19) / 20
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (i in 0 until tabCount) {
                                val start = i * 20 + 1
                                val end = ((i + 1) * 20).coerceAtMost(animeEps.size)
                                val isSelected = i == selectedEpisodeTab
                                val label = "$start–$end"
                                Text(
                                    text = label,
                                    color = if (isSelected) White else Muted,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) SurfaceRaised else Surface)
                                        .border(1.dp, if (isSelected) SilverBright else Color.Transparent, RoundedCornerShape(12.dp))
                                        .clickable { selectedEpisodeTab = i }
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    val displayedEps = if (animeEps.size > 20) {
                        val start = selectedEpisodeTab * 20
                        val end = ((selectedEpisodeTab + 1) * 20).coerceAtMost(animeEps.size)
                        animeEps.subList(start.coerceIn(0, animeEps.size), end.coerceIn(0, animeEps.size))
                    } else {
                        animeEps
                    }
                    displayedEps.forEach { ep ->
                        EpisodeCardRow(
                            title = title,
                            episode = ep,
                            isRead = ep.number <= savedProgress.toFloat(),
                            sourceError = sourceError == ep.id,
                            playEnabled = !episodePlaybackLocked && !episodeLaunchCooldown,
                            isOpening = openingEpisodeId == ep.id,
                            onDownload = {
                                pendingDownload = PendingExtensionDownload.EpisodeItem(ep)
                            },
                            onClick = {
                                if (episodePlaybackLocked || episodeLaunchCooldown || playbackIssue != null || serverSelectionDialogData != null) return@EpisodeCardRow
                                val provider = selectedProvider ?: return@EpisodeCardRow
                                val bound = chosenMedia ?: return@EpisodeCardRow
                                episodePlaybackLocked = true
                                openingEpisodeId = ep.id
                                playbackIssue = null
                                CrimsonMediaBridge.setEpisodeSourceResolver { episodeId ->
                                    when (val result = registry?.resolveSource(
                                        provider.id,
                                        ProviderMediaReference(provider.id, bound.id, episodeId)
                                    )) {
                                        is ProviderResult.Success -> result.value
                                        else -> emptyList()
                                    }
                                }
                                sourceError = null
                                coroutineScope.launch {
                                    try {
                                        val resolved = registry?.resolveSource(
                                            provider.id,
                                            ProviderMediaReference(provider.id, bound.id, ep.id)
                                        )
                                        val resolutionError = (resolved as? ProviderResult.Failure)?.error
                                        val sources = when (resolved) {
                                            is ProviderResult.Success -> resolved.value
                                            else -> emptyList()
                                        }.ifEmpty {
                                            ep.streamUrl?.takeIf(String::isNotBlank)?.let { listOf(ResolvedMediaSource(it)) }.orEmpty()
                                        }
                                        if (sources.isEmpty()) {
                                            sourceError = ep.id
                                            openingEpisodeId = null
                                            val reason = when (resolutionError) {
                                                is ProviderError.ApiError -> "The extension returned HTTP ${resolutionError.httpStatus}."
                                                is ProviderError.NetworkFailure -> "The extension stream request failed."
                                                is ProviderError.Timeout -> "The extension stream request timed out."
                                                is ProviderError.MalformedResponse -> "The extension returned an unreadable stream list."
                                                is ProviderError.InvalidRequest -> resolutionError.detail
                                                null -> "The extension did not return a stream URL."
                                            }
                                            playbackIssue = ep to "$reason No playable stream is available from ${provider.name} for Episode ${formatDetailNumber(ep.number)}."
                                            return@launch
                                        }

                                        val providerModes = selectedProviderRuntime?.selectableAudioModes(bound.id)
                                            ?.map { it.uppercase() }?.toSet().orEmpty()
                                        val modes = audioModesFor(sources) + providerModes
                                        if (modes.isNotEmpty()) {
                                            availableAudioModes = modes
                                        } else {
                                            availableAudioModes = emptySet()
                                        }
                                        val labeledSources = sources.filter { !it.audioMode.isNullOrBlank() }
                                        val matchingLabeledSources = labeledSources.filter {
                                            it.audioMode.equals(selectedAudioMode, ignoreCase = true)
                                        }
                                        val externalAudioSources = when (selectedAudioMode.uppercase()) {
                                            "DUB" -> sources.filter { source ->
                                                source.audioTracks.any { isEnglishAudioLanguage(it.language) }
                                            }
                                            "SUB" -> sources.filter { source ->
                                                source.audioMode.equals("SUB", ignoreCase = true) || source.audioMode.isNullOrBlank()
                                            }
                                            else -> emptyList()
                                        }
                                        val preferredSources = when {
                                            matchingLabeledSources.isNotEmpty() -> matchingLabeledSources
                                            selectedAudioMode in providerModes -> sources
                                            externalAudioSources.isNotEmpty() -> externalAudioSources
                                            selectedAudioMode.equals("SUB", ignoreCase = true) && labeledSources.isEmpty() -> sources
                                            else -> emptyList()
                                        }

                                        val epNumStr = ep.number.let { if (it % 1f == 0f) it.toInt().toString() else it.toString() }
                                        val sourcesToShow = if (sources.size > 1) sources else preferredSources.ifEmpty { sources }
                                        val playableSources = sourcesToShow.map { source ->
                                            val mode = source.audioMode ?: selectedAudioMode.uppercase()
                                            source.copy(audioMode = mode)
                                        }
                                        if (playableSources.size > 1) {
                                            serverSelectionDialogData = Triple(ep, playableSources, animeEps.sortedBy { it.number })
                                            openingEpisodeId = null
                                        } else {
                                            CrimsonMediaBridge.launchPlayer(
                                                context, title, epNumStr, playableSources,
                                                selectedSource = playableSources.first(),
                                                episodeQueue = animeEps.sortedBy { it.number }
                                            )
                                            onWatch()
                                            openingEpisodeId = null
                                            startEpisodeLaunchCooldown()
                                        }
                                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                        throw cancelled
                                    } catch (_: Exception) {
                                        sourceError = ep.id
                                        openingEpisodeId = null
                                        playbackIssue = ep to "Could not load a playable stream from ${provider.name} for Episode ${formatDetailNumber(ep.number)}."
                                    } finally {
                                        if (playbackIssue == null && serverSelectionDialogData == null) {
                                            episodePlaybackLocked = false
                                            openingEpisodeId = null
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
            else -> {
                val mangaChs = chapters.orEmpty().let { list ->
                    if (sortAscending) list.sortedBy { it.number } else list.sortedByDescending { it.number }
                }
                if (mangaChs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No chapters found. Try searching manually.", color = Muted, fontSize = 12.sp)
                    }
                } else {
                    if (mangaChs.size > 20) {
                        val tabCount = (mangaChs.size + 19) / 20
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (i in 0 until tabCount) {
                                val start = i * 20 + 1
                                val end = ((i + 1) * 20).coerceAtMost(mangaChs.size)
                                val isSelected = i == selectedChapterTab
                                val label = "$start–$end"
                                Text(
                                    text = label,
                                    color = if (isSelected) White else Muted,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) SurfaceRaised else Surface)
                                        .border(1.dp, if (isSelected) SilverBright else Color.Transparent, RoundedCornerShape(12.dp))
                                        .clickable { selectedChapterTab = i }
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    val displayedChs = if (mangaChs.size > 20) {
                        val start = selectedChapterTab * 20
                        val end = ((selectedChapterTab + 1) * 20).coerceAtMost(mangaChs.size)
                        mangaChs.subList(start.coerceIn(0, mangaChs.size), end.coerceIn(0, mangaChs.size))
                    } else {
                        mangaChs
                    }
                    displayedChs.forEach { ch ->
                        ChapterCardRow(
                            title = title,
                            chapter = ch,
                            isRead = ch.number <= savedProgress.toFloat(),
                            isLoading = loadingChapterId == ch.id,
                            onDownload = {
                                pendingDownload = PendingExtensionDownload.ChapterItem(ch)
                            },
                            onClick = {
                                if (loadingChapterId != null) return@ChapterCardRow
                                val provider = selectedProvider ?: return@ChapterCardRow
                                loadingChapterId = ch.id
                                coroutineScope.launch {
                                    try {
                                        val pagesResult = registry?.getPages(provider.id, ch.id)
                                        when (pagesResult) {
                                            is ProviderResult.Success -> {
                                                val pages = pagesResult.value
                                                if (pages.isEmpty()) {
                                                    android.widget.Toast.makeText(context, "No pages returned by ${provider.name}.", android.widget.Toast.LENGTH_SHORT).show()
                                                } else {
                                                    val pageHeaders = registry?.getPageHeaders(provider.id, ch.id).orEmpty()
                                                    val chNumStr = ch.number.let { if (it % 1f == 0f) it.toInt().toString() else it.toString() }
                                                    CrimsonMediaBridge.launchReader(
                                                        context,
                                                        title,
                                                        chNumStr,
                                                        pages,
                                                        headers = pageHeaders,
                                                        chapters = mangaChs,
                                                        loadChapter = { target ->
                                                            when (val nextPages = registry?.getPages(provider.id, target.id)) {
                                                                is ProviderResult.Success -> nextPages.value
                                                                else -> null
                                                            }
                                                        },
                                                        sourceName = provider.name
                                                    )
                                                    onRead()
                                                }
                                            }
                                            else -> {
                                                android.widget.Toast.makeText(context, "Could not load chapter from ${provider.name}.", android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    } catch (e: kotlinx.coroutines.CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        android.widget.Toast.makeText(context, "Error: ${e.message ?: e.toString()}", android.widget.Toast.LENGTH_SHORT).show()
                                    } finally {
                                        loadingChapterId = null
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    playbackIssue?.let { (_, message) ->
        val alternateProvider = if (providers.size > 1) {
            val selectedIndex = providers.indexOfFirst { it.id == selectedProviderKey }.coerceAtLeast(0)
            providers[(selectedIndex + 1) % providers.size]
        } else null
        AlertDialog(
            onDismissRequest = {
                playbackIssue = null
                episodePlaybackLocked = false
            },
            title = { Text("Stream unavailable", color = White, fontWeight = FontWeight.Bold) },
            containerColor = Surface,
            text = {
                Text(
                    if (alternateProvider != null) "$message Switch to ${alternateProvider.name} and try again?"
                    else "$message Install or enable another anime extension to try a different source.",
                    color = Muted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    playbackIssue = null
                    if (alternateProvider != null) {
                        switchProvider(alternateProvider.id)
                    } else {
                        episodePlaybackLocked = false
                        onExtensions()
                    }
                }) {
                    Text(if (alternateProvider != null) "Switch extension" else "Extension manager", color = SilverBright)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    playbackIssue = null
                    episodePlaybackLocked = false
                }) {
                    Text("Cancel", color = Muted)
                }
            }
        )
    }

    // Server / Stream selection dialog (Fix #3)
    serverSelectionDialogData?.let { (ep, sources, episodeQueue) ->
        AlertDialog(
            onDismissRequest = {
                serverSelectionDialogData = null
                episodePlaybackLocked = false
            },
            title = { Text("Select Server", color = White, fontWeight = FontWeight.Bold) },
            containerColor = Surface,
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sources.forEachIndexed { idx, src ->
                        val label = src.quality?.takeIf { it.isNotBlank() } ?: "Server ${idx + 1}"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(SurfaceRaised)
                                .clickable {
                                    if (!episodePlaybackLocked || episodeLaunchCooldown) return@clickable
                                    serverSelectionDialogData = null
                                    val chosenMode = src.audioMode ?: detectAudioMode(src.quality.orEmpty())
                                    if (!chosenMode.isNullOrBlank()) {
                                        preferences.edit()
                                            .putString("anime_audio_mode_$anilistId", chosenMode)
                                            .putString("anime_global_audio_mode", chosenMode)
                                            .apply()
                                    }
                                    try {
                                        CrimsonMediaBridge.launchPlayer(
                                            context, title, ep.number.let { if (it % 1f == 0f) it.toInt().toString() else it.toString() }, sources,
                                            selectedSource = src,
                                            episodeQueue = episodeQueue
                                        )
                                        onWatch()
                                        episodePlaybackLocked = false
                                        startEpisodeLaunchCooldown()
                                    } catch (error: Exception) {
                                        episodePlaybackLocked = false
                                        android.widget.Toast.makeText(
                                            context,
                                            error.message ?: "Could not open the player.",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, color = White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Icon(imageVector = DetailIcons.Play, contentDescription = "Play", tint = SilverBright, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    serverSelectionDialogData = null
                    episodePlaybackLocked = false
                }) {
                    Text("Cancel", color = SilverBright)
                }
            }
        )
    }

    pendingDownload?.let { pending ->
        val itemName = when (pending) {
            is PendingExtensionDownload.EpisodeItem -> "Episode ${formatDetailNumber(pending.episode.number)}"
            is PendingExtensionDownload.ChapterItem -> "Chapter ${formatDetailNumber(pending.chapter.number)}"
        }
        CrimsonDownloadDialog(
            title = "Download $itemName?",
            message = "$itemName from ${selectedProvider?.name ?: "the selected extension"} will be added to Downloads.",
            confirmLabel = "Download",
            busy = singleDownloadPreparing,
            busyLabel = singleDownloadStatus,
            silverShimmerBrush = silverShimmerBrush,
            onDismiss = {
                singleDownloadJob?.cancel()
                singleDownloadJob = null
                singleDownloadPreparing = false
                singleDownloadStatus = "Preparing download…"
                pendingDownload = null
            },
            onDownload = {
                if (singleDownloadPreparing) return@CrimsonDownloadDialog
                singleDownloadPreparing = true
                singleDownloadStatus = if (pending is PendingExtensionDownload.EpisodeItem) "Finding a video stream…" else "Loading chapter pages…"
                lateinit var job: Job
                job = coroutineScope.launch(start = CoroutineStart.LAZY) {
                    try {
                        val added = when (pending) {
                            is PendingExtensionDownload.EpisodeItem -> enqueueEpisodeDownload(pending.episode) { singleDownloadStatus = it }
                            is PendingExtensionDownload.ChapterItem -> enqueueChapterDownload(pending.chapter) { singleDownloadStatus = it }
                        }
                        val label = if (pending is PendingExtensionDownload.EpisodeItem) "Episode" else "Chapter"
                        android.widget.Toast.makeText(
                            context,
                            if (added) "$label added to downloads" else "$label is already in your downloads",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                        pendingDownload = null
                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        android.widget.Toast.makeText(context, error.message ?: "Could not queue download", android.widget.Toast.LENGTH_LONG).show()
                    } finally {
                        if (singleDownloadJob === job) {
                            singleDownloadPreparing = false
                            singleDownloadStatus = "Preparing download…"
                            singleDownloadJob = null
                        }
                    }
                }
                singleDownloadJob = job
                job.start()
            }
        )
    }

    if (bulkDownloadConfirmation) {
        val count = if (isAnime) episodes.orEmpty().size else chapters.orEmpty().size
        val itemKind = if (isAnime) "episodes" else "chapters"
        val downloadPreferences = context.getSharedPreferences("crimson_touch_ui", android.content.Context.MODE_PRIVATE)
        val legacyConcurrency = downloadPreferences.getInt("downloads_concurrent_limit", 2).coerceIn(1, 5)
        val concurrency = downloadPreferences.getInt(
            if (isAnime) "downloads_anime_concurrent_limit" else "downloads_manga_concurrent_limit",
            legacyConcurrency,
        ).coerceIn(1, 5)
        CrimsonDownloadDialog(
            title = "Download $itemKind?",
            message = "Choose how many to queue from ${selectedProvider?.name ?: "the selected extension"}. Up to $count are available; downloads will run ${concurrency} at a time.",
            quantityLabel = if (isAnime) "Episodes to download" else "Chapters to download",
            maxCount = count,
            initialCount = count,
            confirmLabel = "Download",
            busy = bulkDownloading,
            busyLabel = bulkPreparationStatus,
            silverShimmerBrush = silverShimmerBrush,
            onDismiss = {
                bulkDownloadJob?.cancel()
                bulkDownloadJob = null
                bulkDownloading = false
                bulkPreparationStatus = "Preparing downloads…"
                bulkDownloadConfirmation = false
            },
            onDownload = { requestedCount ->
                val quantity = requestedCount ?: return@CrimsonDownloadDialog
                if (bulkDownloading) return@CrimsonDownloadDialog
                bulkDownloading = true
                bulkPreparationStatus = "Preparing downloads…"
                lateinit var job: Job
                job = coroutineScope.launch(start = CoroutineStart.LAZY) {
                    var queued = 0
                    var skipped = 0
                    var failures = 0
                    try {
                        if (isAnime) {
                            val selectedEpisodes = episodes.orEmpty().let { list ->
                                if (sortAscending) list.sortedBy(Episode::number) else list.sortedByDescending(Episode::number)
                            }.take(quantity)
                            selectedEpisodes.forEachIndexed { index, item ->
                                try {
                                    if (enqueueEpisodeDownload(item) { status ->
                                            bulkPreparationStatus = "Episode ${index + 1} of ${selectedEpisodes.size}: $status"
                                        }) queued++ else skipped++
                                }
                                catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                                catch (_: Exception) { failures++ }
                            }
                        } else {
                            val selectedChapters = chapters.orEmpty().let { list ->
                                if (sortAscending) list.sortedBy(Chapter::number) else list.sortedByDescending(Chapter::number)
                            }.take(quantity)
                            selectedChapters.forEachIndexed { index, item ->
                                try {
                                    if (enqueueChapterDownload(item) { status ->
                                            bulkPreparationStatus = "Chapter ${index + 1} of ${selectedChapters.size}: $status"
                                        }) queued++ else skipped++
                                }
                                catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                                catch (_: Exception) { failures++ }
                            }
                        }
                        val summary = buildList {
                            if (queued > 0) add("$queued queued")
                            if (skipped > 0) add("$skipped already queued")
                            if (failures > 0) add("$failures unavailable")
                        }.joinToString(" · ").ifBlank { "No items were added" }
                        android.widget.Toast.makeText(context, summary, android.widget.Toast.LENGTH_LONG).show()
                    } finally {
                        if (bulkDownloadJob === job) {
                            bulkDownloading = false
                            bulkPreparationStatus = "Preparing downloads…"
                            bulkDownloadJob = null
                            bulkDownloadConfirmation = false
                        }
                    }
                }
                bulkDownloadJob = job
                job.start()
            }
        )
    }
}

@Composable
private fun CrimsonDownloadDialog(
    title: String,
    message: String,
    confirmLabel: String,
    busy: Boolean,
    busyLabel: String = "Preparing downloads…",
    silverShimmerBrush: Brush,
    onDismiss: () -> Unit,
    onDownload: (Int?) -> Unit,
    quantityLabel: String? = null,
    maxCount: Int? = null,
    initialCount: Int = 1
) {
    var quantityText by remember(title, maxCount, initialCount) { mutableStateOf(initialCount.toString()) }
    val enteredCount = quantityText.toIntOrNull()
    val selectedCount = enteredCount?.takeIf { maxCount != null && it in 1..maxCount }
    val quantityIsValid = maxCount == null || selectedCount != null
    val shape = RoundedCornerShape(22.dp)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
                    .clip(shape)
                    .background(Color.Black)
                    .border(1.25.dp, silverShimmerBrush, shape)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(silverShimmerBrush)
                )
                Text("CRIMSON TOUCH", color = Color(0xFFC7CBD1), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(message, color = Color(0xFFB8BCC4), fontSize = 13.sp, lineHeight = 19.sp)

                if (maxCount != null && quantityLabel != null) {
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { input ->
                            if (input.isEmpty() || (input.all(Char::isDigit) && input.length <= maxCount.toString().length)) {
                                quantityText = input
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("$quantityLabel · max $maxCount", color = Color(0xFFB8BCC4)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color(0xFFE2E6EB),
                            focusedBorderColor = Color(0xFFC7CBD1),
                            unfocusedBorderColor = Color(0xFF444952),
                            focusedLabelColor = Color(0xFFE2E6EB),
                            unfocusedLabelColor = Color(0xFFB8BCC4),
                            focusedContainerColor = Color.Black,
                            unfocusedContainerColor = Color.Black
                        )
                    )
                    Text(
                        text = if (selectedCount != null) "$selectedCount of $maxCount selected" else "Enter a number from 1 to $maxCount",
                        color = if (quantityIsValid) Color(0xFFB8BCC4) else Color(0xFFFF8A8A),
                        fontSize = 11.sp
                    )
                }

                if (busy) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color(0xFFD9DDE2), strokeWidth = 2.dp)
                        Text(busyLabel, color = Color.White, fontSize = 12.sp)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DownloadDialogAction(
                        label = "Cancel",
                        modifier = Modifier.weight(1f),
                        enabled = true,
                        silverShimmerBrush = silverShimmerBrush,
                        onClick = onDismiss
                    )
                    DownloadDialogAction(
                        label = if (busy) "Preparing…" else confirmLabel,
                        modifier = Modifier.weight(1f),
                        enabled = !busy && quantityIsValid,
                        primary = true,
                        silverShimmerBrush = silverShimmerBrush,
                        onClick = { onDownload(selectedCount) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadDialogAction(
    label: String,
    modifier: Modifier,
    enabled: Boolean,
    silverShimmerBrush: Brush,
    onClick: () -> Unit,
    primary: Boolean = false
) {
    val shape = RoundedCornerShape(13.dp)
    val borderBrush = if (primary) silverShimmerBrush else Brush.linearGradient(
        listOf(Color(0xFF333740), Color(0xFF333740))
    )
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(if (primary) Color(0xFF17191E) else Color(0xFF08090B))
            .border(1.dp, borderBrush, shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (enabled) Color.White else Color(0xFF717680), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

private fun formatDetailNumber(value: Float): String =
    if (value % 1f == 0f) value.toInt().toString() else value.toString()

private fun TitleCard.providerMappingId(): Long {
    anilistId?.takeIf { it > 0L }?.let { return it }

    val identity = "${kind.name}:${sourceId.orEmpty()}:${rawMedia?.id.orEmpty()}:${title.trim().lowercase()}"
    var hash = 1_469_598_103_934_665_603L
    identity.forEach { character ->
        hash = (hash xor character.code.toLong()) * 1_099_511_628_211L
    }
    return (hash and Long.MAX_VALUE).coerceAtLeast(1L)
}

private fun audioModesFor(sources: List<ResolvedMediaSource>): Set<String> {
    val modes = linkedSetOf<String>()
    sources.forEach { source ->
        source.audioMode?.uppercase()?.takeIf { it == "SUB" || it == "DUB" }?.let(modes::add)
        if (source.audioTracks.isNotEmpty()) modes += "SUB"
        if (source.audioTracks.any { isEnglishAudioLanguage(it.language) }) modes += "DUB"
        detectAudioMode(source.quality.orEmpty())?.let(modes::add)
    }
    return modes
}

private fun selectPreferredSource(
    sources: List<ResolvedMediaSource>,
    targetAudioMode: String
): ResolvedMediaSource? {
    if (sources.isEmpty()) return null
    if (sources.size == 1) return sources.first()

    val labeledSources = sources.filter { !it.audioMode.isNullOrBlank() }
    val matchingLabeledSources = labeledSources.filter {
        it.audioMode.equals(targetAudioMode, ignoreCase = true)
    }
    val externalAudioSources = when (targetAudioMode.uppercase()) {
        "DUB" -> sources.filter { source ->
            source.audioTracks.any { isEnglishAudioLanguage(it.language) } ||
                detectAudioMode(source.quality.orEmpty()) == "DUB"
        }
        "SUB" -> sources.filter { source ->
            source.audioMode.equals("SUB", ignoreCase = true) ||
                detectAudioMode(source.quality.orEmpty()) == "SUB" ||
                source.audioMode.isNullOrBlank()
        }
        else -> emptyList()
    }
    val preferredSources = when {
        matchingLabeledSources.isNotEmpty() -> matchingLabeledSources
        externalAudioSources.isNotEmpty() -> externalAudioSources
        else -> emptyList()
    }
    return preferredSources.firstOrNull() ?: sources.first()
}

private fun detectAudioMode(title: String): String? {
    val value = title.lowercase()
    return when {
        Regex("\\b(dub|dubbed|english\\s*dub)\\b").containsMatchIn(value) -> "DUB"
        Regex("\\b(sub|subbed|subtitle)\\b").containsMatchIn(value) -> "SUB"
        else -> null
    }
}

private fun isEnglishAudioLanguage(language: String): Boolean {
    val value = language.trim().lowercase()
    return value == "en" || value == "eng" || value == "english" || value.startsWith("en-")
}

@Composable
private fun AudioModeToggle(
    selected: String,
    available: Set<String>,
    onSelected: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black)
            .border(1.dp, Line, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(SilverBright)
                )
                Text(
                    text = "Audio Stream",
                    color = White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (available.isNotEmpty()) {
                Text(
                    text = when {
                        available.containsAll(setOf("SUB", "DUB")) -> "Subbed and dubbed streams available"
                        available.contains("DUB") -> "Dubbed stream available"
                        else -> "Subtitled stream available"
                    },
                    color = Muted,
                    fontSize = 10.sp
                )
            }
        }

        Box(
            modifier = Modifier
                .width(130.dp)
                .height(34.dp)
                .clip(CircleShape)
                .background(Surface)
                .border(1.dp, Line, CircleShape)
                .padding(3.dp)
        ) {
            val isDubSelected = selected.equals("DUB", ignoreCase = true)
            val indicatorOffset by animateDpAsState(
                targetValue = if (isDubSelected) 62.dp else 0.dp,
                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
                label = "audio-indicator"
            )

            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(62.dp)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFFD4D8E2), Color(0xFF9EA5B4))
                        )
                    )
            )

            Row(modifier = Modifier.fillMaxSize()) {
                listOf("SUB", "DUB").forEach { mode ->
                    val isSelected = selected.equals(mode, ignoreCase = true)
                    val isAvailable = mode in available
                    val textColor by animateColorAsState(
                        targetValue = when {
                            isSelected -> Color(0xFF0D0F14)
                            isAvailable -> White
                            else -> White.copy(alpha = 0.82f)
                        },
                        animationSpec = tween(150),
                        label = "audio-text-color"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable { onSelected(mode) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode,
                            color = textColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceSearchResultGrid(
    items: List<Media>,
    onSelect: (Media) -> Unit,
    matchScores: Map<String, Float> = emptyMap()
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items.chunked(2).forEach { rowItems ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rowItems.forEach { item ->
                    SourceSearchResultCard(
                        media = item,
                        matchScore = matchScores[item.id],
                        onClick = { onSelect(item) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SourceSearchResultCard(
    media: Media,
    matchScore: Float?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black)
            .border(1.dp, Line, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                .background(Surface)
        ) {
            val coverUrl = media.coverImage?.extraLarge ?: media.coverImage?.large ?: media.coverImage?.medium
            if (!coverUrl.isNullOrBlank()) {
                AsyncImage(
                    model = coverUrl,
                    contentDescription = media.title.userPreferred,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = DetailIcons.Tv,
                        contentDescription = null,
                        tint = SilverBright.copy(alpha = 0.5f),
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            if (matchScore != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.85f))
                        .border(1.dp, SilverBright.copy(alpha = 0.5f), CircleShape)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${(matchScore * 100).toInt()}% Match",
                        color = SilverBright,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            Text(
                text = media.title.userPreferred,
                color = White,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DedicatedSourceSearchSheet(
    initialQuery: String,
    providerName: String,
    providerId: String,
    isAnime: Boolean,
    registry: ExtensionRegistry?,
    onSelectMedia: (Media) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf(initialQuery) }
    var searchResults by remember { mutableStateOf<List<Media>>(emptyList()) }
    var searchLoading by remember { mutableStateOf(false) }
    var searchFailure by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()

    fun performSearch() {
        if (searchQuery.isBlank()) return
        coroutineScope.launch {
            searchLoading = true
            searchFailure = null
            searchResults = emptyList()
            try {
                val result = if (isAnime) {
                    registry?.searchAnime(providerId, searchQuery.trim())
                } else {
                    registry?.searchManga(providerId, searchQuery.trim())
                }
                when (result) {
                    is ProviderResult.Success -> searchResults = result.value.distinctBy { it.id }
                    is ProviderResult.Failure -> searchFailure = result.error.toString()
                    null -> Unit
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                searchFailure = e.message ?: "Search failed."
            } finally {
                searchLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        if (initialQuery.isNotBlank()) {
            performSearch()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.Black,
        contentColor = White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = providerName,
                        color = White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Search and select title match",
                        color = Muted,
                        fontSize = 11.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Surface)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text("✕", color = SilverBright, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Top Search Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Enter title to search...", color = Muted, fontSize = 12.sp) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFF0F1116),
                        unfocusedContainerColor = Color(0xFF0F1116),
                        focusedBorderColor = SilverBright,
                        unfocusedBorderColor = Color(0xFF262C3A),
                        focusedTextColor = White,
                        unfocusedTextColor = White
                    ),
                    leadingIcon = {
                        Icon(
                            imageVector = DetailIcons.Search,
                            contentDescription = null,
                            tint = SilverBright,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )

                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(SurfaceRaised)
                        .border(1.dp, Line, CircleShape)
                        .clickable(enabled = !searchLoading && searchQuery.isNotBlank()) { performSearch() }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchLoading) "Searching…" else "Search",
                        color = SilverBright,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (searchFailure != null) {
                Text(
                    text = searchFailure ?: "",
                    color = Color(0xFFFF6B6B),
                    fontSize = 11.5.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            // Results 2-Column Grid
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when {
                    searchLoading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = SilverBright, strokeWidth = 2.dp)
                        }
                    }
                    searchResults.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No titles found. Try another search term.",
                                color = Muted,
                                fontSize = 12.sp
                            )
                        }
                    }
                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SourceSearchResultGrid(
                                items = searchResults,
                                onSelect = { media ->
                                    onSelectMedia(media)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun EpisodeCardRow(
    title: TitleCard,
    episode: Episode,
    isRead: Boolean = false,
    sourceError: Boolean,
    playEnabled: Boolean = true,
    isOpening: Boolean = false,
    onDownload: () -> Unit = {},
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(Surface)
            .border(1.dp, Line, RoundedCornerShape(13.dp))
            .graphicsLayer { alpha = if (isRead) 0.48f else 1f }
            .clickable(enabled = playEnabled, onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(68.dp, 54.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(Brush.linearGradient(title.colors)),
            contentAlignment = Alignment.Center
        ) {
            val thumb = episode.thumbnail ?: title.coverUrl
            if (!thumb.isNullOrBlank()) {
                AsyncImage(
                    model = thumb,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "Episode ${episode.number.toInt()}${if (!episode.title.isNullOrBlank() && !episode.title!!.startsWith("Episode", ignoreCase = true)) ": ${episode.title}" else ""}",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                if (sourceError) "Could not resolve stream. Tap to retry"
                else episodeMetadata(episode),
                color = if (sourceError) Color(0xFFFF6B6B) else Muted,
                fontSize = 10.sp
            )
        }
        Text("↓", color = SilverBright, fontSize = 18.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.clip(CircleShape).clickable(onClick = onDownload).padding(horizontal = 8.dp, vertical = 4.dp))
        if (isOpening) {
            CircularProgressIndicator(Modifier.size(16.dp), color = SilverBright, strokeWidth = 2.dp)
        } else {
            Icon(imageVector = DetailIcons.Play, contentDescription = "Play", tint = if (playEnabled) SilverBright else Muted, modifier = Modifier.size(16.dp))
        }
    }
}

private fun episodeMetadata(episode: Episode): String = listOfNotNull(
    formatEpisodePostedDate(episode.airDate)?.let { "Posted $it" },
    episode.durationMinutes?.let { "$it min" } ?: "24 min"
).joinToString(" · ")

private fun formatEpisodePostedDate(value: String?): String? {
    val raw = value?.trim()?.takeIf(String::isNotEmpty) ?: return null
    val timestamp = raw.toLongOrNull()
    if (timestamp != null) {
        val millis = when {
            timestamp >= 100_000_000_000L || timestamp <= -100_000_000_000L -> timestamp
            timestamp >= 100_000_000L || timestamp <= -100_000_000L -> timestamp * 1_000L
            else -> return raw.takeIf { raw.length == 4 && timestamp in 1900L..3000L }
        }
        return runCatching {
            DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault()).format(Date(millis))
        }.getOrNull()
    }

    val parsedDate = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSS",
        "yyyy-MM-dd'T'HH:mm:ss",
        "yyyy-MM-dd"
    ).firstNotNullOfOrNull { pattern ->
        val position = ParsePosition(0)
        val parsed = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }.parse(raw, position)
        parsed?.takeIf { position.index == raw.length }
    }

    return parsedDate?.let { DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault()).format(it) } ?: raw
}

@Composable
internal fun ChapterCardRow(
    title: TitleCard,
    chapter: Chapter,
    isRead: Boolean = false,
    isLoading: Boolean = false,
    onDownload: () -> Unit = {},
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(Surface)
            .border(1.dp, Line, RoundedCornerShape(13.dp))
            .graphicsLayer { alpha = if (isRead) 0.48f else 1f }
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(68.dp, 54.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(Brush.linearGradient(title.colors)),
            contentAlignment = Alignment.Center
        ) {
            if (!title.coverUrl.isNullOrBlank()) {
                AsyncImage(
                    model = title.coverUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            val sourceTitle = chapter.title?.trim().orEmpty()
            val chapterLabel = if (
                sourceTitle.matches(Regex("""(?i)^chapter\s+[0-9]+(?:\.[0-9]+)?.*"""))
            ) {
                sourceTitle
            } else {
                "Chapter ${chapter.number.toInt()}${if (sourceTitle.isNotBlank()) ": $sourceTitle" else ""}"
            }
            Text(
                chapterLabel,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                chapter.scanlationGroup ?: "Updated recently",
                color = Muted,
                fontSize = 10.sp
            )
        }
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = SilverBright,
                strokeWidth = 2.dp
            )
        } else {
            Text("↓", color = SilverBright, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(CircleShape).clickable(onClick = onDownload).padding(horizontal = 8.dp, vertical = 4.dp))
            Icon(
                imageVector = DetailIcons.ChevronRight,
                contentDescription = "Read",
                tint = SilverBright,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
internal fun DetailTabs(
    kind: MediaKind,
    selectedTab: String,
    onSelectTab: (String) -> Unit,
    silverShimmerBrush: Brush
) {
    val tabs = listOf(
        "Overview",
        if (kind == MediaKind.Anime) "Episodes" else "Chapters",
        "Characters",
        "Comments"
    )
    val density = LocalDensity.current
    var tabPositions by remember { mutableStateOf(mapOf<Int, Pair<Dp, Dp>>()) }
    val selectedIndex = remember(tabs, selectedTab) {
        tabs.indexOf(selectedTab).coerceAtLeast(0)
    }

    val targetPos = tabPositions[selectedIndex] ?: (0.dp to 0.dp)
    val animatedOffset by animateDpAsState(
        targetValue = targetPos.first,
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "tab_offset"
    )
    val animatedWidth by animateDpAsState(
        targetValue = targetPos.second,
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "tab_width"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Black)
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, label ->
                val isSelected = label == selectedTab
                Box(
                    modifier = Modifier
                        .onGloballyPositioned { coordinates ->
                            val width = with(density) { coordinates.size.width.toDp() }
                            val positionInParent = with(density) { coordinates.positionInParent().x.toDp() }
                            tabPositions = tabPositions + (index to (positionInParent to width))
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelectTab(label) }
                        .padding(vertical = 6.dp, horizontal = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) Color.White else Color(0xFF828894),
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        if (animatedWidth > 0.dp) {
            Box(
                modifier = Modifier
                    .offset(x = animatedOffset, y = 30.dp)
                    .width(animatedWidth)
                    .height(3.dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(silverShimmerBrush)
            )
        }
    }
}

@Composable
internal fun SynopsisSection(
    description: String,
    expanded: Boolean,
    onToggleExpand: () -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "chevron_rotation"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Synopsis",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = spring(
                        stiffness = Spring.StiffnessMedium,
                        dampingRatio = Spring.DampingRatioNoBouncy
                    )
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onToggleExpand
                )
        ) {
            Text(
                text = description.ifBlank { "No description available for this media title." },
                color = Color(0xFFC0C7D5),
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                maxLines = if (expanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onToggleExpand
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = DetailIcons.ChevronDown,
                contentDescription = "Expand synopsis",
                tint = Color(0xFF8E95A5),
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = chevronRotation }
            )
        }
    }
}

@Composable
internal fun MediaSpecsCard(
    title: TitleCard,
    silverShimmerBrush: Brush
) {
    val detailShimmer = rememberDetailSilverShimmer("detail-media-specs-shimmer")
    val raw = title.rawMedia
    val formatText = remember(title, raw) {
        raw?.format?.replace('_', ' ')?.takeIf { it.isNotBlank() }
            ?: if (title.kind == MediaKind.Anime) "TV" else "Manga"
    }
    val statusText = remember(raw) {
        when (raw?.status) {
            com.crimson.touch.core.model.MediaStatus.FINISHED -> "Completed"
            com.crimson.touch.core.model.MediaStatus.RELEASING -> "Releasing"
            com.crimson.touch.core.model.MediaStatus.NOT_YET_RELEASED -> "Upcoming"
            com.crimson.touch.core.model.MediaStatus.CANCELLED -> "Cancelled"
            com.crimson.touch.core.model.MediaStatus.HIATUS -> "Hiatus"
            null -> "Completed"
        }
    }
    val seasonText = remember(raw) {
        val s = raw?.season?.lowercase()?.replaceFirstChar { it.uppercase() }
        val y = raw?.seasonYear?.toString()
        listOfNotNull(s, y).joinToString(" ").ifBlank { "Winter 2024" }
    }
    val countText = remember(title, raw) {
        val c = title.count ?: raw?.episodes ?: raw?.chapters
        c?.toString() ?: "12"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black)
            .border(1.dp, detailShimmer, RoundedCornerShape(16.dp))
            .padding(vertical = 14.dp, horizontal = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SpecColumn(
                label = "Format",
                icon = DetailIcons.Tv,
                value = formatText,
                modifier = Modifier.weight(0.9f)
            )
            SpecColumn(
                label = "Status",
                icon = DetailIcons.CheckCircle,
                value = statusText,
                modifier = Modifier.weight(1.15f)
            )
            SpecColumn(
                label = "Season",
                icon = DetailIcons.Calendar,
                value = seasonText,
                modifier = Modifier.weight(1.15f)
            )
            SpecColumn(
                label = if (title.kind == MediaKind.Anime) "Episodes" else "Chapters",
                icon = DetailIcons.Layers,
                value = countText,
                modifier = Modifier.weight(0.8f)
            )
        }
    }
}

@Composable
private fun SpecColumn(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            color = Color(0xFF707785),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFFC0C6D0),
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = value,
                color = Color.White,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun NextEpisodeBannerCard(
    title: TitleCard,
    nextEpNum: Int,
    hasUserStarted: Boolean,
    airingAtEpoch: Long?,
    silverShimmerBrush: Brush,
    onWatch: () -> Unit,
    onRead: () -> Unit
) {
    val detailShimmer = rememberDetailSilverShimmer("detail-next-episode-shimmer")
    val isAnime = title.kind == MediaKind.Anime
    val subheadText = if (!hasUserStarted) {
        if (isAnime) "Start Watching" else "Start Reading"
    } else if (isAnime) "Next Episode" else "Next Chapter"
    val mainTitleText = if (!hasUserStarted) {
        if (isAnime) "Watch Ep 1 Now" else "Read Ch 1 Now"
    } else if (isAnime) "Episode $nextEpNum" else "Chapter $nextEpNum"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(82.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, Line, RoundedCornerShape(18.dp))
            .clickable(onClick = if (isAnime) onWatch else onRead)
    ) {
        AsyncImage(
            model = title.bannerUrl ?: title.coverUrl,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            colorFilter = ColorFilter.tint(Color.Black.copy(alpha = 0.48f), BlendMode.Multiply)
        )

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 14.dp, end = 56.dp)
        ) {
            Text(subheadText, color = Color(0xFF8E95A2), fontSize = 9.5.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(2.dp))
            Text(
                text = mainTitleText.replace("Watch Ep ", "Watch ").replace("Read Ch ", "Read ").replace(" Now", ""),
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(1.dp))
            NextEpisodeCountdownLabel(
                airingAtEpoch = airingAtEpoch,
                hasUserStarted = hasUserStarted,
                isAnime = isAnime,
                nextEpNum = nextEpNum
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp)
                .size(34.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.18f))
                .border(1.dp, detailShimmer, CircleShape)
                .clickable(onClick = if (isAnime) onWatch else onRead),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = DetailIcons.Play,
                contentDescription = "Play",
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun NextEpisodeCountdownLabel(
    airingAtEpoch: Long?,
    hasUserStarted: Boolean,
    isAnime: Boolean,
    nextEpNum: Int
) {
    val scheduledAt = airingAtEpoch
    if (scheduledAt == null) {
        val unit = if (isAnime) "Episode" else "Chapter"
        Text(
            if (hasUserStarted) "$unit $nextEpNum Available" else "$unit 1 Available",
            color = Color(0xFFBAC2D0),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Medium
        )
        return
    }

    var nowEpoch by remember(scheduledAt) { mutableLongStateOf(Clock.System.now().epochSeconds) }
    LaunchedEffect(scheduledAt) {
        while (true) {
            val currentTime = Clock.System.now().epochSeconds
            nowEpoch = currentTime
            if (currentTime >= scheduledAt) break
            delay(1_000)
        }
    }

    val remaining = (scheduledAt - nowEpoch).coerceAtLeast(0L)
    if (remaining == 0L) {
        val unit = if (isAnime) "Episode" else "Chapter"
        Text(
            if (hasUserStarted) "$unit $nextEpNum Available" else "$unit 1 Available",
            color = Color(0xFFBAC2D0),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Medium
        )
        return
    }

    val days = remaining / 86_400
    val hours = (remaining % 86_400) / 3_600
    val minutes = (remaining % 3_600) / 60
    val seconds = remaining % 60
    val timeText = if (days > 0) {
        "${days}d ${hours.toString().padStart(2, '0')}:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    } else {
        "${hours.toString().padStart(2, '0')}:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    }
    Text(
        text = if (hasUserStarted) "Airs in $timeText" else "Next Airs in $timeText",
        color = Color(0xFFBAC2D0),
        fontSize = 9.5.sp,
        fontWeight = FontWeight.Medium
    )
}

@Composable
private fun MediaContinuationSections(
    title: TitleCard,
    anilistId: Long,
    kind: MediaKind,
    registry: ExtensionRegistry?,
    providerMappings: ProviderMediaMappingStore?,
    silverShimmerBrush: Brush,
    onOpenList: () -> Unit,
    onOpenRelatedMedia: (Long) -> Unit
) {
    val context = LocalContext.current
    val api = remember(anilistId) { AniListApi() }
    var extras by remember(anilistId) { mutableStateOf<AniListMediaExtras?>(null) }
    var relations by remember(anilistId) { mutableStateOf<List<AniListRelatedMedia>>(emptyList()) }
    var recommendations by remember(anilistId) { mutableStateOf<List<AniListRecommendation>>(emptyList()) }
    var isLoading by remember(anilistId) { mutableStateOf(anilistId > 0L) }
    var retry by remember(anilistId) { mutableIntStateOf(0) }

    LaunchedEffect(anilistId, retry) {
        if (anilistId <= 0L) {
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        kotlinx.coroutines.coroutineScope {
            val extrasTask = async { api.getMediaExtrasResult(anilistId) }
            val relationsTask = async { api.getRelatedMediaResult(anilistId) }
            val recommendationsTask = async { api.getRecommendationsResult(anilistId) }
            when (val result = extrasTask.await()) {
                is AniListResult.Success -> extras = result.value
                is AniListResult.Failure -> Unit
            }
            when (val result = relationsTask.await()) {
                is AniListResult.Success -> relations = result.value
                is AniListResult.Failure -> Unit
            }
            when (val result = recommendationsTask.await()) {
                is AniListResult.Success -> recommendations = result.value
                is AniListResult.Failure -> Unit
            }
        }
        isLoading = false
    }

    val seasonRelations = remember(relations) {
        relations.filter { related ->
            related.relationType?.let { it.isNotBlank() && it.uppercase() != "CHARACTER" } == true
        }
    }
    val media = title.rawMedia
    val trailerId = extras?.trailerId?.takeIf { extras?.trailerSite.equals("youtube", ignoreCase = true) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        if (trailerId != null) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DetailSectionTitle("Trailer & Previews")
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, Line, RoundedCornerShape(14.dp))
                        .clickable {
                            val url = "https://www.youtube.com/watch?v=$trailerId"
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                        }
                ) {
                    AsyncImage(
                        model = "https://i.ytimg.com/vi/$trailerId/hqdefault.jpg",
                        contentDescription = "Official trailer for ${title.title}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        colorFilter = ColorFilter.tint(Color.Black.copy(alpha = 0.18f), BlendMode.Multiply)
                    )
                    Box(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(58.dp)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.86f))))
                    )
                    Box(
                        modifier = Modifier.align(Alignment.Center).size(42.dp).clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.48f)).border(1.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(DetailIcons.Play, contentDescription = "Play official trailer", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                        Text("Official Trailer", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("Watch on YouTube", color = Color(0xFFD0D4DC), fontSize = 10.sp)
                    }
                }
            }
        }

        if (seasonRelations.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailSectionTitle("Relations & Seasons", Modifier.padding(horizontal = 16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    seasonRelations.forEach { related ->
                        RelatedMediaCard(
                            title = related.title,
                            detail = related.relationType.orEmpty().replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() },
                            imageUrl = related.coverImageUrl,
                            onClick = { onOpenRelatedMedia(related.anilistId) }
                        )
                    }
                }
            }
        }

        ExtensionContentPreview(title, kind, registry, providerMappings, anilistId, onOpenList)

        if (anilistId > 0L) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailSectionTitle("Main Characters", Modifier.padding(horizontal = 16.dp))
                CharactersSection(anilistId, kind, silverShimmerBrush, previewOnly = true)
            }
        }

        if (recommendations.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailSectionTitle("You May Also Like", Modifier.padding(horizontal = 16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    recommendations.forEach { recommendation ->
                        RelatedMediaCard(
                            title = recommendation.title,
                            detail = recommendation.format?.replace('_', ' ').orEmpty(),
                            imageUrl = recommendation.coverImageUrl,
                            score = recommendation.score,
                            onClick = { onOpenRelatedMedia(recommendation.anilistId) }
                        )
                    }
                }
            }
        }

        val studios = media?.studios.orEmpty().filter(String::isNotBlank)
        val staff = extras?.staff.orEmpty()
        if (studios.isNotEmpty() || staff.isNotEmpty() || isLoading) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailSectionTitle("Studio & Staff", Modifier.padding(horizontal = 16.dp))
                if (studios.isNotEmpty() || staff.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        studios.forEach { studio -> StudioCard(studio) }
                        staff.forEach { person -> StaffCard(person) }
                    }
                }
            }
        }

        AdditionalInformationSection(title, extras)

        if (isLoading) {
            Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(16.dp), color = SilverBright, strokeWidth = 2.dp)
            }
        } else if (anilistId > 0 && relations.isEmpty() && recommendations.isEmpty() && extras == null) {
            Text(
                "Some AniList details could not be loaded. Tap to retry.",
                modifier = Modifier.fillMaxWidth().clickable { retry++ }.padding(horizontal = 16.dp, vertical = 6.dp),
                color = Muted,
                fontSize = 10.5.sp
            )
        }
    }
}

@Composable
private fun ExtensionContentPreview(
    title: TitleCard,
    kind: MediaKind,
    registry: ExtensionRegistry?,
    providerMappings: ProviderMediaMappingStore?,
    anilistId: Long,
    onOpenList: () -> Unit
) {
    val isAnime = kind == MediaKind.Anime
    val media = remember(title) { title.toMedia() }
    val registryRevision by (registry?.revision?.collectAsState() ?: remember { mutableIntStateOf(0) })
    var items by remember(title, registryRevision) { mutableStateOf<List<Any>>(emptyList()) }
    var providerName by remember(title, registryRevision) { mutableStateOf<String?>(null) }
    var isLoading by remember(title, registryRevision) { mutableStateOf(false) }
    var retry by remember(title, registryRevision) { mutableIntStateOf(0) }

    LaunchedEffect(title, registry, registryRevision, retry) {
        items = emptyList()
        isLoading = true
        try {
            val providers = registry?.enabledExtensions().orEmpty().filter { extension ->
                val capabilities = registry?.capabilities(extension.id).orEmpty()
                if (isAnime) ExtensionCapability.EPISODES in capabilities else ExtensionCapability.CHAPTERS in capabilities
            }
            val preferred = if (anilistId > 0L) providerMappings?.getPreferredProvider(anilistId) else null
            val provider = providers.firstOrNull { it.id == preferred }
                ?: providers.firstOrNull { it.id == title.sourceId }
                ?: providers.firstOrNull()
                ?: return@LaunchedEffect
            providerName = provider.name

            val boundMedia = if (title.sourceId == provider.id && media.id.isNotBlank()) {
                media
            } else {
                val mappedId = if (anilistId > 0L) providerMappings?.get(provider.id, anilistId) else null
                if (mappedId != null) {
                    Media(id = mappedId, title = MediaTitle(userPreferred = title.title))
                } else {
                    val matches = linkedMapOf<String, Media>()
                    val queries = providerSearchQueries(media)
                    for (query in queries) {
                        val result = if (isAnime) registry?.searchAnime(provider.id, query) else registry?.searchManga(provider.id, query)
                        if (result is ProviderResult.Success) result.value.forEach { matches[it.id] = it }
                        val automatic = (decideProviderMatch(media, matches.values.toList()) as? ProviderMatchDecision.Automatic)
                            ?.match?.takeIf { it.score >= 0.90f }
                        if (automatic != null) {
                            break
                        }
                    }
                    (decideProviderMatch(media, matches.values.toList()) as? ProviderMatchDecision.Automatic)
                        ?.match?.takeIf { it.score >= 0.90f }?.media ?: return@LaunchedEffect
                }
            }

            if (isAnime) {
                when (val result = registry?.getEpisodes(provider.id, boundMedia.id)) {
                    is ProviderResult.Success -> items = result.value.sortedBy { it.number }.take(3)
                    else -> Unit
                }
            } else {
                when (val result = registry?.getChapters(provider.id, boundMedia.id)) {
                    is ProviderResult.Success -> items = result.value.sortedBy { it.number }.take(3)
                    else -> Unit
                }
            }
        } finally {
            isLoading = false
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            DetailSectionTitle(if (isAnime) "Episodes" else "Chapters")
            Text("View all  ›", Modifier.clickable(onClick = onOpenList).padding(4.dp), color = SilverBright, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
        }
        when {
            isLoading -> Text("Loading from ${providerName ?: "your extension"}…", color = Muted, fontSize = 10.5.sp)
            items.isNotEmpty() -> {
                Text("From ${providerName ?: "extension"}", color = Muted, fontSize = 9.5.sp)
                items.forEach { item ->
                    val number: Float
                    val itemTitle: String
                    val subtitle: String
                    val image: String?
                    when (item) {
                        is Episode -> {
                            number = item.number
                            itemTitle = item.title?.takeIf(String::isNotBlank) ?: "Episode ${item.number.toInt()}"
                            subtitle = episodeMetadata(item)
                            image = item.thumbnail
                        }
                        is Chapter -> {
                            number = item.number
                            itemTitle = item.title?.takeIf(String::isNotBlank) ?: "Chapter ${item.number.toInt()}"
                            subtitle = listOfNotNull(item.scanlationGroup, item.releaseDate, item.pagesCount?.let { "$it pages" }).joinToString(" · ")
                            image = null
                        }
                        else -> return@forEach
                    }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Surface).border(1.dp, Line, RoundedCornerShape(10.dp)).clickable(onClick = onOpenList).padding(7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(Modifier.size(92.dp, 54.dp).clip(RoundedCornerShape(7.dp)).background(SurfaceRaised), contentAlignment = Alignment.Center) {
                            if (image != null) AsyncImage(image, itemTitle, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            else Icon(if (isAnime) DetailIcons.Play else DetailIcons.Bookmark, contentDescription = null, tint = SilverBright, modifier = Modifier.size(18.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(if (isAnime) "Episode ${number.toInt()}" else "Chapter ${number.toInt()}", color = SilverBright, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                            Text(itemTitle, color = White, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (subtitle.isNotBlank()) Text(subtitle, color = Muted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(DetailIcons.ArrowRight, contentDescription = "Open ${if (isAnime) "episodes" else "chapters"}", tint = Muted, modifier = Modifier.size(15.dp))
                    }
                }
            }
            providerName == null -> Text("Install an ${if (isAnime) "episode" else "chapter"} extension to load the real list.", color = Muted, fontSize = 10.5.sp)
            else -> Text("No preview is available from $providerName. Tap to retry or view all.", Modifier.clickable { retry++ }, color = Muted, fontSize = 10.5.sp)
        }
    }
}

@Composable
private fun DetailSectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, color = White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun RelatedMediaCard(
    title: String,
    detail: String,
    imageUrl: String?,
    score: Float? = null,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier.width(112.dp).clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(Modifier.fillMaxWidth().height(142.dp).clip(RoundedCornerShape(11.dp)).border(1.dp, Line, RoundedCornerShape(11.dp))) {
            if (!imageUrl.isNullOrBlank()) AsyncImage(imageUrl, title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            if (score != null) Text("★ ${String.format(Locale.getDefault(), "%.1f", score)}", Modifier.align(Alignment.BottomEnd).padding(5.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.75f)).padding(horizontal = 6.dp, vertical = 3.dp), color = Color(0xFFFFC107), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        Text(title, color = White, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(detail, color = Muted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StaffCard(staff: AniListStaffMember) {
    Row(
        Modifier.width(190.dp).clip(RoundedCornerShape(11.dp)).background(Surface).border(1.dp, Line, RoundedCornerShape(11.dp)).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(SurfaceRaised)) {
            staff.imageUrl?.let { AsyncImage(it, staff.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(staff.name, color = White, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(staff.role.ifBlank { "Staff" }, color = Muted, fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun StudioCard(studio: String) {
    Row(
        Modifier.width(176.dp).clip(RoundedCornerShape(11.dp)).background(Surface).border(1.dp, Line, RoundedCornerShape(11.dp)).padding(9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(9.dp)).background(SurfaceRaised), contentAlignment = Alignment.Center) {
            Text(studio.split(Regex("\\s+")).mapNotNull { it.firstOrNull()?.toString() }.take(2).joinToString(""), color = SilverBright, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(studio, color = White, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("Studio", color = Muted, fontSize = 9.sp)
        }
    }
}

@Composable
private fun AdditionalInformationSection(title: TitleCard, extras: AniListMediaExtras?) {
    val raw = title.rawMedia
    val releaseDate = listOfNotNull(extras?.startMonth?.let { month -> listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec").getOrNull(month - 1) }, extras?.startDay?.toString(), extras?.startYear?.toString()).joinToString(" ")
    val score = (raw?.averageScore ?: raw?.meanScore)?.let { String.format(Locale.getDefault(), "%.1f/10", it / 10f) }
    val entries = listOfNotNull(
        releaseDate.takeIf(String::isNotBlank)?.let { "Release Date" to it },
        raw?.sourceMaterial?.replace('_', ' ')?.takeIf(String::isNotBlank)?.let { "Source" to it },
        score?.let { "Rating" to it },
        extras?.countryOfOrigin?.takeIf(String::isNotBlank)?.let { "Origin" to it },
        raw?.format?.replace('_', ' ')?.takeIf(String::isNotBlank)?.let { "Format" to it },
        raw?.status?.name?.replace('_', ' ')?.lowercase()?.replaceFirstChar { it.uppercase() }?.let { "Status" to it }
    )
    val tags = raw?.tags.orEmpty().filterNot { it.isAdult || it.isMediaSpoiler || it.isGeneralSpoiler }.sortedByDescending { it.rank ?: 0 }.take(8).map { it.name }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(14.dp)).background(Color.Black).border(1.dp, Line, RoundedCornerShape(14.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        DetailSectionTitle("Additional Information")
        entries.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { (label, value) ->
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(label, color = Muted, fontSize = 9.5.sp)
                        Text(value, color = White, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (tags.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tags.forEach { Text(it, Modifier.clip(CircleShape).background(Surface).padding(horizontal = 9.dp, vertical = 5.dp), color = Color(0xFFCCD2DE), fontSize = 9.sp) }
            }
        }
    }
}

@Composable
internal fun CharactersSection(
    anilistId: Long,
    kind: MediaKind,
    silverShimmerBrush: Brush,
    previewOnly: Boolean = false
) {
    if (anilistId <= 0L) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("No character information available.", color = Muted, fontSize = 12.sp)
        }
        return
    }

    var isLoading by remember(anilistId, kind) { mutableStateOf(true) }
    var characterList by remember(anilistId, kind) { mutableStateOf<List<AniListCharacter>?>(null) }
    var errorMessage by remember(anilistId, kind) { mutableStateOf<String?>(null) }
    var retryCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(anilistId, kind, retryCount) {
        isLoading = true
        errorMessage = null
        val includeVoiceActors = (kind == MediaKind.Anime)
        when (val res = AniListApi().getCharactersResult(anilistId, includeVoiceActors)) {
            is AniListResult.Success -> {
                characterList = res.value
            }
            is AniListResult.Failure -> {
                errorMessage = res.error.toDisplayMessage()
            }
        }
        isLoading = false
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = SilverBright,
                        strokeWidth = 2.dp
                    )
                    Text("Loading characters…", color = Muted, fontSize = 12.sp)
                }
            }
        } else if (errorMessage != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E1414), RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFF3E2020), RoundedCornerShape(12.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(errorMessage!!, color = Color(0xFFFF6B6B), fontSize = 12.sp)
                OutlinedButton(
                    onClick = { retryCount++ },
                    shape = CircleShape
                ) {
                    Text("Retry", color = White, fontSize = 11.sp)
                }
            }
        } else if (characterList.isNullOrEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("No character information available.", color = Muted, fontSize = 12.sp)
            }
        } else {
            val characters = characterList!!
            if (previewOnly) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    characters.take(6).forEach { character ->
                        CharacterPosterCard(character)
                    }
                }
            } else {
                characters.chunked(2).forEach { rowPair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowPair.forEach { character ->
                            CharacterCard(
                                character = character,
                                showVoiceActor = (kind == MediaKind.Anime),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowPair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CharacterPosterCard(character: AniListCharacter) {
    Box(
        Modifier.width(126.dp).height(168.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, Line, RoundedCornerShape(12.dp))
    ) {
        character.imageUrl?.let { AsyncImage(it, character.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(62.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))))
        )
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(character.name, color = White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(character.role.toCharacterRoleLabel(), color = Color(0xFFD0D4DC), fontSize = 8.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun String.toCharacterRoleLabel(): String = when (uppercase()) {
    "MAIN" -> "Main Character"
    "SUPPORTING" -> "Supporting Character"
    "BACKGROUND" -> "Background Character"
    else -> replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
}

@Composable
private fun CharacterCard(
    character: AniListCharacter,
    showVoiceActor: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, Line, RoundedCornerShape(12.dp))
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(50.dp, 68.dp)
                .clip(RoundedCornerShape(8.dp))
        ) {
            if (character.imageUrl != null) {
                AsyncImage(
                    model = character.imageUrl,
                    contentDescription = character.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = character.name,
                color = White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = character.role.toCharacterRoleLabel(),
                color = SilverBright,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
            if (showVoiceActor && !character.voiceActorName.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (character.voiceActorImageUrl != null) {
                        AsyncImage(
                            model = character.voiceActorImageUrl,
                            contentDescription = character.voiceActorName,
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Text(
                        text = character.voiceActorName!!,
                        color = Muted,
                        fontSize = 9.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
