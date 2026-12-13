package com.crimson.touch.feature.management

import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import com.crimson.touch.core.model.Torrent

// 100% Pure Black & Metallic Silver Color Theme (Zero Blue Tint)
val PureBlack = Color(0xFF000000)
val DarkGlassSurface = Color(0xFF0D0D0D)
val DarkGlassSurfaceRaised = Color(0xFF161616)
val DarkGlassBorder = Color(0xFF262626)
val SilverAccent = Color(0xFFA0A0A0)
val SilverHighlight = Color(0xFFE2E6EE)
val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFF8E8E8E)
val StatusGreen = Color(0xFF00E676)

/** Static silver gradient for card outlines without a per-frame shimmer. */
@Composable
fun rememberAnimatedSilverBrush(): Brush {
    val accent = MaterialTheme.colorScheme.tertiary
    val surface = MaterialTheme.colorScheme.surface
    return Brush.linearGradient(
        colors = listOf(
            accent.copy(alpha = 0.45f),
            surface,
            accent.copy(alpha = 0.3f)
        )
    )
}

/** Top Navigation Header with Live Real-Time Search Bar */
@Composable
fun ManagementTopHeader(
    title: String,
    subtitle: String,
    isSearching: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onToggleSearch: () -> Unit,
    onBack: (() -> Unit)?,
    onPlusClick: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = ManagementVectorIcons.ChevronLeft,
                            contentDescription = "Back",
                            tint = TextPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isSearching) Color.White else DarkGlassSurfaceRaised)
                        .border(1.dp, if (isSearching) Color.White else DarkGlassBorder, CircleShape)
                        .clickable(onClick = onToggleSearch),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isSearching) ManagementVectorIcons.Close else ManagementVectorIcons.Search,
                        contentDescription = "Search",
                        tint = if (isSearching) PureBlack else TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(DarkGlassSurfaceRaised)
                        .border(1.dp, DarkGlassBorder, CircleShape)
                        .clickable(onClick = onPlusClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = ManagementVectorIcons.Plus,
                        contentDescription = "Add",
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (isSearching) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search extensions by name or repo...", color = TextSecondary, fontSize = 13.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = DarkGlassBorder,
                    focusedContainerColor = DarkGlassSurfaceRaised,
                    unfocusedContainerColor = DarkGlassSurfaceRaised,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(16.dp),
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = ManagementVectorIcons.Close,
                            contentDescription = "Clear",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp).clickable { onSearchQueryChange("") }
                        )
                    }
                }
            )
        } else {
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Liquid Glass Segmented Pill Tab Control */
@Composable
fun GlassPillTabRow(
    selectedTab: String,
    onTabSelected: (String) -> Unit
) {
    val tabs = listOf("Extensions", "Torrents")

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, DarkGlassBorder, RoundedCornerShape(24.dp))
            .padding(4.dp)
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            tabs.forEach { tab ->
                val isSelected = tab == selectedTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(20.dp))
                        .then(
                            if (isSelected) {
                                Modifier
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color(0xFF282828),
                                                Color(0xFF141414)
                                            )
                                        )
                                    )
                                    .border(1.dp, Color(0xFF383838), RoundedCornerShape(20.dp))
                            } else Modifier
                        )
                        .clickable { onTabSelected(tab) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab,
                        color = if (isSelected) TextPrimary else TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

/** Section Bar Header with Category Selector Pills (Anime/Manga/All) & Language/Filter Buttons */
@Composable
fun SectionBarHeader(
    title: String,
    count: Int? = null,
    selectedCategory: String = "All",
    onCategorySelected: ((String) -> Unit)? = null,
    onLanguageClick: (() -> Unit)? = null,
    selectedLanguage: String = "All",
    onFilterClick: (() -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(16.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White)
                )
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                if (count != null) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(DarkGlassSurfaceRaised)
                            .border(1.dp, DarkGlassBorder, CircleShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = count.toString(),
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onLanguageClick != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selectedLanguage != "All") Color.White else DarkGlassSurfaceRaised)
                            .border(1.dp, if (selectedLanguage != "All") Color.White else DarkGlassBorder, RoundedCornerShape(14.dp))
                            .clickable(onClick = onLanguageClick)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                imageVector = ManagementVectorIcons.Globe,
                                contentDescription = "Language",
                                tint = if (selectedLanguage != "All") PureBlack else TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = selectedLanguage.uppercase(),
                                color = if (selectedLanguage != "All") PureBlack else TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (onFilterClick != null) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(DarkGlassSurfaceRaised)
                            .border(1.dp, DarkGlassBorder, CircleShape)
                            .clickable(onClick = onFilterClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = ManagementVectorIcons.Filter,
                            contentDescription = "Filter",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Inline Category Selector Pills (All / Anime / Manga)
        if (onCategorySelected != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("All", "Anime", "Manga").forEach { category ->
                    val isSelected = selectedCategory.equals(category, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) Color.White else DarkGlassSurfaceRaised)
                            .border(1.dp, if (isSelected) Color.White else DarkGlassBorder, RoundedCornerShape(12.dp))
                            .clickable { onCategorySelected(category) }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = category,
                            color = if (isSelected) PureBlack else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

/** Compact Extension Card (~35% Smaller High-Density Design with Language & Rating Badges) */
@Composable
fun ExtensionItemCard(
    name: String,
    repoUrl: String,
    version: String,
    iconUrl: String? = null,
    lang: String = "en",
    isNsfw: Boolean = false,
    capabilities: List<String> = emptyList(),
    isEnabled: Boolean,
    isInstalled: Boolean,
    isOutdated: Boolean = false,
    onToggleEnabled: ((Boolean) -> Unit)?,
    onInstallClick: (() -> Unit)?,
    onUninstallClick: (() -> Unit)?,
    onMoreClick: (() -> Unit)?,
    onOpenBrowse: (() -> Unit)? = null
) {
    val animatedSilverBorder = rememberAnimatedSilverBrush()
    val initialLetter = name.firstOrNull()?.toString()?.uppercase() ?: "E"
    val formattedLang = lang.uppercase()
    var isImageError by remember(iconUrl) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, animatedSilverBorder, RoundedCornerShape(14.dp))
            .padding(8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Extension Logo Box (36dp compact size with error fallback)
                    if (!iconUrl.isNullOrBlank() && !isImageError) {
                        AsyncImage(
                            model = iconUrl,
                            contentDescription = name,
                            contentScale = ContentScale.Crop,
                            onError = { isImageError = true },
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF141414))
                                .border(1.dp, Color(0xFF282828), RoundedCornerShape(10.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF141414))
                                .border(1.dp, Color(0xFF282828), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initialLetter,
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = name,
                                modifier = Modifier.weight(1f, fill = false),
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = ManagementVectorIcons.VerifiedCheck,
                                contentDescription = "Verified",
                                tint = Color.Unspecified,
                                modifier = Modifier.size(14.dp)
                            )
                            if (isInstalled && isOutdated) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF2B2200))
                                        .border(1.dp, Color(0xFFFFC247), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "⚠",
                                            color = Color(0xFFFFC247),
                                            fontSize = 10.sp
                                        )
                                        Text(
                                            text = "Outdated",
                                            color = Color(0xFFFFC247),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = "$repoUrl · v$version",
                            color = TextSecondary,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (onOpenBrowse != null) {
                        Row(
                            modifier = Modifier.clip(CircleShape).background(DarkGlassSurfaceRaised)
                                .border(1.dp, DarkGlassBorder, CircleShape)
                                .clickable(onClick = onOpenBrowse)
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text("Open", color = TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            Icon(ManagementVectorIcons.ChevronRight, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(12.dp))
                        }
                    }
                    if (onMoreClick != null) {
                        Icon(
                            imageVector = ManagementVectorIcons.MoreVert,
                            contentDescription = "More",
                            tint = TextSecondary,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onMoreClick)
                                .padding(2.dp)
                                .size(16.dp)
                        )
                    }
                }
            }

            // Compact Badges Row: Language, Content Rating, Capabilities
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Language Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(DarkGlassSurfaceRaised)
                        .border(1.dp, Color(0xFF333333), RoundedCornerShape(6.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = formattedLang,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // 18+ Rating Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isNsfw) Color(0xFF330D0D) else DarkGlassSurfaceRaised)
                        .border(1.dp, if (isNsfw) Color(0xFFFF3333) else DarkGlassBorder, RoundedCornerShape(6.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = if (isNsfw) "18+ NSFW" else "18- Safe",
                        color = if (isNsfw) Color(0xFFFF6666) else MaterialTheme.colorScheme.primary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Capabilities Badges (Sub, Dub, Both)
                capabilities.forEach { tag ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(DarkGlassSurfaceRaised)
                            .border(1.dp, DarkGlassBorder, RoundedCornerShape(6.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = tag,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Bottom Action Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isInstalled) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isEnabled) StatusGreen else TextSecondary)
                        )
                        Text(
                            text = if (isEnabled) "Enabled" else "Disabled",
                            color = if (isEnabled) TextPrimary else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (isOutdated && onInstallClick != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFFFFC247), Color(0xFFFF9800))
                                        )
                                    )
                                    .clickable(onClick = onInstallClick)
                                    .padding(horizontal = 9.dp, vertical = 3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Update",
                                    color = PureBlack,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (onToggleEnabled != null) {
                            Switch(
                                checked = isEnabled,
                                onCheckedChange = onToggleEnabled,
                                modifier = Modifier.height(30.dp),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = PureBlack,
                                    checkedTrackColor = Color.White,
                                    uncheckedThumbColor = TextSecondary,
                                    uncheckedTrackColor = DarkGlassSurfaceRaised
                                )
                            )
                        }
                        if (onUninstallClick != null) {
                            Icon(
                                imageVector = ManagementVectorIcons.MoreHoriz,
                                contentDescription = "Options",
                                tint = TextSecondary,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(onClick = onUninstallClick)
                                    .padding(2.dp)
                                    .size(18.dp)
                            )
                        }
                    }
                } else if (onInstallClick != null) {
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFFFFFFFF), Color(0xFFD8D8D8))
                                )
                            )
                            .clickable(onClick = onInstallClick)
                            .padding(horizontal = 14.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Install",
                            color = PureBlack,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/** Featured Import Extension Banner Card */
@Composable
fun ImportExtensionBannerCard(onImportClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, DarkGlassBorder, RoundedCornerShape(20.dp))
            .drawWithContent {
                drawContent()
                val path = Path().apply {
                    moveTo(0f, size.height * 0.8f)
                    cubicTo(
                        size.width * 0.3f, size.height * 0.5f,
                        size.width * 0.7f, size.height * 0.9f,
                        size.width, size.height * 0.6f
                    )
                }
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = 0.05f),
                    style = Stroke(width = 2.dp.toPx())
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Icon(
                imageVector = ManagementVectorIcons.BoxOutline,
                contentDescription = "Import",
                tint = TextSecondary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = "Looks like there's nothing here...",
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Import some extensions to get started.",
                color = TextSecondary,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, Color(0xFF383838), RoundedCornerShape(20.dp))
                    .clickable(onClick = onImportClick)
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = ManagementVectorIcons.Plus,
                        contentDescription = null,
                        tint = TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Import extension",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

/** Torznab Endpoint Config Card */
@Composable
fun TorznabEndpointCard(
    endpointUrl: String,
    isActive: Boolean,
    statusMessage: String,
    isTesting: Boolean,
    onTestClick: () -> Unit,
    onEditClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, DarkGlassBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onEditClick)
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(DarkGlassSurfaceRaised)
                            .border(1.dp, DarkGlassBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = ManagementVectorIcons.Globe,
                            contentDescription = "Globe",
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "HTTPS endpoint (recommended)",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = endpointUrl.ifBlank { "Add a Torznab API endpoint" },
                            color = TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = ManagementVectorIcons.ChevronRight,
                    contentDescription = "Edit",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isActive) Color(0xFF142918) else DarkGlassSurfaceRaised)
                        .border(1.dp, if (isActive) Color(0xFF00B359) else DarkGlassBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (isActive) StatusGreen else TextSecondary)
                        )
                        Text(
                            text = if (isActive) "Active" else "Inactive",
                            color = if (isActive) StatusGreen else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Text(
                    text = statusMessage,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    color = if (isActive) StatusGreen else TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(DarkGlassSurfaceRaised)
                        .border(1.dp, Color(0xFF383838), RoundedCornerShape(18.dp))
                        .clickable(enabled = !isTesting, onClick = onTestClick)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (isTesting) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), color = TextPrimary, strokeWidth = 1.8.dp)
                        } else {
                            Icon(
                                imageVector = ManagementVectorIcons.Lightning,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = if (isTesting) "Testing..." else "Test Connection",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

/** Torznab Category Config Card */
@Composable
fun TorznabCategoryCard(
    category: String,
    onEditClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, DarkGlassBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onEditClick)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkGlassSurfaceRaised)
                        .border(1.dp, DarkGlassBorder, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = ManagementVectorIcons.Folder,
                        contentDescription = "Folder",
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "Categories, optional",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = category.ifBlank { "Leave empty to fetch all categories." },
                        color = TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = ManagementVectorIcons.ChevronRight,
                contentDescription = "Edit",
                tint = TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** Protected API Key Config Card */
@Composable
fun TorznabApiKeyCard(
    apiKey: String,
    isVisible: Boolean,
    onToggleVisibility: () -> Unit,
    onEditClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, DarkGlassBorder, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f).clickable(onClick = onEditClick),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkGlassSurfaceRaised)
                        .border(1.dp, DarkGlassBorder, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = ManagementVectorIcons.Key,
                        contentDescription = "Key",
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "API key · protected by this device",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (apiKey.isBlank()) "No key set" else if (isVisible) apiKey else "••••••••••••••••",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = if (isVisible) ManagementVectorIcons.EyeOff else ManagementVectorIcons.Eye,
                    contentDescription = "Toggle Visibility",
                    tint = TextSecondary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onToggleVisibility)
                        .padding(4.dp)
                        .size(20.dp)
                )
                Icon(
                    imageVector = ManagementVectorIcons.ChevronRight,
                    contentDescription = "Edit",
                    tint = TextSecondary,
                    modifier = Modifier.clickable(onClick = onEditClick).size(20.dp)
                )
            }
        }
    }
}

