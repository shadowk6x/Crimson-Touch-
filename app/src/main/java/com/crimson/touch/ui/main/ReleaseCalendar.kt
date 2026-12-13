package com.crimson.touch.ui.main

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.crimson.touch.core.network.anilist.AniListAiringScheduleEntry
import com.crimson.touch.core.ui.theme.rememberReducedMotionFloat
import com.crimson.touch.ui.theme.AccentBase
import com.crimson.touch.ui.theme.AccentBright
import com.crimson.touch.ui.theme.AccentShadow
import com.crimson.touch.ui.theme.reducedMotionEnabled
import com.crimson.touch.ui.theme.rememberSubtleSilverShimmer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val CalendarSurface get() = AccentBase.copy(alpha = 0.11f).compositeOver(Color(0xFF080808))
private val CalendarRaised get() = AccentBase.copy(alpha = 0.18f).compositeOver(Color(0xFF111214))
private val CalendarDaySurface get() = AccentBase.copy(alpha = 0.08f).compositeOver(Color(0xFF0F1114))
private val CalendarPosterSurface get() = AccentBase.copy(alpha = 0.16f).compositeOver(Color(0xFF1A1A1A))
private val CalendarBadgeSurface get() = AccentBase.copy(alpha = 0.24f).compositeOver(Color(0xFF1C1C1C))
private val CalendarLine get() = AccentBase.copy(alpha = 0.36f).compositeOver(Color(0xFF353535))
private val CalendarMuted get() = AccentBright.copy(alpha = 0.68f)
private val CalendarBright get() = AccentBright

internal data class ReleaseCalendarDay(
    val year: Int,
    val month: Int,
    val day: Int,
    val epochMillis: Long,
    val isInDisplayedMonth: Boolean
) {
    val key: String get() = "$year-${month + 1}-$day"
}

internal fun firstDayOfCurrentMonth(nowMillis: Long = System.currentTimeMillis()): Long =
    Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

