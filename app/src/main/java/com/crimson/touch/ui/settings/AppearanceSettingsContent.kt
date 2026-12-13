package com.crimson.touch.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crimson.touch.ui.theme.AccentOption
import com.crimson.touch.ui.theme.AccentOptions
import com.crimson.touch.ui.theme.AccentBase
import com.crimson.touch.ui.theme.AccentBright
import com.crimson.touch.ui.theme.Line
import com.crimson.touch.ui.theme.Muted
import com.crimson.touch.ui.theme.Surface
import com.crimson.touch.ui.theme.SurfaceRaised
import com.crimson.touch.ui.theme.White
import com.crimson.touch.ui.theme.showScrollbars
import com.crimson.touch.ui.theme.rememberSubtleSilverShimmer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppearanceSettingsContent(
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
    accentKey: String,
    onAccentChange: (AccentOption) -> Unit,
    fontSize: String,
    onFontSizeChange: (String) -> Unit,
    fontFamily: String,
    onFontFamilyChange: (String) -> Unit,
    reducedMotion: Boolean,
    onReducedMotionChange: (Boolean) -> Unit,
    highContrast: Boolean,
    onHighContrastChange: (Boolean) -> Unit,
    density: String,
    onDensityChange: (String) -> Unit,
    backgroundStyle: String,
    onBackgroundStyleChange: (String) -> Unit,
    hasCustomBackground: Boolean,
    showScrollbar: Boolean,
    onShowScrollbarChange: (Boolean) -> Unit,
    transparency: Boolean,
    onTransparencyChange: (Boolean) -> Unit,
) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp)) {
            AppearanceCard("Theme Mode", "Choose light, dark or system mode.", SettingsVectorIcons.Palette) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("Light", "Dark", "System").forEach { option ->
                        AppearanceChoice(option, themeMode == option, Modifier.weight(1f)) { onThemeModeChange(option) }
                    }
                }
            }

            AppearanceCard("Accent Color", "Native platinum, plus nine gemstone-inspired finishes.", SettingsVectorIcons.Palette) {
                AccentOptions.chunked(5).forEachIndexed { rowIndex, row ->
                    if (rowIndex > 0) Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { option ->
                            AccentSwatch(
                                option = option,
                                selected = accentKey == option.key,
                                modifier = Modifier.weight(1f),
                                onClick = { onAccentChange(option) },
                            )
                        }
                    }
                }
            }

            AppearanceCard("Display Settings", "Adjust how the app reads and moves.", SettingsVectorIcons.Playback) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Font Size", color = White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("Small", "Medium", "Large", "Extra large").forEach { option ->
                            AppearanceChoice(option, fontSize == option, Modifier.weight(1f)) { onFontSizeChange(option) }
                        }
                    }
                    Text("Font Family", color = White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("System", "Serif", "Monospace").forEach { option ->
                            AppearanceChoice(option, fontFamily == option, Modifier.weight(1f)) { onFontFamilyChange(option) }
                        }
                    }
                }
                AppearanceDivider()
                AppearanceToggle(
                    "Reduced Motion", "Minimize shimmer and animated effects.", reducedMotion, onReducedMotionChange,
                )
            }

            AppearanceCard("Accessibility", "Improve legibility across the app.", SettingsVectorIcons.Info) {
                AppearanceToggle(
                    "High Contrast", "Strengthen secondary text and divider contrast.", highContrast, onHighContrastChange,
                )
            }

            AppearanceCard("Interface Density", "Choose how much content fits on screen.", SettingsVectorIcons.Palette) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("Compact", "Comfortable", "Spacious").forEach { option ->
                        AppearanceChoice(option, density == option, Modifier.weight(1f)) { onDensityChange(option) }
                    }
                }
            }

            AppearanceCard("Background", "Choose your background style.", SettingsVectorIcons.Document) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    BackgroundChoice("Solid", backgroundStyle == "Solid", Modifier.weight(1f), onBackgroundStyleChange)
                    BackgroundChoice("Blurred", backgroundStyle == "Blurred", Modifier.weight(1f), onBackgroundStyleChange)
                    BackgroundChoice(
                        if (hasCustomBackground) "Custom ✓" else "Custom",
                        backgroundStyle == "Custom",
                        Modifier.weight(1f),
                        onBackgroundStyleChange,
                    )
                }
            }

            AppearanceCard("Miscellaneous", "Other appearance options.", SettingsVectorIcons.Info) {
                AppearanceToggle(
                    "Show Scrollbar", "Display a scrollbar in lists and pages.", showScrollbar, onShowScrollbarChange,
                )
                AppearanceDivider()
                AppearanceToggle(
                    "Transparency Effect",
                    "Makes panels translucent; most visible with Blurred or Custom backgrounds.",
                    transparency,
                    onTransparencyChange,
                )
            }
        }
    }
}

