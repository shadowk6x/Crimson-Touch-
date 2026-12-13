package com.crimson.touch.ui.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.crimson.touch.core.model.AniListMediaStatistics
import com.crimson.touch.core.model.MediaType
import com.crimson.touch.core.model.UserActivityHistoryPoint
import com.crimson.touch.core.model.UserStats
import com.crimson.touch.core.repository.LibraryEntry
import com.crimson.touch.ui.model.MediaKind
import com.crimson.touch.ui.model.TitleCard
import com.crimson.touch.ui.model.toTitleCard
import com.crimson.touch.ui.settings.InfoPanel
import com.crimson.touch.ui.theme.Ink
import com.crimson.touch.ui.theme.Line
import com.crimson.touch.ui.theme.Muted
import com.crimson.touch.ui.theme.Silver
import com.crimson.touch.ui.theme.SilverBright
import com.crimson.touch.ui.theme.Surface
import com.crimson.touch.ui.theme.SurfaceRaised
import com.crimson.touch.ui.theme.White
import com.crimson.touch.ui.theme.rememberSubtleSilverShimmer
import com.crimson.touch.core.ui.theme.rememberReducedMotionFloat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

private enum class ActivityRange(val label: String, val months: Int?) {
    YEAR("1Y", 12),
    TWO_YEARS("2Y", 24),
    ALL("All", null)
}

private data class StatsMetric(val value: String, val label: String, val icon: ImageVector)
private data class ActivityBucket(val value: Float, val label: String)

