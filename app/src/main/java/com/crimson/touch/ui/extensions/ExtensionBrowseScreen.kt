package com.crimson.touch.ui.extensions

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import com.crimson.touch.core.model.ExtensionType
import com.crimson.touch.core.model.Media
import com.crimson.touch.core.network.ProviderError
import com.crimson.touch.core.network.ProviderResult
import com.crimson.touch.core.network.extension.CatalogueListing
import com.crimson.touch.core.network.extension.ExtensionCapability
import com.crimson.touch.core.network.extension.MediaExtension
import com.crimson.touch.ui.components.SilverPullToRefreshBox
import com.crimson.touch.ui.settings.appearanceScrollbar
import kotlinx.coroutines.CancellationException

private val BrowseBlack = Color(0xFF050507)
private val BrowseSurface = Color(0xFF111116)
private val BrowseSurfaceRaised = Color(0xFF191A20)
private val BrowseLine = Color(0xFF292A31)
private val BrowseWhite = Color(0xFFF4F3F7)
private val BrowseMuted = Color(0xFF9B9BA6)
private val BrowseSilver = Color(0xFFD2D2DB)
private val BrowseAccent = Color(0xFFE8E8F0)

private enum class BrowseTab(val label: String) { FOR_YOU("For You"), POPULAR("Popular"), LATEST("Latest") }
private enum class BrowseSort(val label: String) { SOURCE("Source order"), TITLE("Title"), RATING("Rating") }

