package com.crimson.touch.core.ui.shell

import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import coil3.ImageLoader
import com.crimson.touch.core.repository.HOME_HERO_COUNT
import com.crimson.touch.core.repository.HomeHero
import com.crimson.touch.core.ui.theme.AppThemeTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val HOME_HERO_ROTATION_MILLIS = 7_000L

/** Home-only carousel wrapper; the single-hero composable remains available for Detail. */
@Composable
fun HomeHeroCarousel(
    heroes: List<HomeHero>,
    imageLoader: ImageLoader,
    onMediaClick: (Long) -> Unit = {},
    heroHeight: Dp = AppThemeTokens.spacing.heroHeight
) {
    val tokens = AppThemeTokens
    val slides = heroes.take(HOME_HERO_COUNT)
    if (slides.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()
    var pointerOverHero by remember { mutableStateOf(false) }
    val controlsInteraction = remember { MutableInteractionSource() }

    LaunchedEffect(pagerState, slides.size, pointerOverHero) {
        if (slides.size <= 1) return@LaunchedEffect
        while (true) {
            delay(HOME_HERO_ROTATION_MILLIS)
            if (!pagerState.isScrollInProgress && !pointerOverHero) {
                val nextPage = (pagerState.currentPage + 1) % slides.size
                pagerState.animateScrollToPage(nextPage, animationSpec = tween(600))
            }
        }
    }

    Box(
        Modifier.fillMaxWidth().height(heroHeight)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        when (awaitPointerEvent().type) {
                            PointerEventType.Enter -> pointerOverHero = true
                            PointerEventType.Exit -> pointerOverHero = false
                        }
                    }
                }
            }
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            key = { page -> slides.getOrNull(page)?.media?.anilistId ?: page }
        ) { page ->
            val hero = slides[page]
            val item = hero.media
            HomeHero(
                title = item.titleEnglish,
                fallbackTitle = item.titleRomaji?.takeIf(String::isNotBlank) ?: item.titleNative?.takeIf(String::isNotBlank),
                format = item.format,
                episodes = item.episodes,
                year = item.seasonYear,
                score = item.score,
                synopsis = item.description,
                bannerUrl = item.bannerImageUrl,
                coverUrl = item.coverImageUrl ?: hero.imageUrl,
                nextEpisode = item.nextAiring?.episode,
                nextAirTimeEpoch = item.nextAiring?.airTimeEpoch,
                imageLoader = imageLoader,
                heroHeight = heroHeight,
                onHeroClick = { onMediaClick(item.anilistId) }
            )
        }

        if (slides.size > 1) {
            if (pointerOverHero) {
                HeroChevron(
                    label = "Previous featured title",
                    glyph = "‹",
                    alignment = Alignment.CenterStart,
                    interactionSource = controlsInteraction,
                    onClick = {
                        scope.launch {
                            val prev = (pagerState.currentPage - 1 + slides.size) % slides.size
                            pagerState.animateScrollToPage(prev)
                        }
                    }
                )
                HeroChevron(
                    label = "Next featured title",
                    glyph = "›",
                    alignment = Alignment.CenterEnd,
                    interactionSource = controlsInteraction,
                    onClick = {
                        scope.launch {
                            val next = (pagerState.currentPage + 1) % slides.size
                            pagerState.animateScrollToPage(next)
                        }
                    }
                )
            }
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = tokens.spacing.medium)) {
                androidx.compose.foundation.layout.Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    slides.indices.forEach { index ->
                        val selected = index == pagerState.currentPage
                        Box(
                            Modifier.clip(CircleShape)
                                .semantics {
                                    contentDescription = "Show featured title ${index + 1}"
                                    role = Role.Button
                                }
                                .clickable(
                                    interactionSource = remember(index) { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    scope.launch {
                                        pagerState.animateScrollToPage(index)
                                    }
                                }
                                .padding(tokens.spacing.carouselDotTouchPadding),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                Modifier.width(if (selected) tokens.spacing.heroIndicatorSegmentWidth else tokens.spacing.heroIndicatorInactiveWidth)
                                    .height(tokens.spacing.heroIndicatorHeight).clip(CircleShape)
                                    .background(if (selected) tokens.colors.silverHighlight else tokens.colors.secondaryText.copy(alpha = 0.65f))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoxScope.HeroChevron(
    label: String,
    glyph: String,
    alignment: Alignment,
    interactionSource: MutableInteractionSource,
    onClick: () -> Unit
) {
    val tokens = AppThemeTokens
    Box(
        Modifier.align(alignment).padding(horizontal = tokens.spacing.medium)
            .size(tokens.spacing.iconButtonSize).clip(CircleShape)
            .background(tokens.colors.surface.copy(alpha = 0.82f), CircleShape)
            .border(tokens.spacing.borderWidth, tokens.colors.border, CircleShape)
            .semantics { contentDescription = label; role = Role.Button }
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(glyph, color = tokens.colors.text, fontSize = tokens.typography.iconSize)
    }
}
