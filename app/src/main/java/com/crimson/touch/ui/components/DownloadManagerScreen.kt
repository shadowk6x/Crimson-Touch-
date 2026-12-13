package com.crimson.touch.ui.components

import android.os.Environment
import android.os.StatFs
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.crimson.touch.AndroidMediaDownloadManager
import com.crimson.touch.MediaDownloadKind
import com.crimson.touch.MediaDownloadRecord
import com.crimson.touch.MediaDownloadStatus
import com.crimson.touch.ui.theme.Ink
import com.crimson.touch.ui.theme.Line
import com.crimson.touch.ui.theme.Muted
import com.crimson.touch.ui.theme.Silver
import com.crimson.touch.ui.theme.SilverBright
import com.crimson.touch.ui.theme.Surface
import com.crimson.touch.ui.theme.SurfaceRaised
import com.crimson.touch.ui.theme.White
import com.crimson.touch.ui.settings.appearanceScrollbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

// Color tokens matching Premium Anime Download Manager UI
private val PureBlack = Color(0xFF000000)
private val DarkCardSurface = Color(0xFF0D0D12)
private val DarkCardBorder = Color(0x22FFFFFF)
private val GlowSilverBorder = Color(0x66E8E8EE)
private val SilverHighlight = SilverBright
private val SilverText = Silver
private val TextWhiteColor = White
private val TextMutedColor = Muted

/**
 * Minimal Silver Touch Up animation modifier.
 * Scales down slightly (0.96f) on press with a smooth spring,
 * and emits a silver touch glow / sheen effect on release.
 */
@Composable
internal fun Modifier.silverTouchUp(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "silverTouchScale"
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (isPressed) 0.28f else 0.0f,
        animationSpec = tween(140),
        label = "silverTouchGlow"
    )

    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .drawWithContent {
            drawContent()
            if (glowAlpha > 0f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            SilverBright.copy(alpha = glowAlpha),
                            Silver.copy(alpha = glowAlpha * 0.4f),
                            Color.Transparent
                        )
                    )
                )
            }
        }
        .pointerInput(enabled) {
            detectTapGestures(
                onPress = {
                    if (enabled) {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    }
                },
                onTap = {
                    if (enabled) onClick()
                }
            )
        }
}

/** Vector icons built specifically for Download Manager UI. */
internal object DownloadManagerIcons {
    private fun buildIcon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()