/** Torrent Release Card with poster thumbnail */
@Composable
fun TorrentReleaseCard(
    torrent: Torrent,
    categoryTag: String = "Anime",
    onDownloadClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, DarkGlassBorder, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 46.dp, height = 58.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF181818))
                        .border(1.dp, Color(0xFF282828), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = torrent.name.take(1).uppercase(),
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = torrent.name,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(DarkGlassSurfaceRaised)
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = categoryTag,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    val mediaFacts = listOfNotNull(torrent.quality, torrent.size).joinToString(" · ")
                    if (mediaFacts.isNotBlank()) {
                        Text(
                            text = mediaFacts,
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }

                    val peerFacts = listOfNotNull(
                        torrent.seeders?.let { "$it seeders" },
                        torrent.leechers?.let { "$it leechers" }
                    ).joinToString(" · ")
                    if (peerFacts.isNotBlank()) {
                        Text(text = peerFacts, color = TextSecondary, fontSize = 11.sp)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(DarkGlassSurfaceRaised)
                    .border(1.dp, Color(0xFF383838), CircleShape)
                    .clickable(onClick = onDownloadClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = ManagementVectorIcons.Download,
                    contentDescription = "Download",
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/** Floating Translucent Bottom Notice Banner */
@Composable
fun FloatingNoticeBanner(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xE60D0D0D))
            .border(1.dp, Color(0xFF282828), RoundedCornerShape(24.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = ManagementVectorIcons.Broadcast,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                color = TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Language Selection Modal Dialog */
@Composable
fun LanguageSelectorDialog(
    selectedLanguage: String,
    onLanguageSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val languages = listOf(
        "All" to "All Languages",
        "en" to "English (EN)",
        "multi" to "Multi-Language (MULTI)",
        "ja" to "Japanese (JA)",
        "es" to "Spanish (ES)",
        "it" to "Italian (IT)",
        "fr" to "French (FR)",
        "de" to "German (DE)",
        "pt" to "Portuguese (PT)",
        "ru" to "Russian (RU)",
        "id" to "Indonesian (ID)",
        "tr" to "Turkish (TR)",
        "zh" to "Chinese (ZH)"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0D0D0D),
        titleContentColor = TextPrimary,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = ManagementVectorIcons.Globe,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Text("Select Extension Language", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                languages.forEach { (code, label) ->
                    val isSelected = selectedLanguage.equals(code, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) Color.White else DarkGlassSurfaceRaised)
                            .border(1.dp, if (isSelected) Color.White else DarkGlassBorder, RoundedCornerShape(12.dp))
                            .clickable {
                                onLanguageSelected(code)
                                onDismiss()
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) PureBlack else TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TextSecondary)
            }
        }
    )
}

/** Advanced Extension Filter Bottom Sheet / Dialog */
@Composable
fun ExtensionFilterDialog(
    selectedNsfw: String,
    selectedInstall: String,
    onApply: (nsfw: String, install: String) -> Unit,
    onDismiss: () -> Unit
) {
    var nsfw by remember { mutableStateOf(selectedNsfw) }
    var install by remember { mutableStateOf(selectedInstall) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0D0D0D),
        titleContentColor = TextPrimary,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = ManagementVectorIcons.Filter,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Text("Filter Extensions", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // 1. Content Rating Filter (18+ / 18-)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Content Rating", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All", "18- Safe", "18+ NSFW").forEach { option ->
                            FilterChipOption(
                                label = option,
                                selected = nsfw == option,
                                onClick = { nsfw = option }
                            )
                        }
                    }
                }

                // 2. Installation Status Filter
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Status", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All", "Installed", "Not Installed").forEach { option ->
                            FilterChipOption(
                                label = option,
                                selected = install == option,
                                onClick = { install = option }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onApply(nsfw, install)
                    onDismiss()
                }
            ) {
                Text("Apply", color = TextPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun FilterChipOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Color.White else DarkGlassSurfaceRaised)
            .border(1.dp, if (selected) Color.White else DarkGlassBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) PureBlack else TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

/** Pixel-Perfect Custom "Add Extension Source" Dialog Matching Screenshot */
@Composable
fun AddExtensionSourceDialog(
    urlValue: String,
    onUrlChange: (String) -> Unit,
    errorMessage: String? = null,
    onAdd: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF0D0D0D))
                .border(1.dp, Color(0xFF282828), RoundedCornerShape(24.dp))
                .padding(24.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Header Title
                Text(
                    text = "Add Extension Source",
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                // Subtitle
                Text(
                    text = "Add a repository to discover and install extensions.",
                    color = TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 18.sp
                )

                Spacer(Modifier.height(4.dp))

                // Input Label
                Text(
                    text = "Repository URL",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )

                // Text Box
                OutlinedTextField(
                    value = urlValue,
                    onValueChange = onUrlChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            text = "username/repository/branch",
                            color = Color(0xFF555555),
                            fontSize = 14.sp
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = Color(0xFF333333),
                        focusedContainerColor = Color(0xFF141414),
                        unfocusedContainerColor = Color(0xFF141414),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(14.dp)
                )

                errorMessage?.let { errorText ->
                    Text(
                        text = errorText,
                        color = Color(0xFFFF5252),
                        fontSize = 12.sp
                    )
                }

                // Examples Container
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF141414))
                        .border(1.dp, Color(0xFF242424), RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Examples",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "username/repository/branch",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "https://raw.githubusercontent.com/username\n/repository/branch/index.min.json",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }

                // Footer Note
                Text(
                    text = "Supported: JSON • Protocol Buffers",
                    color = TextSecondary,
                    fontSize = 13.sp
                )

                Spacer(Modifier.height(8.dp))

                // Bottom Action Buttons Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .clickable(onClick = onAdd)
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Add Source",
                            color = PureBlack,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
