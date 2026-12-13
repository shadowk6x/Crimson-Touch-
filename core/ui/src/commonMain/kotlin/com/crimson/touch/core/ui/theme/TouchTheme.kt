package com.crimson.touch.core.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class AppThemeMode { Black, White }

val LocalReducedMotion = staticCompositionLocalOf { false }

@Composable
fun rememberReducedMotionFloat(
    initialValue: Float,
    targetValue: Float,
    durationMillis: Int,
    repeatMode: RepeatMode = RepeatMode.Restart,
    easing: Easing = LinearEasing,
    label: String,
): Float {
    if (LocalReducedMotion.current) return initialValue
    val transition = rememberInfiniteTransition(label = label)
    val value by transition.animateFloat(
        initialValue = initialValue,
        targetValue = targetValue,
        animationSpec = infiniteRepeatable(tween(durationMillis = durationMillis, easing = easing), repeatMode),
        label = label,
    )
    return value
}

data class AppColors(
    val background: Color,
    val sidebar: Color,
    val topBar: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val border: Color,
    val text: Color,
    val secondaryText: Color,
    val silver: Color,
    val silverHighlight: Color,
    val silverShadow: Color,
    val selectedFill: Color,
    val selectedMark: Color,
    val buttonText: Color,
    val buttonDisabled: Color,
    val heroCoverTint: Color,
    val heroText: Color = Color(0xFFF5F5F5),
    val heroSecondaryText: Color = Color(0xFFE0E0E0),
    val heroPanel: Color = Color(0xD90A0A0A),
    val heroTopBarField: Color = Color(0x660A0A0A),
    val heroTopBarBorder: Color = Color(0x66F5F5F5),
    val heroTopBarIconSurface: Color = Color(0x660A0A0A),
    val transparent: Color = Color.Transparent
) {
    val primaryButtonGradient: Brush
        get() = Brush.horizontalGradient(listOf(silver, silverHighlight))
    val heroScrimLeft: Brush
        get() = Brush.horizontalGradient(listOf(Color(0xF0000000), Color(0xD9000000), Color(0x66000000), transparent))
    val heroScrimBottom: Brush
        get() = Brush.verticalGradient(colorStops = arrayOf(0.62f to transparent, 0.78f to Color(0x66000000), 0.9f to Color(0xE6000000), 1f to background))
    val heroScrimTop: Brush
        get() = Brush.verticalGradient(colorStops = arrayOf(0f to Color(0xAA000000), 0.55f to Color(0x55000000), 1f to transparent))
}

data class AppTypography(
    val system: Typography = Typography(),
    val brandSize: TextUnit = 14.sp,
    val navSize: TextUnit = 14.sp,
    val iconSize: TextUnit = 20.sp,
    val headerLabelSize: TextUnit = 11.sp,
    val searchSize: TextUnit = 13.sp,
    val controlSize: TextUnit = 17.sp,
    val heroTitleSize: TextUnit = 56.sp,
    val heroTitleLineHeight: TextUnit = 60.sp,
    val heroSynopsisLineHeight: TextUnit = 19.sp,
    val quoteSize: TextUnit = 11.sp,
    val brandLetterSpacing: TextUnit = 1.1.sp,
    val headerLetterSpacing: TextUnit = 1.4.sp,
    val brandWeight: FontWeight = FontWeight.Bold,
    val logoWeight: FontWeight = FontWeight.Black,
    val selectedNavWeight: FontWeight = FontWeight.SemiBold,
    val heroTitleWeight: FontWeight = FontWeight.Bold,
    val heroEmphasisWeight: FontWeight = FontWeight.SemiBold,
    val regularWeight: FontWeight = FontWeight.Normal
)

