package com.crimson.touch.ui.main

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.crimson.touch.core.model.Media
import com.crimson.touch.core.model.MediaStatus
import com.crimson.touch.core.model.MediaType
import com.crimson.touch.core.network.anilist.AniListApi
import com.crimson.touch.core.network.anilist.AniListBrowseQuery
import com.crimson.touch.core.network.anilist.AniListResult
import com.crimson.touch.ui.auth.toDisplayMessage
import com.crimson.touch.ui.components.DiscoverVectorIcons
import com.crimson.touch.ui.model.TitleCard
import com.crimson.touch.ui.model.toTitleCard
import com.crimson.touch.ui.theme.Ink
import com.crimson.touch.ui.theme.Line
import com.crimson.touch.ui.theme.Muted
import com.crimson.touch.ui.theme.Silver
import com.crimson.touch.ui.theme.SilverBright
import com.crimson.touch.ui.theme.Surface
import com.crimson.touch.ui.theme.SurfaceRaised
import com.crimson.touch.ui.theme.White
import kotlinx.coroutines.delay
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

internal data class CategoryViewRequest(
    val title: String,
    val type: MediaType?,
    val initialSort: String = "TRENDING_DESC",
    val status: String? = null,
    val localItems: List<TitleCard>? = null,
    val initialQuery: String = "",
    val initialGenres: Set<String> = emptySet(),
    val initialTags: List<String> = emptyList(),
    val availableTags: List<String> = emptyList(),
    val initialYear: Int? = null,
    val initialSeason: String? = null,
    val initialFormat: String? = null,
    val initialStatus: String? = null
)

private data class ViewAllSort(val label: String, val apiValue: String)

private val viewAllSorts = listOf(
    ViewAllSort("Trending", "TRENDING_DESC"),
    ViewAllSort("Popular", "POPULARITY_DESC"),
    ViewAllSort("Recent", "START_DATE_DESC"),
    ViewAllSort("Top Rated", "SCORE_DESC"),
    ViewAllSort("Favourites", "FAVOURITES_DESC")
)

