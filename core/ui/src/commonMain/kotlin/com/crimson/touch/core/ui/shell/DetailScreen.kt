package com.crimson.touch.core.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.layout.size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImage
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import com.crimson.touch.core.repository.LibraryEntry
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.crimson.touch.core.model.MediaType
import com.crimson.touch.core.model.Episode
import com.crimson.touch.core.model.Media
import com.crimson.touch.core.model.MediaTitle
import com.crimson.touch.core.model.ResolvedMediaSource
import com.crimson.touch.core.model.ProviderMediaReference
import com.crimson.touch.core.network.ProviderResult
import com.crimson.touch.core.network.extension.ExtensionCapability
import com.crimson.touch.core.network.extension.ExtensionRegistry
import com.crimson.touch.core.repository.DetailDataStateHolder
import com.crimson.touch.core.repository.DetailMedia
import com.crimson.touch.core.repository.DetailUiState
import com.crimson.touch.core.repository.DetailSupplementStateHolder
import com.crimson.touch.core.repository.DetailCharacter
import com.crimson.touch.core.repository.DetailRelatedMedia
import com.crimson.touch.core.repository.ProviderMatchDecision
import com.crimson.touch.core.repository.ScoredProviderMedia
import com.crimson.touch.core.repository.decideProviderMatch
import com.crimson.touch.core.repository.providerSearchQueries
import com.crimson.touch.core.repository.ProviderMediaMappingStore
import com.crimson.touch.core.repository.LazyDetailSection
import com.crimson.touch.core.ui.theme.AppThemeTokens
import com.crimson.touch.core.ui.shell.isAniListPlaceholderImage
import io.ktor.client.HttpClient
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.dp

private enum class DetailTab { Overview, Episodes, Characters, Related, Comments }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(holder: DetailDataStateHolder, supplementary: DetailSupplementStateHolder, anilistId: Long, httpClient: HttpClient, extensionRegistry: ExtensionRegistry, providerMappings: ProviderMediaMappingStore, onBack: () -> Unit, onRelatedMediaClick: (Long) -> Unit, onExtensions: () -> Unit, onScrollChanged: (Int) -> Unit = {}, onPlaySources: (String, List<ResolvedMediaSource>) -> Unit = { _, _ -> }) {
    LaunchedEffect(anilistId) { holder.load(anilistId) }
    val state by holder.state.collectAsState()
    var selectedTab by remember(anilistId) { mutableStateOf(DetailTab.Overview) }
    val tabs = DetailTab.entries
    val tokens = AppThemeTokens
    val imageLoader = rememberAppImageLoader(httpClient)
    val scope = rememberCoroutineScope()
    val characters by supplementary.characters.collectAsState()
    val relations by supplementary.relations.collectAsState()
    val recommendations by supplementary.recommendations.collectAsState()