internal fun startOfLocalDay(epochMillis: Long = System.currentTimeMillis()): Long =
    Calendar.getInstance().apply {
        timeInMillis = epochMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

internal fun monthBoundsEpochSeconds(monthAnchorMillis: Long): Pair<Long, Long> {
    val start = Calendar.getInstance().apply {
        timeInMillis = monthAnchorMillis
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val end = (start.clone() as Calendar).apply {
        add(Calendar.MONTH, 1)
        add(Calendar.SECOND, -1)
    }
    return start.timeInMillis / 1_000L to end.timeInMillis / 1_000L
}

internal fun monthDays(monthAnchorMillis: Long): List<ReleaseCalendarDay> {
    val first = Calendar.getInstance().apply {
        timeInMillis = monthAnchorMillis
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val firstWeekdayOffset = first.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    val daysInMonth = first.getActualMaximum(Calendar.DAY_OF_MONTH)
    val cellCount = ((firstWeekdayOffset + daysInMonth + 6) / 7) * 7
    val firstCell = (first.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -firstWeekdayOffset) }
    return (0 until cellCount).map { index ->
        val date = (firstCell.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, index) }
        ReleaseCalendarDay(
            year = date.get(Calendar.YEAR),
            month = date.get(Calendar.MONTH),
            day = date.get(Calendar.DAY_OF_MONTH),
            epochMillis = date.timeInMillis,
            isInDisplayedMonth = date.get(Calendar.YEAR) == first.get(Calendar.YEAR) &&
                date.get(Calendar.MONTH) == first.get(Calendar.MONTH)
        )
    }
}

internal fun releaseLocalDayKey(airingAtSeconds: Long): String {
    val date = Calendar.getInstance().apply { timeInMillis = airingAtSeconds * 1_000L }
    return "${date.get(Calendar.YEAR)}-${date.get(Calendar.MONTH) + 1}-${date.get(Calendar.DAY_OF_MONTH)}"
}

@Composable
private fun AnimatedCalendarGlyph(modifier: Modifier = Modifier) {
    val sweep = rememberReducedMotionFloat(
        initialValue = if (reducedMotionEnabled) 0.35f else -0.75f,
        targetValue = 1.8f,
        durationMillis = 1_850,
        easing = LinearEasing,
        repeatMode = RepeatMode.Restart,
        label = "calendar-icon-sweep",
    )
    Canvas(modifier) {
        val inset = size.minDimension * 0.1f
        val strokeWidth = (size.minDimension * 0.075f).coerceAtLeast(1.25.dp.toPx())
        val silverBrush = Brush.linearGradient(
            colors = listOf(AccentShadow, AccentBase, CalendarBright, Color.White, CalendarBright, AccentBase, AccentShadow),
            start = Offset(size.width * sweep, 0f),
            end = Offset(size.width * (sweep + 0.95f), size.height)
        )
        val outline = Stroke(width = strokeWidth)
        drawRoundRect(
            brush = silverBrush,
            topLeft = Offset(inset, inset * 1.25f),
            size = Size(size.width - inset * 2, size.height - inset * 1.65f),
            cornerRadius = CornerRadius(size.minDimension * 0.14f),
            style = outline
        )
        drawLine(
            brush = silverBrush,
            start = Offset(inset + strokeWidth * 0.6f, size.height * 0.39f),
            end = Offset(size.width - inset - strokeWidth * 0.6f, size.height * 0.39f),
            strokeWidth = strokeWidth
        )
        listOf(0.31f, 0.69f).forEach { xFraction ->
            drawLine(
                brush = silverBrush,
                start = Offset(size.width * xFraction, inset * 0.35f),
                end = Offset(size.width * xFraction, size.height * 0.25f),
                strokeWidth = strokeWidth,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        }
        for (row in 0..1) {
            for (column in 0..2) {
                val left = size.width * (0.32f + column * 0.18f)
                val top = size.height * (0.58f + row * 0.19f)
                drawLine(
                    brush = silverBrush,
                    start = Offset(left, top),
                    end = Offset(left + size.width * 0.075f, top),
                    strokeWidth = strokeWidth * 0.85f,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            }
        }
    }
}

@Composable
internal fun ReleaseCalendarShortcut(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF080808))
            .border(1.dp, CalendarLine, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(CalendarRaised).border(1.dp, CalendarLine, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            AnimatedCalendarGlyph(Modifier.size(27.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Release Calendar", color = CalendarBright, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(3.dp))
            Text("Browse upcoming anime episodes", color = CalendarMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Text("OPEN", color = CalendarBright, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp)
        Spacer(Modifier.width(6.dp))
        Text("›", color = CalendarBright, fontSize = 24.sp, lineHeight = 24.sp)
    }
}

@Composable
internal fun ReleaseCalendarSection(
    onBack: () -> Unit,
    monthAnchorMillis: Long,
    selectedDayMillis: Long,
    schedules: List<AniListAiringScheduleEntry>,
    isLoading: Boolean,
    offlineMode: Boolean,
    error: String?,
    onChangeMonth: (Int) -> Unit,
    onSelectDay: (ReleaseCalendarDay) -> Unit,
    onRetry: () -> Unit,
    onSelectMedia: (AniListAiringScheduleEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val monthLabel = remember(monthAnchorMillis) {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(monthAnchorMillis))
    }
    val monthGrid = remember(monthAnchorMillis) { monthDays(monthAnchorMillis) }
    val selectedCalendar = remember(selectedDayMillis) { Calendar.getInstance().apply { timeInMillis = selectedDayMillis } }
    val selectedKey = "${selectedCalendar.get(Calendar.YEAR)}-${selectedCalendar.get(Calendar.MONTH) + 1}-${selectedCalendar.get(Calendar.DAY_OF_MONTH)}"
    val markedDays = remember(schedules) { schedules.groupingBy { releaseLocalDayKey(it.airingAt) }.eachCount() }
    val selectedSchedules = remember(schedules, selectedKey) {
        schedules.filter { releaseLocalDayKey(it.airingAt) == selectedKey }.sortedBy { it.airingAt }
    }
    val selectedLabel = remember(selectedDayMillis) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(selectedDayMillis))
    }
    val todayKey = remember { releaseLocalDayKey(System.currentTimeMillis() / 1_000L) }
    val silverSweep = rememberSubtleSilverShimmer()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .pointerInput(monthAnchorMillis) {
                var horizontalTravel = 0f
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, dragAmount -> horizontalTravel += dragAmount },
                    onDragEnd = {
                        if (abs(horizontalTravel) > 58f) onChangeMonth(if (horizontalTravel < 0f) 1 else -1)
                        horizontalTravel = 0f
                    },
                    onDragCancel = { horizontalTravel = 0f }
                )
            }
            .padding(horizontal = 0.dp, vertical = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Text("‹", color = CalendarBright, fontSize = 29.sp, lineHeight = 30.sp)
            }
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text("Calendar", color = CalendarBright, fontSize = 25.sp, fontFamily = FontFamily.Serif)
                Spacer(Modifier.height(1.dp))
                Text("Upcoming anime episode releases", color = CalendarMuted, fontSize = 11.sp)
            }
            AnimatedCalendarGlyph(Modifier.size(26.dp))
        }

            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(5.dp).clip(CircleShape).background(silverSweep))
            Spacer(Modifier.width(7.dp))
            Text("ANIME AIRING SCHEDULE", color = CalendarMuted, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.15.sp)
        }

            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            CalendarArrow(isNext = false, onClick = { onChangeMonth(-1) })
            Text(
                monthLabel,
                color = CalendarBright,
                fontSize = 19.sp,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            CalendarArrow(isNext = true, onClick = { onChangeMonth(1) })
        }

            Spacer(Modifier.height(7.dp))
            Row(Modifier.fillMaxWidth()) {
            listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT").forEach { weekday ->
                Text(
                    weekday,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    color = CalendarMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
            Spacer(Modifier.height(7.dp))
            monthGrid.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                week.forEach { date ->
                    val isSelected = date.key == selectedKey
                    val releaseCount = markedDays[date.key] ?: 0
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clickable { onSelectDay(date) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Box(
                                Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .then(
                                        when {
                                            isSelected -> Modifier.background(silverSweep)
                                            date.key == todayKey -> Modifier.border(1.dp, CalendarBright.copy(alpha = 0.55f), RoundedCornerShape(11.dp))
                                            else -> Modifier.background(CalendarDaySurface, RoundedCornerShape(11.dp))
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    date.day.toString(),
                                    color = when {
                                        isSelected -> Color(0xFF090909)
                                        !date.isInDisplayedMonth -> CalendarMuted.copy(alpha = 0.58f)
                                        else -> CalendarBright
                                    },
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                            Row(
                                modifier = Modifier.padding(top = 2.dp).height(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                repeat(releaseCount.coerceAtMost(3)) {
                                    Box(Modifier.size(3.dp).clip(CircleShape).background(CalendarBright))
                                }
                            }
                        }
                    }
                }
            }
        }

            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(CalendarLine))
            Spacer(Modifier.height(11.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(selectedLabel, color = CalendarBright, fontSize = 17.sp, fontFamily = FontFamily.Serif, modifier = Modifier.weight(1f))
            Text("${selectedSchedules.size} ${if (selectedSchedules.size == 1) "release" else "releases"}", color = CalendarMuted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(10.dp))

        when {
            offlineMode -> CalendarEmptyState(message = "Go online to load upcoming episodes from AniList.")
            isLoading -> Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(color = CalendarBright, strokeWidth = 2.dp, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(10.dp))
                Text("Loading AniList schedule…", color = CalendarMuted, fontSize = 12.sp)
            }
            error != null && selectedSchedules.isEmpty() -> Column(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Couldn't load the release schedule.", color = CalendarMuted, fontSize = 12.sp)
                TextButton(onClick = onRetry) { Text("Try again", color = CalendarBright, fontSize = 12.sp) }
            }
            selectedSchedules.isEmpty() -> CalendarEmptyState(message = "No scheduled anime releases on this day.")
            else -> Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                selectedSchedules.forEach { schedule ->
                    ReleaseScheduleRow(schedule = schedule, onClick = { onSelectMedia(schedule) })
                }
            }
        }
    }
}