@Composable
internal fun ProfileStatsDashboard(
    stats: UserStats?,
    userName: String?,
    loading: Boolean,
    error: String?,
    offlineMode: Boolean,
    libraryEntries: List<LibraryEntry>,
    showAdultContent: Boolean,
    onSelect: (TitleCard) -> Unit,
    onOpenLibrary: (MediaType) -> Unit = {}
) {
    var selectedType by remember { mutableStateOf(MediaType.ANIME) }
    var activityRange by remember { mutableStateOf(ActivityRange.YEAR) }
    val shimmer = rememberSubtleSilverShimmer()
    val animeSelected = selectedType == MediaType.ANIME
    val selectedStats = if (animeSelected) stats?.anime else stats?.manga
    val title = if (animeSelected) "Anime Statistics" else "Manga Statistics"
    val selectedEntries = remember(libraryEntries, animeSelected, showAdultContent) {
        libraryEntries.filter { entry ->
            val matchingType = if (animeSelected) entry.media.type == MediaType.ANIME
            else entry.media.type == MediaType.MANGA || entry.media.type == MediaType.NOVEL
            matchingType && entry.media.anilistId != null && (showAdultContent || !entry.media.isAdult)
        }
    }
    val topRated = remember(selectedEntries) {
        selectedEntries
            .filter { (it.score ?: 0f) > 0f }
            .sortedByDescending { it.score }
            .take(3)
    }
    val genres = remember(selectedStats, animeSelected) {
        selectedStats?.genres.orEmpty().sortedByDescending {
            if (animeSelected) it.minutesWatched else it.chaptersRead
        }.take(3)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        StatsModeSwitch(selectedType, shimmer) { selectedType = it }
        Row(
            Modifier.padding(horizontal = 20.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Text(
                    userName?.let { "ANILIST ACCOUNT · @$it" } ?: "ANILIST ACCOUNT",
                    color = Muted,
                    fontSize = 9.sp,
                    letterSpacing = 1.sp
                )
            }
            Icon(Icons.Rounded.BarChart, contentDescription = null, tint = SilverBright, modifier = Modifier.size(20.dp))
        }

        val mediaStats = selectedStats
        if (stats == null || mediaStats == null) {
            InfoPanel(
                when {
                    loading -> "Loading your AniList statistics…"
                    offlineMode -> "Go online to load your AniList statistics."
                    error != null -> "Statistics could not be loaded: $error"
                    userName == null -> "Connect AniList to see your anime and manga statistics."
                    else -> "AniList has no statistics for this section yet."
                }
            )
        } else {
            StatsMetricsPanel(mediaStats, animeSelected, shimmer) {
                onOpenLibrary(if (animeSelected) MediaType.ANIME else MediaType.MANGA)
            }
            ActivityHistoryPanel(stats.activityHistory, activityRange, shimmer) { activityRange = it }
            Row(
                Modifier.padding(horizontal = 18.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                ScoreDistributionPanel(mediaStats, shimmer, Modifier.weight(1f))
                LibraryStatusPanel(mediaStats, animeSelected, shimmer, Modifier.weight(1f))
            }
            TopRatedPanel(topRated, animeSelected, shimmer, onSelect)
            Row(
                Modifier.padding(horizontal = 18.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatsMiniPanel(
                    title = "Longest Streak",
                    value = "${longestActivityStreak(stats.activityHistory)} days",
                    subtitle = "AniList activity",
                    icon = Icons.Rounded.LocalFireDepartment,
                    shimmer = shimmer,
                    modifier = Modifier.weight(1f)
                )
                StatsMiniPanel(
                    title = if (animeSelected) "Most Watched Genre" else "Most Read Genre",
                    value = genres.firstOrNull()?.genre ?: "—",
                    subtitle = if (genres.isEmpty()) "No genre stats yet" else "Top of your list",
                    icon = Icons.Rounded.Category,
                    shimmer = shimmer,
                    modifier = Modifier.weight(1f)
                )
            }
            if (genres.size > 1) {
                StatsPanel("Genre Breakdown", Icons.Rounded.Category, shimmer) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        genres.forEach { genre ->
                            val amount = if (animeSelected) genre.minutesWatched else genre.chaptersRead
                            val largest = genres.maxOfOrNull {
                                if (animeSelected) it.minutesWatched else it.chaptersRead
                            }?.coerceAtLeast(1) ?: 1
                            GenreStatRow(genre.genre, amount, (amount.toFloat() / largest).coerceIn(0f, 1f), shimmer)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsModeSwitch(
    selected: MediaType,
    shimmer: Brush,
    onSelect: (MediaType) -> Unit
) {
    Row(
        Modifier
            .padding(horizontal = 18.dp)
            .fillMaxWidth()
            .clip(CircleShape)
            .background(Surface)
            .border(1.dp, shimmer, CircleShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        listOf(MediaType.ANIME to ("ANIME" to Icons.Rounded.Movie), MediaType.MANGA to ("MANGA" to Icons.AutoMirrored.Rounded.MenuBook)).forEach { (type, option) ->
            val (label, icon) = option
            val active = selected == type
            val selectedBackground by animateColorAsState(
                targetValue = if (active) Color.White.copy(alpha = 0.10f) else Color.Transparent,
                animationSpec = tween(280),
                label = "profile-stats-toggle-$label"
            )
            Box(
                Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(selectedBackground)
                    .then(if (active) Modifier.border(1.dp, shimmer, CircleShape) else Modifier)
                    .clickable { onSelect(type) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(icon, contentDescription = null, tint = if (active) White else Muted, modifier = Modifier.size(16.dp))
                    Text(label, color = if (active) White else Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                }
            }
        }
    }
}

@Composable
private fun StatsMetricsPanel(
    stats: AniListMediaStatistics,
    anime: Boolean,
    shimmer: Brush,
    onOpenEntries: () -> Unit
) {
    val metrics = if (anime) {
        listOf(
            StatsMetric(formatCount(stats.count), "ANIME ENTRIES", Icons.Rounded.Movie),
            StatsMetric(formatCount(stats.episodesWatched), "EPISODES", Icons.Rounded.PlayArrow),
            StatsMetric(stats.minutesWatched?.let { String.format(Locale.getDefault(), "%.1f", it / 1440f) } ?: "—", "DAYS WATCHED", Icons.Rounded.Schedule),
            StatsMetric(formatMeanScore(stats.meanScore), "MEAN SCORE", Icons.Rounded.Star)
        )
    } else {
        listOf(
            StatsMetric(formatCount(stats.count), "MANGA ENTRIES", Icons.AutoMirrored.Rounded.MenuBook),
            StatsMetric(formatCount(stats.chaptersRead), "CHAPTERS", Icons.Rounded.FormatListNumbered),
            StatsMetric(formatCount(stats.volumesRead), "VOLUMES", Icons.AutoMirrored.Rounded.LibraryBooks),
            StatsMetric(formatMeanScore(stats.meanScore), "MEAN SCORE", Icons.Rounded.Star)
        )
    }
    StatsPanel(if (anime) "Your Anime Stats" else "Your Manga Stats", Icons.Rounded.BarChart, shimmer) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            metrics.forEachIndexed { index, metric ->
                if (index > 0) Spacer(Modifier.width(1.dp).height(52.dp).background(Line))
                Column(
                    Modifier.weight(1f)
                        .then(if (index == 0) Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onOpenEntries) else Modifier)
                        .padding(horizontal = 3.dp, vertical = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(metric.icon, contentDescription = null, tint = SilverBright, modifier = Modifier.size(18.dp))
                    Text(metric.value, color = White, fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1)
                    Text(metric.label, color = Muted, fontSize = 8.5.sp, letterSpacing = 0.25.sp, textAlign = TextAlign.Center, maxLines = 2)
                }
            }
        }
    }
}

@Composable
private fun ActivityHistoryPanel(
    history: List<UserActivityHistoryPoint>,
    range: ActivityRange,
    shimmer: Brush,
    onRangeChange: (ActivityRange) -> Unit
) {
    val buckets = activityBuckets(history, range)
    StatsPanel("AniList Activity", Icons.Rounded.Timeline, shimmer) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Monthly activity over time", color = Muted, fontSize = 10.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                ActivityRange.entries.forEach { option ->
                    val active = option == range
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .then(if (active) Modifier.background(Color.White.copy(alpha = 0.09f)).border(1.dp, shimmer, CircleShape) else Modifier)
                            .clickable { onRangeChange(option) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(option.label, color = if (active) White else Muted, fontSize = 9.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (buckets.isEmpty()) {
            Text("No AniList activity history is available yet.", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(vertical = 24.dp))
        } else {
            ActivityLineChart(buckets, shimmer)
        }
    }
}

@Composable
private fun ActivityLineChart(points: List<ActivityBucket>, shimmer: Brush) {
    val maximum = points.maxOfOrNull { it.value }?.coerceAtLeast(1f) ?: 1f
    var selectedPointIndex by remember(points) { mutableStateOf<Int?>(null) }
    val selectedPoint = selectedPointIndex?.let(points::getOrNull)
    val pulse = rememberReducedMotionFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        durationMillis = 1600,
        easing = LinearEasing,
        repeatMode = RepeatMode.Reverse,
        label = "stats-chart-pulse-value",
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(
            Modifier.height(142.dp).padding(vertical = 4.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End
        ) {
            Text(formatCount(maximum.toInt()), color = Muted, fontSize = 8.sp)
            Text(formatCount((maximum / 2f).toInt()), color = Muted, fontSize = 8.sp)
            Text("0", color = Muted, fontSize = 8.sp)
        }
        Column(Modifier.weight(1f)) {
            Text(
                selectedPoint?.let { "${it.label}  ·  ${formatCount(it.value.roundToInt())} activities" }
                    ?: "Tap the chart to inspect a month",
                color = if (selectedPoint == null) Muted else SilverBright,
                fontSize = 9.sp,
                fontWeight = if (selectedPoint == null) FontWeight.Normal else FontWeight.SemiBold
            )
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .pointerInput(points) {
                        detectTapGestures { tap ->
                            if (points.size == 1) {
                                selectedPointIndex = 0
                            } else if (points.isNotEmpty()) {
                                selectedPointIndex = (
                                    tap.x / size.width.coerceAtLeast(1).toFloat() * points.lastIndex
                                ).roundToInt().coerceIn(points.indices)
                            }
                        }
                    }
            ) {
                val topPad = 8.dp.toPx()
                val bottomPad = 8.dp.toPx()
                val chartHeight = size.height - topPad - bottomPad
                val coords = points.mapIndexed { index, point ->
                    val x = if (points.size == 1) size.width / 2f else size.width * index / (points.size - 1)
                    val y = size.height - bottomPad - (point.value / maximum).coerceIn(0f, 1f) * chartHeight
                    Offset(x, y)
                }
                val linePath = Path().apply {
                    coords.firstOrNull()?.let { moveTo(it.x, it.y) }
                    coords.drop(1).forEach { lineTo(it.x, it.y) }
                }
                val fillPath = Path().apply {
                    addPath(linePath)
                    coords.lastOrNull()?.let { lineTo(it.x, size.height) }
                    coords.firstOrNull()?.let { lineTo(it.x, size.height); close() }
                }
                drawPath(
                    fillPath,
                    Brush.verticalGradient(listOf(Silver.copy(alpha = 0.22f), Color.Transparent), startY = topPad, endY = size.height)
                )
                (0..3).forEach { line ->
                    val y = topPad + chartHeight * line / 3f
                    drawLine(Color.White.copy(alpha = 0.075f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                }
                drawPath(linePath, shimmer, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                coords.forEachIndexed { index, point ->
                    val isLatest = index == coords.lastIndex
                    if (isLatest) drawCircle(SilverBright.copy(alpha = 0.18f * pulse), radius = (5f + 3f * pulse).dp.toPx(), center = point)
                    drawCircle(if (isLatest) White else SilverBright, radius = if (isLatest) 3.dp.toPx() else 2.2.dp.toPx(), center = point)
                }
                selectedPointIndex?.let(coords::getOrNull)?.let { point ->
                    drawLine(
                        SilverBright.copy(alpha = 0.42f),
                        Offset(point.x, topPad),
                        Offset(point.x, size.height - bottomPad),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawCircle(Color.Black, radius = 6.dp.toPx(), center = point)
                    drawCircle(SilverBright, radius = 4.dp.toPx(), center = point)
                }
            }
            val labelIndices = if (points.size <= 6) points.indices.toList() else (0..5).map { (it * (points.lastIndex) / 5f).toInt() }.distinct()
            Row(Modifier.fillMaxWidth().padding(top = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                labelIndices.forEach { index ->
                    Text(points[index].label, color = Muted, fontSize = 8.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ScoreDistributionPanel(stats: AniListMediaStatistics, shimmer: Brush, modifier: Modifier) {
    val buckets = stats.scores
        .groupBy { scoreBucket(it.score) }
        .mapValues { (_, values) -> values.sumOf { it.count } }
        .filterValues { it > 0 }
        .toSortedMap(compareByDescending { it })
    val total = buckets.values.sum().coerceAtLeast(1)
    val ringColors = listOf(Color(0xFFE9EDF2), Color(0xFFC8CED7), Color(0xFFA5ADB9), Color(0xFF7E8997), Color(0xFF596575), Color(0xFF788DA8), Color(0xFFA3B1C5), Color(0xFFD6DCE5), Color(0xFF8F9BAA), Color(0xFFB3BDCB))
    StatsPanel("Score Distribution", Icons.Rounded.PieChart, shimmer, modifier, horizontalInset = 0.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(80.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val inset = 8.dp.toPx()
                    val diameter = size.minDimension - inset * 2
                    var start = -90f
                    buckets.entries.forEachIndexed { index, (score, count) ->
                        val sweep = count.toFloat() / total * 360f
                        drawArc(
                            color = ringColors[(10 - score).coerceIn(0, ringColors.lastIndex)],
                            startAngle = start,
                            sweepAngle = (sweep - 1.5f).coerceAtLeast(0.5f),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = Size(diameter, diameter),
                            style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Butt)
                        )
                        start += sweep
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(formatMeanScore(stats.meanScore), color = White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("MEAN", color = Muted, fontSize = 7.sp, letterSpacing = 0.6.sp)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (buckets.isEmpty()) {
                    Text("No scores yet", color = Muted, fontSize = 9.sp)
                } else {
                    buckets.entries.take(5).forEachIndexed { index, (score, count) ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(Modifier.size(5.dp).clip(CircleShape).background(ringColors[(10 - score).coerceIn(0, ringColors.lastIndex)]))
                            Text(score.toString(), color = White, fontSize = 8.sp)
                            Spacer(Modifier.weight(1f))
                            Text("%.0f%%".format(Locale.getDefault(), count * 100f / total), color = Muted, fontSize = 8.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryStatusPanel(stats: AniListMediaStatistics, anime: Boolean, shimmer: Brush, modifier: Modifier) {
    val statuses = stats.statuses.sortedByDescending { it.count }.take(6)
    val maximum = statuses.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
    StatsPanel("Your Library", Icons.Rounded.Checklist, shimmer, modifier, horizontalInset = 0.dp) {
        if (statuses.isEmpty()) {
            Text("AniList has no list-status totals yet.", color = Muted, fontSize = 9.sp)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                statuses.forEach { status ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(statusLabel(status.status, anime), color = Color(0xFFD8DCE2), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(formatCount(status.count), color = White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                        val fraction by animateFloatAsState(
                            targetValue = (status.count.toFloat() / maximum).coerceIn(0f, 1f),
                            animationSpec = tween(500),
                            label = "profile-library-status"
                        )
                        Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(Line)) {
                            Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(shimmer))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopRatedPanel(
    entries: List<LibraryEntry>,
    anime: Boolean,
    shimmer: Brush,
    onSelect: (TitleCard) -> Unit
) {
    StatsPanel(if (anime) "Top Anime" else "Top Manga", Icons.Rounded.EmojiEvents, shimmer) {
        if (entries.isEmpty()) {
            Text("Rated titles from your AniList list will appear here.", color = Muted, fontSize = 11.sp)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                entries.forEachIndexed { index, entry ->
                    val score = entry.score ?: 0f
                    val normalizedScore = normalizeScore(score).coerceIn(0f, 10f)
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onSelect(entry.media.toTitleCard()) }.padding(7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("#${index + 1}", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        AsyncImage(
                            model = entry.media.coverImage.large ?: entry.media.coverImage.medium,
                            contentDescription = entry.media.title.displayTitle,
                            modifier = Modifier.size(42.dp, 54.dp).clip(RoundedCornerShape(8.dp))
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(entry.media.title.displayTitle, color = White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Line)) {
                                Box(Modifier.fillMaxWidth(normalizedScore / 10f).fillMaxHeight().background(shimmer))
                            }
                        }
                        Text(formatMeanScore(score), color = SilverBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun GenreStatRow(name: String, amount: Int, fraction: Float, shimmer: Brush) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Text(name, Modifier.width(88.dp), color = Color(0xFFE0E3E8), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(Line)) {
            Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(shimmer))
        }
        Text(formatCount(amount), color = White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun StatsMiniPanel(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    shimmer: Brush,
    modifier: Modifier
) {
    StatsPanel(title, icon, shimmer, modifier, horizontalInset = 0.dp) {
        Text(value, color = White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, color = Muted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StatsPanel(
    title: String,
    icon: ImageVector,
    shimmer: Brush,
    modifier: Modifier = Modifier,
    horizontalInset: androidx.compose.ui.unit.Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .padding(horizontal = horizontalInset)
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(SurfaceRaised, Surface)))
            .border(1.dp, shimmer, shape)
            .padding(horizontal = 13.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = SilverBright, modifier = Modifier.size(18.dp))
            Text(title, color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        content()
    }
}

private fun activityBuckets(history: List<UserActivityHistoryPoint>, range: ActivityRange): List<ActivityBucket> {
    val usable = history.filter { it.date > 0L }
    if (usable.isEmpty()) return emptyList()
    val now = Calendar.getInstance()
    val currentKey = now.get(Calendar.YEAR) * 12 + now.get(Calendar.MONTH)
    val firstKey = usable.minOf(::monthKey)
    val startKey = range.months?.let { max(firstKey, currentKey - it + 1) } ?: firstKey
    val byMonth = usable.groupBy(::monthKey).mapValues { (_, points) -> points.sumOf { it.amount }.toFloat() }
    return (startKey..currentKey).map { key ->
        val calendar = calendarForMonth(key)
        val labelPattern = if (range == ActivityRange.YEAR) "MMM" else "MMM yy"
        ActivityBucket(
            value = byMonth[key] ?: 0f,
            label = SimpleDateFormat(labelPattern, Locale.getDefault()).format(calendar.time)
        )
    }
}

private fun monthKey(point: UserActivityHistoryPoint): Int {
    val calendar = Calendar.getInstance().apply { timeInMillis = point.date * 1000L }
    return calendar.get(Calendar.YEAR) * 12 + calendar.get(Calendar.MONTH)
}

private fun calendarForMonth(key: Int): Calendar = Calendar.getInstance().apply {
    clear()
    set(Calendar.YEAR, key / 12)
    set(Calendar.MONTH, key % 12)
    set(Calendar.DAY_OF_MONTH, 1)
}

private fun longestActivityStreak(history: List<UserActivityHistoryPoint>): Int {
    val activeDays = history.asSequence()
        .filter { it.date > 0L && it.amount > 0 }
        .map { it.date / 86_400L }
        .distinct()
        .sorted()
        .toList()
    if (activeDays.isEmpty()) return 0
    var longest = 1
    var current = 1
    activeDays.zipWithNext().forEach { (previous, next) ->
        if (next == previous + 1L) current++ else current = 1
        longest = max(longest, current)
    }
    return longest
}

private fun scoreBucket(score: Int): Int = if (score > 10) ((score + 5) / 10).coerceIn(1, 10) else score.coerceIn(1, 10)

private fun normalizeScore(score: Float): Float = if (score > 10f) score / 10f else score

private fun formatMeanScore(score: Float?): String {
    if (score == null || score <= 0f) return "—"
    return String.format(Locale.getDefault(), "%.2f", normalizeScore(score))
}

private fun formatCount(value: Int?): String = value?.let { NumberFormat.getIntegerInstance().format(it) } ?: "—"

private fun statusLabel(status: String, anime: Boolean): String = when (status.uppercase()) {
    "CURRENT" -> if (anime) "Watching" else "Reading"
    "PLANNING" -> "Planning"
    "COMPLETED" -> "Completed"
    "PAUSED" -> "Paused"
    "DROPPED" -> "Dropped"
    "REPEATING" -> if (anime) "Rewatching" else "Rereading"
    else -> status.lowercase().replaceFirstChar { it.uppercase() }
}