    var isListEditorOpen by remember { mutableStateOf(false) }
    var activeMediaForEditor by remember { mutableStateOf<Media?>(null) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val heroHeight = (maxHeight * tokens.spacing.detailHeroHeightRatio).coerceIn(tokens.spacing.detailHeroMinHeight, tokens.spacing.detailHeroMaxHeight)
        val scrollState = rememberScrollState()
        LaunchedEffect(scrollState) { snapshotFlow { scrollState.value }.collectLatest(onScrollChanged) }
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().verticalScroll(scrollState).padding(bottom = tokens.spacing.large), verticalArrangement = Arrangement.spacedBy(tokens.spacing.medium)) {
                when (val currentState = state) {
                    DetailUiState.Loading -> {
                        HomeHero(
                            title = null, fallbackTitle = null, format = null, episodes = null, year = null, score = null,
                            synopsis = null, bannerUrl = null, coverUrl = null, nextEpisode = null, nextAirTimeEpoch = null,
                            loading = true, imageLoader = imageLoader, heroHeight = heroHeight,
                            tabRow = { DetailTabs(tabs, selectedTab, isManga = false) { selectedTab = it } }
                        )
                        DetailLoadingOverview()
                    }
                    is DetailUiState.Error -> HomeHero(
                        title = null, fallbackTitle = null, format = null, episodes = null, year = null, score = null,
                        synopsis = null, bannerUrl = null, coverUrl = null, nextEpisode = null, nextAirTimeEpoch = null,
                        errorMessage = currentState.message, onRetry = { holder.retry() },
                        imageLoader = imageLoader, heroHeight = heroHeight,
                        tabRow = { DetailTabs(tabs, selectedTab, isManga = false) { selectedTab = it } }
                    )
                    is DetailUiState.Success -> {
                        val media = currentState.media
                        LaunchedEffect(anilistId, media.isManga, selectedTab) {
                            supplementary.selectMedia(anilistId, isAnime = !media.isManga)
                            when (selectedTab) {
                                DetailTab.Characters -> supplementary.loadCharacters()
                                DetailTab.Related -> supplementary.loadRelated()
                                else -> Unit
                            }
                        }
                        HomeHero(
                            title = media.titleEnglish,
                            fallbackTitle = media.titleRomaji?.takeIf(String::isNotBlank) ?: media.titleNative?.takeIf(String::isNotBlank),
                            format = media.format, episodes = media.episodes, year = media.seasonYear, score = media.score,
                            synopsis = media.description, bannerUrl = media.bannerImageUrl, coverUrl = media.coverImageUrl,
                            nextEpisode = media.nextAiring?.episode?.takeUnless { media.isManga },
                            nextAirTimeEpoch = media.nextAiring?.airTimeEpoch?.takeUnless { media.isManga },
                            labelOverride = listOfNotNull(readableMediaFormat(media.format), if (media.isManga) "MANGA" else "ANIME").joinToString(" "),
                            watchActionLabel = if (media.isManga) "Read Now" else "Watch Now",
                            onWatchNow = {
                                activeMediaForEditor = media.toMedia()
                                isListEditorOpen = true
                            },
                            onAddToList = {
                                activeMediaForEditor = media.toMedia()
                                isListEditorOpen = true
                            },
                            imageLoader = imageLoader, heroHeight = heroHeight, bannerBlur = 10.dp,
                            tabRow = { DetailTabs(tabs, selectedTab, media.isManga) { selectedTab = it } }
                        )
                        Column(Modifier.fillMaxWidth().padding(horizontal = tokens.spacing.contentHorizontal)) {
                            when (selectedTab) {
                                DetailTab.Overview -> Overview(media)
                                DetailTab.Episodes -> EpisodesContent(media, extensionRegistry, providerMappings, onExtensions, onPlaySources)
                                DetailTab.Characters -> CharactersContent(characters, media.isManga, imageLoader, supplementary::retryCharacters)
                                DetailTab.Related -> RelatedContent(relations, recommendations, imageLoader, supplementary::retryRelations, supplementary::retryRecommendations, onRelatedMediaClick)
                                DetailTab.Comments -> EmptyDetailState("Coming soon")
                            }
                        }
                    }
                }
            }
            Text("←  Back", color = tokens.colors.heroText, fontSize = tokens.typography.navSize,
                modifier = Modifier.align(Alignment.TopStart).padding(start = tokens.spacing.contentHorizontal, top = tokens.spacing.topBarHeight + tokens.spacing.small)
                    .clip(tokens.shapes.small).clickable(onClick = onBack).padding(tokens.spacing.small))

