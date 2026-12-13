package com.crimson.touch.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.activity.compose.BackHandler
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crimson.touch.CrashReporter
import com.crimson.touch.CrashReportData

@Composable
fun CrashReportScreen(report: String, onContinue: () -> Unit) {
    val context = LocalContext.current
    val data = remember(report) { CrashReporter.parse(report, context) }

    BackHandler {
        CrashReporter.clear(context)
        onContinue()
    }

    var isDetailsExpanded by remember { mutableStateOf(true) }
    var isInfoExpanded by remember { mutableStateOf(false) }
    var shareEnabled by remember { mutableStateOf(true) }
    var showMenu by remember { mutableStateOf(false) }

    // Animated Silver Shimmer for Send Report button
    val infiniteTransition = rememberInfiniteTransition(label = "silver_shimmer")
    val shimmerProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_progress"
    )

    val silverGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF333333),
            Color(0xFF777777),
            Color(0xFFCCCCCC),
            Color(0xFFFFFFFF),
            Color(0xFFCCCCCC),
            Color(0xFF777777),
            Color(0xFF333333),
        ),
        start = Offset(1200f * shimmerProgress - 400f, 0f),
        end = Offset(1200f * shimmerProgress + 300f, 400f)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    CrashReporter.clear(context)
                    onContinue()
                }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                Row {
                    IconButton(onClick = {
                        CrashReporter.clear(context)
                        onContinue()
                    }) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Delete",
                            tint = Color.White
                        )
                    }

                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More",
                                tint = Color.White
                            )
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier.background(Color(0xFF1E1E1E))
                        ) {
                            DropdownMenuItem(
                                text = { Text("Copy raw logcat", color = Color.White) },
                                onClick = {
                                    showMenu = false
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Crash Log", data.stackTrace))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Clear & Dismiss", color = Color.White) },
                                onClick = {
                                    showMenu = false
                                    CrashReporter.clear(context)
                                    onContinue()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Graphic Illustration with Orbit and Warning Icon
            Box(
                modifier = Modifier
                    .size(200.dp, 130.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f

                    // Draw Orbit Ring rotated
                    rotate(degrees = -22f, pivot = Offset(cx, cy)) {
                        drawOval(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF333333),
                                    Color(0xFF888888),
                                    Color(0xFFE0E0E0),
                                    Color(0xFF555555),
                                    Color(0xFF222222)
                                )
                            ),
                            topLeft = Offset(cx - 85.dp.toPx(), cy - 45.dp.toPx()),
                            size = Size(170.dp.toPx(), 90.dp.toPx()),
                            style = Stroke(width = 1.5.dp.toPx())
                        )

                        // Sparkle star at top right of orbit
                        val starX = cx + 62.dp.toPx()
                        val starY = cy - 26.dp.toPx()
                        val r = 5.dp.toPx()
                        val starPath = Path().apply {
                            moveTo(starX, starY - r * 1.5f)
                            quadraticTo(starX, starY, starX + r * 1.5f, starY)
                            quadraticTo(starX, starY, starX, starY + r * 1.5f)
                            quadraticTo(starX, starY, starX - r * 1.5f, starY)
                            quadraticTo(starX, starY, starX, starY - r * 1.5f)
                            close()
                        }
                        drawPath(starPath, color = Color.White)
                    }

                    // Inner circle outline
                    drawCircle(
                        color = Color(0xFF1E1E1E),
                        radius = 42.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                // Centered Warning Triangle Icon
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(46.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Title
            Text(
                text = "Crash Report",
                modifier = Modifier,
                style = MaterialTheme.typography.headlineMedium.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Subtitle
            Text(
                text = "Something went wrong. Help us improve the app\nby sharing this crash report.",
                modifier = Modifier,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = Color(0xFF9E9E9E),
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Metadata Card
            MetadataCard(data = data)

            Spacer(modifier = Modifier.height(14.dp))

            // Crash Details Accordion Card
            CrashDetailsCard(
                data = data,
                isExpanded = isDetailsExpanded,
                onToggleExpand = { isDetailsExpanded = !isDetailsExpanded }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Additional Info Accordion Card
            AdditionalInfoCard(
                data = data,
                isExpanded = isInfoExpanded,
                onToggleExpand = { isInfoExpanded = !isInfoExpanded }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Share Report Card
            ShareReportCard(
                enabled = shareEnabled,
                onToggle = { shareEnabled = it }
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Send Report Button with Animated Shimmer Silver Effect
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(CircleShape)
                    .background(Color.Black)
                    .border(1.5.dp, silverGradient, CircleShape)
                    .clickable {
                        val fullText = buildString {
                            appendLine("Crimson Touch Crash Report")
                            appendLine("Time: ${data.timestamp}")
                            appendLine("App Version: ${data.appVersion}")
                            appendLine("Android Version: ${data.androidVersion}")
                            appendLine("Device: ${data.device}")
                            appendLine("Exception: ${data.exceptionType}")
                            appendLine("Message: ${data.message}")
                            appendLine("\nStack Trace:\n${data.stackTrace}")
                        }

                        if (shareEnabled) {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Crimson Touch Crash Report")
                                putExtra(Intent.EXTRA_TEXT, fullText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Crash Report"))
                        } else {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Crimson Touch Crash Report", fullText))
                        }

                        CrashReporter.clear(context)
                        onContinue()
                    },
                contentAlignment = Alignment.Center
            ) {
                // Subtle silver sheen overlay on button surface
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0x22FFFFFF),
                                    Color.Transparent
                                ),
                                start = Offset(1200f * shimmerProgress - 400f, 0f),
                                end = Offset(1200f * shimmerProgress + 200f, 300f)
                            )
                        )
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Send Report",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Close Button
            Text(
                text = "Close",
                style = MaterialTheme.typography.labelLarge.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp
                ),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable {
                        CrashReporter.clear(context)
                        onContinue()
                    }
                    .padding(horizontal = 24.dp, vertical = 8.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun MetadataCard(data: CrashReportData) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0D0D0D))
            .border(1.dp, Color(0xFF222222), RoundedCornerShape(16.dp))
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            MetadataRow(
                icon = Icons.Outlined.CalendarToday,
                label = "Occurred On",
                value = data.timestamp
            )
            MetadataRow(
                icon = Icons.Outlined.Apps,
                label = "App Version",
                value = data.appVersion
            )
            MetadataRow(
                icon = Icons.Outlined.Android,
                label = "Android Version",
                value = data.androidVersion
            )
            MetadataRow(
                icon = Icons.Outlined.Smartphone,
                label = "Device",
                value = data.device
            )
        }
    }
}

@Composable
private fun MetadataRow(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFF9E9E9E),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF9E9E9E))
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = Color.White,
                fontWeight = FontWeight.Medium
            )
        )
    }
}

