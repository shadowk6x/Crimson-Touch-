package com.crimson.touch.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crimson.touch.core.model.FuzzyDate
import com.crimson.touch.core.model.MediaListEntry
import com.crimson.touch.core.model.MediaListStatus
import com.crimson.touch.core.network.anilist.AniListApi
import com.crimson.touch.core.network.anilist.AniListResult
import com.crimson.touch.core.repository.LibraryStateHolder
import com.crimson.touch.core.ui.shell.DetailIcons
import com.crimson.touch.ui.auth.toDisplayMessage
import com.crimson.touch.ui.model.MediaKind
import com.crimson.touch.ui.model.TitleCard
import com.crimson.touch.ui.theme.SilverBright
import com.crimson.touch.ui.theme.Ink
import com.crimson.touch.ui.theme.Line
import com.crimson.touch.ui.theme.Muted
import com.crimson.touch.ui.theme.Surface
import com.crimson.touch.ui.theme.White
import kotlinx.coroutines.launch

private val PureBlack get() = Ink
private val DarkFieldBg get() = Surface
private val DarkBorder get() = Line
private val LabelSilver get() = Muted

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ListEntryEditorSheet(
    title: TitleCard,
    anilistToken: String,
    libraryStateHolder: LibraryStateHolder?,
    onDismiss: () -> Unit,
    onSaveSuccess: () -> Unit
) {
    val mediaId = title.anilistId ?: 0L
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }

    var entryId by remember { mutableStateOf<Long?>(null) }
    var status by remember { mutableStateOf(MediaListStatus.CURRENT) }
    var progressText by remember { mutableStateOf("0") }
    var progressVolumesText by remember { mutableStateOf("0") }
    var scoreText by remember { mutableStateOf("0") }

    var startDateText by remember { mutableStateOf("") }
    var endDateText by remember { mutableStateOf("") }

    var isOtherExpanded by remember { mutableStateOf(false) }
    var repeatText by remember { mutableStateOf("0") }
    var notesText by remember { mutableStateOf("") }
    var isPrivate by remember { mutableStateOf(false) }
    var hiddenFromStatusLists by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val maxCount = title.count ?: title.rawMedia?.episodes ?: title.rawMedia?.chapters

    fun formatFuzzyDate(date: FuzzyDate?): String {
        if (date == null) return ""
        val y = date.year ?: return ""
        val m = date.month?.toString()?.padStart(2, '0') ?: "01"
        val d = date.day?.toString()?.padStart(2, '0') ?: "01"
        return "$y-$m-$d"
    }

    fun parseFuzzyDate(input: String): FuzzyDate? {
        if (input.isBlank()) return null
        val parts = input.split("-", "/", " ")
        if (parts.size >= 3) {
            val y = parts[0].toIntOrNull()
            val m = parts[1].toIntOrNull()
            val d = parts[2].toIntOrNull()
            return FuzzyDate(y, m, d)
        } else if (parts.size == 1 && input.length == 4) {
            return FuzzyDate(input.toIntOrNull(), null, null)
        }
        return null
    }

    LaunchedEffect(mediaId, anilistToken) {
        if (mediaId <= 0L) {
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        errorMessage = null
        when (val res = AniListApi().getMediaListEntry(anilistToken, mediaId)) {
            is AniListResult.Success -> {
                val entry = res.value
                if (entry != null) {
                    entryId = entry.id
                    status = entry.status ?: MediaListStatus.CURRENT
                    progressText = entry.progress.toString()
                    progressVolumesText = (entry.progressVolumes ?: 0).toString()
                    scoreText = (entry.score ?: 0f).let { if (it % 1f == 0f) it.toInt().toString() else it.toString() }
                    startDateText = formatFuzzyDate(entry.startedAt)
                    endDateText = formatFuzzyDate(entry.completedAt)
                    repeatText = entry.repeat.toString()
                    notesText = entry.notes.orEmpty()
                    isPrivate = entry.isPrivate
                    hiddenFromStatusLists = entry.hiddenFromStatusLists
                } else {
                    entryId = null
                    status = MediaListStatus.PLANNING
                    progressText = "0"
                    progressVolumesText = "0"
                    scoreText = "0"
                }
            }
            is AniListResult.Failure -> {
                errorMessage = res.error.toDisplayMessage()
            }
        }
        isLoading = false
    }

    CompositionLocalProvider(LocalOverscrollFactory provides null) {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            sheetGesturesEnabled = true,
            containerColor = PureBlack,
            scrimColor = Color.Black.copy(alpha = 0.88f),
            dragHandle = {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .width(38.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(DarkBorder)
                    )
                }
            }
        ) {
            val noBounceNestedScrollConnection = remember {
                object : NestedScrollConnection {
                    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                        return available
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .nestedScroll(noBounceNestedScrollConnection)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "List Editor",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = White
                    )
                    Text(
                        text = title.title,
                        fontSize = 12.sp,
                        color = LabelSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 240.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(DarkFieldBg)
                        .border(1.dp, DarkBorder, CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = DetailIcons.Close,
                        contentDescription = "Close",
                        tint = White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = SilverBright,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(26.dp)
                    )
                }
            } else {
                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = Color(0xFFFF6B6B),
                        fontSize = 12.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF2B1515), RoundedCornerShape(10.dp))
                            .border(1.dp, Color(0xFF522121), RoundedCornerShape(10.dp))
                            .padding(12.dp)
                    )
                }

                // 1. Status Selection
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "STATUS",
                        color = LabelSilver,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MediaListStatus.entries.forEach { statusItem ->
                            val isSelected = (status == statusItem)
                            val label = when (statusItem) {
                                MediaListStatus.CURRENT -> if (title.kind == MediaKind.Anime) "WATCHING" else "READING"
                                MediaListStatus.PLANNING -> "PLANNING"
                                MediaListStatus.COMPLETED -> "COMPLETED"
                                MediaListStatus.DROPPED -> "DROPPED"
                                MediaListStatus.PAUSED -> "PAUSED"
                                MediaListStatus.REPEATING -> if (title.kind == MediaKind.Anime) "REWATCHING" else "REREADING"
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) White else DarkFieldBg)
                                    .border(1.dp, if (isSelected) White else DarkBorder, RoundedCornerShape(12.dp))
                                    .clickable { status = statusItem }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.5.sp,
                                    color = if (isSelected) PureBlack else SilverBright
                                )
                            }
                        }
                    }
                }

                // 2. Progress Counter with +1 / -1 Buttons
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val labelText = if (title.kind == MediaKind.Anime) "PROGRESS" else "CHAPTER PROGRESS"
                    val maxLabel = if (maxCount != null && maxCount > 0) "/ $maxCount" else "/ ?"
                    Text(
                        text = labelText,
                        color = LabelSilver,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = progressText,
                            onValueChange = { progressText = it.filter(Char::isDigit) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            suffix = { Text(maxLabel, color = LabelSilver, fontSize = 13.sp) },
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SilverBright,
                                unfocusedBorderColor = DarkBorder,
                                focusedContainerColor = DarkFieldBg,
                                unfocusedContainerColor = DarkFieldBg,
                                focusedTextColor = White,
                                unfocusedTextColor = White
                            )
                        )

                        // +1 Step Button
                        val plusScale = remember { Animatable(1f) }
                        Box(
                            modifier = Modifier
                                .scale(plusScale.value)
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(DarkFieldBg)
                                .border(1.dp, DarkBorder, RoundedCornerShape(12.dp))
                                .clickable {
                                    coroutineScope.launch {
                                        plusScale.animateTo(1.18f, tween(80))
                                        plusScale.animateTo(1f, spring(dampingRatio = 0.6f))
                                    }
                                    val cur = progressText.toIntOrNull() ?: 0
                                    val next = if (maxCount != null && maxCount > 0) (cur + 1).coerceAtMost(maxCount) else cur + 1
                                    progressText = next.toString()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("+1", color = White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        }

                        // -1 Step Button
                        val minusScale = remember { Animatable(1f) }
                        Box(
                            modifier = Modifier
                                .scale(minusScale.value)
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(DarkFieldBg)
                                .border(1.dp, DarkBorder, RoundedCornerShape(12.dp))
                                .clickable {
                                    coroutineScope.launch {
                                        minusScale.animateTo(1.18f, tween(80))
                                        minusScale.animateTo(1f, spring(dampingRatio = 0.6f))
                                    }
                                    val cur = progressText.toIntOrNull() ?: 0
                                    val next = (cur - 1).coerceAtLeast(0)
                                    progressText = next.toString()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("-1", color = White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        }
                    }
                }

                // 3. Volume Progress (Manga)
                if (title.kind == MediaKind.Manga) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "VOLUME PROGRESS",
                            color = LabelSilver,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = progressVolumesText,
                                onValueChange = { progressVolumesText = it.filter(Char::isDigit) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                suffix = { Text("/ ?", color = LabelSilver, fontSize = 13.sp) },
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = SilverBright,
                                    unfocusedBorderColor = DarkBorder,
                                    focusedContainerColor = DarkFieldBg,
                                    unfocusedContainerColor = DarkFieldBg,
                                    focusedTextColor = White,
                                    unfocusedTextColor = White
                                )
                            )

                            // +1 Volume Button
                            val volPlusScale = remember { Animatable(1f) }
                            Box(
                                modifier = Modifier
                                    .scale(volPlusScale.value)
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(DarkFieldBg)
                                    .border(1.dp, DarkBorder, RoundedCornerShape(12.dp))
                                    .clickable {
                                        coroutineScope.launch {
                                            volPlusScale.animateTo(1.18f, tween(80))
                                            volPlusScale.animateTo(1f, spring(dampingRatio = 0.6f))
                                        }
                                        val cur = progressVolumesText.toIntOrNull() ?: 0
                                        progressVolumesText = (cur + 1).toString()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("+1", color = White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                            }

                            // -1 Volume Button
                            val volMinusScale = remember { Animatable(1f) }
                            Box(
                                modifier = Modifier
                                    .scale(volMinusScale.value)
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(DarkFieldBg)
                                    .border(1.dp, DarkBorder, RoundedCornerShape(12.dp))
                                    .clickable {
                                        coroutineScope.launch {
                                            volMinusScale.animateTo(1.18f, tween(80))
                                            volMinusScale.animateTo(1f, spring(dampingRatio = 0.6f))
                                        }
                                        val cur = progressVolumesText.toIntOrNull() ?: 0
                                        progressVolumesText = (cur - 1).coerceAtLeast(0).toString()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("-1", color = White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                            }
                        }
                    }
                }

                // 4. Score Input
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "SCORE",
                        color = LabelSilver,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    OutlinedTextField(
                        value = scoreText,
                        onValueChange = { scoreText = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = DetailIcons.Star,
                                contentDescription = "Score",
                                tint = Color(0xFFFFC107),
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SilverBright,
                            unfocusedBorderColor = DarkBorder,
                            focusedContainerColor = DarkFieldBg,
                            unfocusedContainerColor = DarkFieldBg,
                            focusedTextColor = White,
                            unfocusedTextColor = White
                        )
                    )
                }

                // 5. Started At & Completed At Date Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "STARTED AT",
                            color = LabelSilver,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        OutlinedTextField(
                            value = startDateText,
                            onValueChange = { startDateText = it },
                            placeholder = { Text("YYYY-MM-DD", color = LabelSilver, fontSize = 11.5.sp) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SilverBright,
                                unfocusedBorderColor = DarkBorder,
                                focusedContainerColor = DarkFieldBg,
                                unfocusedContainerColor = DarkFieldBg,
                                focusedTextColor = White,
                                unfocusedTextColor = White
                            )
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "COMPLETED AT",
                            color = LabelSilver,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        OutlinedTextField(
                            value = endDateText,
                            onValueChange = { endDateText = it },
                            placeholder = { Text("YYYY-MM-DD", color = LabelSilver, fontSize = 11.5.sp) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SilverBright,
                                unfocusedBorderColor = DarkBorder,
                                focusedContainerColor = DarkFieldBg,
                                unfocusedContainerColor = DarkFieldBg,
                                focusedTextColor = White,
                                unfocusedTextColor = White
                            )
                        )
                    }
                }

                // 6. Other Options Accordion
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkFieldBg)
                        .border(1.dp, DarkBorder, RoundedCornerShape(12.dp))
                        .clickable { isOtherExpanded = !isOtherExpanded }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Other Options (Notes, Repeats, Privacy)",
                        color = White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = if (isOtherExpanded) DetailIcons.ChevronDown else DetailIcons.ChevronRight,
                        contentDescription = "Expand",
                        tint = SilverBright,
                        modifier = Modifier.size(16.dp)
                    )
                }

                if (isOtherExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Total Repeats", color = SilverBright, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = repeatText,
                                onValueChange = { repeatText = it.filter(Char::isDigit) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = SilverBright, unfocusedBorderColor = DarkBorder,
                                    focusedContainerColor = DarkFieldBg, unfocusedContainerColor = DarkFieldBg,
                                    focusedTextColor = White, unfocusedTextColor = White
                                )
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Notes", color = SilverBright, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = notesText,
                                onValueChange = { notesText = it },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = SilverBright, unfocusedBorderColor = DarkBorder,
                                    focusedContainerColor = DarkFieldBg, unfocusedContainerColor = DarkFieldBg,
                                    focusedTextColor = White, unfocusedTextColor = White
                                )
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { hiddenFromStatusLists = !hiddenFromStatusLists }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Hide From Status Lists", color = White, fontSize = 12.5.sp)
                            Switch(
                                checked = hiddenFromStatusLists,
                                onCheckedChange = { hiddenFromStatusLists = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = PureBlack,
                                    checkedTrackColor = White,
                                    uncheckedThumbColor = LabelSilver,
                                    uncheckedTrackColor = DarkFieldBg
                                )
                            )
                        }
                    }
                }

                // 7. Private Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkFieldBg)
                        .border(1.dp, DarkBorder, RoundedCornerShape(12.dp))
                        .clickable { isPrivate = !isPrivate }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Private Entry", color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Switch(
                        checked = isPrivate,
                        onCheckedChange = { isPrivate = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PureBlack,
                            checkedTrackColor = White,
                            uncheckedThumbColor = LabelSilver,
                            uncheckedTrackColor = DarkFieldBg
                        )
                    )
                }

                // 8. Action Buttons (Delete & Save)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (entryId != null) {
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    isDeleting = true
                                    errorMessage = null
                                    when (val res = AniListApi().deleteMediaListEntry(anilistToken, entryId!!)) {
                                        is AniListResult.Success -> {
                                            libraryStateHolder?.removeEntryLocally(mediaId)
                                            libraryStateHolder?.refreshFromAniList()
                                            onSaveSuccess()
                                            onDismiss()
                                        }
                                        is AniListResult.Failure -> {
                                            errorMessage = res.error.toDisplayMessage()
                                            isDeleting = false
                                        }
                                    }
                                }
                            },
                            enabled = !isSaving && !isDeleting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF1A1212),
                                contentColor = Color(0xFFFF6B6B)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .border(1.dp, Color(0xFF3A2121), RoundedCornerShape(12.dp))
                        ) {
                            Text(if (isDeleting) "Deleting…" else "Delete", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = {
                            coroutineScope.launch {
                                isSaving = true
                                errorMessage = null

                                val parsedProgress = progressText.toIntOrNull() ?: 0
                                val parsedVolumes = progressVolumesText.toIntOrNull()
                                val parsedScore = scoreText.toFloatOrNull()
                                val parsedRepeat = repeatText.toIntOrNull() ?: 0

                                val started = parseFuzzyDate(startDateText)
                                val completed = parseFuzzyDate(endDateText)

                                val entryToSave = MediaListEntry(
                                    id = entryId ?: 0L,
                                    mediaId = mediaId,
                                    status = status,
                                    score = parsedScore,
                                    progress = parsedProgress,
                                    progressVolumes = parsedVolumes,
                                    repeat = parsedRepeat,
                                    isPrivate = isPrivate,
                                    notes = notesText.takeIf(String::isNotBlank),
                                    hiddenFromStatusLists = hiddenFromStatusLists,
                                    startedAt = started,
                                    completedAt = completed
                                )

                                when (val res = AniListApi().saveFullMediaListEntry(anilistToken, entryToSave)) {
                                    is AniListResult.Success -> {
                                        libraryStateHolder?.updateEntryLocally(mediaId, status, parsedProgress, maxCount)
                                        libraryStateHolder?.refreshFromAniList()
                                        onSaveSuccess()
                                        onDismiss()
                                    }
                                    is AniListResult.Failure -> {
                                        errorMessage = res.error.toDisplayMessage()
                                        isSaving = false
                                    }
                                }
                            }
                        },
                        enabled = !isSaving && !isDeleting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = White,
                            contentColor = PureBlack
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Text(if (isSaving) "Saving…" else "Save Entry", fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
}


