package com.crimson.touch.ui.components

import android.animation.ValueAnimator
import android.content.Context
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.crimson.touch.ui.theme.Silver
import com.crimson.touch.ui.theme.SilverBright
import com.crimson.touch.ui.theme.reducedMotionEnabled
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val StardustWhite = Color(0xFFFFFFFF)
private val StardustSilver get() = Silver
private const val RefreshThresholdDp = 80f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SilverPullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    completionRequested: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val state = rememberPullToRefreshState()
    var refreshWasRequested by remember { mutableStateOf(false) }
    var showingCompletion by remember { mutableStateOf(false) }
    val reducedMotion = rememberReducedMotion()

    LaunchedEffect(isRefreshing, completionRequested) {
        if (isRefreshing && (completionRequested || refreshWasRequested)) {
            refreshWasRequested = true
            showingCompletion = false
        } else if (!isRefreshing && refreshWasRequested) {
            refreshWasRequested = false
            showingCompletion = true
            delay(1_100L)
            showingCompletion = false
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            refreshWasRequested = true
            onRefresh()
        },
        modifier = modifier,
        state = state,
        indicator = {
            SilverRefreshIndicator(
                state = state,
                isRefreshing = isRefreshing,
                showingCompletion = showingCompletion,
                reducedMotion = reducedMotion
            )
        },
        content = content
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun BoxScope.SilverRefreshIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    showingCompletion: Boolean,
    reducedMotion: Boolean
) {
    val pullFraction = state.distanceFraction.coerceIn(0f, 1.25f)
    val visibleFraction = if (showingCompletion) 1f else pullFraction

    if (isRefreshing && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "silver_refresh")
        val orbitAngle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "silver_orbit"
        )
        val shimmer by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "silver_shimmer"
        )
        SilverRefreshArt(
            isRefreshing = true,
            showingCompletion = false,
            visibleFraction = visibleFraction,
            orbitAngle = orbitAngle,
            shimmer = shimmer,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    } else {
        val scatter by animateFloatAsState(
            targetValue = if (showingCompletion && !reducedMotion) 1f else 0f,
            animationSpec = tween(durationMillis = 560, easing = LinearEasing),
            label = "silver_scatter"
        )
        if (isRefreshing || pullFraction > 0.01f || showingCompletion) {
            SilverRefreshArt(
                isRefreshing = isRefreshing,
                showingCompletion = showingCompletion,
                visibleFraction = visibleFraction,
                orbitAngle = 0f,
                shimmer = if (reducedMotion) 0.45f else scatter,
                scatter = if (reducedMotion && showingCompletion) 1f else scatter,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BoxScope.SilverRefreshArt(
    isRefreshing: Boolean,
    showingCompletion: Boolean,
    visibleFraction: Float,
    orbitAngle: Float,
    shimmer: Float,
    scatter: Float = 0f,
    modifier: Modifier = Modifier
) {
    val label = when {
        showingCompletion -> "Updated"
        isRefreshing -> "Refreshing…"
        else -> ""
    }
    Box(
        modifier = modifier
            .width(92.dp)
            .height(76.dp)
            .graphicsLayer {
                translationY = visibleFraction * RefreshThresholdDp.dp.toPx() - size.height / 2f
            }
            .semantics { stateDescription = label.ifEmpty { "Pulling to refresh" } }
    ) {
        Canvas(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(58.dp)) {
            val center = Offset(size.width / 2f, 26.dp.toPx())
            val fraction = visibleFraction.coerceIn(0f, 1f)
            val sparkleRadius = 11.dp.toPx()
            val glowRadius = if (isRefreshing || showingCompletion) 25.dp.toPx() else 17.dp.toPx()
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(StardustWhite.copy(alpha = if (isRefreshing) 0.12f else 0.075f), Color.Transparent),
                    center = center,
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = center
            )

            when {
                showingCompletion -> {
                    drawScatter(center, scatter)
                    drawSilverStar(
                        center = center,
                        radius = sparkleRadius * (1f - scatter * 0.22f),
                        alpha = (1f - scatter * 0.68f).coerceIn(0.2f, 1f),
                        rotation = 0f,
                        shimmer = shimmer
                    )
                }
                isRefreshing -> {
                    drawOrbit(center, orbitAngle, sparkleRadius, shimmer)
                }
                else -> {
                    drawPullRipples(center, fraction)
                    val appear = ((fraction - 0.08f) / 0.52f).coerceIn(0f, 1f)
                    if (appear > 0f) {
                        val streakTop = center.y - (sparkleRadius * (1.5f + appear * 0.65f))
                        drawLine(
                            StardustSilver.copy(alpha = 0.26f * appear),
                            Offset(center.x, streakTop),
                            Offset(center.x, center.y - sparkleRadius * appear),
                            strokeWidth = 0.7.dp.toPx()
                        )
                        drawSilverStar(center, sparkleRadius * appear, 0.92f * appear, 0f, shimmer)
                    }
                }
            }
        }

        if (label.isNotEmpty()) {
            if (showingCompletion) {
                Row(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, color = StardustWhite, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    Canvas(Modifier.padding(start = 6.dp).size(14.dp)) {
                        val stroke = 1.2.dp.toPx()
                        drawCircle(StardustWhite.copy(alpha = 0.86f), style = Stroke(stroke))
                        val check = Path().apply {
                            moveTo(size.width * 0.27f, size.height * 0.53f)
                            lineTo(size.width * 0.44f, size.height * 0.68f)
                            lineTo(size.width * 0.75f, size.height * 0.34f)
                        }
                        drawPath(check, StardustWhite, style = Stroke(width = stroke))
                    }
                }
            } else {
                Text(
                    text = label,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    color = StardustWhite,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPullRipples(center: Offset, fraction: Float) {
    val progress = fraction.coerceIn(0f, 1f)
    val expansion = (progress * 1.4f).coerceIn(0f, 1f)
    val y = center.y + 12.dp.toPx()
    val baseAlpha = (0.2f + progress * 0.18f).coerceAtMost(0.4f)
    listOf(0f, 1f).forEach { ring ->
        val radiusX = (12f + expansion * 11f + ring * 6f).dp.toPx()
        val radiusY = (3f + expansion * 2.2f + ring * 1.4f).dp.toPx()
        drawOval(
            color = StardustSilver.copy(alpha = baseAlpha * (if (ring == 0f) 1f else 0.74f)),
            topLeft = Offset(center.x - radiusX, y - radiusY),
            size = androidx.compose.ui.geometry.Size(radiusX * 2f, radiusY * 2f),
            style = Stroke(width = 0.8.dp.toPx())
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawOrbit(
    center: Offset,
    angle: Float,
    starRadius: Float,
    shimmer: Float
) {
    val orbitX = 24.dp.toPx()
    val orbitY = 8.dp.toPx()
    rotate(degrees = -13f, pivot = center) {
        drawOval(
            color = StardustSilver.copy(alpha = 0.38f),
            topLeft = Offset(center.x - orbitX, center.y - orbitY),
            size = androidx.compose.ui.geometry.Size(orbitX * 2f, orbitY * 2f),
            style = Stroke(width = 0.75.dp.toPx())
        )
    }
    val radians = angle * (PI.toFloat() / 180f)
    val particleAngles = listOf(radians, radians + 2.45f, radians + 4.5f)
    particleAngles.forEachIndexed { index, particleAngle ->
        val x = orbitX * cos(particleAngle)
        val y = orbitY * sin(particleAngle)
        val position = Offset(center.x + x, center.y + y)
        if (index == 0) {
            drawCircle(StardustWhite.copy(alpha = 0.9f), radius = 1.7.dp.toPx(), center = position)
        } else {
            drawSilverStar(position, 2.6.dp.toPx(), 0.78f, particleAngle * 16f, shimmer)
        }
    }
    drawSilverStar(center, starRadius, 0.96f, 0f, shimmer)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawScatter(center: Offset, amount: Float) {
    val progress = amount.coerceIn(0f, 1f)
    val startRadius = 8.dp.toPx()
    val travel = 14.dp.toPx() * progress
    val directions = listOf(-140f, -40f, 35f, 145f)
    directions.forEachIndexed { index, degrees ->
        val radians = degrees * (PI.toFloat() / 180f)
        val distance = startRadius + travel + (index % 2) * 3.dp.toPx()
        val position = Offset(
            center.x + cos(radians) * distance,
            center.y + sin(radians) * distance
        )
        val alpha = (0.75f * (1f - progress * 0.58f)).coerceIn(0.12f, 0.75f)
        drawSilverStar(position, (2.7f - progress * 0.6f).dp.toPx(), alpha, 0f, 0.45f)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSilverStar(
    center: Offset,
    radius: Float,
    alpha: Float,
    rotation: Float,
    shimmer: Float
) {
    if (radius <= 0f || alpha <= 0f) return
    val horizontal = radius * 0.98f
    val vertical = radius * 1.4f
    val path = Path().apply {
        moveTo(center.x, center.y - vertical)
        cubicTo(center.x + radius * 0.18f, center.y - radius * 0.18f, center.x + radius * 0.18f, center.y - radius * 0.18f, center.x + horizontal, center.y)
        cubicTo(center.x + radius * 0.18f, center.y + radius * 0.18f, center.x + radius * 0.18f, center.y + radius * 0.18f, center.x, center.y + vertical)
        cubicTo(center.x - radius * 0.18f, center.y + radius * 0.18f, center.x - radius * 0.18f, center.y + radius * 0.18f, center.x - horizontal, center.y)
        cubicTo(center.x - radius * 0.18f, center.y - radius * 0.18f, center.x - radius * 0.18f, center.y - radius * 0.18f, center.x, center.y - vertical)
        close()
    }
    val highlight = (0.32f + shimmer * 0.34f).coerceIn(0.25f, 0.75f)
    val metallicSilver = SilverBright
    val metallic = Brush.linearGradient(
        colorStops = arrayOf(
            0f to metallicSilver.copy(alpha = alpha),
            highlight to StardustWhite.copy(alpha = alpha),
            1f to metallicSilver.copy(alpha = alpha)
        ),
        start = Offset(center.x - radius, center.y - vertical),
        end = Offset(center.x + radius, center.y + vertical)
    )
    rotate(rotation, pivot = center) {
        drawPath(path = path, brush = metallic)
    }
}

@Composable
private fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    val disabledState = remember(context) { mutableStateOf(systemAnimationsDisabled(context)) }
    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                disabledState.value = systemAnimationsDisabled(context)
            }
        }
        context.contentResolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
            false,
            observer
        )
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }
    return disabledState.value || reducedMotionEnabled
}

private fun systemAnimationsDisabled(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        !ValueAnimator.areAnimatorsEnabled()
    } else {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) <= 0f
    }
