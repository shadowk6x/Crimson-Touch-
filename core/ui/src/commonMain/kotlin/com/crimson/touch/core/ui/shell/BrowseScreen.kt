package com.crimson.touch.core.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.crimson.touch.core.model.MediaType
import com.crimson.touch.core.repository.BrowseDataStateHolder
import com.crimson.touch.core.repository.BrowseFilters
import com.crimson.touch.core.repository.BrowseResultsState
import com.crimson.touch.core.repository.BrowseSort
import com.crimson.touch.core.repository.toHomeItem
import com.crimson.touch.core.ui.theme.AppThemeTokens
import io.ktor.client.HttpClient
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private val seasons = listOf("WINTER", "SPRING", "SUMMER", "FALL")
private val animeFormats = listOf("TV", "TV_SHORT", "MOVIE", "SPECIAL", "OVA", "ONA", "MUSIC")
private val mangaFormats = listOf("MANGA", "NOVEL", "ONE_SHOT")
private val statuses = listOf("FINISHED", "RELEASING", "NOT_YET_RELEASED", "CANCELLED", "HIATUS")

@Composable
fun BrowseScreen(
    holder: BrowseDataStateHolder,
    type: MediaType,
    httpClient: HttpClient,
    onMediaClick: (Long) -> Unit,
    header: @Composable RowScope.() -> Unit = {
        Text(if (type == MediaType.ANIME) "Anime" else "Manga", style = MaterialTheme.typography.headlineLarge, color = AppThemeTokens.colors.text, fontWeight = AppThemeTokens.typography.heroTitleWeight)
    }
) {
    val state by holder.state.collectAsState()
    val tokens = AppThemeTokens
    val gridState = rememberLazyGridState()
    val imageLoader = rememberAppImageLoader(httpClient)
    LaunchedEffect(state.filters) {
        if (gridState.firstVisibleItemIndex != 0) gridState.scrollToItem(0)
    }
    LaunchedEffect(gridState, state.results) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }.collect { last ->
            val success = (state.results as? BrowseResultsState.Success)?.value
            if (success?.hasNextPage == true && last >= success.items.size - 6) holder.loadMore()
        }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(tokens.spacing.medium)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, content = header)
        BrowseFiltersRow(state.filters, state.genres, type, holder::updateFilters, holder::clearFilters)
        Box(Modifier.weight(1f).fillMaxWidth()) {
        when (val results = state.results) {
            BrowseResultsState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Loading…", color = tokens.colors.secondaryText) }
            is BrowseResultsState.Error -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text(results.message, color = tokens.colors.secondaryText)
                Spacer(Modifier.height(tokens.spacing.small))
                Button(onClick = holder::retry) { Text("Retry") }
            }
            is BrowseResultsState.Success -> {
                val value = results.value
                if (value.items.isEmpty() && !value.hasNextPage) {
                    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text("No results", color = tokens.colors.secondaryText)
                        if (state.filters.hasActiveFilters) OutlinedButton(onClick = holder::clearFilters) { Text("Clear filters") }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(tokens.spacing.browseCardMinWidth),
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.medium),
                        verticalArrangement = Arrangement.spacedBy(tokens.spacing.large)
                    ) {
                        items(value.items, key = { it.anilistId ?: it.id }) { media ->
                            BoxWithConstraints(Modifier.fillMaxWidth()) {
                                val width = maxWidth
                                HomeMediaCard(media.toHomeItem(), imageLoader = imageLoader, onMediaClick = onMediaClick, cardWidth = width)
                            }
                        }
                        if (value.loadingMore) item { Text("Loading…", color = tokens.colors.secondaryText, modifier = Modifier.padding(tokens.spacing.medium)) }
                        val appendError = value.appendError
                        if (appendError != null) item {
                            Column(Modifier.padding(tokens.spacing.medium)) {
                                Text(appendError, color = tokens.colors.secondaryText)
                                OutlinedButton(onClick = holder::retryAppend) { Text("Retry") }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
fun SearchResultsScreen(
    query: String,
    animeHolder: BrowseDataStateHolder,
    mangaHolder: BrowseDataStateHolder,
    httpClient: HttpClient,
    onMediaClick: (Long) -> Unit,
    onBack: () -> Unit
) {
    var type by remember(query) { mutableStateOf(MediaType.ANIME) }
    val saveableStateHolder = rememberSaveableStateHolder()
    val tokens = AppThemeTokens
    val holder = if (type == MediaType.ANIME) animeHolder else mangaHolder
    saveableStateHolder.SaveableStateProvider("search-results-${type.name}") {
    BrowseScreen(holder, type, httpClient, onMediaClick) {
        Text("←", Modifier.clip(tokens.shapes.icon).clickable(onClick = onBack).padding(tokens.spacing.small), color = tokens.colors.secondaryText)
        Text("Results for $query", Modifier.weight(1f), style = MaterialTheme.typography.headlineLarge, color = tokens.colors.text, fontWeight = tokens.typography.heroTitleWeight)
        Row(Modifier.clip(tokens.shapes.pill).background(tokens.colors.surfaceRaised).padding(tokens.spacing.xSmall), verticalAlignment = Alignment.CenterVertically) {
            listOf(MediaType.ANIME to "Anime", MediaType.MANGA to "Manga").forEach { (candidate, label) ->
                val selected = type == candidate
                Text(label, Modifier.clip(tokens.shapes.pill).background(if (selected) tokens.colors.selectedFill else tokens.colors.transparent)
                    .clickable { type = candidate }.padding(horizontal = tokens.spacing.medium, vertical = tokens.spacing.small),
                    color = if (selected) tokens.colors.text else tokens.colors.secondaryText, fontSize = tokens.typography.searchSize,
                    fontWeight = if (selected) tokens.typography.selectedNavWeight else tokens.typography.regularWeight)
            }
        }
    }
    }
}

@Composable
private fun BrowseFiltersRow(filters: BrowseFilters, genres: List<String>, type: MediaType, update: (BrowseFilters) -> Unit, clear: () -> Unit) {
    val tokens = AppThemeTokens
    val year = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).year
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(tokens.spacing.small), verticalAlignment = Alignment.CenterVertically) {
        MultiSelectFilter("Genre", filters.genres.toList(), genres) { selected -> update(filters.copy(genres = selected.toSet())) }
        SingleSelectFilter("Year", filters.year?.toString(), (year downTo 1980).map(Int::toString)) { update(filters.copy(year = it?.toIntOrNull())) }
        if (type == MediaType.ANIME) SingleSelectFilter("Season", filters.season?.lowercase()?.replaceFirstChar(Char::uppercase), seasons.map { it.lowercase().replaceFirstChar(Char::uppercase) }) { update(filters.copy(season = it?.uppercase())) }
        val formats = if (type == MediaType.ANIME) animeFormats else mangaFormats
        SingleSelectFilter("Format", filters.format?.let(::formatLabel), formats.map(::formatLabel)) { label -> update(filters.copy(format = formats.firstOrNull { formatLabel(it) == label })) }
        SingleSelectFilter("Status", filters.status?.let(::statusLabel), statuses.map(::statusLabel)) { label -> update(filters.copy(status = statuses.firstOrNull { statusLabel(it) == label })) }
        SingleSelectFilter("Sort", filters.sort.label, BrowseSort.entries.map(BrowseSort::label)) { label -> update(filters.copy(sort = BrowseSort.entries.first { it.label == label })) }
        if (filters.hasActiveFilters) OutlinedButton(onClick = clear) { Text("Clear filters") }
    }
}

@Composable
private fun SingleSelectFilter(label: String, selected: String?, options: List<String>, onSelect: (String?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val tokens = AppThemeTokens
    Box {
        OutlinedButton(onClick = { expanded = true }) { Text("$label${selected?.let { ": $it" } ?: ""}") }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.background(tokens.colors.surface)) {
            DropdownMenuItem(text = { Text("Any $label", color = tokens.colors.text) }, onClick = { onSelect(null); expanded = false })
            options.forEach { option -> DropdownMenuItem(text = { Text(option, color = tokens.colors.text) }, onClick = { onSelect(option); expanded = false }) }
        }
    }
}

@Composable
private fun MultiSelectFilter(label: String, selected: List<String>, options: List<String>, onSelect: (List<String>) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val tokens = AppThemeTokens
    Box {
        OutlinedButton(onClick = { expanded = true }) { Text(if (selected.isEmpty()) label else "$label (${selected.size})") }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.background(tokens.colors.surface).height(360.dp).verticalScroll(rememberScrollState())) {
            options.forEach { option ->
                DropdownMenuItem(text = { Text("${if (option in selected) "✓ " else ""}$option", color = tokens.colors.text) }, onClick = {
                    onSelect(if (option in selected) selected - option else selected + option)
                })
            }
            if (selected.isNotEmpty()) DropdownMenuItem(text = { Text("Clear", color = tokens.colors.secondaryText) }, onClick = { onSelect(emptyList()) })
        }
    }
}

private fun formatLabel(value: String): String = when (value) {
    "TV" -> "TV"; "TV_SHORT" -> "TV Short"; "MOVIE" -> "Movie"; "SPECIAL" -> "Special"; "OVA" -> "OVA"; "ONA" -> "ONA"; "MUSIC" -> "Music"; "MANGA" -> "Manga"; "NOVEL" -> "Novel"; "ONE_SHOT" -> "One Shot"; else -> value
}
private fun statusLabel(value: String): String = when (value) { "NOT_YET_RELEASED" -> "Not Yet Released"; else -> value.lowercase().replace('_', ' ').replaceFirstChar(Char::uppercase) }
