package com.crimson.touch.ui.setup

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crimson.touch.ui.theme.Muted
import com.crimson.touch.ui.theme.Silver
import com.crimson.touch.ui.theme.SilverBright
import com.crimson.touch.ui.theme.rememberSubtleSilverShimmer
import com.crimson.touch.core.ui.theme.rememberReducedMotionFloat

@Composable
internal fun SetupPhaseHeader(
    step: Int,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onStepClick: (Int) -> Unit = {},
) {
    val line1To2Progress by animateFloatAsState(
        targetValue = if (step >= 2) 1f else 0f,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "line1-2-progress",
    )
    val line2To3Progress by animateFloatAsState(
        targetValue = if (step >= 3) 1f else 0f,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "line2-3-progress",
    )

    Row(
        Modifier.fillMaxWidth().height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "←",
            Modifier.width(36.dp).clip(CircleShape).clickable(onClick = onBack).padding(2.dp),
            color = SilverBright,
            fontSize = 22.sp,
        )

        Row(
            Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            (1..3).forEach { number ->
                val done = number < step
                val current = number == step
                val pulse = if (current) rememberReducedMotionFloat(
                    initialValue = 0.88f,
                    targetValue = 1.12f,
                    durationMillis = 900,
                    repeatMode = RepeatMode.Reverse,
                    label = "active-step-pulse-value-$number",
                ) else 1f

                val dotWidth by animateDpAsState(
                    targetValue = if (current) 26.dp else 18.dp,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = 350f),
                    label = "dot-width-$number",
                )
                val dotScale by animateFloatAsState(
                    targetValue = if (current) 1.1f else 1.0f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = 350f),
                    label = "dot-scale-$number",
                )
                val circleBgColor by animateColorAsState(
                    targetValue = if (done) SilverBright else Color(0xFF000000),
                    animationSpec = tween(300),
                    label = "circle-bg-$number",
                )
                val circleBorderColor by animateColorAsState(
                    targetValue = if (done || current) SilverBright else Color(0xFF333842),
                    animationSpec = tween(300),
                    label = "circle-border-$number",
                )
                val checkAlpha by animateFloatAsState(
                    targetValue = if (done) 1f else 0f,
                    animationSpec = tween(250),
                    label = "check-alpha-$number",
                )

                Box(
                    Modifier.padding(horizontal = 2.dp).width(if (current) 36.dp else 22.dp).height(28.dp)
                        .clip(CircleShape).clickable { onStepClick(number) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (current) {
                        Box(
                            Modifier.width(34.dp).height(25.dp).graphicsLayer(scaleX = pulse, scaleY = pulse, alpha = 0.16f)
                                .border(1.dp, SilverBright, CircleShape),
                        )
                    }
                    Box(
                        Modifier.height(if (current) 22.dp else 18.dp).width(dotWidth)
                            .graphicsLayer(scaleX = dotScale, scaleY = dotScale)
                            .clip(CircleShape)
                            .background(circleBgColor)
                            .border(1.5.dp, circleBorderColor, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (done) {
                            Canvas(Modifier.size(10.dp).graphicsLayer(alpha = checkAlpha)) {
                                drawLine(
                                    color = Color.Black,
                                    start = Offset(size.width * 0.12f, size.height * 0.54f),
                                    end = Offset(size.width * 0.39f, size.height * 0.82f),
                                    strokeWidth = size.minDimension * 0.14f,
                                    cap = StrokeCap.Round,
                                )
                                drawLine(
                                    color = Color.Black,
                                    start = Offset(size.width * 0.39f, size.height * 0.82f),
                                    end = Offset(size.width * 0.9f, size.height * 0.16f),
                                    strokeWidth = size.minDimension * 0.14f,
                                    cap = StrokeCap.Round,
                                )
                            }
                        } else if (current) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(SilverBright))
                        }
                    }
                }

                if (number < 3) {
                    val fillProgress = if (number == 1) line1To2Progress else line2To3Progress
                    Box(
                        Modifier.width(32.dp).height(2.dp).clip(CircleShape).background(Color(0xFF30343D)),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Box(
                            Modifier.fillMaxHeight().fillMaxWidth(fillProgress).clip(CircleShape).background(SilverBright)
                        )
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Skip",
                Modifier.clip(CircleShape).clickable(onClick = onSkip).padding(horizontal = 6.dp, vertical = 2.dp),
                color = Silver,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.width(4.dp))
            Text("$step / 3", color = SilverBright, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
internal fun SetupPhaseHero(title: String, description: String) {
    val shimmer = rememberSubtleSilverShimmer()
    Column(Modifier.fillMaxWidth()) {
        Text(
            "S E T U P",
            style = TextStyle(brush = shimmer, fontSize = 11.sp, letterSpacing = 3.sp, fontWeight = FontWeight.SemiBold)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            title,
            style = TextStyle(brush = shimmer, fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
        )
        Spacer(Modifier.height(8.dp))
        Text(description, color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
    }
}

@Composable
internal fun SetupFeatureCard(
    vectorType: Int,
    title: String,
    description: String,
    iconPillType: Int,
    pillLabel: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF000000))
            .border(1.dp, Color(0xFF262930), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF000000))
                .border(1.dp, Color(0xFF262930), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            SetupCardVectorIcon(type = vectorType)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = SilverBright, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                SetupCardVectorIcon(type = 9, modifier = Modifier.size(12.dp))
            }
            Spacer(Modifier.height(4.dp))
            Text(description, color = Muted, fontSize = 12.sp, lineHeight = 17.sp)
            Spacer(Modifier.height(8.dp))
            SetupPill(iconType = iconPillType, label = pillLabel)
        }
    }
}

@Composable
internal fun SetupPill(iconType: Int, label: String) {
    Row(
        Modifier.clip(CircleShape).background(Color(0xFF000000)).border(1.dp, Color(0xFF262930), CircleShape).padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SetupCardVectorIcon(type = iconType, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = SilverBright, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun SetupRepositoryCard(
    vectorType: Int,
    title: String,
    description: String,
    selected: Boolean,
    recommended: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF000000))
            .border(if (selected) 1.5.dp else 1.dp, if (selected) SilverBright else Color(0xFF262930), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF000000))
                .border(1.dp, Color(0xFF262930), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            SetupCardVectorIcon(type = vectorType)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            if (recommended) {
                Box(
                    Modifier.clip(CircleShape).background(Color(0xFF1B202B)).padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text("R E C O M M E N D E D", color = SilverBright, fontSize = 9.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(4.dp))
            }
            Text(title, color = SilverBright, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(description, color = Muted, fontSize = 12.sp, lineHeight = 17.sp)
        }
        Spacer(Modifier.width(8.dp))
        RadioButton(selected = selected, onClick = onClick, colors = RadioButtonDefaults.colors(selectedColor = SilverBright, unselectedColor = Muted))
    }
}

@Composable
internal fun SetupContinueButton(label: String, onClick: () -> Unit, icon: String = "→") {
    Row(
        Modifier.fillMaxWidth().height(52.dp).clip(CircleShape)
            .background(Color(0xFF000000))
            .border(1.5.dp, SilverBright, CircleShape)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = SilverBright, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(10.dp))
        Text(icon, color = SilverBright, fontSize = 20.sp)
    }
}