private val viewAllGenres = listOf("Action", "Adventure", "Comedy", "Drama", "Fantasy", "Horror", "Mystery", "Romance", "Sci-Fi", "Slice of Life", "Sports", "Supernatural", "Thriller")
private val animeViewAllFormats = listOf("TV", "TV_SHORT", "MOVIE", "SPECIAL", "OVA", "ONA", "MUSIC")
private val mangaViewAllFormats = listOf("MANGA", "NOVEL", "ONE_SHOT")
private val viewAllStatuses = listOf("RELEASING", "FINISHED", "NOT_YET_RELEASED", "CANCELLED", "HIATUS")
private const val VIEW_ALL_PAGE_SIZE = 24

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CategoryViewAllScreen(
    request: CategoryViewRequest,
    api: AniListApi,
    adultContentFilter: Boolean?,
    onBack: () -> Unit,
    onSelect: (TitleCard) -> Unit,
    onOpenListEditor: (TitleCard) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedSort by remember(request) {
        mutableStateOf(viewAllSorts.firstOrNull { it.apiValue == request.initialSort } ?: viewAllSorts.first())
    }
    var query by remember(request) { mutableStateOf(request.initialQuery) }
    var selectedGenres by remember(request) { mutableStateOf(request.initialGenres) }
    var selectedTags by remember(request) { mutableStateOf(request.initialTags.toSet()) }
    var selectedFormat by remember(request) { mutableStateOf(request.initialFormat) }
    var selectedYear by remember(request) { mutableStateOf(request.initialYear) }
    var selectedSeason by remember(request) { mutableStateOf(request.initialSeason) }
    var selectedStatus by remember(request) { mutableStateOf(request.initialStatus ?: request.status) }
    var currentPage by remember(request) { mutableIntStateOf(1) }
    var searchOpen by remember(request) { mutableStateOf(request.initialQuery.isNotBlank()) }
    var filtersOpen by remember(request) { mutableStateOf(false) }
    var moreOpen by remember(request) { mutableStateOf(false) }
    var goToPageOpen by remember(request) { mutableStateOf(false) }
    var pageText by remember(request) { mutableStateOf("1") }
    var refreshToken by remember(request) { mutableIntStateOf(0) }
    var pageItems by remember(request) { mutableStateOf<List<Media>>(emptyList()) }
    var hasNextPage by remember(request) { mutableStateOf(false) }
    var totalPages by remember(request) { mutableIntStateOf(1) }
    var isLoading by remember(request) { mutableStateOf(request.localItems == null) }
    var error by remember(request) { mutableStateOf<String?>(null) }
    val tagFilterOptions = remember(request, selectedTags) { (request.availableTags + selectedTags).distinct() }

    val localItems = request.localItems
    val localFiltered = remember(localItems, query, selectedGenres, selectedTags, selectedFormat, selectedYear, selectedSeason, selectedStatus) {
        localItems.orEmpty().filter { card ->
            val raw = card.rawMedia
            (query.isBlank() || card.title.contains(query, ignoreCase = true)) &&
                (selectedGenres.isEmpty() || selectedGenres.all { genre -> raw?.genres?.any { it.equals(genre, true) } == true }) &&
                (selectedTags.isEmpty() || selectedTags.all { tag -> raw?.tags?.any { it.name.equals(tag, true) } == true }) &&
                (selectedFormat == null || raw?.format.equals(selectedFormat, ignoreCase = true)) &&
                (selectedYear == null || raw?.seasonYear == selectedYear) &&
                (selectedSeason == null || raw?.season.equals(selectedSeason, ignoreCase = true)) &&
                (selectedStatus == null || raw?.userProgress?.status?.name == selectedStatus)
        }
    }
    val displayedLocal = localFiltered.drop((currentPage - 1) * VIEW_ALL_PAGE_SIZE).take(VIEW_ALL_PAGE_SIZE)
    val localPageCount = ((localFiltered.size + VIEW_ALL_PAGE_SIZE - 1) / VIEW_ALL_PAGE_SIZE).coerceAtLeast(1)

    LaunchedEffect(request, selectedSort, query, selectedGenres, selectedTags, selectedFormat, selectedYear, selectedSeason, selectedStatus, currentPage, adultContentFilter, refreshToken) {
        if (localItems != null) {
            totalPages = localPageCount
            hasNextPage = currentPage < localPageCount
            isLoading = false
            error = null
            return@LaunchedEffect
        }
        delay(250)
        isLoading = true
        error = null
        val types = request.type?.let(::listOf) ?: listOf(MediaType.ANIME, MediaType.MANGA)
        val perTypePageSize = if (request.type == null) VIEW_ALL_PAGE_SIZE / 2 else VIEW_ALL_PAGE_SIZE
        val resolved = coroutineScope {
            types.map { type ->
                async {
                    type to api.getBrowseMediaResult(
                        AniListBrowseQuery(
                            type = type,
                            search = query.trim().takeIf(String::isNotBlank),
                            genres = selectedGenres.toList(),
                            tags = selectedTags.toList(),
                            year = selectedYear,
                            season = selectedSeason.takeIf { type == MediaType.ANIME },
                            format = selectedFormat,
                            status = selectedStatus ?: request.status,
                            sort = selectedSort.apiValue,
                            page = currentPage,
                            perPage = perTypePageSize,
                            includeAdult = adultContentFilter
                        )
                    )
                }
            }.awaitAll()
        }
        val successful = resolved.mapNotNull { (type, result) ->
            (result as? AniListResult.Success)?.let { type to it.value }
        }
        if (successful.isNotEmpty()) {
            val filteredLists = successful.map { (type, page) ->
                page.media.filter { media ->
                    (selectedStatus != "RELEASING" && request.status != "RELEASING" || media.status == MediaStatus.RELEASING) &&
                        (selectedSeason == null || type == MediaType.ANIME)
                }
            }
            val combined = filteredLists.flatten()
            pageItems = if (request.type == null) {
                val metric: (Media) -> Int = { media ->
                    when (selectedSort.apiValue) {
                        "POPULARITY_DESC" -> media.popularity ?: 0
                        "SCORE_DESC" -> media.averageScore ?: media.meanScore ?: 0
                        "FAVOURITES_DESC" -> media.favourites ?: 0
                        "START_DATE_DESC" -> media.seasonYear ?: 0
                        else -> media.trending ?: 0
                    }
                }
                combined.sortedWith(compareByDescending(metric).thenBy { it.title.userPreferred.lowercase() })
            } else combined
            hasNextPage = successful.any { it.second.hasNextPage }
            totalPages = successful.mapNotNull { it.second.totalPages }.maxOrNull()
                ?: if (hasNextPage) currentPage + 1 else currentPage
            isLoading = false
            error = null
        } else {
            pageItems = emptyList()
            hasNextPage = false
            isLoading = false
            error = resolved.firstNotNullOfOrNull { (_, result) ->
                (result as? AniListResult.Failure)?.error?.toDisplayMessage()
            }
        }
    }

    val gridState = rememberLazyGridState()
    LaunchedEffect(currentPage, query, selectedSort, selectedGenres, selectedTags, selectedFormat, selectedYear, selectedSeason, selectedStatus) {
        gridState.scrollToItem(0)
    }

    Box(
        modifier.fillMaxSize().background(Ink)
    ) {
        CategoryBackdrop(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            ViewAllHeader(
                searchOpen = searchOpen,
                moreOpen = moreOpen,
                onBack = onBack,
                onSearch = { searchOpen = !searchOpen },
                onMore = { moreOpen = true },
                onDismissMore = { moreOpen = false },
                onRefresh = { refreshToken++; currentPage = 1 },
                onClearFilters = {
                    selectedGenres = emptySet()
                    selectedTags = emptySet()
                    selectedFormat = null
                    selectedYear = null
                    selectedSeason = null
                    selectedStatus = request.initialStatus ?: request.status
                    currentPage = 1
                }
            )
            if (searchOpen) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it; currentPage = 1 },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp),
                    singleLine = true,
                    placeholder = { Text("Search this category", color = Muted, fontSize = 12.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = White,
                        unfocusedTextColor = White,
                        focusedBorderColor = SilverBright,
                        unfocusedBorderColor = Line,
                        focusedContainerColor = Surface,
                        unfocusedContainerColor = Surface
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
            }
            if (localItems == null) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        Modifier.weight(1f).clip(CircleShape).background(Color(0x660A0A0E)).border(1.dp, Line, CircleShape)
                            .padding(3.dp)
                    ) {
                        viewAllSorts.forEach { sort ->
                            val active = selectedSort.apiValue == sort.apiValue
                            Box(
                                Modifier.weight(1f).clip(CircleShape)
                                    .background(if (active) SilverBright else Color.Transparent)
                                    .clickable { selectedSort = sort; currentPage = 1 }
                                    .padding(horizontal = 2.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    sort.label,
                                    color = if (active) Ink else White,
                                    fontSize = 9.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Box(
                        Modifier.size(42.dp).clip(CircleShape).background(Color(0x660A0A0E)).border(1.dp, Line, CircleShape)
                            .clickable { filtersOpen = true },
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Icon(
                            DiscoverVectorIcons.FilterSliders,
                            contentDescription = "Filters",
                            tint = White,
                            modifier = Modifier.size(20.dp)
                        )
                        val filterCount = selectedGenres.size + selectedTags.size + listOfNotNull(
                            selectedFormat,
                            selectedYear,
                            selectedSeason,
                            selectedStatus.takeIf { it != (request.initialStatus ?: request.status) }
                        ).size
                        if (filterCount > 0) Box(Modifier.align(Alignment.TopEnd).padding(2.dp).size(7.dp).clip(CircleShape).background(SilverBright))
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("IN PROGRESS", color = SilverBright, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text("${localFiltered.size} titles", color = Muted, fontSize = 10.sp)
                }
            }

            when {
                isLoading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Loading titles…", color = Muted, fontSize = 13.sp)
                }
                error != null -> Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(error.orEmpty(), color = Muted, fontSize = 12.sp)
                    Text("Tap ⋮ to retry", color = SilverBright, fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp))
                }
                (if (localItems != null) displayedLocal.isEmpty() else pageItems.isEmpty()) -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(if (query.isBlank()) "Nothing here yet" else "No titles match this search", color = Muted, fontSize = 13.sp)
                }
                else -> BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val columns = if (maxWidth >= 640.dp) 5 else 3
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val cards = if (localItems != null) displayedLocal else pageItems.map(Media::toTitleCard)
                        items(cards, key = { it.anilistId ?: it.rawMedia?.id ?: it.title }) { card ->
                            CatalogPosterCard(
                                card,
                                onClick = { onSelect(card) },
                                onLongClick = { onOpenListEditor(card) }
                            )
                        }
                    }
                }
            }

            PaginationFooter(
                currentPage = currentPage,
                totalPages = if (localItems != null) localPageCount else totalPages,
                canGoBack = currentPage > 1,
                canGoForward = if (localItems != null) currentPage < localPageCount else hasNextPage,
                onPrevious = { currentPage = (currentPage - 1).coerceAtLeast(1) },
                onNext = { currentPage += 1 },
                onGoToPage = { pageText = currentPage.toString(); goToPageOpen = true }
            )
        }
    }

    if (filtersOpen) {
        ModalBottomSheet(
            onDismissRequest = { filtersOpen = false },
            containerColor = Surface,
            contentColor = White,
            dragHandle = { Box(Modifier.padding(vertical = 11.dp).size(width = 38.dp, height = 4.dp).clip(CircleShape).background(Line)) }
        ) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Filters", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("Narrow down the catalogue", color = Muted, fontSize = 11.sp)
                    }
                    Text("Clear", Modifier.clip(CircleShape).clickable {
                        selectedGenres = emptySet()
                        selectedTags = emptySet()
                        selectedFormat = null
                        selectedYear = null
                        selectedSeason = null
                        selectedStatus = request.initialStatus ?: request.status
                        currentPage = 1
                    }.padding(horizontal = 14.dp, vertical = 9.dp), color = SilverBright, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                FilterChoices("Genre", viewAllGenres, selectedGenres) { label ->
                    selectedGenres = if (label in selectedGenres) selectedGenres - label else selectedGenres + label
                    currentPage = 1
                }
                if (tagFilterOptions.isNotEmpty()) {
                    FilterChoices("Tags", tagFilterOptions, selectedTags) { label ->
                        selectedTags = if (label in selectedTags) selectedTags - label else selectedTags + label
                        currentPage = 1
                    }
                }
                val availableFormats = when (request.type) {
                    MediaType.ANIME -> animeViewAllFormats
                    MediaType.MANGA, MediaType.NOVEL -> mangaViewAllFormats
                    null -> animeViewAllFormats + mangaViewAllFormats
                }
                FilterChoices("Format", availableFormats, setOfNotNull(selectedFormat)) { label ->
                    selectedFormat = if (selectedFormat == label) null else label
                    currentPage = 1
                }
                if (request.type == MediaType.ANIME || request.type == null) {
                    FilterChoices("Season", listOf("WINTER", "SPRING", "SUMMER", "FALL"), setOfNotNull(selectedSeason)) { label ->
                        selectedSeason = if (selectedSeason == label) null else label
                        currentPage = 1
                    }
                }
                FilterChoices("Year", (java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) downTo 1980).map(Int::toString) + "Any", setOfNotNull(selectedYear?.toString())) { label ->
                    selectedYear = label.toIntOrNull()
                    currentPage = 1
                }
                if (request.status == null) {
                    FilterChoices("Status", viewAllStatuses, setOfNotNull(selectedStatus)) { label ->
                        selectedStatus = if (selectedStatus == label) null else label
                        currentPage = 1
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    if (goToPageOpen) {
        AlertDialog(
            onDismissRequest = { goToPageOpen = false },
            containerColor = Surface,
            title = { Text("Go to page", color = White) },
            text = {
                OutlinedTextField(
                    value = pageText,
                    onValueChange = { value -> pageText = value.filter(Char::isDigit).take(4) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("Page number", color = Muted) },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = White, unfocusedTextColor = White, focusedBorderColor = SilverBright, unfocusedBorderColor = Line)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val maxPage = if (localItems != null) localPageCount else totalPages
                    pageText.toIntOrNull()?.let { currentPage = it.coerceIn(1, maxPage.coerceAtLeast(1)) }
                    goToPageOpen = false
                }) { Text("Go", color = SilverBright) }
            },
            dismissButton = { TextButton(onClick = { goToPageOpen = false }) { Text("Cancel", color = Muted) } }
        )
    }
}