            if (isListEditorOpen && activeMediaForEditor != null) {
                val targetMedia = activeMediaForEditor!!
                val editorSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { isListEditorOpen = false },
                    sheetState = editorSheetState,
                    sheetGesturesEnabled = true,
                    containerColor = Color.Black,
                    scrimColor = Color.Black.copy(alpha = 0.75f)
                ) {
                    val entry = LibraryEntry(
                        media = targetMedia,
                        currentProgress = targetMedia.userProgress?.progress ?: 0,
                        maxProgress = if (targetMedia.isManga) targetMedia.chapters else targetMedia.episodes,
                        status = targetMedia.userProgress?.status
                    )
                    ListEditorSheet(
                        entry = entry,
                        onSave = {
                            scope.launch {
                                editorSheetState.hide()
                                isListEditorOpen = false
                            }
                        },
                        onDismiss = {
                            scope.launch {
                                editorSheetState.hide()
                                isListEditorOpen = false
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailTabs(tabs: List<DetailTab>, selected: DetailTab, isManga: Boolean, onSelect: (DetailTab) -> Unit) {
    val tokens = AppThemeTokens
    Row(Modifier.fillMaxWidth().height(tokens.spacing.detailTabHeight).background(tokens.colors.surface).border(tokens.spacing.borderWidth, tokens.colors.border), verticalAlignment = Alignment.CenterVertically) {
        tabs.forEach { tab ->
            val label = if (isManga && tab == DetailTab.Episodes) "Chapters" else tab.name
            Column(Modifier.weight(1f).height(tokens.spacing.detailTabHeight).clickable { onSelect(tab) }, verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(tokens.spacing.xSmall))
                Text(label, color = if (selected == tab) tokens.colors.text else tokens.colors.secondaryText, fontSize = tokens.typography.searchSize, fontWeight = if (selected == tab) tokens.typography.heroEmphasisWeight else tokens.typography.regularWeight)
                Box(Modifier.fillMaxWidth().height(tokens.spacing.borderWidth).background(if (selected == tab) tokens.colors.silver else tokens.colors.transparent))
            }
        }
    }
}

@Composable
private fun EpisodesContent(
    media: DetailMedia,
    registry: ExtensionRegistry,
    providerMappings: ProviderMediaMappingStore,
    onExtensions: () -> Unit,
    onPlaySources: (String, List<ResolvedMediaSource>) -> Unit
) {
    val tokens = AppThemeTokens
    val registryRevision by registry.revision.collectAsState()
    val providers = remember(registry, registryRevision, media.isManga) {
        registry.extensions().filter { ext ->
            if (media.isManga) ExtensionCapability.CHAPTERS in registry.capabilities(ext.id)
            else ExtensionCapability.EPISODES in registry.capabilities(ext.id)
        }
    }
    var selectedId by remember(media.anilistId, providers.firstOrNull()?.id) { mutableStateOf(providers.firstOrNull()?.id.orEmpty()) }
    var preferredProviderLoaded by remember(media.anilistId) { mutableStateOf(false) }
    val selected = providers.firstOrNull { it.id == selectedId } ?: providers.firstOrNull()
    var episodes by remember(media.anilistId, selectedId) { mutableStateOf<List<Episode>?>(null) }
    var chapters by remember(media.anilistId, selectedId) { mutableStateOf<List<com.crimson.touch.core.model.Chapter>?>(null) }
    var candidates by remember(media.anilistId, selectedId) { mutableStateOf<List<ScoredProviderMedia>>(emptyList()) }
    var chosenMedia by remember(media.anilistId, selectedId) { mutableStateOf<com.crimson.touch.core.model.Media?>(null) }
    var failure by remember(media.anilistId, selectedId) { mutableStateOf<String?>(null) }
    var loading by remember(media.anilistId, selectedId) { mutableStateOf(false) }
    var savedMapping by remember(media.anilistId, selectedId) { mutableStateOf<String?>(null) }
    var manualMode by remember(media.anilistId, selectedId) { mutableStateOf(false) }
    var manualQuery by remember(media.anilistId, selectedId) { mutableStateOf(media.displayTitle) }
    var manualResults by remember(media.anilistId, selectedId) { mutableStateOf<List<com.crimson.touch.core.model.Media>>(emptyList()) }
    var manualFailure by remember(media.anilistId, selectedId) { mutableStateOf<String?>(null) }
    var manualLoading by remember(media.anilistId, selectedId) { mutableStateOf(false) }
    var retryKey by remember(media.anilistId, selectedId) { mutableIntStateOf(0) }
    var providerMenu by remember { mutableStateOf(false) }
    var sourceError by remember(media.anilistId, selectedId) { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(media.anilistId, providers, providerMappings) {
        preferredProviderLoaded = false
        val preferred = providerMappings.getPreferredProvider(media.anilistId)
        if (preferred != null && providers.any { it.id == preferred }) {
            selectedId = preferred
        } else if (providers.none { it.id == selectedId }) {
            selectedId = providers.firstOrNull()?.id.orEmpty()
        }
        preferredProviderLoaded = true
    }

    LaunchedEffect(media.anilistId, selected?.id, retryKey, preferredProviderLoaded) {
        if (!preferredProviderLoaded) return@LaunchedEffect
        if (selected == null) return@LaunchedEffect
        loading = true
        failure = null
        episodes = null
        chapters = null
        candidates = emptyList()
        chosenMedia = null
        savedMapping = null
        try {
            val mappedMediaId = providerMappings.get(selected.id, media.anilistId)
            savedMapping = mappedMediaId
            if (mappedMediaId != null) {
                chosenMedia = Media(id = mappedMediaId, title = MediaTitle(userPreferred = media.displayTitle))
                return@LaunchedEffect
            }
            val matches = linkedMapOf<String, com.crimson.touch.core.model.Media>()
            val queries = providerSearchQueries(media)
            var searchFailures = 0
            queries.forEach { query ->
                val searchResult = if (media.isManga) registry.searchManga(selected.id, query) else registry.searchAnime(selected.id, query)
                when (searchResult) {
                    is ProviderResult.Success -> searchResult.value.forEach { matches[it.id] = it }
                    is ProviderResult.Failure -> searchFailures++
                }
            }
            if (matches.isEmpty() && searchFailures == queries.size && queries.isNotEmpty()) {
                failure = "Unable to search this provider."
            } else when (val decision = decideProviderMatch(media, matches.values.toList())) {
                ProviderMatchDecision.NoMatch -> {
                    episodes = emptyList()
                    chapters = emptyList()
                }
                is ProviderMatchDecision.Candidates -> {
                    candidates = decision.matches
                    episodes = emptyList()
                    chapters = emptyList()
                }
                is ProviderMatchDecision.Automatic -> {
                    chosenMedia = decision.match.media
                }
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            failure = error.message ?: "Unable to load sources."
        } finally {
            loading = false
        }
    }

    LaunchedEffect(media.anilistId, selected?.id, chosenMedia?.id) {
        val providerMedia = chosenMedia ?: return@LaunchedEffect
        loading = true
        failure = null
        try {
            if (media.isManga) {
                when (val result = selected?.let { registry.getChapters(it.id, providerMedia.id) }) {
                    is ProviderResult.Success -> chapters = result.value
                    is ProviderResult.Failure -> failure = result.error.toString()
                    null -> Unit
                }
            } else {
                when (val result = selected?.let { registry.getEpisodes(it.id, providerMedia.id) }) {
                    is ProviderResult.Success -> episodes = result.value
                    is ProviderResult.Failure -> failure = result.error.toString()
                    null -> Unit
                }
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            failure = error.message ?: "Unable to load content."
        } finally {
            loading = false
        }
    }

    fun selectMedia(match: com.crimson.touch.core.model.Media) {
        val provider = selected ?: return
        coroutineScope.launch {
            try {
                providerMappings.saveManualSelection(provider.id, media.anilistId, match.id)
                savedMapping = match.id
                chosenMedia = match
                candidates = emptyList()
                manualResults = emptyList()
                manualMode = false
                failure = null
            } catch (error: Exception) {
                failure = error.message ?: "Could not save this provider match."
            }
        }
    }

    if (providers.isEmpty()) {
        Column(Modifier.fillMaxWidth().height(tokens.spacing.detailEmptyHeight), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("No video provider is installed.", color = tokens.colors.secondaryText, fontSize = tokens.typography.navSize)
            Text("Open Extensions", color = tokens.colors.silver, modifier = Modifier.clickable(onClick = onExtensions).padding(tokens.spacing.small))
        }
        return
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(tokens.spacing.small)) {
        if (providers.size > 1) {
            Box {
                Text("Provider: ${selected?.name ?: "Select"}  ▾", color = tokens.colors.text,
                    modifier = Modifier.clip(tokens.shapes.small).background(tokens.colors.surface).clickable { providerMenu = true }.padding(tokens.spacing.small))
                DropdownMenu(expanded = providerMenu, onDismissRequest = { providerMenu = false }) {
                    providers.forEach { provider ->
                        DropdownMenuItem(text = { Text(provider.name) }, onClick = {
                            selectedId = provider.id
                            providerMenu = false
                            coroutineScope.launch {
                                try {
                                    providerMappings.savePreferredProvider(media.anilistId, provider.id)
                                } catch (error: Exception) {
                                    failure = error.message ?: "Could not save this provider preference."
                                }
                            }
                        })
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(tokens.spacing.small)) {
            Text("Search manually", color = tokens.colors.silver,
                modifier = Modifier.clip(tokens.shapes.small).clickable { manualMode = !manualMode; manualFailure = null }.padding(tokens.spacing.small))
            if (savedMapping != null) {
                Text("Clear saved match", color = tokens.colors.secondaryText,
                    modifier = Modifier.clip(tokens.shapes.small).clickable {
                        coroutineScope.launch {
                            try {
                                providerMappings.clear(selected!!.id, media.anilistId)
                                savedMapping = null
                                chosenMedia = null
                                retryKey++
                            } catch (error: Exception) { failure = error.message ?: "Could not clear the saved match." }
                        }
                    }.padding(tokens.spacing.small))
            }
        }
        if (manualMode) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(tokens.spacing.small)) {
                OutlinedTextField(value = manualQuery, onValueChange = { manualQuery = it }, label = { Text("Provider search") }, modifier = Modifier.weight(1f), singleLine = true)
                TextButton(enabled = !manualLoading && manualQuery.isNotBlank(), onClick = {
                    val provider = selected ?: return@TextButton
                    coroutineScope.launch {
                        manualLoading = true
                        manualFailure = null
                        manualResults = emptyList()
                        try {
                            val searchResult = if (media.isManga) {
                                registry.searchManga(provider.id, manualQuery.trim())
                            } else {
                                registry.searchAnime(provider.id, manualQuery.trim())
                            }
                            when (val result = searchResult) {
                                is ProviderResult.Success -> manualResults = result.value.distinctBy { it.id }
                                is ProviderResult.Failure -> manualFailure = result.error.toString()
                            }
                        } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                        catch (error: Exception) { manualFailure = error.message ?: "Provider search failed." }
                        finally { manualLoading = false }
                    }
                }) { Text(if (manualLoading) "Searching…" else "Search") }
            }
            manualFailure?.let { Text(it, color = tokens.colors.secondaryText) }
            manualResults.forEach { result ->
                Text(result.title.userPreferred, color = tokens.colors.text,
                    modifier = Modifier.fillMaxWidth().clip(tokens.shapes.small).background(tokens.colors.surface)
                        .clickable { selectMedia(result) }.padding(tokens.spacing.medium))
            }
        }
        when {
            loading -> DetailLoadingOverview()
            failure != null -> InlineDetailError(failure ?: "Unable to load episodes.") { retryKey++ }
            candidates.isNotEmpty() && chosenMedia == null -> {
                Text("Choose the matching title", color = tokens.colors.text, fontWeight = tokens.typography.heroEmphasisWeight)
                candidates.take(5).forEach { candidate ->
                    Column(Modifier.fillMaxWidth().clip(tokens.shapes.medium).background(tokens.colors.surface)
                        .border(tokens.spacing.borderWidth, tokens.colors.border, tokens.shapes.medium)
                        .clickable { selectMedia(candidate.media) }
                        .padding(tokens.spacing.medium)) {
                        Text(candidate.media.title.userPreferred, color = tokens.colors.text)
                        Text("Match ${(candidate.score * 100).toInt()}%", color = tokens.colors.secondaryText, fontSize = tokens.typography.searchSize)
                    }
                }
            }
            episodes.isNullOrEmpty() -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                EmptyDetailState("No matching episodes. Search manually to choose the right provider title.")
            }
            else -> episodes.orEmpty().forEach { episode ->
                Column(Modifier.fillMaxWidth().clip(tokens.shapes.medium).background(tokens.colors.surface).border(tokens.spacing.borderWidth, tokens.colors.border, tokens.shapes.medium).padding(tokens.spacing.medium)) {
                    Text("Episode ${episode.number.toInt()}: ${episode.title ?: "Untitled"}", color = tokens.colors.text, fontWeight = tokens.typography.heroEmphasisWeight)
                    episode.description?.takeIf(String::isNotBlank)?.let { Text(it, color = tokens.colors.secondaryText, fontSize = tokens.typography.searchSize) }
                    Text(if (sourceError == episode.id) "Could not resolve a playable source. Retry" else "Play", color = tokens.colors.silver,
                        modifier = Modifier.clip(tokens.shapes.small).clickable {
                            val provider = selected ?: return@clickable
                            val match = chosenMedia ?: return@clickable
                            sourceError = null
                            coroutineScope.launch {
                                val streamUrl = episode.streamUrl
                                val result = if (!streamUrl.isNullOrBlank()) {
                                    ProviderResult.Success(listOf(ResolvedMediaSource(streamUrl)))
                                } else {
                                    registry.resolveSource(provider.id, ProviderMediaReference(provider.id, match.id, episode.id))
                                }
                                when (result) {
                                    is ProviderResult.Success -> if (result.value.isNotEmpty()) onPlaySources("Episode ${episode.number.toInt()}: ${episode.title ?: "Untitled"}", result.value) else sourceError = episode.id
                                    is ProviderResult.Failure -> sourceError = episode.id
                                }
                            }
                        }.padding(tokens.spacing.small))
                }
            }
        }
    }
}

@Composable
private fun Overview(media: DetailMedia) {
    val tokens = AppThemeTokens
    Column(verticalArrangement = Arrangement.spacedBy(tokens.spacing.medium)) {
        if (media.description.isNotBlank()) {
            Text("Synopsis", color = tokens.colors.text, fontSize = tokens.typography.navSize, fontWeight = tokens.typography.heroEmphasisWeight)
            Text(media.description, color = tokens.colors.secondaryText, fontSize = tokens.typography.searchSize)
        }
        Text("Information", color = tokens.colors.text, fontSize = tokens.typography.navSize, fontWeight = tokens.typography.heroEmphasisWeight)
        Column(Modifier.fillMaxWidth().clip(tokens.shapes.medium).background(tokens.colors.surface).border(tokens.spacing.borderWidth, tokens.colors.border, tokens.shapes.medium).padding(tokens.spacing.medium), verticalArrangement = Arrangement.spacedBy(tokens.spacing.small)) {
            val count = if (media.isManga) listOfNotNull(media.chapters?.let { "$it chapters" }, media.volumes?.let { "$it volumes" }).joinToString(" · ").ifBlank { null }
                else media.episodes?.let { "$it episodes" }
            val seasonYear = listOfNotNull(media.season?.lowercase()?.replaceFirstChar(Char::uppercase), media.seasonYear?.toString()).joinToString(" ").ifBlank { null }
            val rows = buildList<Pair<String, String>> {
                media.format?.let { add("Format" to (readableMediaFormat(it) ?: it)) }
                media.status?.let { add("Status" to it.readableDetailValue()) }
                count?.let { add((if (media.isManga) "Chapters / Volumes" else "Episodes") to it) }
                seasonYear?.let { add("Season / Year" to it) }
                media.studios.takeIf { it.isNotEmpty() }?.joinToString(", ")?.let { add("Studios" to it) }
                media.sourceMaterial?.let { add("Source" to it.readableDetailValue()) }
                media.score?.let { add("Score" to "★ $it / 10") }
                media.popularity?.let { add("Popularity" to it.withThousandsSeparator()) }
            }
            rows.forEach { (label, value) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(tokens.spacing.medium)) {
                    Text(label, color = tokens.colors.secondaryText, fontSize = tokens.typography.searchSize, modifier = Modifier.width(tokens.spacing.detailLabelWidth))
                    Text(value, color = tokens.colors.text, fontSize = tokens.typography.searchSize)
                }
            }
        }
        if (media.genres.isNotEmpty()) {
            Text("Genres", color = tokens.colors.text, fontSize = tokens.typography.navSize, fontWeight = tokens.typography.heroEmphasisWeight)
            Row(horizontalArrangement = Arrangement.spacedBy(tokens.spacing.small)) {
                media.genres.forEach { genre ->
                    Text(genre, color = tokens.colors.secondaryText, fontSize = tokens.typography.searchSize, modifier = Modifier.clip(tokens.shapes.pill).background(tokens.colors.surfaceRaised).border(tokens.spacing.borderWidth, tokens.colors.border, tokens.shapes.pill).padding(horizontal = tokens.spacing.small, vertical = tokens.spacing.xSmall))
                }
            }
        }
    }
}

@Composable
private fun DetailLoadingOverview() {
    val tokens = AppThemeTokens
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(tokens.spacing.small)) {
        repeat(3) { index ->
            Box(Modifier.fillMaxWidth(if (index == 2) 0.72f else 0.96f).height(tokens.spacing.small).clip(tokens.shapes.small).background(tokens.colors.surfaceRaised))
        }
        Spacer(Modifier.height(tokens.spacing.medium))
        repeat(5) {
            Box(Modifier.fillMaxWidth().height(tokens.spacing.medium).clip(tokens.shapes.small).background(tokens.colors.surface))
        }
    }
}

@Composable
private fun EmptyDetailState(message: String) {
    val tokens = AppThemeTokens
    Box(Modifier.fillMaxWidth().height(tokens.spacing.detailEmptyHeight), contentAlignment = Alignment.Center) {
        Text(message, color = tokens.colors.secondaryText, fontSize = tokens.typography.navSize)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CharactersContent(state: LazyDetailSection<List<DetailCharacter>>, isManga: Boolean, imageLoader: coil3.ImageLoader, onRetry: () -> Unit) {
    val tokens = AppThemeTokens
    when (state) {
        LazyDetailSection.NotRequested, LazyDetailSection.Loading -> CharacterGrid(emptyList(), isManga, imageLoader, loading = true)
        is LazyDetailSection.Error -> InlineDetailError(state.message, onRetry)
        is LazyDetailSection.Success -> if (state.data.isEmpty()) EmptyDetailState("No characters found.") else CharacterGrid(state.data, isManga, imageLoader)
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun CharacterGrid(characters: List<DetailCharacter>, isManga: Boolean, imageLoader: coil3.ImageLoader, loading: Boolean = false) {
    val tokens = AppThemeTokens
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = tokens.spacing.medium
        val columnCount = ((maxWidth.value + gap.value) / (tokens.spacing.detailCharacterCardMinWidth.value + gap.value)).toInt().coerceAtLeast(1)
        val cardWidth = (maxWidth - gap * (columnCount - 1)) / columnCount
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap)) {
            if (loading) repeat(8) { CharacterPlaceholder(cardWidth) }
            else characters.forEach { CharacterCard(it, isManga, imageLoader, cardWidth) }
        }
    }
}

@Composable
private fun CharacterCard(character: DetailCharacter, isManga: Boolean, imageLoader: coil3.ImageLoader, cardWidth: Dp) {
    val tokens = AppThemeTokens
    Row(Modifier.width(cardWidth).height(tokens.spacing.detailCharacterCardHeight).clip(tokens.shapes.medium).background(tokens.colors.surface).border(tokens.spacing.borderWidth, tokens.colors.border, tokens.shapes.medium).padding(tokens.spacing.small),
        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.small), verticalAlignment = Alignment.CenterVertically) {
        DetailPortrait(character.imageUrl, character.name, imageLoader, tokens.spacing.detailCharacterPortraitWidth, tokens.spacing.detailCharacterPortraitHeight)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(tokens.spacing.xSmall)) {
            Text(character.name, color = tokens.colors.text, fontWeight = tokens.typography.heroEmphasisWeight, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(character.role.toCharacterRole(), color = tokens.colors.secondaryText, fontSize = tokens.typography.headerLabelSize)
        }
        val actorName = character.voiceActorName
        if (!isManga) {
            Row(Modifier.width(tokens.spacing.detailVoiceActorSlotWidth), horizontalArrangement = Arrangement.spacedBy(tokens.spacing.xSmall), verticalAlignment = Alignment.CenterVertically) {
                if (!actorName.isNullOrBlank()) {
                    DetailPortrait(character.voiceActorImageUrl, actorName, imageLoader, tokens.spacing.detailVoiceActorPortraitWidth, tokens.spacing.detailVoiceActorPortraitHeight)
                    Text(actorName, color = tokens.colors.secondaryText, fontSize = tokens.typography.headerLabelSize, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CharacterPlaceholder(cardWidth: Dp) {
    val tokens = AppThemeTokens
    Row(Modifier.width(cardWidth).height(tokens.spacing.detailCharacterCardHeight).clip(tokens.shapes.medium).background(tokens.colors.surface).padding(tokens.spacing.small), horizontalArrangement = Arrangement.spacedBy(tokens.spacing.small), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(tokens.spacing.detailCharacterPortraitWidth).height(tokens.spacing.detailCharacterPortraitHeight).clip(tokens.shapes.small).background(tokens.colors.surfaceRaised))
        Column(verticalArrangement = Arrangement.spacedBy(tokens.spacing.small)) {
            Box(Modifier.width(150.dp).height(tokens.spacing.small).clip(tokens.shapes.small).background(tokens.colors.surfaceRaised))
            Box(Modifier.width(90.dp).height(tokens.spacing.xSmall).clip(tokens.shapes.small).background(tokens.colors.surfaceRaised))
        }
    }
}

@Composable
private fun DetailPortrait(url: String?, name: String, imageLoader: coil3.ImageLoader, width: Dp, height: Dp) {
    val tokens = AppThemeTokens
    val placeholder = ColorPainter(tokens.colors.surfaceRaised)
    if (url.isAniListPlaceholderImage()) {
        Box(Modifier.width(width).height(height).clip(tokens.shapes.small).background(tokens.colors.surfaceRaised), contentAlignment = Alignment.Center) {
            Box(Modifier.size(tokens.spacing.quoteAvatarSize).clip(tokens.shapes.icon).background(tokens.colors.surface), contentAlignment = Alignment.Center) {
                Text(name.firstOrNull()?.uppercase() ?: "?", color = tokens.colors.secondaryText, fontSize = tokens.typography.navSize, fontWeight = tokens.typography.heroEmphasisWeight)
            }
        }
    } else {
        AsyncImage(model = url, imageLoader = imageLoader, contentDescription = null, contentScale = ContentScale.Crop,
            placeholder = placeholder, error = placeholder,
            modifier = Modifier.width(width).height(height).clip(tokens.shapes.small).background(tokens.colors.surfaceRaised))
    }
}

@Composable
private fun RelatedContent(
    relationState: LazyDetailSection<List<DetailRelatedMedia>>,
    recommendationState: LazyDetailSection<List<com.crimson.touch.core.repository.HomeMediaItem>>,
    imageLoader: coil3.ImageLoader,
    onRetryRelations: () -> Unit,
    onRetryRecommendations: () -> Unit,
    onMediaClick: (Long) -> Unit
) {
    val tokens = AppThemeTokens
    Column(verticalArrangement = Arrangement.spacedBy(tokens.spacing.large)) {
        Text("Relations", color = tokens.colors.text, fontSize = tokens.typography.navSize, fontWeight = tokens.typography.heroEmphasisWeight)
        when (relationState) {
            LazyDetailSection.NotRequested, LazyDetailSection.Loading -> LoadingMediaCards()
            is LazyDetailSection.Error -> InlineDetailError(relationState.message, onRetryRelations)
            is LazyDetailSection.Success -> if (relationState.data.isEmpty()) EmptyDetailState("No related titles found.") else LazyRow(horizontalArrangement = Arrangement.spacedBy(tokens.spacing.medium)) {
                items(relationState.data, key = { it.item.anilistId }) { relation -> HomeMediaCard(relation.item, imageLoader = imageLoader, onMediaClick = onMediaClick, relationLabel = relation.relationType.toRelationLabel()) }
            }
        }
        Text("Recommended", color = tokens.colors.text, fontSize = tokens.typography.navSize, fontWeight = tokens.typography.heroEmphasisWeight)
        when (recommendationState) {
            LazyDetailSection.NotRequested, LazyDetailSection.Loading -> LoadingMediaCards()
            is LazyDetailSection.Error -> InlineDetailError(recommendationState.message, onRetryRecommendations)
            is LazyDetailSection.Success -> if (recommendationState.data.isEmpty()) EmptyDetailState("No recommendations found.") else LazyRow(horizontalArrangement = Arrangement.spacedBy(tokens.spacing.medium)) {
                items(recommendationState.data, key = { it.anilistId }) { item -> HomeMediaCard(item, imageLoader = imageLoader, onMediaClick = onMediaClick) }
            }
        }
    }
}

@Composable
private fun LoadingMediaCards() {
    val tokens = AppThemeTokens
    Row(horizontalArrangement = Arrangement.spacedBy(tokens.spacing.medium)) {
        repeat(5) { Column(Modifier.width(tokens.spacing.mediaCardWidth), verticalArrangement = Arrangement.spacedBy(tokens.spacing.small)) {
            Box(Modifier.fillMaxWidth().height(160.dp).clip(tokens.shapes.small).background(tokens.colors.surfaceRaised))
            Box(Modifier.fillMaxWidth(0.8f).height(tokens.spacing.small).clip(tokens.shapes.small).background(tokens.colors.surfaceRaised))
        } }
    }
}

@Composable
private fun InlineDetailError(message: String, onRetry: () -> Unit) {
    val tokens = AppThemeTokens
    Row(Modifier.fillMaxWidth().clip(tokens.shapes.medium).background(tokens.colors.surface).padding(tokens.spacing.medium), horizontalArrangement = Arrangement.spacedBy(tokens.spacing.medium), verticalAlignment = Alignment.CenterVertically) {
        Text(message, color = tokens.colors.secondaryText, modifier = Modifier.weight(1f))
        Text("Retry", color = tokens.colors.silver, modifier = Modifier.clip(tokens.shapes.small).clickable(onClick = onRetry).padding(tokens.spacing.small))
    }
}

private fun String.toCharacterRole(): String = when (uppercase()) { "MAIN" -> "Main"; "SUPPORTING" -> "Supporting"; else -> "Background" }
private fun String?.toRelationLabel(): String = when (this?.uppercase()) {
    "SEQUEL" -> "Sequel"; "PREQUEL" -> "Prequel"; "ADAPTATION" -> "Adaptation"; "SIDE_STORY" -> "Side Story"
    "SPIN_OFF", "SPINOFF" -> "Spin-off"; "ALTERNATIVE" -> "Alternative"; else -> "Other"
}

private fun String.readableDetailValue(): String = replace('_', ' ').lowercase().replaceFirstChar(Char::uppercase)

private fun Int.withThousandsSeparator(): String = toString().reversed().chunked(3).joinToString(",").reversed()
