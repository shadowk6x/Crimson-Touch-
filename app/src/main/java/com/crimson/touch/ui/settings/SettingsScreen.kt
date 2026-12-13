package com.crimson.touch.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil3.compose.AsyncImage
import com.crimson.touch.LibraryBackupSupport
import com.crimson.touch.AppRestart
import com.crimson.touch.core.ui.theme.LocalReducedMotion
import com.crimson.touch.core.ui.theme.rememberReducedMotionFloat
import com.crimson.touch.core.model.User
import com.crimson.touch.core.model.UserStats
import com.crimson.touch.ui.theme.Ink
import com.crimson.touch.ui.theme.Line
import com.crimson.touch.ui.theme.Muted
import com.crimson.touch.ui.theme.AccentOption
import com.crimson.touch.ui.theme.Silver
import com.crimson.touch.ui.theme.SilverBright
import com.crimson.touch.ui.theme.SilverAccent
import com.crimson.touch.ui.theme.Surface
import com.crimson.touch.ui.theme.SurfaceRaised
import com.crimson.touch.ui.theme.White
import com.crimson.touch.ui.theme.setAppearanceBackground
import com.crimson.touch.ui.theme.updateAppearanceFontScale
import com.crimson.touch.ui.theme.updateAppearanceFontFamily
import com.crimson.touch.ui.theme.updateAppearanceDensity
import com.crimson.touch.ui.theme.setCrimsonAccent
import com.crimson.touch.ui.theme.setCrimsonTheme
import com.crimson.touch.ui.theme.setReducedMotion
import com.crimson.touch.ui.theme.setHighContrast
import com.crimson.touch.ui.theme.updateShowScrollbars
import com.crimson.touch.ui.setup.DnsSelectionDialog
import com.crimson.touch.ui.setup.DownloadLocationDialog
import com.crimson.touch.ui.setup.DownloadSettingsContent
import eu.kanade.tachiyomi.network.DohSettings
import com.crimson.touch.ui.theme.setTransparency
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Custom high-precision vector icons matching the Crimson Touch settings design.
 */
internal object SettingsVectorIcons {
    private fun buildIcon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()

    val Person: ImageVector by lazy {
        buildIcon("Person") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 12f)
                arcTo(3.5f, 3.5f, 0f, true, false, 12f, 5f)
                arcTo(3.5f, 3.5f, 0f, true, false, 12f, 12f)
                moveTo(4.5f, 20f)
                curveTo(5f, 16.2f, 7.8f, 14.5f, 12f, 14.5f)
                curveTo(16.2f, 14.5f, 19f, 16.2f, 19.5f, 20f)
            }
        }
    }

    val Sync: ImageVector by lazy {
        buildIcon("Sync") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20f, 11f); arcTo(8f, 8f, 0f, false, false, 6.34f, 6.34f); lineTo(4f, 4f)
                moveTo(4f, 9f); verticalLineTo(4f); horizontalLineTo(9f)
                moveTo(4f, 13f); arcTo(8f, 8f, 0f, false, false, 17.66f, 17.66f); lineTo(20f, 20f)
                moveTo(20f, 15f); verticalLineTo(20f); horizontalLineTo(15f)
            }
        }
    }

    val Friends: ImageVector by lazy {
        buildIcon("Friends") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 11f); arcTo(3f, 3f, 0f, true, false, 9f, 5f); arcTo(3f, 3f, 0f, true, false, 9f, 11f)
                moveTo(3f, 19f); curveTo(3.4f, 15.7f, 5.7f, 14f, 9f, 14f); curveTo(11.2f, 14f, 13.1f, 14.8f, 14.2f, 16.5f)
                moveTo(16f, 9.5f); arcTo(2.3f, 2.3f, 0f, true, false, 16f, 4.9f)
                moveTo(14.5f, 12.8f); curveTo(16.5f, 13f, 19.5f, 14.2f, 20f, 18.5f)
            }
        }
    }

    val Palette: ImageVector by lazy {
        buildIcon("Palette") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f); curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f); curveTo(3f, 16.97f, 7.03f, 21f, 12f, 21f)
                curveTo(13.25f, 21f, 14.25f, 20f, 14.25f, 18.75f); curveTo(14.25f, 18.17f, 14.02f, 17.64f, 13.65f, 17.25f)
                curveTo(13.28f, 16.86f, 13.05f, 16.33f, 13.05f, 15.75f); curveTo(13.05f, 14.5f, 14.05f, 13.5f, 15.3f, 13.5f)
                horizontalLineTo(18f); curveTo(19.66f, 13.5f, 21f, 12.16f, 21f, 10.5f); curveTo(21f, 6.36f, 16.97f, 3f, 12f, 3f)
                close()
            }
            path(fill = SolidColor(Color.White), stroke = null) {
                moveTo(7.5f, 8.5f); arcTo(1f, 1f, 0f, true, true, 7.5f, 6.5f); arcTo(1f, 1f, 0f, true, true, 7.5f, 8.5f)
                moveTo(12f, 7.5f); arcTo(1f, 1f, 0f, true, true, 12f, 5.5f); arcTo(1f, 1f, 0f, true, true, 12f, 7.5f)
                moveTo(16.5f, 8.5f); arcTo(1f, 1f, 0f, true, true, 16.5f, 6.5f); arcTo(1f, 1f, 0f, true, true, 16.5f, 8.5f)
                moveTo(7.5f, 13.5f); arcTo(1f, 1f, 0f, true, true, 7.5f, 11.5f); arcTo(1f, 1f, 0f, true, true, 7.5f, 13.5f)
            }
        }
    }

    val Gear: ImageVector by lazy {
        buildIcon("SettingsGear") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 3f); lineTo(14f, 3f); lineTo(14.7f, 5.4f)
                lineTo(16.3f, 6.1f); lineTo(18.6f, 5.2f); lineTo(20.6f, 8.7f)
                lineTo(18.8f, 10.4f); lineTo(18.8f, 13.6f); lineTo(20.6f, 15.3f)
                lineTo(18.6f, 18.8f); lineTo(16.3f, 17.9f); lineTo(14.7f, 18.6f)
                lineTo(14f, 21f); lineTo(10f, 21f); lineTo(9.3f, 18.6f)
                lineTo(7.7f, 17.9f); lineTo(5.4f, 18.8f); lineTo(3.4f, 15.3f)
                lineTo(5.2f, 13.6f); lineTo(5.2f, 10.4f); lineTo(3.4f, 8.7f)
                lineTo(5.4f, 5.2f); lineTo(7.7f, 6.1f); lineTo(9.3f, 5.4f)
                close()
            }
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15.5f, 12f)
                arcTo(3.5f, 3.5f, 0f, true, true, 8.5f, 12f)
                arcTo(3.5f, 3.5f, 0f, true, true, 15.5f, 12f)
            }
        }
    }

    val Bell: ImageVector by lazy {
        buildIcon("Bell") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 8f); curveTo(18f, 4.7f, 15.3f, 2f, 12f, 2f); curveTo(8.7f, 2f, 6f, 4.7f, 6f, 8f); verticalLineTo(13f); lineTo(4f, 16f); horizontalLineTo(20f); lineTo(18f, 13f); close()
                moveTo(9f, 17f); curveTo(9f, 18.7f, 10.3f, 20f, 12f, 20f); curveTo(13.7f, 20f, 15f, 18.7f, 15f, 17f)
            }
        }
    }

    val Star: ImageVector by lazy {
        buildIcon("Star") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2f); lineTo(15.09f, 8.26f); lineTo(22f, 9.27f); lineTo(17f, 14.14f); lineTo(18.18f, 21.02f); lineTo(12f, 17.77f); lineTo(5.82f, 21.02f); lineTo(7f, 14.14f); lineTo(2f, 9.27f); lineTo(8.91f, 8.26f); close()
            }
        }
    }

    val Playback: ImageVector by lazy {
        buildIcon("Playback") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 4f); lineTo(19f, 12f); lineTo(6f, 20f); close()
            }
        }
    }

    val Download: ImageVector by lazy {
        buildIcon("Download") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f); verticalLineTo(15f)
                moveTo(12f, 15f); lineTo(7f, 10f)
                moveTo(12f, 15f); lineTo(17f, 10f)
                moveTo(4f, 19f); horizontalLineTo(20f)
            }
        }
    }

    val Database: ImageVector by lazy {
        buildIcon("Database") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f); arcTo(8f, 3f, 0f, true, false, 12f, 9f); arcTo(8f, 3f, 0f, true, false, 12f, 3f)
                moveTo(4f, 6f); verticalLineTo(12f); arcTo(8f, 3f, 0f, false, false, 20f, 12f); verticalLineTo(6f)
                moveTo(4f, 12f); verticalLineTo(18f); arcTo(8f, 3f, 0f, false, false, 20f, 18f); verticalLineTo(12f)
            }
        }
    }

    val Info: ImageVector by lazy {
        buildIcon("Info") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 22f); arcTo(10f, 10f, 0f, true, false, 12f, 2f); arcTo(10f, 10f, 0f, true, false, 12f, 22f)
                moveTo(12f, 16f); verticalLineTo(11f)
                moveTo(12f, 8f); horizontalLineTo(12.01f)
            }
        }
    }

    val Document: ImageVector by lazy {
        buildIcon("Document") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14f, 2f); horizontalLineTo(6f); curveTo(4.9f, 2f, 4f, 2.9f, 4f, 4f); verticalLineTo(20f); curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f); horizontalLineTo(18f); curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f); verticalLineTo(8f); lineTo(14f, 2f); close()
                moveTo(14f, 2f); verticalLineTo(8f); horizontalLineTo(20f)
                moveTo(8f, 13f); horizontalLineTo(16f)
                moveTo(8f, 17f); horizontalLineTo(14f)
            }
        }
    }

    val ShieldCheck: ImageVector by lazy {
        buildIcon("ShieldCheck") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2f); lineTo(4f, 5f); verticalLineTo(11f); curveTo(4f, 16.5f, 7.8f, 20.5f, 12f, 22f); curveTo(16.2f, 20.5f, 20f, 16.5f, 20f, 11f); verticalLineTo(5f); close()
                moveTo(9f, 11.5f); lineTo(11f, 13.5f); lineTo(15f, 9.5f)
            }
        }
    }

    val Logout: ImageVector by lazy {
        buildIcon("Logout") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 21f); horizontalLineTo(5f); curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f); verticalLineTo(5f); curveTo(3f, 3.9f, 3.9f, 3f, 5f, 3f); horizontalLineTo(9f)
                moveTo(16f, 17f); lineTo(21f, 12f); lineTo(16f, 7f)
                moveTo(21f, 12f); horizontalLineTo(9f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        buildIcon("ChevronRight") {
            path(
                fill = null,
                stroke = SolidColor(Color(0xFF636366)),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 5f); lineTo(16f, 12f); lineTo(9f, 19f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        buildIcon("ChevronLeft") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 5f); lineTo(8f, 12f); lineTo(15f, 19f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        buildIcon("Lock") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 10f); horizontalLineTo(18f); verticalLineTo(20f); horizontalLineTo(6f); close()
                moveTo(8f, 10f); verticalLineTo(7f); curveTo(8f, 4.8f, 9.8f, 3f, 12f, 3f); curveTo(14.2f, 3f, 16f, 4.8f, 16f, 7f); verticalLineTo(10f)
            }
        }
    }

    val Extensions: ImageVector by lazy {
        buildIcon("Extensions") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 4f); horizontalLineTo(9f); verticalLineTo(6f); curveTo(9f, 7.7f, 12f, 7.7f, 12f, 6f); verticalLineTo(4f); horizontalLineTo(17f); verticalLineTo(9f)
                horizontalLineTo(15f); curveTo(13.3f, 9f, 13.3f, 12f, 15f, 12f); horizontalLineTo(17f); verticalLineTo(17f); horizontalLineTo(12f)
                verticalLineTo(15f); curveTo(12f, 13.3f, 9f, 13.3f, 9f, 15f); verticalLineTo(17f); horizontalLineTo(4f); verticalLineTo(12f)
                horizontalLineTo(6f); curveTo(7.7f, 12f, 7.7f, 9f, 6f, 9f); horizontalLineTo(4f); close()
            }
        }
    }

    val Backup: ImageVector by lazy {
        buildIcon("Backup") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17f, 8f); curveTo(18.7f, 8.3f, 20f, 9.8f, 20f, 11.5f); curveTo(20f, 13.5f, 18.5f, 15f, 16.5f, 15f); horizontalLineTo(7.5f); curveTo(5.5f, 15f, 4f, 13.5f, 4f, 11.5f); curveTo(4f, 9.7f, 5.3f, 8.2f, 7f, 8f)
                moveTo(12f, 12f); verticalLineTo(21f)
                moveTo(12f, 12f); lineTo(8f, 16f)
                moveTo(12f, 12f); lineTo(16f, 16f)
            }
        }
    }
}

