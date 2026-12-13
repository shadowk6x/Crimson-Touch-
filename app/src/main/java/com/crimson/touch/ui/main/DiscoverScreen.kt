package com.crimson.touch.ui.main

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.crimson.touch.R
import com.crimson.touch.core.model.MediaType
import com.crimson.touch.core.network.ProviderResult
import com.crimson.touch.core.network.extension.ExtensionCapability
import com.crimson.touch.core.network.extension.ExtensionRegistry
import com.crimson.touch.core.network.anilist.AniListApi
import com.crimson.touch.core.network.anilist.AniListBrowseQuery
import com.crimson.touch.core.network.anilist.AniListResult
import com.crimson.touch.core.network.anilist.AniListTagOption
import com.crimson.touch.core.repository.SearchProviderRegistry
import com.crimson.touch.ui.components.DiscoverVectorIcons
import com.crimson.touch.ui.components.SilverPullToRefreshBox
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
import com.crimson.touch.ui.theme.rememberSubtleSilverShimmer
import com.crimson.touch.ui.settings.appearanceScrollbar
import kotlinx.coroutines.delay
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

private enum class FilterType(val title: String) {
    GENRE("Genre"),
    TAGS("Tags"),
    YEAR("Year"),
    SEASON("Season"),
    FORMAT("Format"),
    STATUS("Status"),
    SORT("Sort")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun DiscoverScreen(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    animeTitles: List<TitleCard>,
    mangaTitles: List<TitleCard>,
    onSelect: (TitleCard) -> Unit,
    onOpenListEditor: (TitleCard) -> Unit = {},
    onViewAll: (CategoryViewRequest) -> Unit = {},
    onClose: () -> Unit,
    searchProviders: SearchProviderRegistry,
    extensionRegistry: ExtensionRegistry,
    onOpenExtensions: () -> Unit,
    includeAdultContent: Boolean? = false,
    modifier: Modifier = Modifier
) {
    var selectedMediaType by remember { mutableStateOf<MediaType?>(null) } // null = All
    var selectedGenre by remember { mutableStateOf<String?>(null) }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var selectedYear by remember { mutableStateOf<Int?>(null) }
    var selectedSeason by remember { mutableStateOf<String?>(null) }
    var selectedFormat by remember { mutableStateOf<String?>(null) }
    var selectedStatus by remember { mutableStateOf<String?>(null) }
    var selectedSort by remember { mutableStateOf("TRENDING_DESC") }
    var selectedProvider by remember { mutableStateOf("all") }
    var selectedSourceId by remember { mutableStateOf<String?>(null) }
    var sourceListing by remember { mutableStateOf(com.crimson.touch.core.network.extension.CatalogueListing.POPULAR) }

    var activeFilterSheet by remember { mutableStateOf<FilterType?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extensionRevision by extensionRegistry.revision.collectAsState()
    val availableSources = remember(extensionRegistry, extensionRevision, selectedMediaType) {
        extensionRegistry.enabledExtensions().filter { source ->
            val matchingType = when (source.type) {
                com.crimson.touch.core.model.ExtensionType.ANIME -> selectedMediaType != MediaType.MANGA
                com.crimson.touch.core.model.ExtensionType.MANGA -> selectedMediaType != MediaType.ANIME
                else -> false
            }
            matchingType && (ExtensionCapability.POPULAR_CATALOGUE in extensionRegistry.capabilities(source.id) || ExtensionCapability.LATEST_CATALOGUE in extensionRegistry.capabilities(source.id))
        }
    }
    LaunchedEffect(availableSources) {
        if (selectedSourceId == null && availableSources.isNotEmpty()) selectedSourceId = availableSources.first().id
        if (availableSources.none { it.id == selectedSourceId }) selectedSourceId = availableSources.firstOrNull()?.id
    }
    LaunchedEffect(selectedMediaType) {
        if (selectedMediaType == MediaType.MANGA) {
            selectedSeason = null
            if (selectedFormat in setOf("TV", "TV_SHORT", "MOVIE", "SPECIAL", "OVA", "ONA", "MUSIC")) selectedFormat = null
        } else if (selectedMediaType == MediaType.ANIME && selectedFormat in setOf("MANGA", "NOVEL", "ONE_SHOT")) {
            selectedFormat = null
        }
    }

    val aniListApi = remember { AniListApi() }
    var genreOptions by remember(includeAdultContent) { mutableStateOf(buildList {
        addAll(listOf(
            "Action", "Adventure", "Comedy", "Drama", "Ecchi", "Fantasy", "Horror", "Mahou Shoujo", "Mecha", "Music",
            "Mystery", "Psychological", "Romance", "Sci-Fi", "Slice of Life", "Sports", "Supernatural", "Thriller"
        ))
        if (includeAdultContent != false) add("Hentai")
    }) }
    var tagOptions by remember { mutableStateOf<List<AniListTagOption>>(emptyList()) }
    var tagOptionsLoaded by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<TitleCard>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var pullRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(aniListApi, refreshKey, includeAdultContent) {
        coroutineScope {
            val genres = async { aniListApi.getGenreCollectionResult(includeAdult = includeAdultContent != false) }
            val tags = async { aniListApi.getMediaTagCollectionResult() }
            (genres.await() as? AniListResult.Success)?.value?.takeIf(List<String>::isNotEmpty)?.let { genreOptions = it }
            val tagResult = tags.await()
            if (tagResult is AniListResult.Success) tagOptions = tagResult.value
            tagOptionsLoaded = true
        }
    }
    LaunchedEffect(includeAdultContent, tagOptions) {
        if (includeAdultContent == false) {
            if (selectedGenre.equals("Hentai", ignoreCase = true)) selectedGenre = null
            if (tagOptions.firstOrNull { it.name.equals(selectedTag, ignoreCase = true) }?.isAdult == true) selectedTag = null
        }
    }
    LaunchedEffect(isLoading, pullRefreshing) {
        if (pullRefreshing && !isLoading) {
            delay(450)
            if (!isLoading) pullRefreshing = false
        }
    }

    // Minimal, barely visible silver shimmer brush for the subtle touch-up
    val silverShimmer = rememberSubtleSilverShimmer()

    // Query AniList whenever search or filter options change
    LaunchedEffect(
        searchQuery,
        selectedMediaType,
        selectedGenre,
        selectedTag,
        selectedYear,
        selectedSeason,
        selectedFormat,
        selectedStatus,
        selectedSort,
        selectedProvider,
        extensionRevision,
        selectedSourceId,
        sourceListing,
        includeAdultContent,
        refreshKey
    ) {
        isLoading = true
        errorMessage = null
        try {
        delay(250) // Debounce

        val typesToFetch = when (selectedMediaType) {
            MediaType.ANIME -> listOf(MediaType.ANIME)
            MediaType.MANGA -> listOf(MediaType.MANGA)
            else -> listOf(MediaType.ANIME, MediaType.MANGA)
        }

        val combinedResults = mutableListOf<TitleCard>()
        var hasError = false

        if (selectedProvider == "sources") {
            if (selectedProvider == "sources") {
                val sources = if (selectedSourceId == null) emptyList() else availableSources.filter { it.id == selectedSourceId }
                if (sources.isEmpty()) errorMessage = "Install or enable a catalogue source to browse titles here."
                val responses = coroutineScope {
                    sources.flatMap { source ->
                        typesToFetch.mapNotNull { type ->
                            val sourceType = if (type == MediaType.ANIME) com.crimson.touch.core.model.ExtensionType.ANIME else com.crimson.touch.core.model.ExtensionType.MANGA
                            if (source.type != sourceType) null else async {
                                val response = if (searchQuery.isNotBlank()) {
                                    if (type == MediaType.ANIME) extensionRegistry.searchAnime(source.id, searchQuery.trim())
                                    else extensionRegistry.searchManga(source.id, searchQuery.trim())
                                } else extensionRegistry.browseCatalogue(source.id, sourceListing)
                                source to response
                            }
                        }
                    }.awaitAll()
                }
                responses.forEach { (source, response) ->
                    when (response) {
                        is ProviderResult.Success -> combinedResults += response.value.map { media ->
                            val card = media.toTitleCard()
                            card.copy(
                                sourceId = source.id,
                                sourceLabel = source.name,
                                info = listOf(card.info, source.name).filter(String::isNotBlank).joinToString(" · ")
                            )
                        }
                        is ProviderResult.Failure -> hasError = true
                    }
                }
            }
        } else if (searchQuery.isNotBlank()) {
            if (selectedProvider == "sources") {
                val sources = extensionRegistry.enabledExtensions().filter { extension ->
                    typesToFetch.any { type ->
                        val capability = if (type == MediaType.ANIME) ExtensionCapability.SEARCH_ANIME else ExtensionCapability.SEARCH_MANGA
                        capability in extensionRegistry.capabilities(extension.id)
                    }
                }
                val responses = coroutineScope {
                    sources.flatMap { source ->
                        typesToFetch.mapNotNull { type ->
                            val capability = if (type == MediaType.ANIME) ExtensionCapability.SEARCH_ANIME else ExtensionCapability.SEARCH_MANGA
                            if (capability !in extensionRegistry.capabilities(source.id)) null
                            else async {
                                val result = if (type == MediaType.ANIME) extensionRegistry.searchAnime(source.id, searchQuery.trim())
                                else extensionRegistry.searchManga(source.id, searchQuery.trim())
                                source.name to result
                            }
                        }
                    }.awaitAll()
                }
                responses.forEach { (sourceName, response) ->
                    when (response) {
                        is ProviderResult.Success -> combinedResults += response.value.map { media ->
                            val card = media.toTitleCard()
                            card.copy(sourceLabel = sourceName, info = listOf(card.info, sourceName).filter(String::isNotBlank).joinToString(" · "))
                        }
                        is ProviderResult.Failure -> hasError = true
                    }
                }
            } else if (selectedProvider == "anilist") {
                for (type in typesToFetch) {
                    val query = AniListBrowseQuery(
                        type = type,
                        search = searchQuery.trim(),
                        genres = listOfNotNull(selectedGenre),
                        tags = listOfNotNull(selectedTag),
                        year = selectedYear,
                        season = selectedSeason.takeIf { type == MediaType.ANIME },
                        format = selectedFormat,
                        status = selectedStatus,
                        sort = selectedSort,
                        perPage = 20,
                        includeAdult = includeAdultContent
                    )
                    when (val response = aniListApi.getBrowseMediaResult(query)) {
                        is AniListResult.Success -> combinedResults += response.value.media.map { it.toTitleCard() }
                        is AniListResult.Failure -> hasError = true
                    }
                }
            } else {
                val nativeFilterActive = selectedGenre != null || selectedTag != null || selectedYear != null ||
                    selectedSeason != null || selectedFormat != null || selectedStatus != null || selectedSort != "TRENDING_DESC"
                if (selectedProvider == "all" && nativeFilterActive) {
                    for (type in typesToFetch) {
                        val query = AniListBrowseQuery(
                            type = type,
                            search = searchQuery.trim(),
                            genres = listOfNotNull(selectedGenre),
                            tags = listOfNotNull(selectedTag),
                            year = selectedYear,
                            season = selectedSeason.takeIf { type == MediaType.ANIME },
                            format = selectedFormat,
                            status = selectedStatus,
                            sort = selectedSort,
                            perPage = 20,
                            includeAdult = includeAdultContent
                        )
                        when (val response = aniListApi.getBrowseMediaResult(query)) {
                            is AniListResult.Success -> combinedResults += response.value.media.map { it.toTitleCard() }
                            is AniListResult.Failure -> hasError = true
                        }
                    }
                }
                val providers = when (selectedProvider) {
                    "all" -> searchProviders.providers
                    "anilist" -> listOfNotNull(searchProviders.get(selectedProvider))
                    else -> emptyList()
                }.filterNot { selectedProvider == "all" && nativeFilterActive && it.id == "anilist" }
                if (providers.isEmpty()) {
                    errorMessage = "No search providers are configured."
                }
                val responses = coroutineScope {
                    providers.flatMap { provider ->
                        typesToFetch.map { type -> async { provider.label to provider.search(searchQuery.trim(), type, 1, 20) } }
                    }.awaitAll()
                }
                responses.forEach { (providerLabel, response) ->
                    when (response) {
                        is ProviderResult.Success -> combinedResults += response.value.items.map { media ->
                            val card = media.toTitleCard()
                            card.copy(
                                sourceLabel = providerLabel,
                                info = listOf(card.info, providerLabel).filter(String::isNotBlank).joinToString(" · ")
                            )
                        }
                        is ProviderResult.Failure -> hasError = true
                    }
                }
            }
        } else for (type in typesToFetch) {
            val query = AniListBrowseQuery(
                type = type,
                genres = if (selectedGenre != null) listOf(selectedGenre!!) else emptyList(),
                tags = listOfNotNull(selectedTag),
                year = selectedYear,
                season = selectedSeason.takeIf { type == MediaType.ANIME },
                format = selectedFormat,
                status = selectedStatus,
                sort = selectedSort,
                perPage = 20,
                includeAdult = includeAdultContent
            )
            when (val res = aniListApi.getBrowseMediaResult(query)) {
                is AniListResult.Success -> combinedResults += res.value.media.map { it.toTitleCard() }
                is AniListResult.Failure -> hasError = true
            }
        }

        val adultFilteredResults = when (includeAdultContent) {
            true -> combinedResults.filter { it.rawMedia?.isAdult == true }
            false -> combinedResults.filterNot { it.rawMedia?.isAdult == true }
            null -> combinedResults
        }
        val filteredResults = adultFilteredResults.filter { card ->
            val media = card.rawMedia
            (selectedGenre == null || media?.genres?.any { it.equals(selectedGenre, ignoreCase = true) } == true) &&
                (selectedTag == null || media?.tags?.any { it.name.equals(selectedTag, ignoreCase = true) } == true) &&
                (selectedYear == null || media?.seasonYear == selectedYear) &&
                (selectedSeason == null || media?.season.equals(selectedSeason, ignoreCase = true)) &&
                (selectedFormat == null || media?.format.equals(selectedFormat, ignoreCase = true)) &&
                (selectedStatus == null || media?.status?.name == selectedStatus)
        }.let { matches ->
            when (selectedSort) {
                "POPULARITY_DESC" -> matches.sortedByDescending { it.rawMedia?.popularity ?: 0 }
                "SCORE_DESC" -> matches.sortedByDescending { it.rawMedia?.averageScore ?: it.rawMedia?.meanScore ?: 0 }
                "FAVOURITES_DESC" -> matches.sortedByDescending { it.rawMedia?.favourites ?: 0 }
                "START_DATE_DESC" -> matches.sortedByDescending { it.rawMedia?.seasonYear ?: 0 }
                "TRENDING_DESC" -> if (searchQuery.isNotBlank() && selectedProvider != "anilist") matches else matches.sortedByDescending { it.rawMedia?.trending ?: 0 }
                else -> matches
            }
        }
        if (filteredResults.isNotEmpty()) {
            results = filteredResults
        } else if (searchQuery.isBlank() && selectedGenre == null && selectedTag == null && selectedYear == null && selectedSeason == null && selectedFormat == null && selectedStatus == null) {
            results = when (selectedMediaType) {
                MediaType.ANIME -> animeTitles
                MediaType.MANGA -> mangaTitles
                else -> (animeTitles + mangaTitles).shuffled()
            }
        } else {
            results = emptyList()
            if (hasError && errorMessage == null) errorMessage = "Some selected search providers could not be reached."
        }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (exception: Exception) {
            errorMessage = exception.message ?: "Could not refresh results. Check your connection and try again."
        } finally {
            isLoading = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
    ) {
        SilverPullToRefreshBox(
            isRefreshing = pullRefreshing,
            completionRequested = pullRefreshing,
            onRefresh = {
                pullRefreshing = true
                refreshKey++
            },
            modifier = Modifier.fillMaxSize()
        ) {
        val discoverListState = rememberLazyListState()
        LazyColumn(
            state = discoverListState,
            modifier = Modifier.fillMaxSize().appearanceScrollbar(discoverListState),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Top Bar
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Official Black App Logo
                    Image(
                        painter = painterResource(R.drawable.crimson_touch_logo),
                        contentDescription = "Crimson Touch",
                        modifier = Modifier
                            .width(38.dp)
                            .height(26.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(18.dp)
                            .background(Line)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Discover",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = White,
                        modifier = Modifier.weight(1f)
                    )

                    // Top Right Filter Sliders Icon Button
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Surface)
                            .border(1.dp, Line, CircleShape)
                            .clickable {
                                activeFilterSheet = FilterType.GENRE
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = DiscoverVectorIcons.FilterSliders,
                            contentDescription = "Filter",
                            tint = SilverBright,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (selectedProvider == "sources") {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (availableSources.isEmpty()) {
                            Column(Modifier.padding(horizontal = 18.dp)) {
                                Text("No catalogue sources are enabled.", color = Muted, fontSize = 11.sp)
                                Text(
                                    "Manage extensions →",
                                    Modifier.padding(top = 6.dp).clip(CircleShape).background(Surface).clickable(onClick = onOpenExtensions).padding(horizontal = 13.dp, vertical = 7.dp),
                                    color = SilverBright,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp).horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                availableSources.forEach { source ->
                                    val active = selectedSourceId == source.id
                                    Text(
                                        source.name,
                                        Modifier.clip(CircleShape).background(if (active) SurfaceRaised else Surface).border(1.dp, if (active) Silver else Line, CircleShape).clickable { selectedSourceId = source.id }.padding(horizontal = 13.dp, vertical = 7.dp),
                                        color = if (active) White else Muted,
                                        fontSize = 10.5.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(com.crimson.touch.core.network.extension.CatalogueListing.POPULAR, com.crimson.touch.core.network.extension.CatalogueListing.LATEST).forEach { listing ->
                                    val active = sourceListing == listing
                                    Text(
                                        if (listing == com.crimson.touch.core.network.extension.CatalogueListing.POPULAR) "Popular" else "Latest",
                                        Modifier.clip(CircleShape).background(if (active) White else Surface).clickable { sourceListing = listing }.padding(horizontal = 15.dp, vertical = 7.dp),
                                        color = if (active) Ink else SilverBright,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Search Input Area
            item {
                Box(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Surface)
                        .border(1.25.dp, silverShimmer, RoundedCornerShape(22.dp))
                        .padding(1.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search anime, manga...", color = Muted, fontSize = 13.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = DiscoverVectorIcons.SearchLens,
                                contentDescription = "Search",
                                tint = SilverBright,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                Icon(
                                    imageVector = DiscoverVectorIcons.CloseIcon,
                                    contentDescription = "Clear",
                                    tint = Muted,
                                    modifier = Modifier.size(18.dp).clickable { onSearchQueryChange("") }
                                )
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(21.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = Color.Transparent,
                            focusedBorderColor = Color.Transparent,
                            unfocusedContainerColor = Surface,
                            focusedContainerColor = SurfaceRaised,
                            focusedTextColor = White,
                            unfocusedTextColor = White
                        )
                    )
                }
            }

            // 3. Type Filter Pills (All / Anime / Manga)
            item {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 18.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val tabs = listOf("All" to null, "Anime" to MediaType.ANIME, "Manga" to MediaType.MANGA)
                    tabs.forEach { (label, type) ->
                        val active = selectedMediaType == type
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) White else Surface)
                                .border(1.dp, if (active) White else Line, CircleShape)
                                .clickable { selectedMediaType = type }
                                .padding(horizontal = 22.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) Ink else White,
                                fontSize = 12.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // 4. Filter Grid
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterCard(
                            title = "Genre",
                            value = selectedGenre ?: "Any",
                            modifier = Modifier.weight(1f),
                            onClick = { activeFilterSheet = FilterType.GENRE }
                        )
                        FilterCard(
                            title = "Tags",
                            value = selectedTag ?: "Any",
                            modifier = Modifier.weight(1f),
                            onClick = { activeFilterSheet = FilterType.TAGS }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterCard(
                            title = "Year",
                            value = selectedYear?.toString() ?: "Any",
                            modifier = Modifier.weight(1f),
                            onClick = { activeFilterSheet = FilterType.YEAR }
                        )
                        FilterCard(
                            title = "Season",
                            value = selectedSeason?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "Any",
                            modifier = Modifier.weight(1f),
                            onClick = { activeFilterSheet = FilterType.SEASON }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterCard(
                            title = "Format",
                            value = selectedFormat?.replace("_", " ") ?: "Any",
                            modifier = Modifier.weight(1f),
                            onClick = { activeFilterSheet = FilterType.FORMAT }
                        )
                        FilterCard(
                            title = "Status",
                            value = selectedStatus?.lowercase()?.replace("_", " ")?.replaceFirstChar { it.uppercase() } ?: "Any",
                            modifier = Modifier.weight(1f),
                            onClick = { activeFilterSheet = FilterType.STATUS }
                        )
                    }
                    FilterCard(
                            title = "Sort",
                            value = when (selectedSort) {
                                "TRENDING_DESC" -> "Trending"
                                "POPULARITY_DESC" -> "Popularity"
                                "SCORE_DESC" -> "Score"
                                "FAVOURITES_DESC" -> "Favorites"
                                "START_DATE_DESC" -> "Newest"
                                else -> "Trending"
                            },
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { activeFilterSheet = FilterType.SORT }
                        )
                }
            }

            // 5. Section Heading with Red Accent Line
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Red Vertical Accent Line
                    Box(
                        modifier = Modifier
                            .width(3.5.dp)
                            .height(18.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0xFFE50914))
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (searchQuery.isNotBlank() || selectedGenre != null || selectedTag != null || selectedYear != null || selectedSeason != null || selectedFormat != null || selectedStatus != null || selectedSort != "TRENDING_DESC") "Search Results" else "Trending now",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = White,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "VIEW ALL  ›",
                        modifier = Modifier.clip(CircleShape).background(Surface).border(1.dp, silverShimmer, CircleShape)
                            .clickable {
                                onViewAll(
                                    CategoryViewRequest(
                                        title = if (searchQuery.isNotBlank() || selectedGenre != null || selectedTag != null || selectedYear != null || selectedSeason != null || selectedFormat != null || selectedStatus != null || selectedSort != "TRENDING_DESC") "Search Results" else "Trending now",
                                        type = selectedMediaType,
                                        initialSort = selectedSort,
                                        initialStatus = selectedStatus,
                                        initialQuery = searchQuery,
                                        initialGenres = setOfNotNull(selectedGenre),
                                        initialTags = listOfNotNull(selectedTag),
                                        initialYear = selectedYear,
                                        initialSeason = selectedSeason,
                                        initialFormat = selectedFormat,
                                        availableTags = tagOptions.filter { includeAdultContent != false || !it.isAdult }.map { it.name }.take(100)
                                    )
                                )
                            }
                            .padding(horizontal = 11.dp, vertical = 7.dp),
                        color = SilverBright,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 7. Results Grid (2-column layout)
            if (isLoading) {
                item {
                    Text(
                        text = if (selectedProvider == "sources") "Searching installed sources…" else "Searching ${if (selectedProvider == "all") "providers" else selectedProvider}…",
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                        color = Muted,
                        fontSize = 12.sp
                    )
                }
            } else if (results.isEmpty()) {
                item {
                    Text(
                        text = errorMessage ?: "No matching anime or manga found.",
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                        color = Muted,
                        fontSize = 12.sp
                    )
                }
            } else {
                val chunked = results.chunked(2)
                items(chunked) { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { card ->
                            DiscoverTile(
                                card = card,
                                modifier = Modifier.weight(1f),
                                onClick = { onSelect(card) },
                                onLongClick = { onOpenListEditor(card) },
                                onAdd = null
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        }

        // Filter Options Modal Bottom Sheet
        if (activeFilterSheet != null) {
            ModalBottomSheet(
                onDismissRequest = { activeFilterSheet = null },
                sheetState = sheetState,
                containerColor = SurfaceRaised,
                scrimColor = Color.Black.copy(alpha = 0.75f)
            ) {
                FilterOptionsContent(
                    filterType = activeFilterSheet!!,
                    selectedGenre = selectedGenre,
                    selectedTag = selectedTag,
                    selectedYear = selectedYear,
                    selectedSeason = selectedSeason,
                    selectedFormat = selectedFormat,
                    selectedStatus = selectedStatus,
                    selectedSort = selectedSort,
                    genreOptions = genreOptions,
                    tagOptions = tagOptions.filter { includeAdultContent != false || !it.isAdult },
                    tagOptionsLoaded = tagOptionsLoaded,
                    selectedMediaType = selectedMediaType,
                    onSelectOption = { filterType, value ->
                        when (filterType) {
                            FilterType.GENRE -> selectedGenre = value as? String
                            FilterType.TAGS -> selectedTag = value as? String
                            FilterType.YEAR -> selectedYear = value as? Int
                            FilterType.SEASON -> selectedSeason = value as? String
                            FilterType.FORMAT -> selectedFormat = value as? String
                            FilterType.STATUS -> selectedStatus = value as? String
                            FilterType.SORT -> selectedSort = (value as? String) ?: "TRENDING_DESC"
                        }
                        activeFilterSheet = null
                    }
                )
            }
        }
    }
}

@Composable
private fun FilterCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Surface)
            .border(1.dp, Line, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = White
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = value,
                fontSize = 11.5.sp,
                color = Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = DiscoverVectorIcons.UpDownSelector,
                contentDescription = null,
                tint = Muted,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun DiscoverTile(
    card: TitleCard,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onAdd: (() -> Unit)? = null
) {
    Column(
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(12.dp))
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        ) {
            if (card.coverUrl.isNullOrBlank()) {
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(card.colors)))
            } else {
                AsyncImage(
                    model = card.coverUrl,
                    contentDescription = card.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(45.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                        )
                    )
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = card.title,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        if (card.info.isNotBlank()) {
            Text(
                text = card.info,
                color = Muted,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (onAdd != null) {
            Text(
                "＋ Add to library",
                Modifier.padding(top = 6.dp).clip(CircleShape).background(SurfaceRaised).clickable(onClick = onAdd).padding(horizontal = 10.dp, vertical = 6.dp),
                color = SilverBright,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun FilterOptionsContent(
    filterType: FilterType,
    selectedGenre: String?,
    selectedTag: String?,
    selectedYear: Int?,
    selectedSeason: String?,
    selectedFormat: String?,
    selectedStatus: String?,
    selectedSort: String,
    genreOptions: List<String>,
    tagOptions: List<AniListTagOption>,
    tagOptionsLoaded: Boolean,
    selectedMediaType: MediaType?,
    onSelectOption: (FilterType, Any?) -> Unit
) {
    var optionQuery by remember(filterType) { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(
            text = "Select ${filterType.title}",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = White,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (filterType == FilterType.GENRE || filterType == FilterType.TAGS || filterType == FilterType.YEAR) {
            OutlinedTextField(
                value = optionQuery,
                onValueChange = { optionQuery = it },
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                placeholder = { Text("Find ${filterType.title.lowercase()}…", color = Muted, fontSize = 12.sp) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = Line,
                    focusedBorderColor = SilverBright,
                    unfocusedContainerColor = Surface,
                    focusedContainerColor = Surface,
                    focusedTextColor = White,
                    unfocusedTextColor = White
                )
            )
        }

        val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        val formats = when (selectedMediaType) {
            MediaType.ANIME -> listOf("TV Series" to "TV", "TV Short" to "TV_SHORT", "Movie" to "MOVIE", "Special" to "SPECIAL", "OVA" to "OVA", "ONA" to "ONA", "Music" to "MUSIC")
            MediaType.MANGA -> listOf("Manga" to "MANGA", "Novel" to "NOVEL", "One Shot" to "ONE_SHOT")
            else -> listOf("TV Series" to "TV", "TV Short" to "TV_SHORT", "Movie" to "MOVIE", "Special" to "SPECIAL", "OVA" to "OVA", "ONA" to "ONA", "Music" to "MUSIC", "Manga" to "MANGA", "Novel" to "NOVEL", "One Shot" to "ONE_SHOT")
        }
        val options: List<Pair<String, Any?>> = when (filterType) {
            FilterType.GENRE -> listOf("Any" to null) + genreOptions.map { it to it }
            FilterType.TAGS -> listOf("Any" to null) + tagOptions.map { it.name to it.name }
            FilterType.YEAR -> listOf("Any" to null) + (currentYear downTo 1940).map { it.toString() to it }

            FilterType.SEASON -> if (selectedMediaType == MediaType.MANGA) listOf("Any" to null) else listOf(
                "Any" to null, "Winter" to "WINTER", "Spring" to "SPRING", "Summer" to "SUMMER", "Fall" to "FALL"
            )

            FilterType.FORMAT -> listOf("Any" to null) + formats

            FilterType.STATUS -> listOf(
                "Any" to null,
                "Releasing" to "RELEASING",
                "Finished" to "FINISHED",
                "Not Yet Released" to "NOT_YET_RELEASED",
                "Hiatus" to "HIATUS",
                "Cancelled" to "CANCELLED"
            )

            FilterType.SORT -> listOf(
                "Trending" to "TRENDING_DESC",
                "Popularity" to "POPULARITY_DESC",
                "Average Score" to "SCORE_DESC",
                "Favorites" to "FAVOURITES_DESC",
                "Newest" to "START_DATE_DESC"
            )
        }

        if (filterType == FilterType.TAGS && !tagOptionsLoaded) {
            Text("Loading AniList tags…", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
        } else if (filterType == FilterType.TAGS && tagOptions.isEmpty()) {
            Text("AniList tags could not be loaded. Pull to refresh and try again.", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
        }

        val visibleOptions = options.filter { (label, value) ->
            value == null || optionQuery.isBlank() || label.contains(optionQuery, ignoreCase = true) ||
                (filterType == FilterType.TAGS && tagOptions.firstOrNull { it.name == label }?.category?.contains(optionQuery, ignoreCase = true) == true)
        }

        val filterListState = rememberLazyListState()
        LazyColumn(
            state = filterListState,
            modifier = Modifier.height(if (filterType == FilterType.TAGS) 380.dp else 300.dp).appearanceScrollbar(filterListState),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(visibleOptions) { (label, value) ->
                val isSelected = when (filterType) {
                    FilterType.GENRE -> selectedGenre == value
                    FilterType.TAGS -> selectedTag == value
                    FilterType.YEAR -> selectedYear == value
                    FilterType.SEASON -> selectedSeason == value
                    FilterType.FORMAT -> selectedFormat == value
                    FilterType.STATUS -> selectedStatus == value
                    FilterType.SORT -> selectedSort == value
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) Surface else Color.Transparent)
                        .border(1.dp, if (isSelected) Silver else Line, RoundedCornerShape(10.dp))
                        .clickable { onSelectOption(filterType, value) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) White else Muted,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(SilverBright)
                        )
                    }
                }
            }
        }
    }
}