    val HeaderDownloadArrow: ImageVector by lazy {
        buildIcon("HeaderDownloadArrow") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 4f); verticalLineTo(14f)
                moveTo(12f, 14f); lineTo(7.5f, 9.5f)
                moveTo(12f, 14f); lineTo(16.5f, 9.5f)
                moveTo(5f, 18.5f); horizontalLineTo(19f)
            }
        }
    }

    val Search: ImageVector by lazy {
        buildIcon("Search") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 19f); arcTo(8f, 8f, 0f, true, false, 11f, 3f); arcTo(8f, 8f, 0f, true, false, 11f, 19f)
                moveTo(21f, 21f); lineTo(16.65f, 16.65f)
            }
        }
    }

    val MoreVert: ImageVector by lazy {
        buildIcon("MoreVert") {
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 8f); arcTo(1.5f, 1.5f, 0f, true, true, 12f, 5f); arcTo(1.5f, 1.5f, 0f, true, true, 12f, 8f)
                moveTo(12f, 13.5f); arcTo(1.5f, 1.5f, 0f, true, true, 12f, 10.5f); arcTo(1.5f, 1.5f, 0f, true, true, 12f, 13.5f)
                moveTo(12f, 19f); arcTo(1.5f, 1.5f, 0f, true, true, 12f, 16f); arcTo(1.5f, 1.5f, 0f, true, true, 12f, 19f)
            }
        }
    }

    val DownloadTabIcon: ImageVector by lazy {
        buildIcon("DownloadTabIcon") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 5f); verticalLineTo(13f)
                moveTo(12f, 13f); lineTo(8.5f, 9.5f)
                moveTo(12f, 13f); lineTo(15.5f, 9.5f)
                moveTo(6f, 17f); horizontalLineTo(18f)
            }
        }
    }

    val PlayTabIcon: ImageVector by lazy {
        buildIcon("PlayTabIcon") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 5.5f); lineTo(18f, 12f); lineTo(8f, 18.5f); close()
            }
        }
    }

    val QueuedHourglass: ImageVector by lazy {
        buildIcon("QueuedHourglass") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 4f); horizontalLineTo(18f)
                moveTo(6f, 20f); horizontalLineTo(18f)
                moveTo(7f, 4f); lineTo(12f, 11f); lineTo(17f, 4f)
                moveTo(7f, 20f); lineTo(12f, 13f); lineTo(17f, 20f)
            }
        }
    }

    val CheckCircle: ImageVector by lazy {
        buildIcon("CheckCircle") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 21f); arcTo(9f, 9f, 0f, true, true, 12f, 3f); arcTo(9f, 9f, 0f, true, true, 12f, 21f)
                moveTo(8.5f, 12.5f); lineTo(11f, 15f); lineTo(16f, 9.5f)
            }
        }
    }

    val PauseCircle: ImageVector by lazy {
        buildIcon("PauseCircle") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 21f); arcTo(9f, 9f, 0f, true, true, 12f, 3f); arcTo(9f, 9f, 0f, true, true, 12f, 21f)
                moveTo(9.5f, 9f); verticalLineTo(15f)
                moveTo(14.5f, 9f); verticalLineTo(15f)
            }
        }
    }

    val PauseIcon: ImageVector by lazy {
        buildIcon("PauseIcon") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(9f, 6f); verticalLineTo(18f)
                moveTo(15f, 6f); verticalLineTo(18f)
            }
        }
    }

    val Trash: ImageVector by lazy {
        buildIcon("Trash") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 6f); horizontalLineTo(21f)
                moveTo(19f, 6f); lineTo(18f, 20f); arcTo(1.5f, 1.5f, 0f, false, true, 16.5f, 21.5f); horizontalLineTo(7.5f); arcTo(1.5f, 1.5f, 0f, false, true, 6f, 20f); lineTo(5f, 6f)
                moveTo(10f, 11f); verticalLineTo(17f)
                moveTo(14f, 11f); verticalLineTo(17f)
                moveTo(9f, 6f); verticalLineTo(3.5f); horizontalLineTo(15f); verticalLineTo(6f)
            }
        }
    }

    val ExternalOpen: ImageVector by lazy {
        buildIcon("ExternalOpen") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 13f); verticalLineTo(19f); arcTo(1.5f, 1.5f, 0f, false, true, 16.5f, 20.5f); horizontalLineTo(5f); arcTo(1.5f, 1.5f, 0f, false, true, 3.5f, 19f); verticalLineTo(7.5f); arcTo(1.5f, 1.5f, 0f, false, true, 5f, 6f); horizontalLineTo(11f)
                moveTo(15f, 3.5f); horizontalLineTo(20.5f); verticalLineTo(9f)
                moveTo(10f, 14f); lineTo(20f, 4f)
            }
        }
    }

    val StorageCylinder: ImageVector by lazy {
        buildIcon("StorageCylinder") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f); curveTo(17f, 3f, 20f, 4.3f, 20f, 6f); curveTo(20f, 7.7f, 17f, 9f, 12f, 9f); curveTo(7f, 9f, 4f, 7.7f, 4f, 6f); curveTo(4f, 4.3f, 7f, 3f, 12f, 3f)
                moveTo(4f, 6f); verticalLineTo(12f); curveTo(4f, 13.7f, 7f, 15f, 12f, 15f); curveTo(17f, 15f, 20f, 13.7f, 20f, 12f); verticalLineTo(6f)
                moveTo(4f, 12f); verticalLineTo(18f); curveTo(4f, 19.7f, 7f, 21f, 12f, 21f); curveTo(17f, 21f, 20f, 19.7f, 20f, 18f); verticalLineTo(12f)
            }
        }
    }

    val Clock: ImageVector by lazy {
        buildIcon("Clock") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 21f); arcTo(9f, 9f, 0f, true, true, 12f, 3f); arcTo(9f, 9f, 0f, true, true, 12f, 21f)
                moveTo(12f, 7f); verticalLineTo(12f); lineTo(15.5f, 14f)
            }
        }
    }

    val BookOpen: ImageVector by lazy {
        buildIcon("BookOpen") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 6f); curveTo(6f, 4f, 10f, 5f, 12f, 6.5f); curveTo(14f, 5f, 18f, 4f, 22f, 6f); verticalLineTo(19f); curveTo(18f, 17f, 14f, 18f, 12f, 19.5f); curveTo(10f, 18f, 6f, 17f, 2f, 19f); close()
                moveTo(12f, 6.5f); verticalLineTo(19.5f)
            }
        }
    }

    val Close: ImageVector by lazy {
        buildIcon("Close") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 6f); lineTo(6f, 18f)
                moveTo(6f, 6f); lineTo(18f, 18f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        buildIcon("ChevronRight") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 18f); lineTo(15f, 12f); lineTo(9f, 6f)
            }
        }
    }
}