data class AppSpacing(
    val xSmall: androidx.compose.ui.unit.Dp = 4.dp,
    val small: androidx.compose.ui.unit.Dp = 8.dp,
    val medium: androidx.compose.ui.unit.Dp = 16.dp,
    val large: androidx.compose.ui.unit.Dp = 24.dp,
    val xLarge: androidx.compose.ui.unit.Dp = 32.dp,
    val sidebarWidth: androidx.compose.ui.unit.Dp = 244.dp,
    val topBarHeight: androidx.compose.ui.unit.Dp = 76.dp,
    val brandHeight: androidx.compose.ui.unit.Dp = 92.dp,
    val navItemHeight: androidx.compose.ui.unit.Dp = 48.dp,
    val searchHeight: androidx.compose.ui.unit.Dp = 42.dp,
    val iconButtonSize: androidx.compose.ui.unit.Dp = 38.dp,
    val logoMarkSize: androidx.compose.ui.unit.Dp = 40.dp,
    val windowControlWidth: androidx.compose.ui.unit.Dp = 38.dp,
    val windowControlHeight: androidx.compose.ui.unit.Dp = 32.dp,
    val borderWidth: androidx.compose.ui.unit.Dp = 1.dp,
    val titleBarGap: androidx.compose.ui.unit.Dp = 12.dp,
    val sectionGap: androidx.compose.ui.unit.Dp = 12.dp,
    val navGroupGap: androidx.compose.ui.unit.Dp = 4.dp,
    val navInset: androidx.compose.ui.unit.Dp = 10.dp,
    val brandInset: androidx.compose.ui.unit.Dp = 14.dp,
    val brandIconGap: androidx.compose.ui.unit.Dp = 12.dp,
    val iconGap: androidx.compose.ui.unit.Dp = 10.dp,
    val searchWidth: androidx.compose.ui.unit.Dp = 320.dp,
    val searchDropdownWidth: androidx.compose.ui.unit.Dp = 460.dp,
    val searchDropdownMaxHeight: androidx.compose.ui.unit.Dp = 480.dp,
    val searchResultCoverWidth: androidx.compose.ui.unit.Dp = 42.dp,
    val searchResultCoverHeight: androidx.compose.ui.unit.Dp = 58.dp,
    val bottomSlotHeight: androidx.compose.ui.unit.Dp = 100.dp,
    val screenInset: androidx.compose.ui.unit.Dp = 20.dp,
    val cardInset: androidx.compose.ui.unit.Dp = 14.dp,
    val sectionBottom: androidx.compose.ui.unit.Dp = 24.dp,
    val contentHorizontal: androidx.compose.ui.unit.Dp = 34.dp,
    val contentVertical: androidx.compose.ui.unit.Dp = 26.dp,
    val heroHeight: androidx.compose.ui.unit.Dp = 440.dp,
    val heroTopBarFadeDistance: androidx.compose.ui.unit.Dp = 520.dp,
    val homeHeroHeightRatio: Float = 0.68f,
    val homeHeroMinHeight: androidx.compose.ui.unit.Dp = 480.dp,
    val homeHeroMaxHeight: androidx.compose.ui.unit.Dp = 780.dp,
    val detailHeroHeightRatio: Float = 0.55f,
    val detailHeroMinHeight: androidx.compose.ui.unit.Dp = 400.dp,
    val detailHeroMaxHeight: androidx.compose.ui.unit.Dp = 620.dp,
    val heroTextBottomInset: androidx.compose.ui.unit.Dp = 72.dp,
    val trendingHeroOverlap: androidx.compose.ui.unit.Dp = 72.dp,
    val heroIndicatorSegmentWidth: androidx.compose.ui.unit.Dp = 32.dp,
    val heroIndicatorInactiveWidth: androidx.compose.ui.unit.Dp = 20.dp,
    val heroIndicatorHeight: androidx.compose.ui.unit.Dp = 3.dp,
    val heroTextMaxWidth: androidx.compose.ui.unit.Dp = 490.dp,
    val heroThumbnailWidth: androidx.compose.ui.unit.Dp = 64.dp,
    val heroThumbnailHeight: androidx.compose.ui.unit.Dp = 86.dp,
    val mediaCardWidth: androidx.compose.ui.unit.Dp = 152.dp,
    val browseCardMinWidth: androidx.compose.ui.unit.Dp = 152.dp,
    val rankBadgeSize: androidx.compose.ui.unit.Dp = 30.dp,
    val quoteAvatarSize: androidx.compose.ui.unit.Dp = 32.dp,
    val detailTabHeight: androidx.compose.ui.unit.Dp = 44.dp,
    val detailLabelWidth: androidx.compose.ui.unit.Dp = 132.dp,
    val detailEmptyHeight: androidx.compose.ui.unit.Dp = 180.dp,
    val sidebarIconSize: androidx.compose.ui.unit.Dp = 20.dp,
    val detailCharacterCardMinWidth: androidx.compose.ui.unit.Dp = 300.dp,
    val detailCharacterCardHeight: androidx.compose.ui.unit.Dp = 112.dp,
    val detailCharacterPortraitWidth: androidx.compose.ui.unit.Dp = 64.dp,
    val detailCharacterPortraitHeight: androidx.compose.ui.unit.Dp = 88.dp,
    val detailVoiceActorSlotWidth: androidx.compose.ui.unit.Dp = 124.dp,
    val detailVoiceActorPortraitWidth: androidx.compose.ui.unit.Dp = 40.dp,
    val detailVoiceActorPortraitHeight: androidx.compose.ui.unit.Dp = 52.dp,
    val carouselDotTouchPadding: androidx.compose.ui.unit.Dp = 12.dp,
    val carouselDotSize: androidx.compose.ui.unit.Dp = 8.dp,
    val carouselDotActiveWidth: androidx.compose.ui.unit.Dp = 24.dp,
)

data class AppShapes(
    val small: RoundedCornerShape = RoundedCornerShape(8.dp),
    val medium: RoundedCornerShape = RoundedCornerShape(14.dp),
    val large: RoundedCornerShape = RoundedCornerShape(20.dp),
    val pill: RoundedCornerShape = RoundedCornerShape(50),
    val icon: Shape = CircleShape
)