@Composable
private fun CalendarArrow(isNext: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(if (isNext) "›" else "‹", color = CalendarBright, fontSize = 29.sp, lineHeight = 30.sp)
    }
}

@Composable
private fun CalendarEmptyState(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CalendarSurface)
            .border(1.dp, CalendarLine.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Rounded.Movie,
            contentDescription = null,
            tint = CalendarMuted,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(11.dp))
        Text(message, color = CalendarMuted, fontSize = 12.sp, lineHeight = 17.sp)
    }
}

@Composable
private fun ReleaseScheduleRow(schedule: AniListAiringScheduleEntry, onClick: () -> Unit) {
    val media = schedule.media
    val airingTime = remember(schedule.airingAt) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(schedule.airingAt * 1_000L))
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CalendarSurface)
            .border(1.dp, CalendarLine, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = media.coverImage.extraLarge ?: media.coverImage.large ?: media.coverImage.medium,
            contentDescription = media.title.displayTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(width = 54.dp, height = 62.dp).clip(RoundedCornerShape(12.dp)).background(CalendarPosterSurface)
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(media.title.displayTitle, color = CalendarBright, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(3.dp))
            Text("Episode ${schedule.episode ?: "—"}  ·  $airingTime", color = CalendarMuted, fontSize = 12.sp)
        }
        Spacer(Modifier.width(10.dp))
        Box(Modifier.width(1.dp).height(32.dp).background(CalendarLine))
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("TV", color = CalendarBright, fontSize = 11.sp, modifier = Modifier.clip(CircleShape).background(CalendarBadgeSurface).padding(horizontal = 10.dp, vertical = 6.dp))
        }
        Spacer(Modifier.width(5.dp))
        Text("›", color = CalendarBright, fontSize = 26.sp, lineHeight = 26.sp)
    }
}
