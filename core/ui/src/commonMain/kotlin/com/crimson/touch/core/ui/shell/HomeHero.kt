package com.crimson.touch.core.ui.shell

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import com.crimson.touch.core.ui.theme.AppThemeTokens
import com.crimson.touch.core.ui.theme.SilverPillButton
import kotlinx.coroutines.delay
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** Reusable media hero. Values are passed individually so it is independent of HomeUiState. */
@Composable
fun HomeHero(
    title: String?,
    fallbackTitle: String?,
    format: String?,
    episodes: Int?,
    year: Int?,
    score: Float?,
    synopsis: String?,
    bannerUrl: String?,
    coverUrl: String?,
    nextEpisode: Int?,
    nextAirTimeEpoch: Long?,
    labelOverride: String? = null,
    watchActionLabel: String = "Watch Now",
    onHeroClick: () -> Unit = {},
    tabRow: (@Composable () -> Unit)? = null,
    loading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    imageLoader: ImageLoader,
    heroHeight: Dp = AppThemeTokens.spacing.heroHeight,
    bannerBlur: Dp = 0.dp,
    onWatchNow: () -> Unit = {},
    onAddToList: () -> Unit = {},
    onFavorite: () -> Unit = {},
    onMore: () -> Unit = {}
) {
    val tokens = AppThemeTokens
    val heroInteractionSource = remember { MutableInteractionSource() }
    Column(Modifier.fillMaxWidth()) {
    // Rounded clipping on the hero and its carousel wrapper exposed the antialiased parent edge.
    // Keep the hero layers unclipped so no bright hairline is composited at the corners.
    Box(Modifier.fillMaxWidth().height(heroHeight)
        .clickable(
            enabled = !loading && errorMessage == null,
            interactionSource = heroInteractionSource,
            indication = null,
            onClick = onHeroClick
        )) {
        when {
            loading -> HeroLoading()
            errorMessage != null -> HeroError(errorMessage, onRetry)
            else -> {
                val image = bannerUrl?.takeIf(String::isNotBlank) ?: coverUrl?.takeIf(String::isNotBlank)
                if (image != null) {
                    AsyncImage(
                        model = image,
                        imageLoader = imageLoader,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.CenterEnd,
                        modifier = Modifier.fillMaxSize().then(
                            if (bannerBlur > 0.dp) Modifier.blur(bannerBlur) else Modifier
                        )
                    )
                    if (bannerUrl.isNullOrBlank()) {
                        Box(Modifier.fillMaxSize().background(tokens.colors.heroCoverTint))
                    }
                } else {
                    Box(Modifier.fillMaxSize().background(tokens.colors.surface))
                }
                Box(Modifier.fillMaxSize()
                    .background(tokens.colors.heroScrimLeft)
                    .background(tokens.colors.heroScrimBottom)
                    .background(tokens.colors.heroScrimTop)
                )

                val displayTitle = title?.takeIf(String::isNotBlank) ?: fallbackTitle?.takeIf(String::isNotBlank) ?: "Untitled"
                val type = labelOverride ?: readableMediaFormat(format)?.let { "$it ANIME" }.orEmpty()
                Column(
                    Modifier.align(Alignment.BottomStart).fillMaxWidth(0.46f)
                        .widthIn(max = tokens.spacing.heroTextMaxWidth).padding(start = tokens.spacing.large, end = tokens.spacing.medium, top = tokens.spacing.large, bottom = tokens.spacing.heroTextBottomInset),
                    verticalArrangement = Arrangement.spacedBy(tokens.spacing.small)
                ) {
                    if (type.isNotBlank()) Text(type, color = tokens.colors.silverHighlight, fontSize = tokens.typography.headerLabelSize, letterSpacing = tokens.typography.headerLetterSpacing, fontWeight = FontWeight.SemiBold)
                    Text(displayTitle, color = tokens.colors.heroText, fontSize = tokens.typography.heroTitleSize, lineHeight = tokens.typography.heroTitleLineHeight, fontWeight = tokens.typography.heroTitleWeight, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val metadata = listOfNotNull(
                        readableMediaFormat(format),
                        episodes?.let { "$it Episodes" },
                        year?.toString(),
                        score?.let { "★ $it" }
                    )
                    if (metadata.isNotEmpty()) Text(metadata.joinToString("  |  "), color = tokens.colors.heroSecondaryText, fontSize = tokens.typography.searchSize)
                    Column(verticalArrangement = Arrangement.spacedBy(tokens.spacing.medium)) {
                        if (!synopsis.isNullOrBlank()) {
                            Text(synopsis, color = tokens.colors.heroText, fontSize = tokens.typography.searchSize, lineHeight = tokens.typography.heroSynopsisLineHeight, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(tokens.spacing.small), verticalAlignment = Alignment.CenterVertically) {
                            SilverPillButton(onClick = onWatchNow) {
                                Text("▶", fontSize = tokens.typography.headerLabelSize)
                                Spacer(Modifier.width(tokens.spacing.xSmall))
                                Text(watchActionLabel)
                            }
                            OutlinePill("＋", "Add to List", onAddToList)
                            OutlineCircle("♡", "Add to favorites", onFavorite)
                            OutlineCircle("···", "More options", onMore)
                        }
                    }
                }
        if (nextEpisode != null && nextAirTimeEpoch != null) {
                    NextEpisodeCard(
                        imageLoader = imageLoader,
                        coverUrl = coverUrl,
                        episode = nextEpisode,
                        airTimeEpoch = nextAirTimeEpoch,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(tokens.spacing.large)
                    )
                }
            }
        }
    }
        tabRow?.invoke()
    }
}

@Composable
private fun HeroLoading() {
    val tokens = AppThemeTokens
    Column(Modifier.fillMaxSize().background(tokens.colors.surface).padding(tokens.spacing.large), verticalArrangement = Arrangement.Center) {
        Box(Modifier.fillMaxWidth(0.30f).height(12.dp).clip(tokens.shapes.small).background(tokens.colors.surfaceRaised))
        Spacer(Modifier.height(tokens.spacing.medium))
        Box(Modifier.fillMaxWidth(0.40f).height(38.dp).clip(tokens.shapes.small).background(tokens.colors.surfaceRaised))
        Spacer(Modifier.height(tokens.spacing.medium))
        Box(Modifier.fillMaxWidth(0.36f).height(56.dp).clip(tokens.shapes.small).background(tokens.colors.surfaceRaised))
    }
}

@Composable
private fun HeroError(message: String, onRetry: () -> Unit) {
    val tokens = AppThemeTokens
    Column(Modifier.fillMaxSize().background(tokens.colors.surface).padding(tokens.spacing.large), verticalArrangement = Arrangement.Center) {
        Text("Unable to load featured anime", color = tokens.colors.text, fontWeight = tokens.typography.heroEmphasisWeight)
        Spacer(Modifier.height(tokens.spacing.small))
        Text(message, color = tokens.colors.secondaryText)
        Spacer(Modifier.height(tokens.spacing.small))
        Button(onClick = onRetry) { Text("Retry") }
    }
}

@Composable
private fun OutlinePill(icon: String, label: String, onClick: () -> Unit) {
    val tokens = AppThemeTokens
    Row(Modifier.clip(tokens.shapes.pill).background(tokens.colors.heroPanel).border(tokens.spacing.borderWidth, tokens.colors.heroTopBarBorder, tokens.shapes.pill).clickable(onClick = onClick).padding(horizontal = tokens.spacing.medium, vertical = tokens.spacing.small), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(tokens.spacing.xSmall)) {
        Text(icon, color = tokens.colors.heroText)
        Text(label, color = tokens.colors.heroText)
    }
}

@Composable
private fun OutlineCircle(icon: String, description: String, onClick: () -> Unit) {
    val tokens = AppThemeTokens
    Box(Modifier.size(tokens.spacing.iconButtonSize).clip(tokens.shapes.icon).background(tokens.colors.heroPanel).border(tokens.spacing.borderWidth, tokens.colors.heroTopBarBorder, tokens.shapes.icon).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(icon, color = tokens.colors.heroText, modifier = Modifier)
    }
}

@Composable
private fun NextEpisodeCard(imageLoader: ImageLoader, coverUrl: String?, episode: Int, airTimeEpoch: Long, modifier: Modifier = Modifier) {
    val tokens = AppThemeTokens
    val now by produceState(initialValue = kotlinx.datetime.Clock.System.now().epochSeconds, airTimeEpoch) {
        while (true) { delay(60_000); value = kotlinx.datetime.Clock.System.now().epochSeconds }
    }
    val remaining = (airTimeEpoch - now).coerceAtLeast(0)
    val countdown = if (remaining == 0L) "Airing now" else "in ${remaining / 86_400}d ${(remaining % 86_400) / 3_600}h"
    val localDate = Instant.fromEpochSeconds(airTimeEpoch).toLocalDateTime(TimeZone.currentSystemDefault()).date
    Row(modifier.clip(tokens.shapes.medium).background(tokens.colors.heroPanel).border(tokens.spacing.borderWidth, tokens.colors.heroTopBarBorder, tokens.shapes.medium).padding(tokens.spacing.small), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(tokens.spacing.small)) {
        if (!coverUrl.isNullOrBlank()) AsyncImage(coverUrl, contentDescription = null, imageLoader = imageLoader, contentScale = ContentScale.Crop, modifier = Modifier.width(tokens.spacing.heroThumbnailWidth).height(tokens.spacing.heroThumbnailHeight).clip(tokens.shapes.small))
        Column {
            Text("Next Episode", color = tokens.colors.heroSecondaryText, fontSize = tokens.typography.headerLabelSize)
            Text("Episode $episode", color = tokens.colors.heroText, fontWeight = tokens.typography.heroEmphasisWeight)
            Text("${localDate.month.name.lowercase().replaceFirstChar(Char::uppercase)} ${localDate.dayOfMonth}", color = tokens.colors.heroSecondaryText, fontSize = tokens.typography.headerLabelSize)
            Text(countdown, color = tokens.colors.silver, fontSize = tokens.typography.headerLabelSize)
        }
    }
}