data class AppTokens(
    val colors: AppColors,
    val typography: AppTypography,
    val spacing: AppSpacing,
    val shapes: AppShapes
) {
    companion object {
        val Black = AppTokens(
            colors = AppColors(
                background = Color(0xFF000000), sidebar = Color(0xFF050505), topBar = Color(0xFF000000),
                surface = Color(0xFF0A0A0A), surfaceRaised = Color(0xFF111111), border = Color(0xFF1F1F1F),
                text = Color(0xFFF5F5F5), secondaryText = Color(0xFF9A9A9A),
                silver = Color(0xFFC7CBD1), silverHighlight = Color(0xFFF1F3F5), silverShadow = Color(0xFF8B9099),
                selectedFill = Color(0xFFC7CBD1).copy(alpha = 0.14f), selectedMark = Color(0xFFF1F3F5),
                buttonText = Color(0xFF0A0A0A), buttonDisabled = Color(0xFF4B4D50), heroCoverTint = Color(0xFF000000).copy(alpha = 0.55f)
            ),
            typography = AppTypography(), spacing = AppSpacing(), shapes = AppShapes()
        )

        val White = AppTokens(
            colors = AppColors(
                background = Color(0xFFFFFFFF), sidebar = Color(0xFFFAFAFA), topBar = Color(0xFFFFFFFF),
                surface = Color(0xFFF4F4F5), surfaceRaised = Color(0xFFEEEEF0), border = Color(0xFFE4E4E7),
                text = Color(0xFF0A0A0A), secondaryText = Color(0xFF6B6B6B),
                silver = Color(0xFF8B9099), silverHighlight = Color(0xFFF1F3F5), silverShadow = Color(0xFF777C84),
                selectedFill = Color(0xFF8B9099).copy(alpha = 0.16f), selectedMark = Color(0xFF777C84),
                buttonText = Color(0xFF0A0A0A), buttonDisabled = Color(0xFFB9BBC0), heroCoverTint = Color(0xFFFFFFFF).copy(alpha = 0.42f)
            ),
            typography = AppTypography(), spacing = AppSpacing(), shapes = AppShapes()
        )
    }
}

private val LocalAppTokens = staticCompositionLocalOf { AppTokens.Black }
val AppThemeTokens: AppTokens @Composable get() = LocalAppTokens.current

@Composable
fun AppTheme(mode: AppThemeMode = AppThemeMode.Black, content: @Composable () -> Unit) {
    val tokens = when (mode) {
        AppThemeMode.Black -> AppTokens.Black
        AppThemeMode.White -> AppTokens.White
    }
    val colors = tokens.colors
    val scheme = if (mode == AppThemeMode.Black) darkColorScheme(
        primary = colors.silver, onPrimary = colors.buttonText, secondary = colors.silver,
        background = colors.background, onBackground = colors.text, surface = colors.surface,
        onSurface = colors.text, surfaceVariant = colors.surfaceRaised,
        onSurfaceVariant = colors.secondaryText, outline = colors.border, error = colors.secondaryText
    ) else lightColorScheme(
        primary = colors.silver, onPrimary = colors.buttonText, secondary = colors.silver,
        background = colors.background, onBackground = colors.text, surface = colors.surface,
        onSurface = colors.text, surfaceVariant = colors.surfaceRaised,
        onSurfaceVariant = colors.secondaryText, outline = colors.border, error = colors.secondaryText
    )

    CompositionLocalProvider(LocalAppTokens provides tokens) {
        MaterialTheme(colorScheme = scheme, typography = tokens.typography.system, content = content)
    }
}

@Composable
fun SilverPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val tokens = AppThemeTokens
    val borderPhase = rememberReducedMotionFloat(
        initialValue = 0f,
        targetValue = 1f,
        durationMillis = 1800,
        label = "watch-button-border-phase",
    )
    Row(
        modifier.clip(tokens.shapes.pill)
            .background(if (enabled) Color(0xFFF3F4F6) else tokens.colors.buttonDisabled)
            .drawBehind {
                val strokeWidth = 1.5.dp.toPx()
                val inset = strokeWidth / 2f
                val phase = 82.dp.toPx() * borderPhase
                val silverSweep = Brush.sweepGradient(
                    colors = listOf(
                        Color(0xFF777B84), Color(0xFFFFFFFF), Color(0xFFB8BDC7),
                        Color(0xFFFFFFFF), Color(0xFF777B84)
                    )
                )
                drawRoundRect(
                    color = Color(0xFFB8BDC7),
                    topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                    size = androidx.compose.ui.geometry.Size(size.width - strokeWidth, size.height - strokeWidth),
                    cornerRadius = CornerRadius(size.height / 2f),
                    style = Stroke(width = strokeWidth)
                )
                if (enabled) {
                    drawRoundRect(
                        brush = silverSweep,
                        topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                        size = androidx.compose.ui.geometry.Size(size.width - strokeWidth, size.height - strokeWidth),
                        cornerRadius = CornerRadius(size.height / 2f),
                        style = Stroke(
                            width = strokeWidth,
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(30.dp.toPx(), 54.dp.toPx()),
                                phase
                            )
                        )
                    )
                }
            }
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = tokens.spacing.medium, vertical = tokens.spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides tokens.colors.buttonText) {
            ProvideTextStyle(TextStyle(fontWeight = FontWeight.SemiBold)) {
                content()
            }
        }
    }
}