@Composable
private fun AppearanceCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 8.dp)
            .clip(shape)
            .background(Surface)
            .border(1.dp, rememberSubtleSilverShimmer(), shape)
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(icon, contentDescription = null, tint = AccentBright, modifier = Modifier.padding(top = 2.dp).size(22.dp))
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, color = White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, color = Muted, fontSize = 12.5.sp, lineHeight = 17.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
        content()
    }
}

@Composable
private fun AppearanceChoice(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) SurfaceRaised else Color.Transparent)
            .border(1.dp, if (selected) AccentBright else Line, shape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (selected) White else Muted,
            fontSize = if (label == "Extra large") 10.sp else 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
private fun AccentSwatch(
    option: AccentOption,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier.clickable(role = Role.RadioButton, onClick = onClick).padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .shadow(if (selected) 7.dp else 0.dp, CircleShape)
                .clip(CircleShape)
                .background(if (selected) SurfaceRaised else Color.Transparent)
                .border(if (selected) 2.dp else 1.dp, if (selected) AccentBright else Line, CircleShape)
                .padding(4.dp)
                .clip(CircleShape)
                .background(option.swatch),
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = option.label.substringBefore(" ·"),
            color = if (selected) White else Muted,
            fontSize = 9.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
private fun BackgroundChoice(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onSelect: (String) -> Unit,
) {
    Column(modifier = modifier.clickable(role = Role.RadioButton) { onSelect(label.substringBefore(" ✓")) }, horizontalAlignment = Alignment.CenterHorizontally) {
        val shape = RoundedCornerShape(12.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .clip(shape)
                .background(if (label.startsWith("Blurred")) SurfaceRaised else Color.Transparent)
                .border(if (selected) 1.5.dp else 1.dp, if (selected) AccentBright else Line, shape),
            contentAlignment = Alignment.Center,
        ) {
            if (label.startsWith("Custom")) {
                Icon(SettingsVectorIcons.Document, contentDescription = null, tint = AccentBright, modifier = Modifier.size(24.dp))
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(label.substringBefore(" ✓"), color = if (selected) White else Muted, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun AppearanceToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = Muted, fontSize = 11.5.sp, lineHeight = 15.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AccentBase.copy(alpha = 0.82f),
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = SurfaceRaised,
                uncheckedBorderColor = Line,
            ),
        )
    }
}

@Composable
private fun AppearanceDivider() {
    Spacer(Modifier.height(8.dp))
    Box(Modifier.fillMaxWidth().height(1.dp).background(Line.copy(alpha = 0.78f)))
    Spacer(Modifier.height(8.dp))
}

@Composable
internal fun Modifier.appearanceScrollbar(state: LazyListState): Modifier {
    val enabled = showScrollbars
    val thumbColor = AccentBright.copy(alpha = 0.76f)
    return drawWithContent {
        drawContent()
        if (!enabled) return@drawWithContent
        val layout = state.layoutInfo
        val totalItems = layout.totalItemsCount
        val visibleItems = layout.visibleItemsInfo.size
        if (totalItems <= visibleItems || visibleItems == 0 || size.height <= 0f) return@drawWithContent

        val thumbHeight = (size.height * visibleItems.toFloat() / totalItems).coerceIn(28.dp.toPx(), size.height * 0.72f)
        val scrollFraction = (state.firstVisibleItemIndex.toFloat() / (totalItems - visibleItems).coerceAtLeast(1)).coerceIn(0f, 1f)
        val top = (size.height - thumbHeight) * scrollFraction
        val thickness = 3.dp.toPx()
        drawRoundRect(
            color = thumbColor,
            topLeft = Offset(size.width - thickness - 3.dp.toPx(), top),
            size = Size(thickness, thumbHeight),
            cornerRadius = CornerRadius(thickness / 2f),
        )
    }
}
