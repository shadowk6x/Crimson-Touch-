package com.crimson.touch.core.ui.shell

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import com.crimson.touch.core.repository.HomeMediaItem
import com.crimson.touch.core.repository.HomeQuote
import com.crimson.touch.core.repository.HomeSection
import com.crimson.touch.core.repository.HomeSectionState
import com.crimson.touch.core.ui.theme.AppThemeTokens
import kotlinx.coroutines.launch

/** Change this one value to switch the covers to a 2:3 poster ratio later. */
const val HOME_MEDIA_CARD_ASPECT_RATIO: Float = 1f / 1.05f

@Composable
fun HomeMediaSection(
    title: String,
    state: HomeSectionState<List<HomeMediaItem>>,
    section: HomeSection,
    imageLoader: ImageLoader,
    onRetry: (HomeSection) -> Unit,
    onMediaClick: (Long) -> Unit = {},
    onViewAll: (HomeSection) -> Unit = {}
) {
    val tokens = AppThemeTokens
    when (state) {
        HomeSectionState.Loading -> {
            Column(verticalArrangement = Arrangement.spacedBy(tokens.spacing.small)) {
                SectionHeader(title, onViewAll = { onViewAll(section) })
                Row(horizontalArrangement = Arrangement.spacedBy(tokens.spacing.medium)) {
                    repeat(6) { MediaCardPlaceholder() }
                }
            }
        }
        is HomeSectionState.Error -> {
            Column(verticalArrangement = Arrangement.spacedBy(tokens.spacing.small)) {
                SectionHeader(title, onViewAll = { onViewAll(section) })
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(tokens.spacing.small)) {
                    Text(state.message, color = tokens.colors.secondaryText)
                    Text("Retry", color = tokens.colors.silver, modifier = Modifier.clip(tokens.shapes.small).clickable { onRetry(state.retry) }.padding(tokens.spacing.small))
                }
            }
        }
        is HomeSectionState.Success -> if (state.data.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(tokens.spacing.small)) {
                SectionHeader(title, onViewAll = { onViewAll(section) })
                MediaHorizontalRow(
                    items = state.data,
                    ranked = section == HomeSection.Trending,
                    imageLoader = imageLoader,
                    onMediaClick = onMediaClick
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, onViewAll: () -> Unit) {
    val tokens = AppThemeTokens
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(tokens.spacing.borderWidth + tokens.spacing.xSmall).height(tokens.spacing.medium).clip(tokens.shapes.small).background(tokens.colors.silver))
        Spacer(Modifier.width(tokens.spacing.small))
        Text(title, color = tokens.colors.text, fontSize = tokens.typography.navSize, fontWeight = tokens.typography.heroEmphasisWeight)
        Spacer(Modifier.weight(1f))
        Text("View All  →", color = tokens.colors.secondaryText, fontSize = tokens.typography.searchSize, modifier = Modifier.clip(tokens.shapes.small).clickable(onClick = onViewAll).padding(tokens.spacing.xSmall))
    }
}

@Composable
private fun MediaHorizontalRow(items: List<HomeMediaItem>, ranked: Boolean, imageLoader: ImageLoader, onMediaClick: (Long) -> Unit) {
    val tokens = AppThemeTokens
    val lazyListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val showStartChevron by remember { androidx.compose.runtime.derivedStateOf { lazyListState.firstVisibleItemIndex > 0 } }
    val showEndChevron by remember { androidx.compose.runtime.derivedStateOf { lazyListState.canScrollForward } }
    Box(Modifier.fillMaxWidth().hoverable(interaction)) {
        LazyRow(
            state = lazyListState,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = tokens.spacing.small),
            contentPadding = PaddingValues(horizontal = tokens.spacing.small),
            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.medium)
        ) {
            itemsIndexed(items, key = { _, item -> item.anilistId }) { index, item ->
                HomeMediaCard(item, if (ranked) index + 1 else null, imageLoader, onMediaClick)
            }
        }
        if (hovered && showStartChevron) {
            RowChevron("‹", Modifier.align(Alignment.CenterStart).padding(start = tokens.spacing.xSmall)) {
                scope.launch { lazyListState.animateScrollToItem((lazyListState.firstVisibleItemIndex - 3).coerceAtLeast(0)) }
            }
        }
        if (hovered && showEndChevron) {
            RowChevron("›", Modifier.align(Alignment.CenterEnd).padding(end = tokens.spacing.xSmall)) {
                scope.launch { lazyListState.animateScrollToItem((lazyListState.firstVisibleItemIndex + 3).coerceAtMost(items.lastIndex)) }
            }
        }
    }
}