/** Filter tab enum for Download Manager. */
private enum class DownloadFilterTab(val label: String) {
    ALL("All"),
    DOWNLOADING("Downloading"),
    QUEUED("Queued"),
    COMPLETED("Completed")
}

/**
 * Full-screen / dialog Download Manager built flawlessly based on Premium Anime Download Manager UI.
 */
@Composable
fun DownloadManagerScreen(
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val actionScope = rememberCoroutineScope()

    var downloads by remember { mutableStateOf<List<MediaDownloadRecord>>(emptyList()) }
    var storageUsedBytes by remember { mutableLongStateOf(0L) }
    var selectedTab by remember { mutableStateOf(DownloadFilterTab.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var searchActive by remember { mutableStateOf(false) }
    var showOptionsMenu by remember { mutableStateOf(false) }

    BackHandler(enabled = true) {
        if (searchActive) {
            searchActive = false
            searchQuery = ""
        } else {
            onDismiss()
        }
    }

    // Live update loop for download records and storage bytes
    LaunchedEffect(context) {
        var refreshCount = 0
        while (true) {
            val snapshot = withContext(Dispatchers.IO) {
                AndroidMediaDownloadManager.all(context) to if (refreshCount++ % 4 == 0) AndroidMediaDownloadManager.storageBytes(context) else null
            }
            downloads = snapshot.first
            snapshot.second?.let { storageUsedBytes = it }
            delay(800)
        }
    }

    // Calculate total system storage
    val (usedStorageGb, totalStorageGb, usedPercent) = remember(storageUsedBytes) {
        val stat = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val totalBytes = stat?.let { it.blockCountLong * it.blockSizeLong } ?: (128L * 1024L * 1024L * 1024L)
        val freeBytes = stat?.let { it.availableBlocksLong * it.blockSizeLong } ?: (96L * 1024L * 1024L * 1024L)
        val systemUsedBytes = (totalBytes - freeBytes).coerceAtLeast(storageUsedBytes)
        val usedGb = systemUsedBytes / (1024f * 1024f * 1024f)
        val totalGb = totalBytes / (1024f * 1024f * 1024f)
        val percent = if (totalBytes > 0) ((systemUsedBytes.toFloat() / totalBytes.toFloat()) * 100f).roundToInt() else 0
        Triple("%.1f".format(usedGb), "%.0f".format(totalGb), percent)
    }

    // Filter tasks based on search and selected tab
    val filteredDownloads = remember(downloads, searchQuery, selectedTab) {
        downloads.filter { item ->
            val matchesQuery = searchQuery.isBlank() ||
                item.mediaTitle.contains(searchQuery, ignoreCase = true) ||
                item.itemTitle.contains(searchQuery, ignoreCase = true)

            val matchesTab = when (selectedTab) {
                DownloadFilterTab.ALL -> true
                DownloadFilterTab.DOWNLOADING -> item.status == MediaDownloadStatus.DOWNLOADING || item.status == MediaDownloadStatus.QUEUED
                DownloadFilterTab.QUEUED -> item.status == MediaDownloadStatus.QUEUED || item.status == MediaDownloadStatus.WAITING_FOR_WIFI || item.status == MediaDownloadStatus.PAUSED || item.status == MediaDownloadStatus.FAILED
                DownloadFilterTab.COMPLETED -> item.status == MediaDownloadStatus.COMPLETED
            }
            matchesQuery && matchesTab
        }
    }

    val activeList = remember(filteredDownloads) {
        filteredDownloads.filter { it.status == MediaDownloadStatus.DOWNLOADING }
    }
    val queuedList = remember(filteredDownloads) {
        filteredDownloads.filter { it.status == MediaDownloadStatus.QUEUED || it.status == MediaDownloadStatus.WAITING_FOR_WIFI || it.status == MediaDownloadStatus.PAUSED || it.status == MediaDownloadStatus.FAILED }
    }
    val completedList = remember(filteredDownloads) {
        filteredDownloads.filter { it.status == MediaDownloadStatus.COMPLETED }
    }

    val activeCount = remember(downloads) { downloads.count { it.status == MediaDownloadStatus.DOWNLOADING } }
    val queuedCount = remember(downloads) { downloads.count { it.status == MediaDownloadStatus.QUEUED || it.status == MediaDownloadStatus.WAITING_FOR_WIFI || it.status == MediaDownloadStatus.PAUSED || it.status == MediaDownloadStatus.FAILED } }
    val completedCount = remember(downloads) { downloads.count { it.status == MediaDownloadStatus.COMPLETED } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PureBlack)
                .statusBarsPadding()
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Top Header Section
                DownloadManagerHeader(
                    searchActive = searchActive,
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    onToggleSearch = {
                        searchActive = !searchActive
                        if (!searchActive) searchQuery = ""
                    },
                    onClose = onDismiss,
                    showOptionsMenu = showOptionsMenu,
                    onToggleOptionsMenu = { showOptionsMenu = !showOptionsMenu },
                    onPauseAll = {
                        actionScope.launch(Dispatchers.IO) { AndroidMediaDownloadManager.pauseAll(context) }
                        showOptionsMenu = false
                    },
                    onResumeAll = {
                        actionScope.launch(Dispatchers.IO) { AndroidMediaDownloadManager.resumeAll(context) }
                        showOptionsMenu = false
                    },
                    onClearCompleted = {
                        actionScope.launch(Dispatchers.IO) { AndroidMediaDownloadManager.clearCompleted(context) }
                        showOptionsMenu = false
                    },
                    onOpenSettings = {
                        showOptionsMenu = false
                        onOpenSettings()
                    }
                )

                Spacer(Modifier.height(10.dp))

                // Category Filter Pills Bar (All, Downloading, Queued, Completed)
                DownloadFilterPillsRow(
                    selectedTab = selectedTab,
                    totalCount = downloads.size,
                    activeCount = activeCount,
                    queuedCount = queuedCount,
                    completedCount = completedCount,
                    onTabSelected = { selectedTab = it }
                )

                Spacer(Modifier.height(14.dp))

                // Scrollable Content
                val downloadListState = rememberLazyListState()
                LazyColumn(
                    state = downloadListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .appearanceScrollbar(downloadListState),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Active Downloads Section
                    if ((selectedTab == DownloadFilterTab.ALL || selectedTab == DownloadFilterTab.DOWNLOADING) && activeList.isNotEmpty()) {
                        item(key = "section_active") {
                            DownloadSectionHeader(
                                title = "Active Downloads",
                                actionText = if (activeCount > 0) "Pause All" else "Resume All",
                                actionIcon = DownloadManagerIcons.PauseCircle,
                                onActionClick = {
                                    actionScope.launch(Dispatchers.IO) {
                                        if (activeCount > 0) AndroidMediaDownloadManager.pauseAll(context)
                                        else AndroidMediaDownloadManager.resumeAll(context)
                                    }
                                }
                            )
                        }

                        items(activeList, key = { "active_${it.id}" }) { item ->
                            ActiveDownloadCard(
                                item = item,
                                onPauseResume = {
                                    actionScope.launch(Dispatchers.IO) {
                                        if (item.status == MediaDownloadStatus.DOWNLOADING) {
                                            AndroidMediaDownloadManager.pause(context, item.id)
                                        } else {
                                            AndroidMediaDownloadManager.resume(context, item.id)
                                        }
                                    }
                                }
                            )
                        }
                    }

                    // Download Queue Section
                    if ((selectedTab == DownloadFilterTab.ALL || selectedTab == DownloadFilterTab.QUEUED) && queuedList.isNotEmpty()) {
                        item(key = "section_queue") {
                            DownloadSectionHeader(
                                title = "Download Queue",
                                actionText = "Clear All",
                                actionIcon = DownloadManagerIcons.Trash,
                                onActionClick = {
                                    actionScope.launch(Dispatchers.IO) {
                                        queuedList.forEach { AndroidMediaDownloadManager.remove(context, it.id) }
                                    }
                                }
                            )
                        }

                        items(queuedList, key = { "queued_${it.id}" }) { item ->
                            QueuedDownloadCard(
                                item = item,
                                onPauseResume = {
                                    actionScope.launch(Dispatchers.IO) {
                                        if (item.status == MediaDownloadStatus.PAUSED || item.status == MediaDownloadStatus.FAILED) {
                                            AndroidMediaDownloadManager.resume(context, item.id)
                                        } else {
                                            AndroidMediaDownloadManager.pause(context, item.id)
                                        }
                                    }
                                },
                                onCancel = {
                                    actionScope.launch(Dispatchers.IO) {
                                        AndroidMediaDownloadManager.remove(context, item.id)
                                    }
                                }
                            )
                        }
                    }

                    // Recently Downloaded Section
                    if ((selectedTab == DownloadFilterTab.ALL || selectedTab == DownloadFilterTab.COMPLETED) && completedList.isNotEmpty()) {
                        item(key = "section_completed") {
                            DownloadSectionHeader(
                                title = "Recently Downloaded",
                                actionText = "View All",
                                actionIcon = DownloadManagerIcons.ChevronRight,
                                onActionClick = { selectedTab = DownloadFilterTab.COMPLETED }
                            )
                        }

                        items(completedList, key = { "completed_${it.id}" }) { item ->
                            CompletedDownloadCard(
                                item = item,
                                onOpen = {
                                    AndroidMediaDownloadManager.open(context, item)
                                },
                                onDelete = {
                                    actionScope.launch(Dispatchers.IO) {
                                        AndroidMediaDownloadManager.remove(context, item.id)
                                    }
                                }
                            )
                        }
                    }

                    // Empty State
                    if (filteredDownloads.isEmpty()) {
                        item(key = "empty_state") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(DarkCardSurface)
                                            .border(BorderStroke(1.dp, DarkCardBorder), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = DownloadManagerIcons.HeaderDownloadArrow,
                                            contentDescription = null,
                                            tint = SilverHighlight,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    Text(
                                        text = if (searchQuery.isNotBlank()) "No matching downloads" else "No downloads in queue",
                                        color = TextWhiteColor,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Add episodes or chapters from anime/manga detail pages.",
                                        color = TextMutedColor,
                                        fontSize = 12.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Storage Bar
                    item(key = "storage_card") {
                        StorageProgressCard(
                            usedGbText = usedStorageGb,
                            totalGbText = totalStorageGb,
                            usedPercent = usedPercent
                        )
                    }
                }
            }
        }
    }
}

/** Header bar with circle download icon badge, title, subtitle, search, and overflow options. */
@Composable
private fun DownloadManagerHeader(
    searchActive: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onToggleSearch: () -> Unit,
    onClose: () -> Unit,
    showOptionsMenu: Boolean,
    onToggleOptionsMenu: () -> Unit,
    onPauseAll: () -> Unit,
    onResumeAll: () -> Unit,
    onClearCompleted: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Back / Close button
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color(0xFF141418))
                .border(BorderStroke(1.dp, Color(0x33FFFFFF)), CircleShape)
                .silverTouchUp(onClick = onClose),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = DownloadManagerIcons.Close,
                contentDescription = "Close",
                tint = TextWhiteColor,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(Modifier.width(12.dp))

        if (searchActive) {
            // Expanded Search Bar
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(DarkCardSurface)
                    .border(BorderStroke(1.dp, GlowSilverBorder), RoundedCornerShape(22.dp))
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = DownloadManagerIcons.Search,
                        contentDescription = null,
                        tint = SilverHighlight,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(color = TextWhiteColor, fontSize = 14.sp),
                        cursorBrush = SolidColor(SilverHighlight),
                        modifier = Modifier.weight(1f),
                        decorationBox = { innerTextField ->
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search downloads...",
                                    color = TextMutedColor,
                                    fontSize = 14.sp
                                )
                            }
                            innerTextField()
                        }
                    )
                }
            }
        } else {
            // Circle Download Icon Badge (as pictured in design)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF24242A),
                                Color(0xFF0F0F13)
                            )
                        )
                    )
                    .border(BorderStroke(1.dp, GlowSilverBorder), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = DownloadManagerIcons.HeaderDownloadArrow,
                    contentDescription = null,
                    tint = SilverHighlight,
                    modifier = Modifier.size(17.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            // Title & Subtitle Column
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Download Manager",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextWhiteColor,
                    letterSpacing = (-0.5).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "— YOUR ANIME & MANGA DOWNLOADER",
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = SilverText,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        // Search Toggle Button
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color(0xFF141418))
                .border(BorderStroke(1.dp, Color(0x22FFFFFF)), CircleShape)
                .silverTouchUp(onClick = onToggleSearch),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = DownloadManagerIcons.Search,
                contentDescription = "Search",
                tint = TextWhiteColor,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(Modifier.width(6.dp))

        // Overflow Options Menu
        Box {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF141418))
                    .border(BorderStroke(1.dp, Color(0x22FFFFFF)), CircleShape)
                    .silverTouchUp(onClick = onToggleOptionsMenu),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = DownloadManagerIcons.MoreVert,
                    contentDescription = "Options",
                    tint = TextWhiteColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            DropdownMenu(
                expanded = showOptionsMenu,
                onDismissRequest = onToggleOptionsMenu,
                modifier = Modifier
                    .background(DarkCardSurface)
                    .border(BorderStroke(1.dp, DarkCardBorder), RoundedCornerShape(12.dp))
            ) {
                DropdownMenuItem(
                    text = { Text("Pause All", color = TextWhiteColor, fontSize = 13.sp) },
                    onClick = onPauseAll
                )
                DropdownMenuItem(
                    text = { Text("Resume All", color = TextWhiteColor, fontSize = 13.sp) },
                    onClick = onResumeAll
                )
                DropdownMenuItem(
                    text = { Text("Clear Completed", color = TextWhiteColor, fontSize = 13.sp) },
                    onClick = onClearCompleted
                )
                DropdownMenuItem(
                    text = { Text("Download Settings", color = SilverHighlight, fontSize = 13.sp, fontWeight = FontWeight.Bold) },
                    onClick = onOpenSettings
                )
            }
        }
    }
}