/**
 * Standalone, source-backed catalogue UI. Navigation into this screen is intentionally
 * left to the caller so it can be connected to the extension flow separately.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtensionBrowseScreen(
    extension: MediaExtension,
    onBack: () -> Unit,
    onOpenMedia: (Media) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val source = extension.manifest
    val canLoadPopular = ExtensionCapability.POPULAR_CATALOGUE in extension.capabilities
    val canLoadLatest = ExtensionCapability.LATEST_CATALOGUE in extension.capabilities
    val canBrowse = canLoadPopular || canLoadLatest
    val isManga = source.type == ExtensionType.MANGA || source.type == ExtensionType.NOVEL
    val canSearch = (ExtensionCapability.SEARCH_ANIME in extension.capabilities && !isManga) ||
        (ExtensionCapability.SEARCH_MANGA in extension.capabilities && isManga)
    val preferences = remember(context, source.id) {
        context.getSharedPreferences("extension_browse", android.content.Context.MODE_PRIVATE)
    }
    val bookmarkKey = remember(source.id) { "bookmarks_${source.id}" }
    var bookmarkedIds by remember(source.id) {
        mutableStateOf(preferences.getStringSet(bookmarkKey, emptySet()).orEmpty().toSet())
    }
    var selectedTab by rememberSaveable(source.id) {
        mutableStateOf(if (!canLoadPopular && canLoadLatest) BrowseTab.LATEST else BrowseTab.FOR_YOU)
    }
    val availableTabs = remember(canLoadPopular, canLoadLatest) {
        buildList {
            if (canLoadPopular) { add(BrowseTab.FOR_YOU); add(BrowseTab.POPULAR) }
            if (canLoadLatest) add(BrowseTab.LATEST)
        }
    }
    var selectedGenre by rememberSaveable(source.id) { mutableStateOf<String?>(null) }
    var selectedSort by rememberSaveable(source.id) { mutableStateOf(BrowseSort.SOURCE) }
    var showFilterDialog by rememberSaveable(source.id) { mutableStateOf(false) }
    var showSortMenu by rememberSaveable(source.id) { mutableStateOf(false) }
    var showOverflowMenu by rememberSaveable(source.id) { mutableStateOf(false) }
    var showSourceInfo by rememberSaveable(source.id) { mutableStateOf(false) }
    var searchText by rememberSaveable(source.id) { mutableStateOf("") }
    val activeQuery = searchText.trim().takeIf { canSearch && it.isNotEmpty() }
    val keyboard = LocalSoftwareKeyboardController.current
    var page by remember(source.id) { mutableStateOf(1) }
    var items by remember(source.id) { mutableStateOf<List<Media>>(emptyList()) }
    var loading by remember(source.id) { mutableStateOf(true) }
    var loadingMore by remember(source.id) { mutableStateOf(false) }
    var pullRefreshing by remember(source.id) { mutableStateOf(false) }
    var error by remember(source.id) { mutableStateOf<String?>(null) }
    var reloadKey by remember(source.id) { mutableStateOf(0) }
    val listState = rememberLazyListState()
    var sourceImageHeaders by remember(source.id) { mutableStateOf(NetworkHeaders.Builder().build()) }
    LaunchedEffect(source.id) {
        listState.scrollToItem(0)
        sourceImageHeaders = runCatching { extension.getPageHeaders("") }
            .getOrDefault(emptyMap())
            .let { headers -> NetworkHeaders.Builder().apply { headers.forEach { (key, value) -> add(key, value) } }.build() }
    }
    LaunchedEffect(loading, pullRefreshing) {
        if (pullRefreshing && !loading) {
            kotlinx.coroutines.delay(450)
            if (!loading) pullRefreshing = false
        }
    }
    LaunchedEffect(availableTabs) {
        if (selectedTab !in availableTabs) selectedTab = availableTabs.firstOrNull() ?: BrowseTab.FOR_YOU
    }

    BackHandler(enabled = showFilterDialog || showSourceInfo) {
        when {
            showFilterDialog -> showFilterDialog = false
            showSourceInfo -> showSourceInfo = false
        }
    }

    LaunchedEffect(extension, selectedTab, activeQuery, reloadKey) {
        if (activeQuery != null) kotlinx.coroutines.delay(300)
        page = 1
        loading = true
        loadingMore = false
        error = null
        val result = try {
            if (activeQuery == null) {
                if (!canBrowse) {
                    ProviderResult.Failure(ProviderError.InvalidRequest(source.id, "This extension does not provide catalogue browsing."))
                } else {
                    val listing = if (selectedTab == BrowseTab.LATEST && canLoadLatest) CatalogueListing.LATEST else CatalogueListing.POPULAR
                    extension.browseCatalogue(listing, 1)
                }
            } else if (isManga) {
                extension.searchManga(activeQuery)
            } else {
                extension.searchAnime(activeQuery)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (exception: Exception) {
            error = exception.message ?: "Could not load this source."
            items = emptyList()
            loading = false
            return@LaunchedEffect
        }
        when (result) {
            is ProviderResult.Success -> { items = result.value; error = null }
            is ProviderResult.Failure -> { items = emptyList(); error = result.error.toBrowseMessage() }
        }
        loading = false
        listState.scrollToItem(0)
    }

    val genres = remember(items) {
        items.flatMap { it.genres }
            .map(String::trim)
            .filter(String::isNotBlank)
            .distinctBy(String::lowercase)
            .sortedBy(String::lowercase)
    }
    val visibleItems = remember(items, selectedGenre, selectedSort, activeQuery) {
        val genreFilter = selectedGenre?.trim()
        val filtered = items.filter { media ->
            genreFilter == null || media.genres.any { it.trim().equals(genreFilter, ignoreCase = true) }
        }
        when (selectedSort) {
            BrowseSort.SOURCE -> if (selectedTab == BrowseTab.FOR_YOU) {
                filtered.sortedByDescending { it.meanScore ?: it.averageScore ?: 0 }
            } else filtered
            BrowseSort.TITLE -> filtered.sortedBy { it.title.displayTitle.lowercase() }
            BrowseSort.RATING -> filtered.sortedByDescending { it.meanScore ?: it.averageScore ?: 0 }
        }
    }
    val heroItems = remember(items) {
        items.filter { !it.bannerImage.isNullOrBlank() || !it.coverImage.extraLarge.isNullOrBlank() || !it.coverImage.large.isNullOrBlank() }
            .take(5).ifEmpty { items.take(5) }
    }

    Column(
        modifier = modifier.fillMaxSize().background(BrowseBlack).windowInsetsPadding(WindowInsets.statusBars)
    ) {
        ExtensionBrowseToolbar(
            name = source.name,
            language = source.lang,
            iconUrl = source.iconUrl,
            onBack = onBack,
            overflowExpanded = showOverflowMenu,
            onToggleOverflow = { showOverflowMenu = !showOverflowMenu },
            onRefresh = { pullRefreshing = true; reloadKey++; showOverflowMenu = false },
            onAbout = { showSourceInfo = true; showOverflowMenu = false }
        )

        SilverPullToRefreshBox(
            isRefreshing = pullRefreshing,
            completionRequested = pullRefreshing,
            onRefresh = { pullRefreshing = true; reloadKey++ },
            modifier = Modifier.fillMaxSize()
        ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().appearanceScrollbar(listState),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "source_search") {
                OutlinedTextField(
                    value = searchText,
                    onValueChange = { value -> searchText = value; selectedGenre = null },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                    enabled = canSearch,
                    placeholder = { Text(if (canSearch) "Search ${source.name}…" else "This source does not support search", color = BrowseMuted, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Search, "Search", tint = BrowseSilver, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (searchText.isNotEmpty()) {
                            IconButton(onClick = { searchText = "" }) {
                                Icon(Icons.Rounded.Close, "Clear search", tint = BrowseMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = BrowseLine,
                        focusedBorderColor = BrowseSilver,
                        disabledBorderColor = BrowseLine,
                        unfocusedContainerColor = BrowseSurface,
                        focusedContainerColor = BrowseSurfaceRaised,
                        disabledContainerColor = BrowseSurface,
                        focusedTextColor = BrowseWhite,
                        unfocusedTextColor = BrowseWhite,
                        disabledTextColor = BrowseMuted,
                        cursorColor = BrowseSilver
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() })
                )
            }

            if (activeQuery == null && heroItems.isNotEmpty()) {
                item(key = "source_hero") {
                    ExtensionFeaturedCarousel(
                        sourceName = source.name,
                        items = heroItems,
                        isManga = isManga,
                        imageHeaders = sourceImageHeaders,
                        onOpen = onOpenMedia,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            if (activeQuery == null && genres.isNotEmpty()) {
                item(key = "genre_chips") {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        genres.take(8).forEach { genre ->
                            BrowsePill(
                                text = genre,
                                selected = selectedGenre == genre,
                                onClick = { selectedGenre = if (selectedGenre == genre) null else genre }
                            )
                        }
                    }
                }
            }

            item(key = "discover_header") {
                Column(modifier = Modifier.padding(horizontal = 18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(3.dp).height(22.dp).clip(CircleShape).background(BrowseAccent))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = if (activeQuery == null) "DISCOVER" else "SEARCH RESULTS",
                            color = BrowseWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (loading) "LOADING" else "${visibleItems.size} TITLES",
                            color = BrowseMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp
                        )
                        Box {
                            IconButton(onClick = { showSortMenu = true }) {
                                Icon(Icons.AutoMirrored.Rounded.Sort, "Sort results", tint = BrowseSilver)
                            }
                            DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }, containerColor = BrowseSurfaceRaised) {
                                BrowseSort.entries.forEach { sort ->
                                    DropdownMenuItem(
                                        text = { Text(sort.label, color = BrowseWhite) },
                                        leadingIcon = { if (selectedSort == sort) Icon(Icons.Rounded.Check, null, tint = BrowseSilver) },
                                        onClick = { selectedSort = sort; showSortMenu = false }
                                    )
                                }
                            }
                        }
                    }
                    if (activeQuery == null) {
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.weight(1f).clip(CircleShape).background(BrowseBlack).border(1.dp, BrowseLine, CircleShape),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                availableTabs.forEach { tab ->
                                    val selected = selectedTab == tab
                                    Row(
                                        modifier = Modifier.weight(1f).clip(CircleShape)
                                            .background(if (selected) Brush.horizontalGradient(listOf(Color(0xFF47474E), Color(0xFF1B1B20))) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)))
                                            .clickable {
                                                selectedTab = tab
                                            }
                                            .padding(vertical = 11.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = when (tab) {
                                                BrowseTab.FOR_YOU -> Icons.Rounded.Flare
                                                BrowseTab.POPULAR -> Icons.Rounded.LocalFireDepartment
                                                BrowseTab.LATEST -> Icons.Rounded.Star
                                            },
                                            contentDescription = null,
                                            tint = if (selected) BrowseWhite else BrowseMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(tab.label, color = if (selected) BrowseWhite else BrowseMuted, fontSize = 11.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
                                    }
                                }
                            }
                            Box {
                                IconButton(
                                    onClick = { showFilterDialog = true },
                                    modifier = Modifier.size(44.dp).clip(CircleShape).border(1.dp, BrowseLine, CircleShape)
                                ) {
                                    Icon(Icons.Rounded.FilterAlt, "Filter by genre", tint = if (selectedGenre != null) BrowseWhite else BrowseSilver, modifier = Modifier.size(20.dp))
                                }
                                if (selectedGenre != null) {
                                    Box(Modifier.align(Alignment.TopEnd).size(17.dp).clip(CircleShape).background(BrowseSilver), contentAlignment = Alignment.Center) {
                                        Text("1", color = BrowseBlack, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    } else {
                        Spacer(Modifier.height(8.dp))
                        Text("Results from ${source.name}", color = BrowseMuted, fontSize = 12.sp)
                    }
                }
            }

            when {
                loading -> item(key = "loading") { BrowseLoadingState(source.name) }
                error != null -> item(key = "error") {
                    BrowseMessageCard(
                        title = "Couldn’t load this source",
                        message = error.orEmpty(),
                        actionLabel = "Try again",
                        onAction = { reloadKey++ }
                    )
                }
                visibleItems.isEmpty() -> item(key = "empty") {
                    BrowseMessageCard(
                        title = if (activeQuery == null) "No titles to show" else "No matches found",
                        message = if (selectedGenre != null) "Try a different genre or clear the filter." else "This source returned no titles. You can refresh or try a different search.",
                        actionLabel = if (selectedGenre != null) "Clear filter" else "Refresh",
                        onAction = { if (selectedGenre != null) selectedGenre = null else reloadKey++ }
                    )
                }
                else -> {
                    items(visibleItems.chunked(2), key = { row -> row.joinToString("_") { it.id } }) { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            row.forEach { media ->
                                ExtensionTitleCard(
                                    media = media,
                                    isManga = isManga,
                                    imageHeaders = sourceImageHeaders,
                                    bookmarked = media.id in bookmarkedIds,
                                    onBookmark = {
                                        val next = bookmarkedIds.toMutableSet().apply {
                                            if (!add(media.id)) remove(media.id)
                                        }
                                        bookmarkedIds = next
                                        preferences.edit().putStringSet(bookmarkKey, next).apply()
                                    },
                                    onClick = { onOpenMedia(media) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    if (activeQuery == null && canBrowse) {
                        item(key = "load_more") {
                            TextButton(
                                onClick = {
                                    if (loadingMore) return@TextButton
                                    loadingMore = true
                                    page++
                                },
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)
                            ) {
                                Text(if (loadingMore) "Loading…" else "Load more titles", color = BrowseSilver, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
        }
        }

    LaunchedEffect(page, selectedTab, activeQuery) {
        if (page <= 1 || activeQuery != null) return@LaunchedEffect
        loadingMore = true
        val listing = if (selectedTab == BrowseTab.LATEST && canLoadLatest) CatalogueListing.LATEST else CatalogueListing.POPULAR
        try {
            when (val result = extension.browseCatalogue(listing, page)) {
                is ProviderResult.Success -> {
                    val existing = items.mapTo(mutableSetOf()) { it.id }
                    items = items + result.value.filter { it.id !in existing }
                    error = null
                }
                is ProviderResult.Failure -> error = result.error.toBrowseMessage()
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (exception: Exception) {
            error = exception.message ?: "Could not load more titles."
        } finally {
            loadingMore = false
        }
    }

    if (showFilterDialog) {
        GenreFilterDialog(
            genres = genres,
            selectedGenre = selectedGenre,
            onSelect = { selectedGenre = it },
            onDismiss = { showFilterDialog = false },
            onClear = { selectedGenre = null; showFilterDialog = false }
        )
    }
    if (showSourceInfo) {
        AlertDialog(
            onDismissRequest = { showSourceInfo = false },
            containerColor = BrowseSurface,
            title = { Text(source.name, color = BrowseWhite, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(source.description.ifBlank { "Browse titles from this installed extension." }, color = BrowseSilver, fontSize = 13.sp)
                    Text("${source.lang.uppercase()}  •  ${source.type.name.lowercase().replaceFirstChar(Char::uppercase)}", color = BrowseMuted, fontSize = 11.sp)
                    if (source.repoUrl.isNotBlank()) Text("Repository: ${source.repoUrl}", color = BrowseMuted, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            },
            confirmButton = { TextButton(onClick = { showSourceInfo = false }) { Text("Done", color = BrowseWhite) } }
        )
    }
}

@Composable
private fun ExtensionBrowseToolbar(
    name: String,
    language: String,
    iconUrl: String?,
    onBack: () -> Unit,
    overflowExpanded: Boolean,
    onToggleOverflow: () -> Unit,
    onRefresh: () -> Unit,
    onAbout: () -> Unit
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth().height(64.dp).background(BrowseBlack).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = BrowseWhite) }
        Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFF24252D), Color(0xFF0D0E12)))).border(1.dp, BrowseLine, CircleShape), contentAlignment = Alignment.Center) {
            if (!iconUrl.isNullOrBlank()) {
                AsyncImage(model = ImageRequest.Builder(context).data(iconUrl).build(), contentDescription = "$name extension icon", contentScale = ContentScale.Fit, modifier = Modifier.size(28.dp).clip(CircleShape))
            } else Text(name.firstOrNull()?.uppercase() ?: "S", color = BrowseWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(name, color = BrowseWhite, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFFB9C8C0)))
                Spacer(Modifier.width(7.dp))
                Text("${language.uppercase()}  •  INSTALLED SOURCE", color = BrowseMuted, fontSize = 9.sp, letterSpacing = 1.2.sp, maxLines = 1)
            }
        }
        Box {
            IconButton(onClick = onToggleOverflow, modifier = Modifier.size(40.dp)) { Icon(Icons.Rounded.MoreVert, "More source options", tint = BrowseWhite) }
            DropdownMenu(expanded = overflowExpanded, onDismissRequest = onToggleOverflow, containerColor = BrowseSurfaceRaised) {
                DropdownMenuItem(text = { Text("Refresh catalogue", color = BrowseWhite) }, onClick = onRefresh)
                DropdownMenuItem(text = { Text("About this source", color = BrowseWhite) }, onClick = onAbout)
            }
        }
    }
}

@Composable
private fun ExtensionFeaturedCarousel(
    sourceName: String,
    items: List<Media>,
    isManga: Boolean,
    imageHeaders: NetworkHeaders,
    onOpen: (Media) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { items.size })
    Column(modifier = modifier) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth().height(306.dp),
            contentPadding = PaddingValues(horizontal = 18.dp),
            pageSpacing = 10.dp,
            key = { items.getOrNull(it)?.id ?: it }
        ) { index ->
            val media = items[index]
            val image = media.bannerImage ?: media.coverImage.extraLarge ?: media.coverImage.large ?: media.coverImage.medium
            Box(
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp))
                    .clickable { onOpen(media) }
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current).data(image).httpHeaders(imageHeaders).build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    colorFilter = ColorFilter.tint(Color.Black.copy(alpha = 0.42f), BlendMode.Multiply)
                )
                Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Flare, null, tint = BrowseWhite, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("TONIGHT’S PICK", color = BrowseWhite, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.8.sp)
                        Spacer(Modifier.width(12.dp))
                        Box(Modifier.weight(1f).height(1.dp).background(BrowseWhite.copy(alpha = 0.25f)))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(media.title.displayTitle, color = BrowseWhite, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(7.dp))
                    Text(
                        buildList {
                            addAll(media.genres.take(2).map(String::uppercase))
                            (media.meanScore ?: media.averageScore)?.takeIf { it > 0 }?.let { add("★ ${"%.1f".format(it / 20f)}") }
                        }.joinToString("  •  ").ifBlank { sourceName.uppercase() },
                        color = BrowseSilver,
                        fontSize = 10.sp,
                        letterSpacing = 1.1.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(13.dp))
                    OutlinedButton(
                        onClick = { onOpen(media) },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, BrowseWhite.copy(alpha = 0.65f)),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
                    ) { Text("Explore title   ›", color = BrowseWhite, fontSize = 12.sp) }
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            repeat(items.size.coerceAtMost(5)) { index ->
                val active = pagerState.currentPage == index
                Box(
                    Modifier.padding(horizontal = 4.dp).size(if (active) 8.dp else 7.dp).clip(CircleShape)
                        .background(if (active) BrowseWhite else Color(0xFF55565E))
                )
            }
        }
    }
}

@Composable
private fun BrowsePill(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.clip(CircleShape)
            .background(if (selected) Brush.horizontalGradient(listOf(Color(0xFF414249), Color(0xFF1C1D23))) else Brush.horizontalGradient(listOf(BrowseBlack, BrowseBlack)))
            .border(1.dp, if (selected) Color(0xFF777983) else BrowseLine, CircleShape)
            .clickable(onClick = onClick).padding(horizontal = 15.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, color = if (selected) BrowseWhite else BrowseSilver, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ExtensionTitleCard(
    media: Media,
    isManga: Boolean,
    imageHeaders: NetworkHeaders,
    bookmarked: Boolean,
    onBookmark: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cover = media.coverImage.extraLarge ?: media.coverImage.large ?: media.coverImage.medium
    Column(
        modifier = modifier.clip(RoundedCornerShape(18.dp)).background(BrowseSurface).border(1.dp, BrowseLine, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Box(Modifier.fillMaxWidth().height(190.dp).background(BrowseSurfaceRaised)) {
            if (!cover.isNullOrBlank()) {
                AsyncImage(model = ImageRequest.Builder(LocalContext.current).data(cover).httpHeaders(imageHeaders).build(), contentDescription = media.title.displayTitle, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF292A32), Color(0xFF101116)))), contentAlignment = Alignment.Center) {
                    Text(media.title.displayTitle.take(1).uppercase(), color = BrowseSilver, fontSize = 38.sp, fontWeight = FontWeight.Bold)
                }
            }
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(92.dp).drawWithContent {
                    drawContent()
                    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.9f))))
                }
            )
            IconButton(onClick = onBookmark, modifier = Modifier.align(Alignment.TopEnd).padding(5.dp).size(34.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.52f))) {
                Icon(if (bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, if (bookmarked) "Remove bookmark" else "Bookmark title", tint = BrowseWhite, modifier = Modifier.size(19.dp))
            }
            val score = media.meanScore ?: media.averageScore
            if (score != null && score > 0) {
                Row(
                    modifier = Modifier.align(Alignment.TopStart).padding(9.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.58f)).padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Star, null, tint = BrowseWhite, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("%.1f".format(score / 20f), color = BrowseWhite, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Column(Modifier.padding(horizontal = 11.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(media.title.displayTitle, color = BrowseWhite, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 18.sp)
            val chapterText = if (isManga) media.chapters?.let { "$it chapters" } else media.episodes?.let { "$it episodes" }
            Text(chapterText ?: media.status?.name?.lowercase()?.replace('_', ' ')?.replaceFirstChar(Char::uppercase) ?: media.format.orEmpty(), color = BrowseMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun BrowseLoadingState(sourceName: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(46.dp).clip(CircleShape).background(BrowseSurfaceRaised), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Flare, null, tint = BrowseSilver, modifier = Modifier.size(22.dp))
        }
        Text("Finding titles", color = BrowseWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text("Loading the catalogue from $sourceName…", color = BrowseMuted, fontSize = 12.sp)
    }
}

@Composable
private fun BrowseMessageCard(title: String, message: String, actionLabel: String, onAction: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).clip(RoundedCornerShape(20.dp)).background(BrowseSurface)
            .border(1.dp, BrowseLine, RoundedCornerShape(20.dp)).padding(horizontal = 22.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Icon(Icons.Rounded.Flare, null, tint = BrowseSilver, modifier = Modifier.size(24.dp))
        Text(title, color = BrowseWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(message, color = BrowseMuted, fontSize = 12.sp, lineHeight = 17.sp)
        TextButton(onClick = onAction) { Text(actionLabel, color = BrowseWhite, fontWeight = FontWeight.SemiBold) }
    }
}

@Composable
private fun GenreFilterDialog(
    genres: List<String>,
    selectedGenre: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
    onClear: () -> Unit
) {
    var genreQuery by remember { mutableStateOf("") }
    val visibleGenres = remember(genres, genreQuery) {
        genres.filter { it.contains(genreQuery.trim(), ignoreCase = true) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BrowseSurface,
        title = { Text("Refine titles", color = BrowseWhite, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Choose a genre to narrow this catalogue.", color = BrowseMuted, fontSize = 12.sp)
                OutlinedTextField(
                    value = genreQuery,
                    onValueChange = { genreQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search genres…", color = BrowseMuted, fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = BrowseMuted, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = BrowseLine,
                        focusedBorderColor = BrowseSilver,
                        unfocusedContainerColor = BrowseBlack,
                        focusedContainerColor = BrowseSurfaceRaised,
                        focusedTextColor = BrowseWhite,
                        unfocusedTextColor = BrowseWhite,
                        cursorColor = BrowseSilver
                    )
                )
                if (genres.isEmpty()) {
                    Text("This source has not provided genre information for the loaded titles.", color = BrowseMuted, fontSize = 12.sp)
                } else if (visibleGenres.isEmpty()) {
                    Text("No genres match that search.", color = BrowseMuted, fontSize = 12.sp)
                } else {
                    val genreListState = rememberLazyListState()
                    LazyColumn(
                        state = genreListState,
                        modifier = Modifier.height(260.dp).appearanceScrollbar(genreListState),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        items(visibleGenres.chunked(2)) { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                row.forEach { genre ->
                                    BrowsePill(genre, selectedGenre.equals(genre, ignoreCase = true), {
                                        onSelect(if (selectedGenre.equals(genre, ignoreCase = true)) null else genre)
                                    })
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done", color = BrowseWhite) } },
        dismissButton = { TextButton(onClick = onClear) { Text("Clear", color = BrowseMuted) } }
    )
}

private fun ProviderError.toBrowseMessage(): String = when (this) {
    is ProviderError.ApiError -> message?.takeIf(String::isNotBlank) ?: "The source returned an error ($httpStatus)."
    is ProviderError.NetworkFailure -> "Could not connect to this source. Check your connection and try again."
    is ProviderError.Timeout -> "This source took too long to respond. Try again in a moment."
    is ProviderError.MalformedResponse -> "The source returned data the app could not read."
    is ProviderError.InvalidRequest -> detail
}
