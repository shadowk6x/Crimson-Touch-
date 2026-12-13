package com.crimson.touch.core.ui.shell

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crimson.touch.core.model.MediaListStatus
import com.crimson.touch.core.model.MediaType
import com.crimson.touch.core.repository.LibraryEntry
import com.crimson.touch.core.ui.theme.rememberReducedMotionFloat

// OLED Dark Theme Palette
private val OledBlack = Color(0xFF000000)
private val CardSurface = OledBlack
private val CardBorder = Color(0xFF2A2A2D)
private val IconBadgeBg = OledBlack
private val MutedText = Color.White.copy(alpha = 0.68f)
private val PrimaryText = Color(0xFFFFFFFF)
private val AccentButtonBg = Color(0xFF17181A)

@Composable
fun ListEditorSheet(
    entry: LibraryEntry,
    onSave: (LibraryEntry) -> Unit,
    onDelete: ((LibraryEntry) -> Unit)? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var status by remember(entry) { mutableStateOf(entry.status ?: MediaListStatus.CURRENT) }
    var currentProgress by remember(entry) { mutableStateOf(entry.currentProgress) }
    val maxProgress = entry.maxProgress
    var volumeProgress by remember(entry) { mutableStateOf(entry.volumeProgress) }
    val maxVolumes = entry.maxVolumes
    var score by remember(entry) { mutableStateOf(entry.score ?: 0f) }
    var startedAtEpoch by remember(entry) { mutableStateOf(entry.startedAtEpoch ?: System.currentTimeMillis()) }
    var completedAtEpoch by remember(entry) { mutableStateOf(entry.completedAtEpoch) }
    var totalRepeats by remember(entry) { mutableStateOf(entry.totalRepeats) }
    var note by remember(entry) { mutableStateOf(entry.note) }
    var isPrivate by remember(entry) { mutableStateOf(entry.isPrivate) }
    var hideInHomeScreen by remember(entry) { mutableStateOf(entry.hideInHomeScreen) }

    var isStatusMenuExpanded by remember { mutableStateOf(false) }
    var isScoreMenuExpanded by remember { mutableStateOf(false) }

    val isManga = entry.media.type == MediaType.MANGA

    CompositionLocalProvider(LocalOverscrollFactory provides null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(OledBlack)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState())
        ) {
        // --- Editor Header ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(CardSurface)
                    .border(1.dp, CardBorder, CircleShape)
            ) {
                Icon(
                    imageVector = ListEditorIcons.Back,
                    contentDescription = "Back",
                    tint = PrimaryText,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = ListEditorIcons.Layers,
                        contentDescription = null,
                        tint = PrimaryText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "LIST EDITOR",
                        color = PrimaryText,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = entry.media.title.displayTitle,
                    color = MutedText,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = { /* More options */ },
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(CardSurface)
                    .border(1.dp, CardBorder, CircleShape)
            ) {
                Icon(
                    imageVector = ListEditorIcons.MoreVert,
                    contentDescription = "More Options",
                    tint = PrimaryText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        SilverSweepRule()
        Spacer(Modifier.height(18.dp))

        // --- STATUS Card ---
        Box(modifier = Modifier.fillMaxWidth()) {
            EditorCard(
                onClick = { isStatusMenuExpanded = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon = ListEditorIcons.Book)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            CategoryLabel(text = "STATUS")
                            Spacer(Modifier.height(2.dp))
                            AnimatedContent(
                                targetState = readableStatus(status, isManga),
                                transitionSpec = {
                                    fadeIn(animationSpec = tween(200)) togetherWith fadeOut(animationSpec = tween(200))
                                },
                                label = "StatusText"
                            ) { text ->
                                Text(
                                    text = text,
                                    color = PrimaryText,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Icon(
                        imageVector = ListEditorIcons.ChevronDown,
                        contentDescription = "Select Status",
                        tint = MutedText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = isStatusMenuExpanded,
                onDismissRequest = { isStatusMenuExpanded = false },
                modifier = Modifier
                    .background(CardSurface)
                    .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
            ) {
                MediaListStatus.entries.forEach { st ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                readableStatus(st, isManga),
                                color = if (st == status) PrimaryText else MutedText,
                                fontWeight = if (st == status) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            status = st
                            isStatusMenuExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        ProgressAndVolumeSection(
            currentProgress = currentProgress,
            maxProgress = maxProgress,
            volumeProgress = volumeProgress,
            maxVolumes = maxVolumes,
            onProgressChange = { currentProgress = it }
        )

        Spacer(Modifier.height(12.dp))

        // --- SCORE Card ---
        Box(modifier = Modifier.fillMaxWidth()) {
            EditorCard(
                onClick = { isScoreMenuExpanded = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon = ListEditorIcons.Star)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            CategoryLabel(text = "SCORE")
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (score > 0f) "${score.toInt()} / 10" else "Select Rating",
                                color = PrimaryText,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Icon(
                        imageVector = ListEditorIcons.ChevronDown,
                        contentDescription = "Select Score",
                        tint = MutedText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = isScoreMenuExpanded,
                onDismissRequest = { isScoreMenuExpanded = false },
                modifier = Modifier
                    .background(CardSurface)
                    .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
            ) {
                (1..10).forEach { rating ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                "$rating / 10",
                                color = if (score.toInt() == rating) PrimaryText else MutedText,
                                fontWeight = if (score.toInt() == rating) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            score = rating.toFloat()
                            isScoreMenuExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // --- DATES Card ---
        EditorCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(icon = ListEditorIcons.Calendar)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        CategoryLabel(text = "STARTED AT")
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = formatEpochDate(startedAtEpoch),
                            color = PrimaryText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        CategoryLabel(text = "COMPLETED AT")
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (completedAtEpoch != null) formatEpochDate(completedAtEpoch) else "Not completed",
                            color = PrimaryText,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Completed Action Badge Button
                    val completedInteraction = remember { MutableInteractionSource() }
                    val isCompletedPressed by completedInteraction.collectIsPressedAsState()
                    val completedScale by animateFloatAsState(
                        targetValue = if (isCompletedPressed) 0.94f else 1f,
                        label = "CompletedScale"
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .graphicsLayer(scaleX = completedScale, scaleY = completedScale)
                            .clip(RoundedCornerShape(50))
                            .background(AccentButtonBg)
                            .border(1.dp, CardBorder, RoundedCornerShape(50))
                            .clickable(
                                interactionSource = completedInteraction,
                                indication = null
                            ) {
                                status = MediaListStatus.COMPLETED
                                completedAtEpoch = System.currentTimeMillis()
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = ListEditorIcons.CheckCircle,
                            contentDescription = "Mark Completed",
                            tint = PrimaryText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (completedAtEpoch != null) "COMPLETED" else "MARK DONE",
                            color = PrimaryText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.3.sp
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // --- Details Section Divider ---
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "DETAILS",
                color = PrimaryText,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(CardBorder)
            )
        }

        Spacer(Modifier.height(12.dp))

        // --- TOTAL REPEATS Card ---
        EditorCard(
            onClick = { totalRepeats += 1 },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(icon = ListEditorIcons.Refresh)
                Spacer(Modifier.width(14.dp))
                Column {
                    CategoryLabel(text = "TOTAL REPEATS")
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "$totalRepeats",
                        color = PrimaryText,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // --- NOTE Card ---
        EditorCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.Top) {
                IconBadge(icon = ListEditorIcons.EditPencil)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.fillMaxWidth()) {
                    CategoryLabel(text = "NOTE")
                    Spacer(Modifier.height(4.dp))
                    BasicTextField(
                        value = note,
                        onValueChange = { note = it },
                        textStyle = TextStyle(
                            color = PrimaryText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        cursorBrush = SolidColor(PrimaryText),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                        decorationBox = { innerTextField ->
                            Box {
                                if (note.isEmpty()) {
                                    Text(
                                        text = "Add a note...",
                                        color = MutedText,
                                        fontSize = 15.sp
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // --- Private Toggle Row ---
        PillRowCard(
            icon = ListEditorIcons.Lock,
            label = "Private",
            checked = isPrivate,
            onCheckedChange = { isPrivate = it }
        )

        Spacer(Modifier.height(12.dp))

        // --- Hide in Home Screen Toggle Row ---
        PillRowCard(
            icon = ListEditorIcons.Home,
            label = "Hide in Home Screen",
            checked = hideInHomeScreen,
            onCheckedChange = { hideInHomeScreen = it }
        )

        Spacer(Modifier.height(24.dp))

        // --- Footer Action Buttons ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Delete Button
            if (onDelete != null) {
                ActionButton(
                    text = "Delete",
                    icon = ListEditorIcons.Trash,
                    isFilled = false,
                    onClick = { onDelete(entry) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Save Button
            ActionButton(
                text = "Save",
                icon = ListEditorIcons.Save,
                isFilled = true,
                onClick = {
                    val updated = entry.copy(
                        status = status,
                        currentProgress = currentProgress,
                        volumeProgress = volumeProgress,
                        score = score,
                        startedAtEpoch = startedAtEpoch,
                        completedAtEpoch = completedAtEpoch,
                        totalRepeats = totalRepeats,
                        note = note,
                        isPrivate = isPrivate,
                        hideInHomeScreen = hideInHomeScreen,
                        lastUpdatedEpoch = System.currentTimeMillis()
                    )
                    onSave(updated)
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(16.dp))
        }
    }
}

// --- Helper Composables & Design Primitives ---

@Composable
private fun ProgressAndVolumeSection(
    currentProgress: Int,
    maxProgress: Int?,
    volumeProgress: Int,
    maxVolumes: Int?,
    onProgressChange: (Int) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth < 520.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ProgressCard(
                    currentProgress = currentProgress,
                    maxProgress = maxProgress,
                    onProgressChange = onProgressChange,
                    modifier = Modifier.fillMaxWidth()
                )
                VolumeCard(
                    volumeProgress = volumeProgress,
                    maxVolumes = maxVolumes,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProgressCard(
                    currentProgress = currentProgress,
                    maxProgress = maxProgress,
                    onProgressChange = onProgressChange,
                    modifier = Modifier.weight(1f)
                )
                VolumeCard(
                    volumeProgress = volumeProgress,
                    maxVolumes = maxVolumes,
                    modifier = Modifier.weight(0.85f)
                )
            }
        }
    }
}

@Composable
private fun ProgressCard(
    currentProgress: Int,
    maxProgress: Int?,
    onProgressChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    EditorCard(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val targetRatio = if (maxProgress != null && maxProgress > 0) {
                    (currentProgress.toFloat() / maxProgress.toFloat()).coerceIn(0f, 1f)
                } else 0.75f
                val animatedSweep by animateFloatAsState(
                    targetValue = targetRatio * 360f,
                    animationSpec = spring(stiffness = 300f),
                    label = "ProgressRing"
                )
                val accent = MaterialTheme.colorScheme.tertiary
                val accentRing = Brush.sweepGradient(
                    listOf(
                        accent.copy(alpha = 0.72f),
                        accent,
                        accent.copy(alpha = 0.72f)
                    )
                )

                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp)) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawArc(
                            color = CardBorder,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = accentRing,
                            startAngle = -90f,
                            sweepAngle = animatedSweep,
                            useCenter = false,
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "$currentProgress",
                        color = PrimaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(10.dp))
                CategoryLabel(text = "PROGRESS")
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PillButton(text = "+1") {
                    val next = currentProgress + 1
                    onProgressChange(maxProgress?.let { next.coerceAtMost(it) } ?: next)
                }
                PillButton(text = "-1") {
                    if (currentProgress > 0) onProgressChange(currentProgress - 1)
                }
            }
        }
    }
}

@Composable
private fun VolumeCard(
    volumeProgress: Int,
    maxVolumes: Int?,
    modifier: Modifier = Modifier
) {
    EditorCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = ListEditorIcons.Volume)
            Spacer(Modifier.width(10.dp))
            Column {
                CategoryLabel(text = "VOLUME")
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$volumeProgress",
                        color = PrimaryText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "/ ${maxVolumes ?: "?"}",
                        color = MutedText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun SilverSweepRule(modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.tertiary
    val phase = rememberReducedMotionFloat(
        initialValue = 0f,
        targetValue = 1f,
        durationMillis = 2400,
        easing = LinearEasing,
        repeatMode = RepeatMode.Restart,
        label = "list-editor-silver-rule-phase",
    )

    Canvas(modifier = modifier.fillMaxWidth().height(2.dp)) {
        drawRect(color = Color(0xFF181818))
        val bandWidth = size.width * 0.42f
        val bandStart = -bandWidth + ((size.width + bandWidth) * phase)
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    accent.copy(alpha = 0.68f),
                    accent,
                    accent.copy(alpha = 0.68f),
                    Color.Transparent
                ),
                start = Offset(bandStart, 0f),
                end = Offset(bandStart + bandWidth, size.height)
            ),
            size = size
        )
    }
}

@Composable
private fun BoxScope.SilverShimmerOverlay() {
    val accent = MaterialTheme.colorScheme.tertiary
    val phase = rememberReducedMotionFloat(
        initialValue = 0f,
        targetValue = 1f,
        durationMillis = 2100,
        easing = LinearEasing,
        repeatMode = RepeatMode.Restart,
        label = "list-editor-save-sheen-phase",
    )

    Canvas(modifier = Modifier.matchParentSize().clip(RoundedCornerShape(50))) {
        val bandWidth = size.width * 0.36f
        val bandStart = -bandWidth + ((size.width + bandWidth) * phase)
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    accent.copy(alpha = 0.025f),
                    accent.copy(alpha = 0.16f),
                    accent.copy(alpha = 0.025f),
                    Color.Transparent
                ),
                start = Offset(bandStart, 0f),
                end = Offset(bandStart + bandWidth, size.height)
            ),
            size = size
        )
    }
}

@Composable
private fun EditorCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.98f else 1f,
        label = "CardScale"
    )

    val cardModifier = if (onClick != null) {
        modifier.clickable(
            interactionSource = interaction,
            indication = null,
            onClick = onClick
        )
    } else {
        modifier
    }

    Box(
        modifier = cardModifier
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .clip(RoundedCornerShape(16.dp))
            .background(CardSurface)
            .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        content()
    }
}

@Composable
private fun IconBadge(icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(IconBadgeBg)
            .border(1.dp, CardBorder, RoundedCornerShape(10.dp))
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = PrimaryText,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun CategoryLabel(text: String) {
    Text(
        text = text,
        color = MutedText,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.5.sp
    )
}

@Composable
private fun PillButton(
    text: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        label = "PillScale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .clip(RoundedCornerShape(50))
            .background(AccentButtonBg)
            .border(1.dp, CardBorder, RoundedCornerShape(50))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            color = PrimaryText,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun PillRowCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardSurface)
            .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(icon = icon)
                Spacer(Modifier.width(14.dp))
                Text(
                    text = label,
                    color = PrimaryText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = PrimaryText,
                    checkedTrackColor = Color(0xFF5B6068),
                    uncheckedThumbColor = MutedText,
                    uncheckedTrackColor = CardSurface
                )
            )
        }
    }
}

@Composable
private fun ActionButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isFilled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        label = "ActionScale"
    )

    val bg = if (isFilled) Color(0xFF35383E) else CardSurface
    val borderColor = if (isFilled) MaterialTheme.colorScheme.tertiary else CardBorder

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 14.dp)
    ) {
        if (isFilled) SilverShimmerOverlay()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                tint = PrimaryText,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                color = PrimaryText,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun readableStatus(status: MediaListStatus, isManga: Boolean): String {
    return when (status) {
        MediaListStatus.CURRENT -> if (isManga) "Reading" else "Watching"
        MediaListStatus.COMPLETED -> "Completed"
        MediaListStatus.PLANNING -> if (isManga) "Plan to Read" else "Plan to Watch"
        MediaListStatus.PAUSED -> "Paused"
        MediaListStatus.DROPPED -> "Dropped"
        MediaListStatus.REPEATING -> if (isManga) "Rereading" else "Rewatching"
    }
}

private fun formatEpochDate(epochMillis: Long?): String {
    if (epochMillis == null || epochMillis == 0L) return "Set Date"
    return "24 March..."
}