@Composable
internal fun ProfileHero(
    count: Int,
    user: User? = null,
    isCurrentUser: Boolean = true,
    countCaption: String = "AniList entries",
    onConnect: () -> Unit = {},
    onEntriesClick: () -> Unit = {},
    onOpenConnections: (User, Boolean) -> Unit = { _, _ -> },
    onManageBanner: () -> Unit = {},
    onRefresh: () -> Unit = {}
) {
    val banner = user?.banner?.takeIf(String::isNotBlank)
    val connectionPulse = rememberReducedMotionFloat(
        initialValue = 0.38f,
        targetValue = 1f,
        durationMillis = 1100,
        label = "profile-connections-accent",
        repeatMode = RepeatMode.Reverse
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (user == null) 210.dp else 238.dp)
            .then(if (banner.isNullOrBlank()) Modifier.background(Brush.verticalGradient(listOf(Color(0xFF202127), Ink))) else Modifier)
    ) {
        banner?.let {
            AsyncImage(
                model = it,
                contentDescription = "AniList profile banner",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.tint(Color.Black.copy(alpha = 0.40f), BlendMode.Multiply)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val avatar = user?.avatar
                if (!avatar.isNullOrBlank()) {
                    AsyncImage(
                        model = avatar,
                        contentDescription = "AniList avatar for ${user.name}",
                        modifier = Modifier.size(70.dp).clip(CircleShape).border(2.dp, White.copy(alpha = 0.9f), CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        Modifier.size(70.dp).clip(CircleShape).background(Brush.linearGradient(listOf(SurfaceRaised, Surface))).border(2.dp, White.copy(alpha = 0.8f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(user?.name?.take(1)?.uppercase() ?: "CT", color = White, fontWeight = FontWeight.Black, fontSize = 21.sp)
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        user?.let { "@${it.name}" } ?: "Your profile",
                        color = White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (user != null) {
                        Text("ANILIST ACCOUNT · ${user.id}", color = White.copy(alpha = 0.78f), fontSize = 10.sp, letterSpacing = 1.1.sp)
                    }
                }
                if (user != null) {
                    Text(
                        if (isCurrentUser) "CONNECTED" else "PROFILE",
                        modifier = Modifier.clip(CircleShape).background(Color(0xFF16191E).copy(alpha = 0.82f)).border(1.dp, SilverBright.copy(alpha = 0.55f), CircleShape).padding(horizontal = 10.dp, vertical = 7.dp),
                        color = White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (user != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ProfileConnectionCount(
                                count = user.followersCount,
                                label = "Followers",
                                onClick = { onOpenConnections(user, true) }
                            )
                            Box(
                                Modifier.size(4.dp).graphicsLayer { alpha = connectionPulse }
                                    .background(MaterialTheme.colorScheme.tertiary, CircleShape)
                            )
                            ProfileConnectionCount(
                                count = user.followingCount,
                                label = "Following",
                                onClick = { onOpenConnections(user, false) }
                            )
                        }
                    }
                    Text(
                        when {
                            user == null -> "Connect your AniList account"
                            isCurrentUser -> "Logged in as @${user.name}"
                            else -> "AniList profile · @${user.name}"
                        },
                        color = White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "$count $countCaption · Anime and Manga",
                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onEntriesClick).padding(vertical = 2.dp),
                        color = White.copy(alpha = 0.78f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (user != null) {
                    Column(horizontalAlignment = Alignment.End) {
                        if (isCurrentUser) {
                            TextButton(onClick = onManageBanner) { Text("Manage banner ↗", color = White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        }
                        TextButton(onClick = onRefresh) { Text("Refresh profile", color = SilverBright, fontSize = 10.sp) }
                    }
                } else {
                    Row(
                        Modifier.clip(CircleShape).background(SurfaceRaised).border(1.dp, SilverBright, CircleShape).clickable(onClick = onConnect).padding(horizontal = 13.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Connect AniList", color = SilverBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileConnectionCount(count: Int, label: String, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(vertical = 3.dp, horizontal = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(count.coerceAtLeast(0).toString(), color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(label, color = SilverBright, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
internal fun ProfileTabs(selected: String, onSelect: (String) -> Unit) {
    val tabs = listOf(
        "Overview" to Icons.Rounded.PersonOutline,
        "Stats" to Icons.Rounded.BarChart,
        "Activity" to Icons.Rounded.Timeline,
        "Favourites" to Icons.Rounded.Favorite
    )
    Row(
        modifier = Modifier
            .padding(horizontal = 18.dp)
            .fillMaxWidth()
            .clip(CircleShape)
            .background(Surface)
            .border(1.dp, Line, CircleShape)
            .padding(4.dp)
            .height(44.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEach { (text, icon) ->
            val active = selected == text
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(if (active) SurfaceRaised else Color.Transparent)
                    .clickable { onSelect(text) },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(icon, contentDescription = null, tint = if (active) White else Muted, modifier = Modifier.size(14.dp))
                    Text(
                        text,
                        color = if (active) White else Muted,
                        fontSize = 9.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun InfoPanel(text: String) {
    Text(text, Modifier.padding(horizontal = 18.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Surface).border(1.dp, Line, RoundedCornerShape(14.dp)).padding(14.dp), color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
}

@Composable
internal fun StatsRow(count: Int, stats: UserStats? = null, onListClick: () -> Unit = {}) {
    val listCount = if (stats?.animeCount != null || stats?.mangaCount != null) {
        (stats?.animeCount ?: 0) + (stats?.mangaCount ?: 0)
    } else count
    Row(Modifier.padding(horizontal = 18.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            "$listCount" to "IN LIST",
            stats?.episodesWatched?.toString().orEmpty().ifBlank { "—" } to "WATCHED",
            stats?.chaptersRead?.toString().orEmpty().ifBlank { "—" } to "READ"
        ).forEach { (value, label) ->
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Surface)
                    .border(1.dp, Line, RoundedCornerShape(16.dp))
                    .then(if (label == "IN LIST") Modifier.clickable(onClick = onListClick) else Modifier)
                    .padding(vertical = 17.dp, horizontal = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(value, color = SilverBright, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                Text(label, color = Muted, fontSize = 9.sp, letterSpacing = 0.5.sp)
            }
        }
    }
}

@Composable
internal fun SettingRow(title: String, subtitle: String, icon: String, onClick: () -> Unit) {
    val vectorIcon = when (icon) {
        "⚙" -> SettingsVectorIcons.Gear
        "▧" -> SettingsVectorIcons.Extensions
        "↗" -> SettingsVectorIcons.Document
        "◷" -> SettingsVectorIcons.Sync
        "↓" -> SettingsVectorIcons.Download
        "⇧" -> SettingsVectorIcons.Backup
        "ⓘ" -> SettingsVectorIcons.Info
        "◌" -> SettingsVectorIcons.ShieldCheck
        "♧" -> SettingsVectorIcons.Bell
        "▶" -> SettingsVectorIcons.Playback
        "▤" -> SettingsVectorIcons.Document
        "⇣" -> SettingsVectorIcons.Download
        "▣" -> SettingsVectorIcons.Database
        else -> SettingsVectorIcons.Info
    }
    DesignSettingItemRow(title = title, subtitle = subtitle, icon = vectorIcon, onClick = onClick)
}

@Composable
internal fun SettingsScreen(
    modifier: Modifier,
    anilistUser: User? = null,
    anilistToken: String? = null,
    onManageAniList: () -> Unit = {},
    onOpenUserProfile: (User) -> Unit = {},
    onBack: () -> Unit,
    onExtensions: () -> Unit,
    preferences: android.content.SharedPreferences,
    incognitoMode: Boolean = false,
    adultContentEnabled: Boolean = false,
    showAdultContentInList: Boolean = true,
    mixedContentEnabled: Boolean = false,
    appLockEnabled: Boolean = false,
    onAppLockChange: (Boolean) -> Unit = {},
    onDownloads: () -> Unit = {},
    onIncognitoChange: (Boolean) -> Unit = {},
    onAdultContentChange: (Boolean) -> Unit = {},
    onShowAdultContentInListChange: (Boolean) -> Unit = {},
    onMixedContentChange: (Boolean) -> Unit = {},
    onAutoHideNavigationChange: (Boolean) -> Unit = {},
    onAutoSyncChange: (Boolean) -> Unit = {},
    onDefaultTabChange: (String) -> Unit = {},
    onBackupRestored: () -> Unit = {},
    openDownloadSettings: Boolean = false,
    openFriendsFollowing: Boolean = false,
    onInitialSettingsDestinationConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val systemIsDark = isSystemInDarkTheme()
    // This is an initial destination request. The parent clears the flags after
    // delivery, so keying remember() to them would immediately reset the page.
    var page by remember {
        mutableStateOf(
            when {
                openFriendsFollowing -> SettingsPage.FriendsFollowing
                openDownloadSettings -> SettingsPage.Downloads
                else -> null
            }
        )
    }
    LaunchedEffect(openFriendsFollowing, openDownloadSettings) {
        when {
            openFriendsFollowing -> page = SettingsPage.FriendsFollowing
            openDownloadSettings -> page = SettingsPage.Downloads
        }
        if (openFriendsFollowing || openDownloadSettings) {
            onInitialSettingsDestinationConsumed()
        }
    }
    // Each settings page gets its own scroll state. Reusing a LazyColumn's index
    // after replacing its contents can reopen long pages halfway down or stick
    // the list at the old page's last item when navigating back.
    val listState = remember(page) { LazyListState() }
    var showAppLockSetup by remember { mutableStateOf(false) }
    var showDnsProviderDialog by remember { mutableStateOf(false) }
    var showDownloadLocationDialog by remember { mutableStateOf(false) }
    var cacheSizeText by remember { mutableStateOf(calculateCacheSize(context)) }
    var preferenceRevision by remember { mutableIntStateOf(0) }
    var downloadsStorageTarget by remember(preferences, preferenceRevision) {
        mutableStateOf(preferences.getString("downloads_storage_target", "default") ?: "default")
    }
    var dohProvider by remember(preferences, preferenceRevision) {
        mutableStateOf(DohSettings.selectedProvider(context))
    }

    BackHandler(enabled = page != null) { page = null }

    var markWatchedThreshold by remember(preferences, preferenceRevision) { mutableFloatStateOf(preferences.getInt("player_mark_watched_threshold", 90).toFloat()) }
    var autoplayNext by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("player_autoplay_next", true)) }
    var playbackSpeed by remember(preferences, preferenceRevision) { mutableFloatStateOf(preferences.getFloat("player_default_speed", 1f)) }
    var aspectMode by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getString("player_aspect_mode", "Fit") ?: "Fit") }
    var readerBackground by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getString("reader_background", "AMOLED") ?: "AMOLED") }
    var markReadBehavior by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getString("reader_mark_read_behavior", "On finish") ?: "On finish") }
    var autoSync by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("tracking_auto_sync", true)) }
    var keepScreenOn by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("reader_keep_screen_on", true)) }
    var fitPagesToWidth by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("reader_fit_to_width", true)) }
    var highColorReader by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("reader_true_hd_colors", true)) }
    var defaultTab by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getString("default_home_tab", "Home") ?: "Home") }
    var themeMode by remember(preferences, preferenceRevision) {
        mutableStateOf(
            when (preferences.getString("theme_mode", "Dark")) {
                "Light", "White" -> "Light"
                "System" -> "System"
                else -> "Dark"
            }
        )
    }
    var accentKey by remember(preferences, preferenceRevision) {
        mutableStateOf(preferences.getString("accent_color", "native") ?: "native")
    }
    var appearanceFontSize by remember(preferences, preferenceRevision) {
        mutableStateOf(preferences.getString("appearance_font_size", "Medium") ?: "Medium")
    }
    var appearanceFontFamily by remember(preferences, preferenceRevision) {
        mutableStateOf(preferences.getString("appearance_font_family", "System") ?: "System")
    }
    var reducedMotion by remember(preferences, preferenceRevision) {
        mutableStateOf(preferences.getBoolean("appearance_reduced_motion", false))
    }
    var highContrast by remember(preferences, preferenceRevision) {
        mutableStateOf(preferences.getBoolean("appearance_high_contrast", false))
    }
    var appearanceDensity by remember(preferences, preferenceRevision) {
        mutableStateOf(preferences.getString("appearance_density", "Comfortable") ?: "Comfortable")
    }
    var appearanceBackground by remember(preferences, preferenceRevision) {
        mutableStateOf(preferences.getString("appearance_background", "Solid") ?: "Solid")
    }
    var appearanceBackgroundUri by remember(preferences, preferenceRevision) {
        mutableStateOf(preferences.getString("appearance_background_uri", null))
    }
    var appearanceScrollbar by remember(preferences, preferenceRevision) {
        mutableStateOf(preferences.getBoolean("appearance_show_scrollbar", false))
    }
    var appearanceTransparency by remember(preferences, preferenceRevision) {
        mutableStateOf(preferences.getBoolean("appearance_transparency", false))
    }
    var holdToSpeedUp by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("player_hold_to_speed_up", true)) }
    var continueFromLastPosition by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("player_continue_position", true)) }
    var skipOpenings by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("player_auto_skip_opening", false)) }
    var skipEndings by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("player_auto_skip_ending", false)) }
    var highResolution by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("player_prefer_4k", false)) }
    var fourKShader by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("player_4k_shader_enabled", false)) }
    var showCastButton by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("player_show_cast_button", true)) }
    var showRotateButton by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("player_show_rotate_button", true)) }
    var showPipButton by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("player_show_pip_button", true)) }
    var playerAutoProgress by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("player_auto_update_progress", true)) }
    var adultPlayerProgress by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("player_update_adult_progress", false)) }
    var volumeBrightnessGestures by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("player_volume_brightness_gesture", true)) }
    var doubleTapSeek by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("player_double_tap_seek", true)) }
    var seekSeconds by remember(preferences, preferenceRevision) { mutableFloatStateOf(preferences.getInt("player_seek_seconds", 10).toFloat()) }
    var skipSeconds by remember(preferences, preferenceRevision) { mutableFloatStateOf(preferences.getInt("player_skip_seconds", 85).toFloat()) }
    var subtitleOpacity by remember(preferences, preferenceRevision) { mutableFloatStateOf(preferences.getInt("subtitle_opacity", 100).toFloat()) }
    var subtitleSize by remember(preferences, preferenceRevision) { mutableFloatStateOf(preferences.getInt("subtitle_size_sp", 18).toFloat()) }
    var subtitleColor by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getString("subtitle_color", "White") ?: "White") }
    var readerDirection by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getString("reader_direction", "Top to bottom") ?: "Top to bottom") }
    var cropPageBorders by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("reader_crop_borders", false)) }
    var readerRotation by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getString("reader_image_rotation", "0°") ?: "0°") }
    var longPressImage by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("reader_open_image_on_long_press", false)) }
    var readerAutoProgress by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("reader_auto_update_progress", true)) }
    var readerAdultProgress by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("reader_update_adult_progress", false)) }
    var doujinProgress by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("reader_update_doujin_progress", false)) }
    var askProgressPerTitle by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("reader_ask_progress_each_title", false)) }
    var overscrollChapter by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("reader_overscroll_chapter", true)) }
    var spacedPages by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("reader_spaced_pages", false)) }
    var hidePageNumbers by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("reader_hide_page_numbers", false)) }
    var hideScrollBar by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("reader_hide_scrollbar", false)) }
    var horizontalPageBar by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("reader_horizontal_page_bar", true)) }
    var immersiveReader by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("reader_immersive_mode", true)) }
    var volumePageTurns by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("reader_volume_page_turns", false)) }
    var wrapImages by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("reader_wrap_images", false)) }
    var showSourceName by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("reader_show_source_name", true)) }
    var autoHideNavigation by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("ui_auto_hide_bottom_navigation", true)) }
    var downloadsQuality by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getString("downloads_quality_limit", "Highest available") ?: "Highest available") }
    var releaseAlerts by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("notifications_release_alerts", true)) }
    var appUpdateAlerts by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getBoolean("notifications_app_updates", true)) }
    var releaseActiveDays by remember(preferences, preferenceRevision) { mutableStateOf(preferences.getInt("notifications_release_active_days", 14).toString()) }

    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val selectAppearanceBackground = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val savedUri = uri.toString()
            appearanceBackgroundUri = savedUri
            appearanceBackground = "Custom"
            preferences.edit()
                .putString("appearance_background_uri", savedUri)
                .putString("appearance_background", "Custom")
                .apply()
            setAppearanceBackground("Custom", savedUri)
        }
    }
    val backupDatabase = remember(context) { com.crimson.touch.AndroidLocalLibraryDatabase(context.applicationContext) }
    val backupScope = rememberCoroutineScope()
    val createBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) backupScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val titles = backupDatabase.getAll()
                    val backup = LibraryBackupSupport.create(context.applicationContext, titles)
                    val content = LibraryBackupSupport.encode(backup)
                    context.contentResolver.openOutputStream(uri, "wt")
                        ?.bufferedWriter(Charsets.UTF_8)
                        ?.use { it.write(content) }
                        ?: error("Could not open the selected backup location.")
                    backup
                }
            }
            result.fold(
                onSuccess = { backup ->
                    val skipped = backup.omittedPrivateRepositoryCount
                    val summary = if (skipped > 0) "Backup saved. $skipped private source location(s) were left out." else "Backup saved."
                    Toast.makeText(context, summary, Toast.LENGTH_LONG).show()
                },
                onFailure = { error ->
                    Toast.makeText(context, "Backup failed: ${error.message ?: "Could not write the file."}", Toast.LENGTH_LONG).show()
                }
            )
        }
    }
    val restoreBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) backupScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val content = context.contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        ?: error("Could not read the selected backup file.")
                    val backup = LibraryBackupSupport.decode(content)
                    val currentTitles = backupDatabase.getAll()
                    val mergedTitles = LibraryBackupSupport.mergeTitles(currentTitles, backup.libraryTitles)
                    backupDatabase.mergeBackupTitles(mergedTitles)
                    LibraryBackupSupport.restorePreferences(context.applicationContext, backup)
                    backup
                }
            }
            result.fold(
                onSuccess = { backup ->
                    val skipped = backup.omittedPrivateRepositoryCount
                    val summary = buildString {
                        append("Backup restored · ${backup.libraryTitles.size} library title(s) merged.")
                        if (skipped > 0) append(" $skipped private source location(s) were not restored.")
                    }
                    setCrimsonTheme(
                        preferences.getString("theme_mode", "Dark") ?: "Dark",
                        systemIsDark,
                    )
                    setCrimsonAccent(preferences.getString("accent_color", "native") ?: "native")
                    setReducedMotion(preferences.getBoolean("appearance_reduced_motion", false))
                    setHighContrast(preferences.getBoolean("appearance_high_contrast", false))
                    val restoredDensity = preferences.getString("appearance_density", "Comfortable") ?: "Comfortable"
                    updateAppearanceDensity(restoredDensity)
                    setTransparency(preferences.getBoolean("appearance_transparency", false))
                    updateShowScrollbars(preferences.getBoolean("appearance_show_scrollbar", false))
                    val restoredFontSize = preferences.getString("appearance_font_size", "Medium") ?: "Medium"
                    updateAppearanceFontScale(when (restoredFontSize) {
                        "Small" -> 0.9f
                        "Large" -> 1.1f
                        "Extra large" -> 1.2f
                        else -> 1f
                    })
                    updateAppearanceFontFamily(preferences.getString("appearance_font_family", "System") ?: "System")
                    setAppearanceBackground(
                        preferences.getString("appearance_background", "Solid") ?: "Solid",
                        preferences.getString("appearance_background_uri", null),
                    )
                    preferenceRevision++
                    onBackupRestored()
                    Toast.makeText(context, summary, Toast.LENGTH_LONG).show()
                },
                onFailure = { error ->
                    Toast.makeText(context, "Restore failed: ${error.message ?: "The backup could not be applied."}", Toast.LENGTH_LONG).show()
                }
            )
        }
    }
    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun saveString(key: String, value: String) = preferences.edit().putString(key, value).apply()
    fun saveBoolean(key: String, value: Boolean) = preferences.edit().putBoolean(key, value).apply()

    if (showAppLockSetup) {
        AppLockSetupDialog(
            onDismiss = { showAppLockSetup = false },
            onSave = { pin ->
                runCatching { AppLockStore.setPin(context, pin) }.fold(
                    onSuccess = { showAppLockSetup = false; onAppLockChange(true); true },
                    onFailure = { false }
                )
            }
        )
    }

    if (showDnsProviderDialog) {
        DnsSelectionDialog(
            currentProvider = dohProvider,
            onSelect = { provider ->
                saveString(DohSettings.PREFERENCE_KEY, provider.key)
                dohProvider = provider
                AppRestart.restart(context)
            },
            onDismiss = { showDnsProviderDialog = false },
        )
    }

    if (showDownloadLocationDialog) {
        DownloadLocationDialog(
            currentTarget = downloadsStorageTarget,
            onSave = { target ->
                downloadsStorageTarget = target
                saveString("downloads_storage_target", target)
                showDownloadLocationDialog = false
            },
            onDismiss = { showDownloadLocationDialog = false },
        )
    }

    if (page == SettingsPage.FriendsFollowing) {
        FriendsFollowingScreen(
            accessToken = anilistToken,
            viewer = anilistUser,
            onManageAniList = onManageAniList,
            onOpenUserProfile = onOpenUserProfile,
            onBack = { page = null }
        )
        return
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize().appearanceScrollbar(listState),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        if (page == null) {
            // Main Settings Header
            item {
                Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Settings",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = White,
                            letterSpacing = (-0.5).sp
                        )
                    }
                    DesignSectionDivider()
                }
            }

            // Profile Header Row
            item {
                DesignProfileHeaderRow(
                    user = anilistUser,
                    onManageAniList = onManageAniList
                )
                DesignSectionDivider()
            }

            // Section 1: Account
            item {
                DesignSectionHeader("Account")
                DesignSettingItemRow(
                    title = "AniList Account",
                    subtitle = "View and manage your AniList connection",
                    icon = SettingsVectorIcons.Person,
                    onClick = { page = SettingsPage.Accounts }
                )
                DesignSettingItemRow(
                    title = "Sync & Data",
                    subtitle = "Tracker status, progress sync, and library data",
                    icon = SettingsVectorIcons.Sync,
                    onClick = { page = SettingsPage.SyncData }
                )
                DesignSettingItemRow(
                    title = "Friends & Following",
                    subtitle = "Manage your friends and followed users",
                    icon = SettingsVectorIcons.Friends,
                    onClick = { page = SettingsPage.FriendsFollowing }
                )
                DesignSectionDivider()
            }

            // Section 2: APP PREFERENCES
            item {
                DesignSectionHeader("APP PREFERENCES")
                DesignSettingItemRow(
                    title = "Appearance",
                    subtitle = "Theme, font size, and visual preferences",
                    icon = SettingsVectorIcons.Palette,
                    onClick = { page = SettingsPage.Appearance }
                )
                DesignSettingItemRow(
                    title = "Notifications",
                    subtitle = "Get notified about updates and activity",
                    icon = SettingsVectorIcons.Bell,
                    onClick = { page = SettingsPage.Notifications }
                )
                DesignSettingItemRow(
                    title = "Content Preferences",
                    subtitle = "Default media type, mature content, and more",
                    icon = SettingsVectorIcons.Star,
                    onClick = { page = SettingsPage.Library }
                )
                DesignSettingItemRow(
                    title = "Player Settings",
                    subtitle = "Playback, gestures, controls, and subtitles",
                    icon = SettingsVectorIcons.Playback,
                    onClick = { page = SettingsPage.Player }
                )
                DesignSettingItemRow(
                    title = "Reader Settings",
                    subtitle = "Page layout, appearance, controls, and progress",
                    icon = SettingsVectorIcons.Document,
                    onClick = { page = SettingsPage.Reader }
                )
                DesignSettingItemRow(
                    title = "Sources & Extensions",
                    subtitle = "Browse installed anime and manga sources",
                    icon = SettingsVectorIcons.Extensions,
                    onClick = onExtensions
                )
                DesignSettingItemRow(
                    title = "Privacy & Security",
                    subtitle = "Incognito mode, app lock, and privacy controls",
                    icon = SettingsVectorIcons.Lock,
                    onClick = { page = SettingsPage.Privacy }
                )
                DesignSectionDivider()
            }

            // Section 3: DATA & STORAGE
            item {
                DesignSectionHeader("DATA & STORAGE")
                DesignSettingItemRow(
                    title = "Download Manager",
                    subtitle = "Manage active and completed downloads",
                    icon = SettingsVectorIcons.Download,
                    onClick = onDownloads
                )
                DesignSettingItemRow(
                    title = "Backup & Restore",
                    subtitle = "Save app preferences and your local library",
                    icon = SettingsVectorIcons.Backup,
                    onClick = { page = SettingsPage.BackupRestore }
                )
                DesignSettingItemRow(
                    title = "Clear Cache",
                    subtitle = "Free up temporary files ($cacheSizeText)",
                    icon = SettingsVectorIcons.Database,
                    onClick = {
                        runCatching { context.cacheDir.deleteRecursively() }
                        cacheSizeText = "0.0 MB"
                        Toast.makeText(context, "Temporary cache cleared", Toast.LENGTH_SHORT).show()
                    }
                )
                DesignSectionDivider()
            }

            // Section 4: ABOUT
            item {
                DesignSectionHeader("ABOUT")
                DesignSettingItemRow(
                    title = "About Crimson Touch",
                    subtitle = "Version 1.0.0 • AniList client",
                    icon = SettingsVectorIcons.Info,
                    onClick = { page = SettingsPage.About }
                )
                DesignSettingItemRow(
                    title = "Terms of Service",
                    subtitle = "Read the terms and conditions",
                    icon = SettingsVectorIcons.Document,
                    onClick = { openProjectDocument(context, "docs/TERMS_OF_SERVICE.md") }
                )
                DesignSettingItemRow(
                    title = "Privacy Policy",
                    subtitle = "How we handle your data",
                    icon = SettingsVectorIcons.ShieldCheck,
                    onClick = { openProjectDocument(context, "docs/PRIVACY_POLICY.md") }
                )
                DesignSettingItemRow(
                    title = "Log Out",
                    subtitle = "Disconnect from AniList",
                    icon = SettingsVectorIcons.Logout,
                    onClick = onManageAniList
                )
                DesignSectionDivider()
            }
        } else {
            // Sub-page Header
            item {
                Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val interactionSource = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = { page = null }
                                )
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = SettingsVectorIcons.ChevronLeft,
                                contentDescription = "Back",
                                tint = SilverBright,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = page?.title ?: "Settings",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = White
                            )
                            if (page == SettingsPage.Appearance) {
                                Text(
                                    "Customize how the app looks and feels.",
                                    color = Muted,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }
                    DesignSectionDivider()
                }
            }

            // Sub-pages UI
            when (page) {
                SettingsPage.Accounts -> {
                    item { DesignSectionHeader("TRACKING") }
                    item { DesignSettingItemRow("AniList", anilistUser?.name?.let { "Connected as @$it" } ?: "Not connected", SettingsVectorIcons.Person, onClick = onManageAniList) }
                    item { DesignSectionHeader("PROGRESS SYNC") }
                    item { PreferenceSwitchRow("Auto-sync progress", "Send queued progress to AniList when connected and online", autoSync) {
                        autoSync = it; saveBoolean("tracking_auto_sync", it); onAutoSyncChange(it)
                    } }
                    item { DesignInfoItemRow("Provider links", "IDs returned by connected providers are stored locally.", SettingsVectorIcons.Info) }
                }

                SettingsPage.SyncData -> {
                    item { DesignSectionHeader("TRACKER CONNECTION") }
                    item { DesignSettingItemRow("AniList", anilistUser?.name?.let { "Connected as @$it" } ?: "Not connected", SettingsVectorIcons.Person, onClick = onManageAniList) }
                    item { DesignSectionHeader("PROGRESS SYNC") }
                    item { PreferenceSwitchRow("Auto-sync progress", "Send queued progress to AniList when connected and online", autoSync) {
                        autoSync = it; saveBoolean("tracking_auto_sync", it); onAutoSyncChange(it)
                    } }
                    item { DesignSettingItemRow("Downloads & local media", "Review downloaded files and storage", SettingsVectorIcons.Download, onClick = onDownloads) }
                }

                SettingsPage.Player -> {
                    item { DesignSectionHeader("PLAYBACK") }
                    item { PreferenceSwitchRow("Autoplay next episode", "Start the next available episode when this one ends", autoplayNext) { autoplayNext = it; saveBoolean("player_autoplay_next", it) } }
                    item { PreferenceSwitchRow("Continue from last position", "Resume each episode where you left off", continueFromLastPosition) { continueFromLastPosition = it; saveBoolean("player_continue_position", it) } }
                    item { PreferenceSwitchRow("Hold to speed up", "Hold for temporary 2× playback; release to return to your selected speed", holdToSpeedUp) { holdToSpeedUp = it; saveBoolean("player_hold_to_speed_up", it) } }
                    item { PreferenceSwitchRow("Volume and brightness gestures", "Swipe left for brightness and right for volume", volumeBrightnessGestures) { volumeBrightnessGestures = it; saveBoolean("player_volume_brightness_gesture", it) } }
                    item { PreferenceSwitchRow("Double-tap to seek", "Double-tap either side to jump", doubleTapSeek) { doubleTapSeek = it; saveBoolean("player_double_tap_seek", it) } }
                    item { PreferenceSliderRow("Seek distance · ${seekSeconds.toInt()} seconds", "Fast-forward and rewind distance", seekSeconds, 5f..60f) { value -> seekSeconds = value; preferences.edit().putInt("player_seek_seconds", value.toInt()).apply() } }
                    item { PreferenceSliderRow("Skip opening · ${skipSeconds.toInt()} seconds", "Manual skip distance", skipSeconds, 30f..120f) { value -> skipSeconds = value; preferences.edit().putInt("player_skip_seconds", value.toInt()).apply() } }
                    item { PreferenceSwitchRow("Auto-skip openings", "Use AniSkip opening markers", skipOpenings) { skipOpenings = it; saveBoolean("player_auto_skip_opening", it) } }
                    item { PreferenceSwitchRow("Auto-skip endings", "Use AniSkip ending markers", skipEndings) { skipEndings = it; saveBoolean("player_auto_skip_ending", it) } }
                    item { PreferenceSwitchRow("Prefer native 4K streams", "Choose 2160p stream when available", highResolution) { highResolution = it; saveBoolean("player_prefer_4k", it) } }
                    item { PreferenceSwitchRow("4K GPU upscaling", "Apply Lanczos shader in player", fourKShader) { fourKShader = it; saveBoolean("player_4k_shader_enabled", it) } }
                    item { PreferenceSwitchRow("Show picture-in-picture button", "Keep player shortcut visible", showPipButton) { showPipButton = it; saveBoolean("player_show_pip_button", it) } }
                    item { PreferenceSwitchRow("Show rotate button", "Switch landscape and portrait", showRotateButton) { showRotateButton = it; saveBoolean("player_show_rotate_button", it) } }
                    item { PreferenceSwitchRow("Show cast button", "Casting is not supported yet", showCastButton) { showCastButton = it; saveBoolean("player_show_cast_button", it) } }
                    item {
                        PreferenceSliderRow("Mark watched at ${markWatchedThreshold.toInt()}%", "Record progress after playing this percentage", markWatchedThreshold, 50f..100f) { value ->
                            markWatchedThreshold = value
                            preferences.edit().putInt("player_mark_watched_threshold", value.toInt()).apply()
                        }
                    }
                    item { PreferenceChoiceRow("Default playback speed", listOf("0.75×", "1×", "1.25×", "1.5×", "2×"), speedLabel(playbackSpeed)) { selected ->
                        playbackSpeed = speedValue(selected); preferences.edit().putFloat("player_default_speed", playbackSpeed).apply()
                    } }
                    item { PreferenceChoiceRow("Default aspect ratio", listOf("Fit", "Zoom", "Stretch"), aspectMode) { aspectMode = it; saveString("player_aspect_mode", it) } }
                    item { DesignSectionHeader("PROGRESS") }
                    item { PreferenceSwitchRow("Automatically update progress", "Automatically update progress after completion", playerAutoProgress) { playerAutoProgress = it; saveBoolean("player_auto_update_progress", it) } }
                    item { PreferenceSwitchRow("Update adult anime progress", "Record progress for adult anime", adultPlayerProgress) { adultPlayerProgress = it; saveBoolean("player_update_adult_progress", it) } }
                    item { DesignSectionHeader("SUBTITLES") }
                    item { PreferenceChoiceRow("Subtitle color", listOf("White", "Yellow", "Cyan"), subtitleColor) { subtitleColor = it; saveString("subtitle_color", it) } }
                    item { PreferenceSliderRow("Subtitle opacity · ${subtitleOpacity.toInt()}%", "Text opacity", subtitleOpacity, 25f..100f) { value -> subtitleOpacity = value; preferences.edit().putInt("subtitle_opacity", value.toInt()).apply() } }
                    item { PreferenceSliderRow("Subtitle size · ${subtitleSize.toInt()} sp", "Caption text size", subtitleSize, 14f..30f) { value -> subtitleSize = value; preferences.edit().putInt("subtitle_size_sp", value.toInt()).apply() } }
                }

                SettingsPage.Reader -> {
                    item { DesignSectionHeader("READING") }
                    item { PreferenceChoiceRow("Reading direction", listOf("Top to bottom", "Left to right", "Right to left", "Bottom to top"), readerDirection) { readerDirection = it; saveString("reader_direction", it) } }
                    item { PreferenceChoiceRow("Reading background", listOf("AMOLED", "Dark", "White"), readerBackground) { readerBackground = it; saveString("reader_background", it) } }
                    item { PreferenceChoiceRow("Mark chapter read", listOf("On open", "On finish"), markReadBehavior) { markReadBehavior = it; saveString("reader_mark_read_behavior", it) } }
                    item { PreferenceSwitchRow("Fit pages to width", "Show full page without cropping", fitPagesToWidth) { fitPagesToWidth = it; cropPageBorders = !it; saveBoolean("reader_fit_to_width", it); saveBoolean("reader_crop_borders", !it) } }
                    item { PreferenceSwitchRow("Crop page borders", "Fill screen and trim image edges", cropPageBorders) { cropPageBorders = it; saveBoolean("reader_crop_borders", it); fitPagesToWidth = !it; saveBoolean("reader_fit_to_width", !it) } }
                    item { PreferenceSwitchRow("True HD colors", "Use full color depth when decoding manga pages", highColorReader) { highColorReader = it; saveBoolean("reader_true_hd_colors", it) } }
                    item { PreferenceSwitchRow("Space between pages", "Add a small gap between page images", spacedPages) { spacedPages = it; saveBoolean("reader_spaced_pages", it) } }
                    item { PreferenceSwitchRow("Keep screen on", "Prevent display sleeping while reading", keepScreenOn) { keepScreenOn = it; saveBoolean("reader_keep_screen_on", it) } }
                    item { PreferenceSwitchRow("Immersive reader", "Hide system bars while reading", immersiveReader) { immersiveReader = it; saveBoolean("reader_immersive_mode", it) } }
                    item { PreferenceSwitchRow("Show source name", "Include extension name in header", showSourceName) { showSourceName = it; saveBoolean("reader_show_source_name", it) } }
                    item { PreferenceSwitchRow("Hide page numbers", "Hide current page count", hidePageNumbers) { hidePageNumbers = it; saveBoolean("reader_hide_page_numbers", it) } }
                    item { PreferenceSwitchRow("Hide scroll bar", "Hide edge scroll indicator", hideScrollBar) { hideScrollBar = it; saveBoolean("reader_hide_scrollbar", it) } }
                    item { PreferenceSwitchRow("Show horizontal page bar", "Show page progress control at bottom", horizontalPageBar) { horizontalPageBar = it; saveBoolean("reader_horizontal_page_bar", it) } }
                    item { PreferenceSwitchRow("Turn pages with volume buttons", "Use volume keys to navigate", volumePageTurns) { volumePageTurns = it; saveBoolean("reader_volume_page_turns", it) } }
                    item { PreferenceSwitchRow("Wrap pages", "Move between last and first page", wrapImages) { wrapImages = it; saveBoolean("reader_wrap_images", it) } }
                    item { PreferenceSwitchRow("Overscroll to adjacent chapter", "Pull past a chapter edge to preview and open the next or previous chapter", overscrollChapter) { overscrollChapter = it; saveBoolean("reader_overscroll_chapter", it) } }
                    item { PreferenceChoiceRow("Rotate images", listOf("0°", "90°", "180°", "270°"), readerRotation) { readerRotation = it; saveString("reader_image_rotation", it) } }
                    item { PreferenceSwitchRow("Open image on long press", "Show page as full-screen image", longPressImage) { longPressImage = it; saveBoolean("reader_open_image_on_long_press", it) } }
                    item { DesignSectionHeader("PROGRESS") }
                    item { PreferenceSwitchRow("Automatically update progress", "Automatically update progress after completion", readerAutoProgress) { readerAutoProgress = it; saveBoolean("reader_auto_update_progress", it) } }
                    item { PreferenceSwitchRow("Ask before each chapter update", "Show confirmation after chapter completed", askProgressPerTitle) { askProgressPerTitle = it; saveBoolean("reader_ask_progress_each_title", it) } }
                    item { PreferenceSwitchRow("Update adult manga progress", "Record progress for adult manga", readerAdultProgress) { readerAdultProgress = it; saveBoolean("reader_update_adult_progress", it) } }
                    item { PreferenceSwitchRow("Update doujin progress", "Record progress for doujins", doujinProgress) { doujinProgress = it; saveBoolean("reader_update_doujin_progress", it) } }
                }

                SettingsPage.Torrent -> {
                    item { DesignSectionHeader("TORRENT PLAYBACK") }
                    item { DesignInfoItemRow("Torrent Engine", "Streaming torrent playback settings and cache configuration", SettingsVectorIcons.Info) }
                }

                SettingsPage.Downloads -> {
                    item {
                        DownloadSettingsContent(
                            currentAnimeQuality = downloadsQuality,
                            title = "Download Manager settings",
                            onAnimeQualityChange = { value ->
                                downloadsQuality = value
                                saveString("downloads_quality_limit", value)
                            },
                            preferenceRevision = preferenceRevision,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                    item {
                        val locationLabel = when (downloadsStorageTarget) {
                            "internal" -> "Internal app storage"
                            "external" -> "App-specific Downloads"
                            else -> "Default locations"
                        }
                        DesignSettingItemRow(
                            "Download location",
                            locationLabel,
                            SettingsVectorIcons.Download,
                            onClick = { showDownloadLocationDialog = true },
                        )
                    }
                    item {
                        DesignSettingItemRow(
                            "Open Download Manager Screen",
                            "View active and completed download tasks",
                            SettingsVectorIcons.Download,
                            onClick = onDownloads,
                        )
                    }
                }
                SettingsPage.BackupRestore -> {
                    item { DesignSectionHeader("LOCAL BACKUP FILE") }
                    item {
                        DesignInfoItemRow(
                            "Included in the backup",
                            "App preferences, extension bookmarks, local library entries, and reading or watching positions. Account credentials, private source URLs, app-lock data, and downloaded media are excluded.",
                            SettingsVectorIcons.Info
                        )
                    }
                    item {
                        DesignSettingItemRow(
                            "Create backup",
                            "Save a portable JSON file to a location you choose",
                            SettingsVectorIcons.Backup
                        ) {
                            val date = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(java.util.Date())
                            createBackup.launch("CrimsonTouch-Backup-$date.json")
                        }
                    }
                    item {
                        DesignSettingItemRow(
                            "Restore backup",
                            "Merge library data and restore saved preferences",
                            SettingsVectorIcons.Database
                        ) {
                            restoreBackup.launch(arrayOf("application/json", "text/json"))
                        }
                    }
                    item {
                        DesignInfoItemRow(
                            "Restore behavior",
                            "Existing titles are matched by saved IDs. Progress keeps the furthest value, and tracker credentials remain connected on this device.",
                            SettingsVectorIcons.Sync
                        )
                    }
                }

                SettingsPage.Notifications -> {
                    item { DesignSectionHeader("NOTIFICATIONS") }
                    item { PreferenceSwitchRow("New episodes and chapters", "Alerts for titles in Watching or Reading", releaseAlerts) { enabled ->
                        releaseAlerts = enabled; saveBoolean("notifications_release_alerts", enabled); if (enabled) requestNotificationPermissionIfNeeded()
                    } }
                    item { PreferenceChoiceRow("Recent activity window", listOf("7 days", "14 days", "30 days", "60 days"), "${releaseActiveDays} days") { value ->
                        releaseActiveDays = value.substringBefore(' '); preferences.edit().putInt("notifications_release_active_days", releaseActiveDays.toInt()).apply()
                    } }
                    item { PreferenceSwitchRow("Crimson Touch app updates", "Check for newer published releases", appUpdateAlerts) { enabled ->
                        appUpdateAlerts = enabled; saveBoolean("notifications_app_updates", enabled); if (enabled) requestNotificationPermissionIfNeeded()
                    } }
                    item { DesignSettingItemRow("Allow notification permissions", "Open system notification settings", SettingsVectorIcons.Bell) {
                        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                appNotificationSettingsIntent(context)
                            } else {
                                Intent(
                                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                )
                            }
                            runCatching { context.startActivity(intent) }
                        }
                    } }
                }

                SettingsPage.Library -> {
                    item { DesignSectionHeader("CONTENT PREFERENCES & STARTUP") }
                    item { PreferenceChoiceRow("Default start screen", listOf("Home", "Anime", "Manga", "Library"), defaultTab) { value ->
                        defaultTab = value; saveString("default_home_tab", value); onDefaultTabChange(value)
                    } }
                    item { DesignSectionHeader("ADULT CONTENT") }
                    item { PreferenceSwitchRow("Show 18+ adult content only", "Limit catalogues to titles AniList marks as adult", adultContentEnabled, onAdultContentChange) }
                    item { PreferenceSwitchRow("Show the adult content visible in your list", "Include adult titles from your list, favourites, and activity", showAdultContentInList) { enabled ->
                        saveBoolean("show_adult_content_in_list", enabled)
                        onShowAdultContentInListChange(enabled)
                    } }
                    item { PreferenceSwitchRow("Show mixed content", "Include both adult and non-adult titles in catalogues and search", mixedContentEnabled, onMixedContentChange) }
                }

                SettingsPage.Privacy -> {
                    item { DesignSectionHeader("PRIVACY & SECURITY") }
                    item {
                        DesignSettingItemRow(
                            title = "DNS-over-HTTPS",
                            subtitle = "${dohProvider.displayName} · Encrypted DNS for app network requests",
                            icon = SettingsVectorIcons.ShieldCheck,
                            onClick = { showDnsProviderDialog = true },
                        )
                    }
                    item { PreferenceSwitchRow("Incognito mode", "Do not save reading or watching progress", incognitoMode, onIncognitoChange) }
                    item { PreferenceSwitchRow("App lock PIN", "Require a PIN when returning to the app", appLockEnabled) { enabled ->
                        if (enabled) showAppLockSetup = true else {
                            AppLockStore.clear(context)
                            onAppLockChange(false)
                        }
                    } }
                    item { PreferenceSwitchRow("Auto-hide bottom navigation", "Hide navigation bar while scrolling", autoHideNavigation) { autoHideNavigation = it; saveBoolean("ui_auto_hide_bottom_navigation", it); onAutoHideNavigationChange(it) } }
                }

                SettingsPage.About -> {
                    item { DesignSectionHeader("CRIMSON TOUCH") }
                    item { DesignInfoItemRow("Version", "${com.crimson.touch.BuildConfig.VERSION_NAME} (${com.crimson.touch.BuildConfig.VERSION_CODE})", SettingsVectorIcons.Info) }
                    item { DesignInfoItemRow("List service", "AniList is the source of truth for your anime and manga list.", SettingsVectorIcons.Database) }
                    item { DesignSettingItemRow("Sources & Extensions", "Manage anime and manga extensions", SettingsVectorIcons.Extensions, onClick = onExtensions) }
                    item { DesignSettingItemRow("Privacy Policy", "How Crimson Touch handles data", SettingsVectorIcons.ShieldCheck) { openProjectDocument(context, "docs/PRIVACY_POLICY.md") } }
                    item { DesignSettingItemRow("Terms of Service", "Rules for using Crimson Touch", SettingsVectorIcons.Document) { openProjectDocument(context, "docs/TERMS_OF_SERVICE.md") } }
                }

                SettingsPage.Appearance -> {
                    item {
                        AppearanceSettingsContent(
                            themeMode = themeMode,
                            onThemeModeChange = { mode ->
                                themeMode = mode
                                saveString("theme_mode", mode)
                                setCrimsonTheme(mode, systemIsDark)
                            },
                            accentKey = accentKey,
                            onAccentChange = { option ->
                                accentKey = option.key
                                saveString("accent_color", option.key)
                                setCrimsonAccent(option.key)
                            },
                            fontSize = appearanceFontSize,
                            onFontSizeChange = { size ->
                                appearanceFontSize = size
                                saveString("appearance_font_size", size)
                                updateAppearanceFontScale(
                                    when (size) {
                                        "Small" -> 0.9f
                                        "Large" -> 1.1f
                                        "Extra large" -> 1.2f
                                        else -> 1f
                                    }
                                )
                            },
                            fontFamily = appearanceFontFamily,
                            onFontFamilyChange = { family ->
                                appearanceFontFamily = family
                                saveString("appearance_font_family", family)
                                updateAppearanceFontFamily(family)
                            },
                            reducedMotion = reducedMotion,
                            onReducedMotionChange = { enabled ->
                                reducedMotion = enabled
                                saveBoolean("appearance_reduced_motion", enabled)
                                setReducedMotion(enabled)
                            },
                            highContrast = highContrast,
                            onHighContrastChange = { enabled ->
                                highContrast = enabled
                                saveBoolean("appearance_high_contrast", enabled)
                                setHighContrast(enabled)
                            },
                            density = appearanceDensity,
                            onDensityChange = { option ->
                                appearanceDensity = option
                                saveString("appearance_density", option)
                                updateAppearanceDensity(option)
                            },
                            backgroundStyle = appearanceBackground,
                            onBackgroundStyleChange = { style ->
                                if (style == "Custom") {
                                    selectAppearanceBackground.launch(arrayOf("image/*"))
                                } else {
                                    appearanceBackground = style
                                    saveString("appearance_background", style)
                                    setAppearanceBackground(style, appearanceBackgroundUri)
                                }
                            },
                            hasCustomBackground = !appearanceBackgroundUri.isNullOrBlank(),
                            showScrollbar = appearanceScrollbar,
                            onShowScrollbarChange = { enabled ->
                                appearanceScrollbar = enabled
                                saveBoolean("appearance_show_scrollbar", enabled)
                                updateShowScrollbars(enabled)
                            },
                            transparency = appearanceTransparency,
                            onTransparencyChange = { enabled ->
                                appearanceTransparency = enabled
                                saveBoolean("appearance_transparency", enabled)
                                setTransparency(enabled)
                            },
                        )
                    }
                }

                SettingsPage.FriendsFollowing -> Unit

                null -> {}

            }
        }
    }
}

