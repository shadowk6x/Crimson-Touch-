package com.crimson.touch.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crimson.touch.ui.model.MediaKind
import com.crimson.touch.ui.theme.Ink
import com.crimson.touch.ui.theme.Line
import com.crimson.touch.ui.theme.Muted
import com.crimson.touch.ui.theme.Silver
import com.crimson.touch.ui.theme.SilverBright
import com.crimson.touch.ui.theme.Surface
import com.crimson.touch.ui.theme.SurfaceRaised
import com.crimson.touch.ui.theme.White

@Composable
internal fun KindSwitch(kind: MediaKind, onSelect: (MediaKind) -> Unit) {
    Row(Modifier.padding(horizontal = 18.dp).fillMaxWidth().clip(CircleShape).background(Surface).border(1.dp, Line, CircleShape).padding(4.dp)) {
        listOf(MediaKind.Anime, MediaKind.Manga).forEach { option ->
            val active = option == kind
            Text(
                option.name,
                Modifier.weight(1f).clip(CircleShape).background(if (active) SurfaceRaised else Color.Transparent).clickable { onSelect(option) }.padding(vertical = 9.dp),
                color = if (active) White else Muted,
                fontSize = 11.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
internal fun StatusChips(selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Watching", "Completed", "Planning", "Paused", "Dropped").forEach { value ->
            Text(
                value,
                Modifier.clip(CircleShape).background(if (selected == value) SurfaceRaised else Ink).border(1.dp, if (selected == value) Silver else Line, CircleShape).clickable { onSelect(value) }.padding(horizontal = 14.dp, vertical = 7.dp),
                color = if (selected == value) White else Muted,
                fontSize = 10.5.sp,
                fontWeight = if (selected == value) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
internal fun EmptyLibrary(onExplore: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 24.dp).clip(RoundedCornerShape(18.dp)).background(Surface).border(1.dp, Line, RoundedCornerShape(18.dp)).padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        androidx.compose.material3.Icon(
            imageVector = DiscoverVectorIcons.SparkleIcon,
            contentDescription = null,
            tint = SilverBright,
            modifier = Modifier.size(28.dp)
        )
        Spacer(Modifier.height(6.dp))
        Text("Your library starts here", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = White)
        Text("Add anime or manga to keep track of your progress.", color = Muted, fontSize = 11.sp)
        Spacer(Modifier.height(12.dp))
        Text(
            "Browse titles  →",
            Modifier.clip(CircleShape).background(SurfaceRaised).border(1.dp, Silver, CircleShape).clickable(onClick = onExplore).padding(horizontal = 16.dp, vertical = 8.dp),
            color = SilverBright,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
internal fun PageTitle(title: String, subtitle: String) {
    Column(Modifier.padding(horizontal = 22.dp, vertical = 2.dp)) {
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = White, letterSpacing = 0.5.sp)
        if (subtitle.isNotBlank()) Text(subtitle, color = Muted, fontSize = 11.sp)
    }
}

@Composable
internal fun MobileNavigation(selected: String, onSelect: (String) -> Unit) {
    val items = remember {
        listOf(
            "Home",
            "Anime",
            "Manga",
            "Library",
            "Profile"
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Black)
            .navigationBarsPadding()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { label ->
                val isSelected = selected == label
                val scale by animateFloatAsState(
                    targetValue = if (isSelected) 1.13f else 1.0f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                    label = "nav-scale"
                )
                val lift by animateFloatAsState(
                    targetValue = if (isSelected) -2f else 0f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                    label = "nav-icon-lift"
                )
                val haloAlpha by animateFloatAsState(
                    targetValue = if (isSelected) 0.12f else 0f,
                    animationSpec = tween(240),
                    label = "nav-icon-halo"
                )
                val activeColor by animateColorAsState(
                    targetValue = if (isSelected) SilverBright else Muted,
                    animationSpec = tween(180),
                    label = "nav-color"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelect(label) }
                        )
                        .padding(vertical = 4.dp)
                ) {
                    Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.size(30.dp)) {
                            drawCircle(
                                color = SilverBright.copy(alpha = haloAlpha),
                                radius = size.minDimension * 0.45f
                            )
                        }
                        NavIcon(label = label, color = activeColor, modifier = Modifier.scale(scale).offset(y = lift.dp))
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = label,
                        color = activeColor,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(if (isSelected) 16.dp else 0.dp)
                            .height(2.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) SilverBright else Color.Transparent)
                    )
                }
            }
        }
    }
}

@Composable
private fun NavIcon(label: String, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.8f.dp.toPx()

        when (label) {
            "Home" -> {
                val path = Path().apply {
                    moveTo(w * 0.15f, h * 0.45f)
                    lineTo(w * 0.5f, h * 0.15f)
                    lineTo(w * 0.85f, h * 0.45f)
                    lineTo(w * 0.85f, h * 0.85f)
                    lineTo(w * 0.15f, h * 0.85f)
                    close()
                }
                drawPath(path, color = color, style = Stroke(width = stroke))
            }
            "Anime" -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.1f, h * 0.18f),
                    size = Size(w * 0.8f, h * 0.64f),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                    style = Stroke(width = stroke)
                )
                val playPath = Path().apply {
                    moveTo(w * 0.42f, h * 0.38f)
                    lineTo(w * 0.64f, h * 0.5f)
                    lineTo(w * 0.42f, h * 0.62f)
                    close()
                }
                drawPath(playPath, color = color)
            }
            "Manga" -> {
                val path1 = Path().apply {
                    moveTo(w * 0.15f, h * 0.2f)
                    lineTo(w * 0.46f, h * 0.28f)
                    lineTo(w * 0.46f, h * 0.82f)
                    lineTo(w * 0.15f, h * 0.74f)
                    close()
                }
                val path2 = Path().apply {
                    moveTo(w * 0.85f, h * 0.2f)
                    lineTo(w * 0.54f, h * 0.28f)
                    lineTo(w * 0.54f, h * 0.82f)
                    lineTo(w * 0.85f, h * 0.74f)
                    close()
                }
                drawPath(path1, color = color, style = Stroke(width = stroke))
                drawPath(path2, color = color, style = Stroke(width = stroke))
            }
            "Library" -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.2f, h * 0.15f),
                    size = Size(w * 0.6f, h * 0.7f),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                    style = Stroke(width = stroke)
                )
                val bookmark = Path().apply {
                    moveTo(w * 0.35f, h * 0.15f)
                    lineTo(w * 0.65f, h * 0.15f)
                    lineTo(w * 0.65f, h * 0.52f)
                    lineTo(w * 0.5f, h * 0.42f)
                    lineTo(w * 0.35f, h * 0.52f)
                    close()
                }
                drawPath(bookmark, color = color)
            }
            "Profile" -> {
                drawCircle(
                    color = color,
                    radius = w * 0.22f,
                    center = Offset(w * 0.5f, h * 0.32f),
                    style = Stroke(width = stroke)
                )
                val body = Path().apply {
                    moveTo(w * 0.2f, h * 0.82f)
                    quadraticTo(w * 0.5f, h * 0.58f, w * 0.8f, h * 0.82f)
                }
                drawPath(body, color = color, style = Stroke(width = stroke))
            }
        }
    }
}

@Composable
internal fun PrimaryButton(label: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick,
        modifier.fillMaxWidth().height(46.dp),
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = SilverBright,
            contentColor = Ink,
            disabledContainerColor = SurfaceRaised,
            disabledContentColor = Muted
        )
    ) {
        Text(label, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
    }
}