@Composable
private fun RowChevron(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val tokens = AppThemeTokens
    Box(modifier.size(tokens.spacing.iconButtonSize).clip(tokens.shapes.icon).background(tokens.colors.surfaceRaised).border(tokens.spacing.borderWidth, tokens.colors.border, tokens.shapes.icon).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(label, color = tokens.colors.text, fontSize = tokens.typography.iconSize)
    }
}

@Composable
fun HomeMediaCard(item: HomeMediaItem, rank: Int? = null, imageLoader: ImageLoader, onMediaClick: (Long) -> Unit = {}, relationLabel: String? = null, cardWidth: androidx.compose.ui.unit.Dp = AppThemeTokens.spacing.mediaCardWidth) {
    val tokens = AppThemeTokens
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val borderColor by animateColorAsState(if (hovered) tokens.colors.silver else tokens.colors.border)
    val scale by animateFloatAsState(if (hovered) 1.025f else 1f)
    val placeholder = remember(tokens.colors.surfaceRaised) { ColorPainter(tokens.colors.surfaceRaised) }
    val format = readableMediaFormat(item.format)
    Column(
        Modifier.width(cardWidth)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null) { onMediaClick(item.anilistId) },
        verticalArrangement = Arrangement.spacedBy(tokens.spacing.xSmall)
    ) {
        Box {
        if (!item.coverImageUrl.isAniListPlaceholderImage()) AsyncImage(
                model = item.coverImageUrl,
                imageLoader = imageLoader,
                contentDescription = item.displayTitle,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                placeholder = placeholder,
                error = placeholder,
                modifier = Modifier.fillMaxWidth().aspectRatio(HOME_MEDIA_CARD_ASPECT_RATIO).clip(tokens.shapes.small)
                    .background(tokens.colors.surface).border(tokens.spacing.borderWidth, borderColor, tokens.shapes.small)
            )
        else LetterCover(item.displayTitle)
            if (relationLabel != null) {
                Text(relationLabel, color = tokens.colors.text, fontSize = tokens.typography.headerLabelSize,
                    modifier = Modifier.align(Alignment.TopStart).padding(tokens.spacing.xSmall).clip(tokens.shapes.small)
                        .background(tokens.colors.surface.copy(alpha = 0.92f)).border(tokens.spacing.borderWidth, tokens.colors.border, tokens.shapes.small)
                        .padding(horizontal = tokens.spacing.xSmall, vertical = tokens.spacing.xSmall))
            } else if (rank != null) {
                Box(Modifier.padding(tokens.spacing.small).size(tokens.spacing.rankBadgeSize).clip(CircleShape).background(tokens.colors.surfaceRaised).border(tokens.spacing.borderWidth, borderColor, CircleShape), contentAlignment = Alignment.Center) {
                    Text(rank.toString(), color = tokens.colors.text, fontSize = tokens.typography.headerLabelSize, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text(item.displayTitle, color = tokens.colors.text, fontSize = tokens.typography.searchSize, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("${format ?: "—"} · ${item.score?.let { "★ $it" } ?: "★ —"}", color = tokens.colors.secondaryText, fontSize = tokens.typography.headerLabelSize, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (format != null) Text(format, color = tokens.colors.secondaryText, fontSize = tokens.typography.headerLabelSize, modifier = Modifier.clip(tokens.shapes.small).background(tokens.colors.surfaceRaised).padding(horizontal = tokens.spacing.xSmall, vertical = tokens.spacing.xSmall))
        }
    }
}

@Composable
private fun LetterCover(title: String) {
    val tokens = AppThemeTokens
    Box(Modifier.fillMaxWidth().aspectRatio(HOME_MEDIA_CARD_ASPECT_RATIO).clip(tokens.shapes.small).background(tokens.colors.surfaceRaised), contentAlignment = Alignment.Center) {
        Box(Modifier.size(tokens.spacing.logoMarkSize).clip(tokens.shapes.icon).background(tokens.colors.surface), contentAlignment = Alignment.Center) {
            Text(title.firstOrNull()?.uppercase() ?: "?", color = tokens.colors.secondaryText, fontSize = tokens.typography.heroTitleSize, fontWeight = tokens.typography.heroEmphasisWeight)
        }
    }
}

internal fun String?.isAniListPlaceholderImage(): Boolean {
    val value = this?.takeIf(String::isNotBlank)?.lowercase()?.substringBefore('?') ?: return true
    if (value == "null") return true
    val fileName = value.substringAfterLast('/')
    return value.contains("noimage") || value.contains("placeholder") ||
        (value.contains("anilistcdn") && fileName.startsWith("default"))
}

@Composable
private fun MediaCardPlaceholder() {
    val tokens = AppThemeTokens
    Column(Modifier.width(tokens.spacing.mediaCardWidth), verticalArrangement = Arrangement.spacedBy(tokens.spacing.xSmall)) {
        Box(Modifier.fillMaxWidth().aspectRatio(HOME_MEDIA_CARD_ASPECT_RATIO).clip(tokens.shapes.small).background(tokens.colors.surfaceRaised))
        Box(Modifier.fillMaxWidth(0.8f).height(tokens.spacing.small).clip(tokens.shapes.small).background(tokens.colors.surfaceRaised))
        Box(Modifier.fillMaxWidth(0.55f).height(tokens.spacing.xSmall).clip(tokens.shapes.small).background(tokens.colors.surfaceRaised))
    }
}

@Composable
fun HomeQuoteCard(quote: HomeQuote) {
    val tokens = AppThemeTokens
    Row(Modifier.fillMaxWidth().clip(tokens.shapes.medium).background(tokens.colors.surface).border(tokens.spacing.borderWidth, tokens.colors.border, tokens.shapes.medium).padding(tokens.spacing.small), horizontalArrangement = Arrangement.spacedBy(tokens.spacing.small), verticalAlignment = Alignment.Top) {
        Box(Modifier.size(tokens.spacing.quoteAvatarSize).clip(tokens.shapes.icon).background(tokens.colors.surfaceRaised), contentAlignment = Alignment.Center) {
            Text(quote.character.firstOrNull()?.uppercase() ?: "?", color = tokens.colors.silver, fontSize = tokens.typography.navSize, fontWeight = tokens.typography.heroEmphasisWeight)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(tokens.spacing.xSmall)) {
            Text("“${quote.text}”", color = tokens.colors.text, fontSize = tokens.typography.quoteSize, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Text("- ${quote.character}", color = tokens.colors.secondaryText, fontSize = tokens.typography.headerLabelSize, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

internal fun readableMediaFormat(format: String?): String? = when (format?.uppercase()) {
    "TV" -> "TV"
    "TV_SHORT" -> "TV Short"
    "MOVIE" -> "Movie"
    "OVA" -> "OVA"
    "ONA" -> "ONA"
    "SPECIAL" -> "Special"
    "MANGA" -> "Manga"
    "NOVEL" -> "Novel"
    "ONE_SHOT" -> "One Shot"
    "MUSIC" -> "Music"
    null, "UNKNOWN" -> null
    else -> format.replace('_', ' ').lowercase().replaceFirstChar(Char::uppercase)
}
