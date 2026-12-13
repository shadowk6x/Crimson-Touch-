package com.crimson.touch.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt

private data class CrimsonPalette(
    val background: Color,
    val surface: Color,
    val raised: Color,
    val line: Color,
    val muted: Color,
    val silver: Color,
    val bright: Color,
    val accent: Color,
    val text: Color,
    val setupBorder: Color
)

private val amoledPalette = CrimsonPalette(
    background = Color(0xFF000000), surface = Color(0xFF0A0A0E), raised = Color(0xFF13151A),
    line = Color(0xFF22262E), muted = Color(0xFF8E929B), silver = Color(0xFFC7CBD1),
    bright = Color(0xFFF1F3F5), accent = Color(0xFFE2E8F0), text = Color(0xFFFFFFFF),
    setupBorder = Color(0xFF333842)
)

private val lightPalette = CrimsonPalette(
    background = Color(0xFFF5F6F8), surface = Color(0xFFFFFFFF), raised = Color(0xFFE9ECF0),
    line = Color(0xFFD5D9DF), muted = Color(0xFF626A75), silver = Color(0xFF68717C),
    bright = Color(0xFF303740), accent = Color(0xFF59636F), text = Color(0xFF171B20),
    setupBorder = Color(0xFFCCD1D8)
)

internal data class AccentOption(
    val key: String,
    val label: String,
    val swatch: Color,
    val darkBase: Color,
    val darkBright: Color,
    val darkShadow: Color,
    val lightBase: Color,
    val lightBright: Color,
    val lightShadow: Color,
)

internal val AccentOptions = listOf(
    AccentOption("native", "Native · Platinum", Color(0xFFC7CBD1), Color(0xFFC7CBD1), Color(0xFFF1F3F5), Color(0xFF777C84), Color(0xFF68717C), Color(0xFF303740), Color(0xFF59636F)),
    AccentOption("ruby", "Ruby", Color(0xFFDA334B), Color(0xFFE44E64), Color(0xFFFFA0AA), Color(0xFF77192A), Color(0xFFA82338), Color(0xFF7D182A), Color(0xFF7D182A)),
    AccentOption("emerald", "Emerald", Color(0xFF15966B), Color(0xFF28B985), Color(0xFF8CE9C3), Color(0xFF096445), Color(0xFF08734F), Color(0xFF075A3E), Color(0xFF075A3E)),
    AccentOption("jade", "Jade", Color(0xFF168E82), Color(0xFF20A99A), Color(0xFF88E4D7), Color(0xFF075E58), Color(0xFF08766D), Color(0xFF075B54), Color(0xFF075B54)),
    AccentOption("sapphire", "Sapphire", Color(0xFF3478D4), Color(0xFF4E8FEA), Color(0xFF9CC5FF), Color(0xFF1A4D91), Color(0xFF245FAE), Color(0xFF194A87), Color(0xFF194A87)),
    AccentOption("aquamarine", "Aquamarine", Color(0xFF28A3AE), Color(0xFF39BAC4), Color(0xFFA0EEF0), Color(0xFF17636B), Color(0xFF1A7C85), Color(0xFF155D65), Color(0xFF155D65)),
    AccentOption("gold", "Gold", Color(0xFFD2A52B), Color(0xFFE2B63A), Color(0xFFFFE28A), Color(0xFF806013), Color(0xFF98700E), Color(0xFF75550A), Color(0xFF75550A)),
    AccentOption("moonstone", "Moonstone", Color(0xFF8299B1), Color(0xFF9EB6CF), Color(0xFFE0EBF6), Color(0xFF526A82), Color(0xFF536E89), Color(0xFF425B75), Color(0xFF425B75)),
    AccentOption("titanium", "Titanium", Color(0xFF858B94), Color(0xFFA0A6AF), Color(0xFFE0E3E8), Color(0xFF555B64), Color(0xFF5D646E), Color(0xFF4A5059), Color(0xFF4A5059)),
    AccentOption("amethyst", "Amethyst", Color(0xFF895BC5), Color(0xFFA277DF), Color(0xFFE1C5FF), Color(0xFF563587), Color(0xFF67439D), Color(0xFF52327F), Color(0xFF52327F)),
)

private var activePalette by mutableStateOf(amoledPalette)
private var activeAccent by mutableStateOf(AccentOptions.first())
internal var isLightTheme by mutableStateOf(false)
    private set
internal var reducedMotionEnabled by mutableStateOf(false)
    private set
internal var highContrastEnabled by mutableStateOf(false)
    private set
internal var transparencyEnabled by mutableStateOf(false)
    private set
internal var showScrollbars by mutableStateOf(false)
    private set
internal var appearanceFontScale by mutableFloatStateOf(1f)
    private set
internal var appearanceFontFamilyName by mutableStateOf("System")
    private set
internal var appearanceDensityScale by mutableFloatStateOf(1f)
    private set
internal var appearanceBackgroundStyle by mutableStateOf("Solid")
    private set