/** Horizontal Filter Pills Bar (All, Downloading, Queued, Completed) matching design. */
@Composable
private fun DownloadFilterPillsRow(
    selectedTab: DownloadFilterTab,
    totalCount: Int,
    activeCount: Int,
    queuedCount: Int,
    completedCount: Int,
    onTabSelected: (DownloadFilterTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .clip(CircleShape)
            .background(Color(0xFF0F0F14))
            .border(BorderStroke(1.dp, Color(0x22FFFFFF)), CircleShape)
            .padding(4.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterPillItem(
            tab = DownloadFilterTab.ALL,
            isSelected = selectedTab == DownloadFilterTab.ALL,
            count = totalCount,
            icon = DownloadManagerIcons.DownloadTabIcon,
            onSelect = { onTabSelected(DownloadFilterTab.ALL) }
        )

        FilterPillItem(
            tab = DownloadFilterTab.DOWNLOADING,
            isSelected = selectedTab == DownloadFilterTab.DOWNLOADING,
            count = activeCount,
            icon = DownloadManagerIcons.PlayTabIcon,
            onSelect = { onTabSelected(DownloadFilterTab.DOWNLOADING) }
        )

        FilterPillItem(
            tab = DownloadFilterTab.QUEUED,
            isSelected = selectedTab == DownloadFilterTab.QUEUED,
            count = queuedCount,
            icon = DownloadManagerIcons.QueuedHourglass,
            onSelect = { onTabSelected(DownloadFilterTab.QUEUED) }
        )

        FilterPillItem(
            tab = DownloadFilterTab.COMPLETED,
            isSelected = selectedTab == DownloadFilterTab.COMPLETED,
            count = completedCount,
            icon = DownloadManagerIcons.CheckCircle,
            onSelect = { onTabSelected(DownloadFilterTab.COMPLETED) }
        )
    }
}

@Composable
private fun FilterPillItem(
    tab: DownloadFilterTab,
    isSelected: Boolean,
    count: Int,
    icon: ImageVector,
    onSelect: () -> Unit
) {
    val pillBackground by animateColorAsState(
        targetValue = if (isSelected) Color(0xFF22222A) else Color.Transparent,
        animationSpec = tween(180),
        label = "pillBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (isSelected) TextWhiteColor else TextMutedColor,
        animationSpec = tween(180),
        label = "pillText"
    )

    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(pillBackground)
            .then(
                if (isSelected) Modifier.border(BorderStroke(1.dp, GlowSilverBorder), CircleShape)
                else Modifier
            )
            .silverTouchUp(onClick = onSelect)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) SilverHighlight else TextMutedColor,
                modifier = Modifier.size(15.dp)
            )

            Text(
                text = tab.label,
                color = textColor,
                fontSize = 12.5.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            )

            if (count > 0) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isSelected) Color(0x33FFFFFF) else Color(0x1AFFFFFF))
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = count.toString(),
                        color = if (isSelected) TextWhiteColor else TextMutedColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/** Section header row with vertical silver accent bar `| Title` and right action button. */