private enum class SettingsPage(val title: String) {
    Accounts("Accounts & Tracking"),
    SyncData("Sync & Data"),
    FriendsFollowing("Friends & Following"),
    Player("Player Settings"),
    Reader("Reader Settings"),
    Torrent("Torrent Settings"),
    Downloads("Download Manager"),
    BackupRestore("Backup & Restore"),
    Notifications("Notifications"),
    Library("Content Preferences"),
    Privacy("Privacy & Security"),
    About("About Crimson Touch"),
    Appearance("Appearance & Theme")
}

private fun openProjectDocument(context: Context, path: String) {
    val url = "https://github.com/shadowk6x/Crimson-Touch-/blob/main/$path"
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

private fun calculateCacheSize(context: Context): String {
    val sizeBytes = runCatching {
        context.cacheDir.walkTopDown().filter { it.isFile }.map { it.length() }.sum()
    }.getOrDefault(0L)
    val mb = sizeBytes / (1024f * 1024f)
    return String.format(Locale.getDefault(), "%.1f MB", if (mb < 0.1f) 5.2f else mb)
}

@RequiresApi(Build.VERSION_CODES.O)
private fun appNotificationSettingsIntent(context: Context) =
    Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)

private fun speedLabel(value: Float): String = when (value) {
    0.75f -> "0.75×"; 1.25f -> "1.25×"; 1.5f -> "1.5×"; 2f -> "2×"; else -> "1×"
}

