package com.crimson.touch.core.ui.shell

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.collectLatest
import com.crimson.touch.core.repository.HomeDataStateHolder
import com.crimson.touch.core.repository.HomeSection
import com.crimson.touch.core.repository.HomeSectionState
import com.crimson.touch.core.ui.theme.AppThemeTokens
import io.ktor.client.HttpClient

@Composable
fun HomeScreen(holder: HomeDataStateHolder, httpClient: HttpClient, onMediaClick: (Long) -> Unit = {}, onScrollChanged: (Int) -> Unit = {}) {
    val state by holder.state.collectAsState()
    val tokens = AppThemeTokens
    val imageLoader = rememberAppImageLoader(httpClient)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val heroHeight = (maxHeight * tokens.spacing.homeHeroHeightRatio).coerceIn(tokens.spacing.homeHeroMinHeight, tokens.spacing.homeHeroMaxHeight)
        val scrollState = rememberScrollState()
        LaunchedEffect(scrollState) { snapshotFlow { scrollState.value }.collectLatest(onScrollChanged) }
        Column(
            Modifier.fillMaxSize().verticalScroll(scrollState).padding(bottom = tokens.spacing.large),
            verticalArrangement = Arrangement.spacedBy(tokens.spacing.large),
            horizontalAlignment = Alignment.Start
        ) {
            when (val hero = state.hero) {
                HomeSectionState.Loading -> HomeHero(title = null, fallbackTitle = null, format = null, episodes = null, year = null, score = null, synopsis = null, bannerUrl = null, coverUrl = null, nextEpisode = null, nextAirTimeEpoch = null, loading = true, imageLoader = imageLoader, heroHeight = heroHeight)
                is HomeSectionState.Error -> HomeHero(title = null, fallbackTitle = null, format = null, episodes = null, year = null, score = null, synopsis = null, bannerUrl = null, coverUrl = null, nextEpisode = null, nextAirTimeEpoch = null, errorMessage = hero.message, onRetry = { holder.retry(hero.retry) }, imageLoader = imageLoader, heroHeight = heroHeight)
                is HomeSectionState.Success -> HomeHeroCarousel(hero.data, imageLoader, onMediaClick, heroHeight)
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = tokens.spacing.contentHorizontal).offset(y = -tokens.spacing.trendingHeroOverlap)) {
                HomeMediaSection(
                    title = "Trending This Season", state = state.trending, section = HomeSection.Trending,
                    imageLoader = imageLoader, onRetry = { holder.retry(it) }, onMediaClick = onMediaClick
                )
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = tokens.spacing.contentHorizontal)) {
                HomeMediaSection(
                    title = "Popular Manga", state = state.popularManga, section = HomeSection.PopularManga,
                    imageLoader = imageLoader, onRetry = { holder.retry(it) }, onMediaClick = onMediaClick
                )
            }
            Spacer(Modifier.height(tokens.spacing.medium))
        }
    }
}