@Composable
private fun CrashDetailsCard(
    data: CrashReportData,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0D0D0D))
            .border(1.dp, Color(0xFF222222), RoundedCornerShape(16.dp))
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() }
                    .padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Crash Details",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HorizontalDivider(color = Color(0xFF1E1E1E))

                    // Exception Type
                    Column {
                        Text(
                            text = "Exception Type",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF9E9E9E))
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = data.exceptionType,
                            style = MaterialTheme.typography.bodyMedium.copy(color = Color.White)
                        )
                    }

                    // Message
                    Column {
                        Text(
                            text = "Message",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF9E9E9E))
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = data.message,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = Color.White,
                                lineHeight = 20.sp
                            )
                        )
                    }

                    // Stack Trace
                    Column {
                        Text(
                            text = "Stack Trace",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF9E9E9E))
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF050505))
                                .border(1.dp, Color(0xFF1A1A1A), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = data.stackTrace.trim(),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = Color(0xFFCCCCCC),
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 17.sp
                                ),
                                maxLines = 14
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdditionalInfoCard(
    data: CrashReportData,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0D0D0D))
            .border(1.dp, Color(0xFF222222), RoundedCornerShape(16.dp))
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() }
                    .padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Additional Info",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = "View device and app information",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF9E9E9E))
                        )
                    }
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = Color(0xFF1E1E1E))

                    MetadataRow(
                        icon = Icons.Outlined.Info,
                        label = "Thread",
                        value = data.threadName
                    )
                    MetadataRow(
                        icon = Icons.Outlined.Info,
                        label = "Architecture",
                        value = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
                    )
                    MetadataRow(
                        icon = Icons.Outlined.Info,
                        label = "SDK Level",
                        value = "API ${Build.VERSION.SDK_INT}"
                    )
                }
            }
        }
    }
}

@Composable
private fun ShareReportCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0D0D0D))
            .border(1.dp, Color(0xFF222222), RoundedCornerShape(16.dp))
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Share Report",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = "Send this report to help us fix the issue",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF9E9E9E))
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Color(0xFF444444),
                    uncheckedThumbColor = Color(0xFF888888),
                    uncheckedTrackColor = Color(0xFF1A1A1A),
                    uncheckedBorderColor = Color(0xFF333333)
                )
            )
        }
    }
}

@Preview
@Composable
fun CrashReportScreenPreview() {
    val sampleReport = """
        {
            "timestamp": "Dec 10, 2026 • 9:41 PM",
            "appVersion": "1.0.0 (Build 100)",
            "androidVersion": "Android 16",
            "device": "Pixel 9",
            "exceptionType": "java.lang.NullPointerException",
            "message": "Attempt to invoke virtual method 'onAnime()' on a null object reference",
            "stackTrace": "at com.crimson.touch.ui.AnimePage.onCreate(AnimePage.kt:87)\nat android.app.Activity.performCreate(Activity.java:9001)\nat android.app.ActivityThread.handleCreateService(ActivityThread.java:3370)\n...",
            "threadName": "main"
        }
    """.trimIndent()
    CrashReportScreen(report = sampleReport, onContinue = {})
}