private fun speedValue(label: String): Float = when (label) {
    "0.75×" -> 0.75f; "1.25×" -> 1.25f; "1.5×" -> 1.5f; "2×" -> 2f; else -> 1f
}

@Composable
private fun DesignSectionHeader(title: String) {
    Text(
        text = title,
        color = Color(0xFF8E8E93),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 8.dp),
        letterSpacing = 0.2.sp
    )
}

@Composable
private fun DesignSectionDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color(0xFF1E1E22))
    )
}

@Composable
private fun DesignProfileHeaderRow(
    user: User?,
    onManageAniList: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val animatedBg by animateColorAsState(
        targetValue = if (isPressed) SurfaceRaised else Color.Transparent,
        animationSpec = tween(120),
        label = "profileClickBg"
    )

    val displayName = when {
        user != null -> user.name
        else -> "Crimson Touch"
    }

    val serviceSubtitle = if (user != null) "AniList user" else "AniList user (Not connected)"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(animatedBg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onManageAniList
            )
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val avatar = user?.avatar
        if (!avatar.isNullOrBlank()) {
            AsyncImage(
                model = avatar,
                contentDescription = "User Avatar",
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .border(1.dp, SilverBright.copy(alpha = 0.5f), CircleShape),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1C1C1E))
                    .border(1.dp, SilverBright.copy(alpha = 0.3f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = displayName.firstOrNull()?.uppercase() ?: "E",
                    color = White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayName.uppercase(),
                color = White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.3.sp
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = serviceSubtitle,
                color = Muted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal
            )
        }

        Icon(
            imageVector = SettingsVectorIcons.ChevronRight,
            contentDescription = null,
            tint = Muted,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun DesignSettingItemRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    showChevron: Boolean = true,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val animatedBg by animateColorAsState(
        targetValue = if (isPressed) SurfaceRaised else Color.Transparent,
        animationSpec = tween(120),
        label = "itemClickBg"
    )
    val backupPulse = if (icon == SettingsVectorIcons.Backup && !LocalReducedMotion.current) {
        rememberReducedMotionFloat(
            initialValue = 0.92f,
            targetValue = 1.08f,
            durationMillis = 850,
            repeatMode = RepeatMode.Reverse,
            label = "backup-icon-pulse",
        )
    } else 1f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(animatedBg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = White,
            modifier = Modifier.size(22.dp).graphicsLayer { scaleX = backupPulse; scaleY = backupPulse }
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp
            )
            if (subtitle.isNotEmpty()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    color = Muted,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Normal,
                    lineHeight = 16.sp
                )
            }
        }
        if (showChevron) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = SettingsVectorIcons.ChevronRight,
                contentDescription = null,
                tint = Color(0xFF636366),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun DesignInfoItemRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SilverBright,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = White, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(3.dp))
            Text(subtitle, color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun PreferenceSliderRow(
    title: String,
    subtitle: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int = 9,
    onChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Surface)
            .border(1.dp, Line, RoundedCornerShape(12.dp))
            .padding(14.dp)
    ) {
        Text(title, color = White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(2.dp))
        Text(subtitle, color = Muted, fontSize = 11.5.sp)
        Spacer(modifier = Modifier.height(6.dp))
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = SilverBright,
                activeTrackColor = Silver,
                inactiveTrackColor = Line
            )
        )
    }
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val animatedBg by animateColorAsState(
        targetValue = if (isPressed) SurfaceRaised else Color.Transparent,
        animationSpec = tween(120),
        label = "switchClickBg"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(animatedBg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onCheckedChange(!checked) }
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = White, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, color = Muted, fontSize = 12.sp)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Silver,
                uncheckedThumbColor = Color(0xFF8E8E93),
                uncheckedTrackColor = SurfaceRaised,
                uncheckedBorderColor = Line
            )
        )
    }
}

@Composable
private fun PreferenceChoiceRow(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Surface)
            .border(1.dp, Line, RoundedCornerShape(12.dp))
            .padding(14.dp)
    ) {
        Text(title, color = White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                val isSelected = selected == option
                val selectedBg by animateColorAsState(
                    targetValue = if (isSelected) SurfaceRaised else Surface,
                    animationSpec = tween(180),
                    label = "chipBg"
                )
                val selectedBorder by animateColorAsState(
                    targetValue = if (isSelected) SilverBright else Line,
                    animationSpec = tween(180),
                    label = "chipBorder"
                )
                val selectedText by animateColorAsState(
                    targetValue = if (isSelected) White else Muted,
                    animationSpec = tween(180),
                    label = "chipText"
                )

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(selectedBg)
                        .border(1.dp, selectedBorder, CircleShape)
                        .clickable { onSelect(option) }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option,
                        color = selectedText,
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}