@Composable
private fun DownloadSectionHeader(
    title: String,
    actionText: String? = null,
    actionIcon: ImageVector? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Vertical Silver Accent Line `|`
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(15.dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(SilverHighlight)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                color = TextWhiteColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp
            )
        }

        if (actionText != null && onActionClick != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .silverTouchUp(onClick = onActionClick)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = actionText,
                    color = SilverText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                if (actionIcon != null) {
                    Icon(
                        imageVector = actionIcon,
                        contentDescription = null,
                        tint = SilverHighlight,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

/**
 * Active Download Card (e.g., Solo Leveling)
 * Features thumbnail, title, chapter, speed/MB stats, horizontal progress line, circular percentage ring, and pause button.
 */
@Composable
private fun ActiveDownloadCard(
    item: MediaDownloadRecord,
    onPauseResume: () -> Unit
) {
    val progressPercent = item.progress.coerceIn(0f, 100f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(DarkCardSurface)
            .border(BorderStroke(1.dp, DarkCardBorder), RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail Image
            DownloadItemThumbnail(
                coverUrl = item.coverUrl,
                title = item.mediaTitle,
                sizeDp = 72
            )

            Spacer(Modifier.width(12.dp))

            // Center Column with Title, Subtitle, Stats, and Progress Bar
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.mediaTitle,
                    color = TextWhiteColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${if (item.kind == MediaDownloadKind.VIDEO) "Episode" else "Chapter"} ${item.itemNumber}",
                    color = TextMutedColor,
                    fontSize = 12.sp,
                    maxLines = 1
                )

                // Stats row (Book/Video icon + downloaded size/speed)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (item.kind == MediaDownloadKind.CHAPTER) DownloadManagerIcons.BookOpen else DownloadManagerIcons.PlayTabIcon,
                        contentDescription = null,
                        tint = SilverText,
                        modifier = Modifier.size(12.dp)
                    )

                    val downloadedMb = item.downloadedBytes / (1024f * 1024f)
                    val statsString = if (downloadedMb > 0f) {
                        "%.1f MB downloaded".format(downloadedMb)
                    } else {
                        "Downloading…"
                    }

                    Text(
                        text = statsString,
                        color = TextMutedColor,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }

                Spacer(Modifier.height(2.dp))

                // Sleek Horizontal Progress Line
                LinearProgressIndicator(
                    progress = { progressPercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .clip(CircleShape),
                    color = SilverHighlight,
                    trackColor = Color(0x33FFFFFF)
                )
            }

            Spacer(Modifier.width(12.dp))

            // Right Circular Progress Ring & Pause Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Circular Ring Indicator with Percentage text
                CircularPercentRing(
                    percent = progressPercent.roundToInt(),
                    sizeDp = 44
                )

                // Pause / Resume Icon Button
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1B1B20))
                        .border(BorderStroke(1.dp, Color(0x33FFFFFF)), CircleShape)
                        .silverTouchUp(onClick = onPauseResume),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (item.status == MediaDownloadStatus.DOWNLOADING) DownloadManagerIcons.PauseIcon else DownloadManagerIcons.PlayTabIcon,
                        contentDescription = "Pause",
                        tint = TextWhiteColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Queued Download Card (e.g. The Apothecary Diaries, Jujutsu Kaisen)
 */
@Composable
private fun QueuedDownloadCard(
    item: MediaDownloadRecord,
    onPauseResume: () -> Unit,
    onCancel: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(DarkCardSurface)
            .border(BorderStroke(1.dp, DarkCardBorder), RoundedCornerShape(18.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail
            DownloadItemThumbnail(
                coverUrl = item.coverUrl,
                title = item.mediaTitle,
                sizeDp = 64
            )

            Spacer(Modifier.width(12.dp))

            // Text Info
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = item.mediaTitle,
                    color = TextWhiteColor,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${if (item.kind == MediaDownloadKind.VIDEO) "Episode" else "Chapter"} ${item.itemNumber}",
                    color = TextMutedColor,
                    fontSize = 12.sp,
                    maxLines = 1
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = DownloadManagerIcons.Clock,
                        contentDescription = null,
                        tint = TextMutedColor,
                        modifier = Modifier.size(12.dp)
                    )

                    val statusMsg = when (item.status) {
                        MediaDownloadStatus.WAITING_FOR_WIFI -> "Waiting for Wi-Fi..."
                        MediaDownloadStatus.PAUSED -> item.error?.let { "Paused · $it" } ?: "Paused"
                        MediaDownloadStatus.FAILED -> item.error?.let { "Failed · $it" } ?: "Failed to download"
                        else -> "Waiting for download..."
                    }

                    Text(
                        text = statusMsg,
                        color = if (item.status == MediaDownloadStatus.FAILED) Color(0xFFFF7A7A) else TextMutedColor,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            // Resume/Pause Action Button
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF18181D))
                    .border(BorderStroke(1.dp, Color(0x22FFFFFF)), CircleShape)
                    .silverTouchUp(onClick = onPauseResume),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = DownloadManagerIcons.HeaderDownloadArrow,
                    contentDescription = "Queue action",
                    tint = SilverHighlight,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(Modifier.width(6.dp))

            // Remove/Cancel Action Button
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF18181D))
                    .border(BorderStroke(1.dp, Color(0x22FFFFFF)), CircleShape)
                    .silverTouchUp(onClick = onCancel),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = DownloadManagerIcons.Trash,
                    contentDescription = "Cancel task",
                    tint = Color(0xFFFF7A7A),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Completed Download Card (e.g. Demon Slayer, Attack on Titan, Chainsaw Man)
 */
@Composable
private fun CompletedDownloadCard(
    item: MediaDownloadRecord,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(DarkCardSurface)
            .border(BorderStroke(1.dp, DarkCardBorder), RoundedCornerShape(18.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail
            DownloadItemThumbnail(
                coverUrl = item.coverUrl,
                title = item.mediaTitle,
                sizeDp = 64
            )

            Spacer(Modifier.width(12.dp))

            // Text Info
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = item.mediaTitle,
                    color = TextWhiteColor,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${if (item.kind == MediaDownloadKind.VIDEO) "Episode" else "Chapter"} ${item.itemNumber}",
                    color = TextMutedColor,
                    fontSize = 12.sp,
                    maxLines = 1
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = DownloadManagerIcons.CheckCircle,
                        contentDescription = null,
                        tint = SilverHighlight,
                        modifier = Modifier.size(12.dp)
                    )

                    val fileSizeMb = item.downloadedBytes / (1024f * 1024f)
                    val sizeString = if (fileSizeMb > 0f) "%.1f MB".format(fileSizeMb) else "Offline ready"

                    Text(
                        text = "Downloaded • $sizeString",
                        color = SilverText,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            // External Open / Play Button
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF18181D))
                    .border(BorderStroke(1.dp, Color(0x22FFFFFF)), CircleShape)
                    .silverTouchUp(onClick = onOpen),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = DownloadManagerIcons.ExternalOpen,
                    contentDescription = "Open",
                    tint = SilverHighlight,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(Modifier.width(6.dp))

            // More options menu
            Box {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF18181D))
                        .border(BorderStroke(1.dp, Color(0x22FFFFFF)), CircleShape)
                        .silverTouchUp(onClick = { showMenu = !showMenu }),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = DownloadManagerIcons.MoreVert,
                        contentDescription = "More",
                        tint = TextWhiteColor,
                        modifier = Modifier.size(16.dp)
                    )
                }

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    modifier = Modifier
                        .background(DarkCardSurface)
                        .border(BorderStroke(1.dp, DarkCardBorder), RoundedCornerShape(12.dp))
                ) {
                    DropdownMenuItem(
                        text = { Text("Open / Play", color = TextWhiteColor, fontSize = 13.sp) },
                        onClick = {
                            showMenu = false
                            onOpen()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Remove Download", color = Color(0xFFFF7A7A), fontSize = 13.sp) },
                        onClick = {
                            showMenu = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

/** Storage Card at bottom showing database storage cylinder icon, GB used/total, and percentage bar. */
@Composable
private fun StorageProgressCard(
    usedGbText: String,
    totalGbText: String,
    usedPercent: Int
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(DarkCardSurface)
            .border(BorderStroke(1.dp, DarkCardBorder), RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Storage Cylinder Icon
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF18181D))
                    .border(BorderStroke(1.dp, Color(0x33FFFFFF)), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = DownloadManagerIcons.StorageCylinder,
                    contentDescription = null,
                    tint = SilverHighlight,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(Modifier.width(14.dp))

            // Center Column
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Storage",
                    color = TextMutedColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )

                Text(
                    text = "$usedGbText GB / $totalGbText GB",
                    color = TextWhiteColor,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(2.dp))

                // Progress line
                LinearProgressIndicator(
                    progress = { (usedPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape),
                    color = SilverHighlight,
                    trackColor = Color(0x33FFFFFF)
                )
            }

            Spacer(Modifier.width(12.dp))

            // Percentage Text + Chevron Right
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "$usedPercent%",
                    color = TextWhiteColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Icon(
                    imageVector = DownloadManagerIcons.ChevronRight,
                    contentDescription = null,
                    tint = TextMutedColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/** Circular Ring showing download percentage arc with centered percent text. */
@Composable
private fun CircularPercentRing(
    percent: Int,
    sizeDp: Int = 44
) {
    Box(
        modifier = Modifier.size(sizeDp.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 3.5.dp.toPx()
            // Track arc
            drawArc(
                color = Color(0x2AFFFFFF),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            // Progress arc
            val sweep = (percent.coerceIn(0, 100) / 100f) * 360f
            drawArc(
                color = SilverHighlight,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        Text(
            text = "$percent%",
            color = TextWhiteColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

/** Cover image thumbnail with dark fallback when URL is empty. */
@Composable
private fun DownloadItemThumbnail(
    coverUrl: String?,
    title: String,
    sizeDp: Int
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF1A1A22))
            .border(BorderStroke(1.dp, Color(0x22FFFFFF)), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (!coverUrl.isNullOrBlank()) {
            AsyncImage(
                model = coverUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Initial Tile Fallback
            Text(
                text = title.firstOrNull()?.uppercase() ?: "✦",
                color = SilverHighlight,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