@Composable
private fun ViewAllHeader(
    searchOpen: Boolean,
    moreOpen: Boolean,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    onMore: () -> Unit,
    onDismissMore: () -> Unit,
    onRefresh: () -> Unit,
    onClearFilters: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 18.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        RoundAction("‹", "Back", onBack, Modifier.size(38.dp))
        Column(Modifier.weight(1.4f)) {
            Text("View All", color = White, fontSize = 27.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            Text("EXPLORE MORE", color = Muted, fontSize = 9.sp, letterSpacing = 2.7.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
        Canvas(Modifier.weight(0.3f).height(18.dp)) {
            val centerY = size.height / 2f
            drawLine(Silver.copy(alpha = 0.45f), Offset.Zero.copy(y = centerY), Offset(size.width, centerY), strokeWidth = 1.dp.toPx())
            drawCircle(SilverBright, radius = 2.1.dp.toPx(), center = Offset(size.width * 0.58f, centerY))
        }
        RoundAction(if (searchOpen) "×" else "⌕", if (searchOpen) "Close search" else "Search", onSearch, Modifier.size(38.dp))
        Box {
            RoundAction("⋮", "More options", onMore, Modifier.size(38.dp))
            DropdownMenu(expanded = moreOpen, onDismissRequest = onDismissMore, modifier = Modifier.background(Surface)) {
                DropdownMenuItem(text = { Text("Refresh", color = White) }, onClick = { onDismissMore(); onRefresh() })
                DropdownMenuItem(text = { Text("Clear filters", color = White) }, onClick = { onDismissMore(); onClearFilters() })
            }
        }
    }
}

@Composable
private fun RoundAction(label: String, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(CircleShape).background(Color(0x660A0A0E)).border(1.dp, Line, CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = White, fontSize = if (label == "⋮") 22.sp else 25.sp, fontWeight = FontWeight.Light, maxLines = 1)
    }
}

@Composable
private fun CategoryBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val topWave = Path().apply {
            moveTo(size.width * 0.59f, size.height * 0.14f)
            cubicTo(size.width * 0.78f, size.height * 0.06f, size.width * 0.79f, size.height * 0.20f, size.width, size.height * 0.12f)
        }
        drawPath(topWave, SilverBright.copy(alpha = 0.20f), style = Stroke(width = 1.1.dp.toPx()))
        val lowerWave = Path().apply {
            moveTo(0f, size.height * 0.96f)
            cubicTo(size.width * 0.22f, size.height * 0.91f, size.width * 0.39f, size.height * 1.01f, size.width * 0.62f, size.height * 0.96f)
            cubicTo(size.width * 0.80f, size.height * 0.91f, size.width * 0.90f, size.height * 0.99f, size.width, size.height * 0.94f)
        }
        drawPath(lowerWave, SilverBright.copy(alpha = 0.16f), style = Stroke(width = 1.dp.toPx()))
        drawLine(SilverBright.copy(alpha = 0.25f), Offset(size.width * 0.07f, size.height * 0.14f), Offset(size.width * 0.07f, size.height * 0.22f), strokeWidth = 1.dp.toPx())
        drawLine(SilverBright.copy(alpha = 0.25f), Offset(size.width * 0.04f, size.height * 0.18f), Offset(size.width * 0.10f, size.height * 0.18f), strokeWidth = 1.dp.toPx())
        drawCircle(SilverBright.copy(alpha = 0.9f), radius = 2.2.dp.toPx(), center = Offset(size.width * 0.07f, size.height * 0.18f))
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun CatalogPosterCard(card: TitleCard, onClick: () -> Unit, onLongClick: () -> Unit = {}) {
    val shape = RoundedCornerShape(17.dp)
    val media = card.rawMedia
    Box(
        Modifier.fillMaxWidth().aspectRatio(0.63f).clip(shape).border(1.dp, Silver.copy(alpha = 0.48f), shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        if (!card.coverUrl.isNullOrBlank()) {
            AsyncImage(model = card.coverUrl, contentDescription = card.title, modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        } else {
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(card.colors)), contentAlignment = Alignment.Center) {
                Text(card.mark, color = White.copy(alpha = 0.56f), fontSize = 44.sp, fontWeight = FontWeight.Black)
            }
        }
        Box(
            Modifier.align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(72.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.94f))))
        )
        val rating = (media?.averageScore ?: media?.meanScore ?: card.rating)?.let { it / 10f }
        if (rating != null) {
            Text(
                "★ ${"%.1f".format(rating)}",
                Modifier.align(Alignment.TopStart).padding(7.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.72f)).padding(horizontal = 7.dp, vertical = 4.dp),
                color = White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
        Box(
            Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 52.dp).size(32.dp).clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.40f)).border(1.dp, White.copy(alpha = 0.8f), CircleShape),
            contentAlignment = Alignment.Center
        ) { Text("▶", color = White, fontSize = 13.sp, modifier = Modifier.padding(start = 2.dp)) }
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)) {
            Text(card.title, color = White, fontSize = 10.5.sp, lineHeight = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                val count = when (card.kind) {
                    com.crimson.touch.ui.model.MediaKind.Anime -> media?.episodes?.let { "$it eps" }
                    com.crimson.touch.ui.model.MediaKind.Manga -> media?.chapters?.let { "$it ch" }
                } ?: media?.seasonYear?.toString() ?: "Catalog"
                Text("◷ $count", color = White.copy(alpha = 0.82f), fontSize = 7.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                val genre = media?.genres?.firstOrNull()
                if (genre != null) Text(genre, Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.58f)).padding(horizontal = 6.dp, vertical = 3.dp), color = White, fontSize = 7.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun PaginationFooter(
    currentPage: Int,
    totalPages: Int,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onGoToPage: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 7.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Text("$currentPage / $totalPages", color = Muted, fontSize = 10.sp, modifier = Modifier.weight(0.65f), maxLines = 1)
        Row(Modifier.weight(1.25f).clip(CircleShape).border(1.dp, Line, CircleShape).padding(horizontal = 5.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("‹", Modifier.clip(CircleShape).clickable(enabled = canGoBack, onClick = onPrevious).padding(horizontal = 10.dp, vertical = 5.dp), color = if (canGoBack) White else Muted, fontSize = 21.sp)
            Text("$currentPage / $totalPages", Modifier.weight(1f), color = White, fontSize = 10.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text("›", Modifier.clip(CircleShape).clickable(enabled = canGoForward, onClick = onNext).padding(horizontal = 10.dp, vertical = 5.dp), color = if (canGoForward) White else Muted, fontSize = 21.sp)
        }
        Row(Modifier.weight(1.05f).clip(CircleShape).border(1.dp, Line, CircleShape).clickable(onClick = onGoToPage).padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Text("Go to Page", color = White, fontSize = 9.sp, maxLines = 1)
            Spacer(Modifier.width(8.dp))
            Text("▦", color = SilverBright, fontSize = 15.sp)
        }
    }
}

@Composable
private fun FilterChoices(title: String, options: List<String>, selected: Set<String>, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            options.forEach { option ->
                val active = option in selected
                Text(
                    option.replace('_', ' ').lowercase().replaceFirstChar(Char::uppercase),
                    Modifier.clip(CircleShape).background(if (active) SilverBright else SurfaceRaised).border(1.dp, if (active) SilverBright else Line, CircleShape)
                        .clickable { onSelect(option) }.padding(horizontal = 12.dp, vertical = 8.dp),
                    color = if (active) Ink else White,
                    fontSize = 10.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}