internal var appearanceBackgroundUri by mutableStateOf<String?>(null)
    private set

private val LocalSilverShimmerPosition = staticCompositionLocalOf<State<Float>?> { null }

internal fun setCrimsonTheme(mode: String, systemIsDark: Boolean = false) {
    isLightTheme = when (mode.lowercase()) {
        "light", "white" -> true
        "system" -> !systemIsDark
        else -> false
    }
    activePalette = if (isLightTheme) lightPalette else amoledPalette
}

internal fun setCrimsonAccent(key: String) {
    activeAccent = AccentOptions.firstOrNull { it.key.equals(key, ignoreCase = true) }
        ?: AccentOptions.first()
}

internal fun setReducedMotion(enabled: Boolean) { reducedMotionEnabled = enabled }
internal fun setHighContrast(enabled: Boolean) { highContrastEnabled = enabled }
internal fun setTransparency(enabled: Boolean) { transparencyEnabled = enabled }
internal fun updateShowScrollbars(enabled: Boolean) { showScrollbars = enabled }
internal fun updateAppearanceFontScale(scale: Float) { appearanceFontScale = scale.coerceIn(0.85f, 1.3f) }
internal fun updateAppearanceFontFamily(family: String) {
    appearanceFontFamilyName = family.takeIf { it in setOf("System", "Serif", "Monospace") } ?: "System"
}
internal fun updateAppearanceDensity(option: String) {
    appearanceDensityScale = when (option) {
        "Compact" -> 0.92f
        "Spacious" -> 1.08f
        else -> 1f
    }
}
internal fun setAppearanceBackground(style: String, uri: String?) {
    appearanceBackgroundStyle = style.takeIf { it in setOf("Solid", "Blurred", "Custom") } ?: "Solid"
    appearanceBackgroundUri = uri
}

internal val Ink get() = when {
    transparencyEnabled -> activePalette.background.copy(alpha = 0.64f)
    appearanceBackgroundStyle != "Solid" -> activePalette.background.copy(alpha = 0.76f)
    else -> activePalette.background
}
internal val Surface get() = when {
    transparencyEnabled -> activePalette.surface.copy(alpha = 0.62f)
    appearanceBackgroundStyle != "Solid" -> activePalette.surface.copy(alpha = 0.82f)
    else -> activePalette.surface
}
internal val SurfaceRaised get() = when {
    transparencyEnabled -> activePalette.raised.copy(alpha = 0.7f)
    appearanceBackgroundStyle != "Solid" -> activePalette.raised.copy(alpha = 0.88f)
    else -> activePalette.raised
}
internal val Line get() = if (!highContrastEnabled) activePalette.line else if (isLightTheme) Color(0xFF8B929C) else Color(0xFF565D68)
internal val Muted get() = if (!highContrastEnabled) activePalette.muted else if (isLightTheme) Color(0xFF414955) else Color(0xFFC3C7CE)
// Keep the app's static silver UI metallic. Accent selections recolor animated
// silver treatments and explicit appearance controls without tinting every button.
internal val Silver get() = activePalette.silver
internal val SilverBright get() = activePalette.bright
internal val SilverAccent get() = activePalette.accent
internal val AccentBase get() = if (isLightTheme) activeAccent.lightBase else activeAccent.darkBase
internal val AccentBright get() = if (isLightTheme) activeAccent.lightBright else activeAccent.darkBright
internal val AccentShadow get() = if (isLightTheme) activeAccent.lightShadow else activeAccent.darkShadow
internal val Blue get() = Silver
internal val Cyan get() = SilverBright
internal val White get() = activePalette.text
internal val SetupBorder get() = activePalette.setupBorder

@Composable
internal fun SilverShimmerProvider(content: @Composable () -> Unit) {
    if (reducedMotionEnabled) {
        CompositionLocalProvider(LocalSilverShimmerPosition provides null, content = content)
    } else {
        val transition = rememberInfiniteTransition(label = "silver-shimmer")
        val shimmerPosition = transition.animateFloat(
            initialValue = -500f,
            targetValue = 1300f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "silver-shimmer-position",
        )
        CompositionLocalProvider(LocalSilverShimmerPosition provides shimmerPosition, content = content)
    }
}

@Composable
internal fun rememberSubtleSilverShimmer(): Brush {
    val colors = remember(AccentShadow, AccentBase, AccentBright) {
        listOf(AccentShadow, AccentBase, AccentBright, AccentBase, AccentShadow)
    }
    val shimmerPosition = LocalSilverShimmerPosition.current
        ?: return Brush.horizontalGradient(colors)
    val shimmerX by remember(shimmerPosition) {
        derivedStateOf {
            // Limit gradient-coordinate changes to about 30 updates per second.
            (shimmerPosition.value / 12f).roundToInt() * 12f
        }
    }
    return Brush.linearGradient(
        colors = colors,
        start = Offset(shimmerX, 0f),
        end = Offset(shimmerX + 180f, 0f),
    )
}
