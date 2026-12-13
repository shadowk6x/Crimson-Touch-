package com.crimson.touch.ui.setup

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.crimson.touch.ui.theme.Muted
import com.crimson.touch.ui.theme.Silver
import com.crimson.touch.ui.theme.SilverBright
import java.io.File

private val SetupPanel = Color(0xFF101116)
private val SetupBorder = Color(0xFF292C35)

@Composable
internal fun DownloadSettingsDialog(
    currentAnimeQuality: String,
    onAnimeQualityChange: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        DownloadSettingsContent(
            currentAnimeQuality = currentAnimeQuality,
            onAnimeQualityChange = onAnimeQualityChange,
            modifier = Modifier.fillMaxWidth(0.94f),
            onDone = onDismiss,
        )
    }
}

@Composable
internal fun DownloadSettingsContent(
    currentAnimeQuality: String,
    onAnimeQualityChange: (String) -> Unit,
    title: String = "Download settings",
    preferenceRevision: Int = 0,
    modifier: Modifier = Modifier,
    onDone: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.applicationContext.getSharedPreferences("crimson_touch_ui", android.content.Context.MODE_PRIVATE)
    }
    var selectedTab by remember { mutableStateOf("Anime") }
    val legacyWifiOnly = remember(preferences, preferenceRevision) { preferences.getBoolean("downloads_wifi_only", true) }
    var animeWifiOnly by remember(preferences, preferenceRevision) {
        mutableStateOf(preferences.getBoolean("downloads_anime_wifi_only", legacyWifiOnly))
    }
    var mangaWifiOnly by remember(preferences, preferenceRevision) {
        mutableStateOf(preferences.getBoolean("downloads_manga_wifi_only", legacyWifiOnly))
    }
    val legacyConcurrency = remember(preferences, preferenceRevision) { preferences.getInt("downloads_concurrent_limit", 2).coerceIn(1, 5) }
    var animeConcurrency by remember(preferences, preferenceRevision) {
        mutableFloatStateOf(preferences.getInt("downloads_anime_concurrent_limit", legacyConcurrency).coerceIn(1, 5).toFloat())
    }
    var animeSegmentConcurrency by remember(preferences, preferenceRevision) {
        mutableFloatStateOf(preferences.getInt("downloads_anime_segment_concurrency", 3).coerceIn(1, 8).toFloat())
    }
    var mangaConcurrency by remember(preferences, preferenceRevision) {
        mutableFloatStateOf(preferences.getInt("downloads_manga_concurrent_limit", legacyConcurrency).coerceIn(1, 5).toFloat())
    }
    var mangaPageConcurrency by remember(preferences, preferenceRevision) {
        mutableFloatStateOf(preferences.getInt("downloads_manga_page_concurrency", 4).coerceIn(1, 8).toFloat())
    }
    var minimumFreeMb by remember(preferences, preferenceRevision) {
        mutableFloatStateOf(preferences.getInt("downloads_min_free_mb", 512).reserveChoice().toFloat())
    }
    Surface(
        modifier = modifier.fillMaxWidth().heightIn(max = 720.dp)
            .clip(RoundedCornerShape(26.dp)).border(1.dp, SetupBorder, RoundedCornerShape(26.dp)),
        color = Color(0xFF090A0D),
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(title, color = SilverBright, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text("Tune anime and manga downloads independently.", color = Muted, fontSize = 12.sp, lineHeight = 17.sp)
                    }
                    if (onDone != null) {
                        Text("✕", Modifier.clip(CircleShape).clickable(onClick = onDone).padding(8.dp), color = Silver, fontSize = 16.sp)
                    }
                }
                Spacer(Modifier.height(18.dp))

                Row(
                    Modifier.fillMaxWidth().clip(CircleShape).background(SetupPanel).padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("Anime", "Manga").forEach { tab ->
                        val selected = selectedTab == tab
                        Text(
                            tab,
                            modifier = Modifier.weight(1f).clip(CircleShape)
                                .background(if (selected) SilverBright else Color.Transparent)
                                .clickable { selectedTab = tab }
                                .padding(vertical = 10.dp),
                            color = if (selected) Color.Black else Silver,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))

                if (selectedTab == "Anime") {
                    PanelSection(title = "VIDEO QUALITY", subtitle = "The closest available stream is selected when you queue an episode.") {
                        listOf("Highest available", "2160p", "1440p", "1080p", "720p", "480p", "Auto").forEach { quality ->
                            ChoiceRow(
                                title = quality,
                                selected = currentAnimeQuality == quality,
                                onClick = { onAnimeQualityChange(quality) },
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    PanelSection(title = "QUEUE") {
                        SwitchSettingRow(
                            title = "Wi-Fi only",
                            subtitle = "Wait for Wi-Fi before starting episode downloads.",
                            checked = animeWifiOnly,
                            onCheckedChange = { enabled ->
                                animeWifiOnly = enabled
                                preferences.edit().putBoolean("downloads_anime_wifi_only", enabled).apply()
                                if (!enabled) com.crimson.touch.AndroidMediaDownloadManager.start(context)
                            },
                        )
                        Spacer(Modifier.height(12.dp))
                        ConcurrencySettingRow(
                            title = "Parallel episodes · ${animeConcurrency.toInt()}",
                            subtitle = "Maximum anime downloads active at once.",
                            value = animeConcurrency,
                            onValueChange = { value ->
                                animeConcurrency = value
                                preferences.edit()
                                    .putInt("downloads_anime_concurrent_limit", value.toInt())
                                    .apply()
                            },
                        )
                        Spacer(Modifier.height(12.dp))
                        ConcurrencySettingRow(
                            title = "Segments per episode · ${animeSegmentConcurrency.toInt()}",
                            subtitle = "Parallel HLS/DASH video parts. Single-file MP4 streams use one request.",
                            value = animeSegmentConcurrency,
                            maxValue = 8,
                            onValueChange = { value ->
                                animeSegmentConcurrency = value
                                preferences.edit().putInt("downloads_anime_segment_concurrency", value.toInt()).apply()
                            },
                        )
                    }
                } else {
                    PanelSection(title = "CHAPTERS", subtitle = "Pages are kept at the original quality supplied by each source.") {
                        ReadOnlySettingRow(
                            title = "Image quality",
                            value = "Original source images",
                            detail = "Crimson Touch does not recompress or resize manga pages.",
                        )
                        Spacer(Modifier.height(12.dp))
                        SwitchSettingRow(
                            title = "Wi-Fi only",
                            subtitle = "Wait for Wi-Fi before starting chapter downloads.",
                            checked = mangaWifiOnly,
                            onCheckedChange = { enabled ->
                                mangaWifiOnly = enabled
                                preferences.edit().putBoolean("downloads_manga_wifi_only", enabled).apply()
                                if (!enabled) com.crimson.touch.AndroidMediaDownloadManager.start(context)
                            },
                        )
                        Spacer(Modifier.height(12.dp))
                        ConcurrencySettingRow(
                            title = "Parallel chapters · ${mangaConcurrency.toInt()}",
                            subtitle = "Maximum manga chapters downloaded at once.",
                            value = mangaConcurrency,
                            onValueChange = { value ->
                                mangaConcurrency = value
                                preferences.edit().putInt("downloads_manga_concurrent_limit", value.toInt()).apply()
                            },
                        )
                        Spacer(Modifier.height(12.dp))
                        ConcurrencySettingRow(
                            title = "Pages per chapter · ${mangaPageConcurrency.toInt()}",
                            subtitle = "Download multiple page images at once. Higher values can improve speed, but some sources may rate-limit requests.",
                            value = mangaPageConcurrency,
                            maxValue = 8,
                            onValueChange = { value ->
                                mangaPageConcurrency = value
                                preferences.edit().putInt("downloads_manga_page_concurrency", value.toInt()).apply()
                            },
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                PanelSection(title = "STORAGE PROTECTION", subtitle = "Applies to both anime and manga. Active downloads pause before storage runs critically low.") {
                    listOf(256, 512, 1024, 2048).forEach { reserve ->
                        val selected = minimumFreeMb.toInt() == reserve
                        ChoiceRow(
                            title = reserve.toStorageLabel(),
                            selected = selected,
                            onClick = {
                                minimumFreeMb = reserve.toFloat()
                                preferences.edit().putInt("downloads_min_free_mb", reserve).apply()
                            },
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))
                Text(
                    if (onDone != null) {
                        "Settings are saved as you change them and can be adjusted later in Settings → Downloads."
                    } else {
                        "Changes save immediately and apply to new downloads. Active downloads keep their saved settings."
                    },
                    color = Muted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                )
                if (onDone != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Done",
                        modifier = Modifier.fillMaxWidth().clip(CircleShape).background(SilverBright)
                            .clickable(onClick = onDone).padding(vertical = 12.dp),
                        color = Color.Black,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
        }
    }
}

@Composable
internal fun DownloadLocationDialog(
    currentTarget: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var selectedTarget by remember(currentTarget) { mutableStateOf(currentTarget) }
    val externalDownloads = remember(context) {
        context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS) ?: File(context.filesDir, "downloads")
    }
    val selectedPaths = when (selectedTarget) {
        "internal" -> File(context.filesDir, "Crimson Touch/Anime").absolutePath to
            File(context.filesDir, "downloads/Crimson Touch/Manga").absolutePath
        "external" -> File(externalDownloads, "Crimson Touch/Anime").absolutePath to
            File(externalDownloads, "Crimson Touch/Manga").absolutePath
        else -> File(context.filesDir, "offline_media3").absolutePath to
            File(externalDownloads, "Crimson Touch/Manga").absolutePath
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().heightIn(max = 650.dp).clip(RoundedCornerShape(24.dp))
                .border(1.dp, SetupBorder, RoundedCornerShape(24.dp)),
            color = Color(0xFF090A0D),
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
                Text("Download locations", color = SilverBright, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("Choose where new downloads are stored. Android-managed app folders need no broad storage permission.", color = Muted, fontSize = 12.sp, lineHeight = 17.sp)
                Spacer(Modifier.height(16.dp))
                listOf(
                    "default" to ("Default locations" to "Recommended · video cache stays private; manga uses Android Downloads"),
                    "internal" to ("Internal app storage" to "Keep both types in private internal storage"),
                    "external" to ("Android app Downloads" to "Use the app-specific Downloads folder for both types"),
                ).forEach { (target, labels) ->
                    val selected = selectedTarget == target
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(if (selected) Color(0xFF171A21) else Color.Transparent)
                            .border(1.dp, if (selected) SilverBright else SetupBorder, RoundedCornerShape(14.dp))
                            .clickable { selectedTarget = target }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(labels.first, color = SilverBright, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text(labels.second, color = Muted, fontSize = 10.sp, lineHeight = 14.sp)
                        }
                        RadioButton(
                            selected = selected,
                            onClick = { selectedTarget = target },
                            colors = RadioButtonDefaults.colors(selectedColor = SilverBright, unselectedColor = Muted),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
                ReadOnlySettingPathRow("Anime videos", "App-specific video cache", selectedPaths.first)
                Spacer(Modifier.height(8.dp))
                ReadOnlySettingPathRow("Manga chapters", "Chapter image folder", selectedPaths.second)
                Spacer(Modifier.height(10.dp))
                Text("New downloads use this choice. Existing downloads stay in their current folders. App data and downloads are removed if you uninstall Crimson Touch.", color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DialogAction("Cancel", modifier = Modifier.weight(1f), onClick = onDismiss)
                    DialogAction("Save location", modifier = Modifier.weight(1f), emphasized = true) {
                        onSave(selectedTarget)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Manage app storage in Android Settings", modifier = Modifier.fillMaxWidth().clickable {
                        runCatching {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                        }
                    }.padding(8.dp), color = Silver, fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}

@Composable
private fun PanelSection(title: String, subtitle: String? = null, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(SetupPanel)
            .border(1.dp, SetupBorder, RoundedCornerShape(18.dp)).padding(14.dp),
    ) {
        Text(title, color = SilverBright, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
        if (subtitle != null) {
            Spacer(Modifier.height(4.dp))
            Text(subtitle, color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
        }
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun ChoiceRow(title: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick)
            .padding(vertical = 5.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, color = if (selected) SilverBright else Silver, fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(selectedColor = SilverBright, unselectedColor = Muted),
        )
    }
}

@Composable
private fun SwitchSettingRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).clickable { onCheckedChange(!checked) }.padding(vertical = 3.dp)) {
            Text(title, color = SilverBright, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Muted, fontSize = 11.sp, lineHeight = 15.sp)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = SilverBright),
        )
    }
}

@Composable
private fun ConcurrencySettingRow(
    title: String,
    subtitle: String,
    value: Float,
    maxValue: Int = 5,
    onValueChange: (Float) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Text(title, color = SilverBright, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Text(subtitle, color = Muted, fontSize = 11.sp, lineHeight = 15.sp)
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 1f..maxValue.toFloat(),
            steps = maxValue - 2,
            colors = SliderDefaults.colors(thumbColor = SilverBright, activeTrackColor = Silver, inactiveTrackColor = SetupBorder),
        )
    }
}

@Composable
private fun ReadOnlySettingRow(title: String, value: String, detail: String) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF090A0D)).padding(12.dp)) {
        Text(title, color = SilverBright, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(value, color = Silver, fontSize = 11.sp, lineHeight = 15.sp)
        Text(detail, color = Muted, fontSize = 10.sp, lineHeight = 14.sp)
    }
}

@Composable
private fun ReadOnlySettingPathRow(title: String, detail: String, value: String) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF090A0D)).padding(12.dp)) {
        Text(title, color = SilverBright, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(3.dp))
        Text(detail, color = Muted, fontSize = 10.sp)
        Spacer(Modifier.height(4.dp))
        Text(value, color = Silver, fontSize = 10.sp, lineHeight = 14.sp)
    }
}

@Composable
private fun DialogAction(title: String, modifier: Modifier = Modifier, emphasized: Boolean = false, onClick: () -> Unit) {
    Text(
        title,
        modifier = modifier.clip(CircleShape)
            .background(if (emphasized) SilverBright else Color.Transparent)
            .border(1.dp, if (emphasized) SilverBright else SetupBorder, CircleShape)
            .clickable(onClick = onClick).padding(vertical = 11.dp),
        color = if (emphasized) Color.Black else SilverBright,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}

private fun Int.reserveChoice(): Int = when {
    this < 384 -> 256
    this < 768 -> 512
    this < 1536 -> 1024
    else -> 2048
}

private fun Int.toStorageLabel(): String = when (this) {
    1024 -> "1 GB"
    2048 -> "2 GB"
    else -> "$this MB"
}
