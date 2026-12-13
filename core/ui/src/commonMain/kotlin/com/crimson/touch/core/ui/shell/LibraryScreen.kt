package com.crimson.touch.core.ui.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.crimson.touch.core.model.MediaType
import com.crimson.touch.core.repository.LibraryEntry
import com.crimson.touch.core.repository.LibrarySort
import com.crimson.touch.core.repository.LibraryStateHolder
import com.crimson.touch.core.repository.LibraryStatusTag
import kotlinx.coroutines.launch


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    stateHolder: LibraryStateHolder,
    onMediaSelect: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onOpenEditor: ((LibraryEntry) -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    onProfileClick: (() -> Unit)? = null,
    notificationCount: Int = 0,
    notificationAccent: Brush = Brush.linearGradient(listOf(Color.White, Color.LightGray)),
    userAvatar: String? = null,
    includeAdultContent: Boolean = true
) {
    val uiState by stateHolder.state.collectAsState()
    val visibleEntries = if (includeAdultContent) uiState.displayedEntries else uiState.displayedEntries.filterNot { it.media.isAdult }
    val scope = rememberCoroutineScope()
    var editingEntry by remember { mutableStateOf<LibraryEntry?>(null) }

    Box(modifier.fillMaxSize()) {
        if (uiState.userProfile != null) {
            OtherUserLibraryContent(
                uiState = uiState,
                stateHolder = stateHolder,
                visibleEntries = visibleEntries,
                onMediaSelect = onMediaSelect,
                onBack = onBack ?: {}
            )
        } else {
            OwnUserLibraryContent(
                uiState = uiState,
                stateHolder = stateHolder,
                visibleEntries = visibleEntries,
                onMediaSelect = onMediaSelect,
                onOpenEditor = onOpenEditor ?: { editingEntry = it },
                allowLocalEditing = onOpenEditor == null,
                onProfileClick = onProfileClick,
                notificationCount = notificationCount,
                notificationAccent = notificationAccent,
                userAvatar = userAvatar
            )
        }

        // List Editor Bottom Sheet
        if (editingEntry != null) {
            val editorSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { editingEntry = null },
                sheetState = editorSheetState,
                sheetGesturesEnabled = true,
                containerColor = Color.Black,
                scrimColor = Color.Black.copy(alpha = 0.75f)
            ) {
                ListEditorSheet(
                    entry = editingEntry!!,
                    onSave = { updated ->
                        stateHolder.saveFullEntryLocally(updated)
                        scope.launch {
                            editorSheetState.hide()
                            editingEntry = null
                        }
                    },
                    onDelete = { deleted ->
                        deleted.media.anilistId?.let { stateHolder.removeEntryLocally(it) }
                        scope.launch {
                            editorSheetState.hide()
                            editingEntry = null
                        }
                    },
                    onDismiss = {
                        scope.launch {
                            editorSheetState.hide()
                            editingEntry = null
                        }
                    }
                )
            }
        }

        // Sort & Filter Bottom Sheet
        if (uiState.isFilterSheetOpen) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { stateHolder.toggleFilterSheet(false) },
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.surface,
                scrimColor = Color.Black.copy(alpha = 0.7f),
                dragHandle = {
                    Box(
                        Modifier
                            .padding(vertical = 10.dp)
                            .width(38.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outline)
                    )
                }
            ) {
                SortAndFilterSheetContent(
                    uiState = uiState,
                    onSelectSort = stateHolder::setSort,
                    onSelectFormat = stateHolder::setFormat,
                    onToggleGenre = stateHolder::toggleGenre,
                    onClose = {
                        scope.launch {
                            sheetState.hide()
                            stateHolder.toggleFilterSheet(false)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun OwnUserLibraryContent(
    uiState: com.crimson.touch.core.repository.LibraryUiState,
    stateHolder: LibraryStateHolder,
    visibleEntries: List<LibraryEntry>,
    onMediaSelect: (Long) -> Unit,
    onOpenEditor: ((LibraryEntry) -> Unit)? = null,
    allowLocalEditing: Boolean = false,
    onProfileClick: (() -> Unit)? = null,
    notificationCount: Int = 0,
    notificationAccent: Brush,
    userAvatar: String? = null
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Bar Header
        item {
            LibraryTopBar(
                title = "LIBRARY",
                isSearchVisible = uiState.isSearchVisible,
                userAvatar = userAvatar ?: uiState.userProfile?.avatar,
                onToggleSearch = { stateHolder.setSearchVisible(!uiState.isSearchVisible) },
                onOpenFilter = { stateHolder.toggleFilterSheet(true) },
                onProfileClick = onProfileClick,
                notificationCount = notificationCount,
                notificationAccent = notificationAccent
            )
        }

        // Animated Search Box
        item {
            AnimatedVisibility(
                visible = uiState.isSearchVisible,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = stateHolder::setSearchQuery,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    placeholder = { Text("Search title in library…", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.secondary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        }

        // Media Kind Segmented Control (Anime vs Manga)
        item {
            MediaKindSegmentedControl(
                selectedKind = uiState.kind,
                onSelectKind = stateHolder::setKind,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        // Status Filter Chips (Watching, Completed, etc.)
        item {
            StatusFilterChips(
                tags = uiState.statusTags,
                selectedTag = uiState.selectedStatusTag,
                onSelectTag = stateHolder::setStatusTag
            )
        }

        // List of Media Items
        if (visibleEntries.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("✦", fontSize = 32.sp, color = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            when {
                                uiState.searchQuery.isNotBlank() -> "No items match '${uiState.searchQuery}'"
                                uiState.selectedStatusTag.id == "favourite" && uiState.kind == MediaType.ANIME -> "No favourite anime in this section"
                                uiState.selectedStatusTag.id == "favourite" -> "No favourite manga in this section"
                                else -> "No titles in this section"
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        } else {
            items(visibleEntries, key = { it.media.id }) { entry ->
                val editAction: (() -> Unit)? = when {
                    entry.media.anilistId != null || allowLocalEditing -> onOpenEditor?.let { callback -> { callback(entry) } }
                    else -> null
                }
                LibraryCardRow(
                    entry = entry,
                    onMediaClick = { entry.media.anilistId?.let(onMediaSelect) },
                    onIncrementProgress = entry.media.anilistId?.let { { stateHolder.incrementProgress(entry.media.id) } },
                    onEditEntry = editAction
                )
            }
        }
    }
}

@Composable
private fun OtherUserLibraryContent(
    uiState: com.crimson.touch.core.repository.LibraryUiState,
    stateHolder: LibraryStateHolder,
    visibleEntries: List<LibraryEntry>,
    onMediaSelect: (Long) -> Unit,
    onBack: () -> Unit
) {
    val user = uiState.userProfile

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Navigation Bar (Back & Overflow)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "←",
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onBack)
                        .padding(8.dp),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 24.sp
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "•••",
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { }
                        .padding(8.dp),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Profile Header Card
        item {
            UserProfileHeaderCard(user = user, modifier = Modifier.padding(horizontal = 20.dp))
        }

        // Media Kind Segmented Control (Anime vs Manga)
        item {
            MediaKindSegmentedControl(
                selectedKind = uiState.kind,
                onSelectKind = stateHolder::setKind,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        // Status Filter Chips
        item {
            StatusFilterChips(
                tags = uiState.statusTags,
                selectedTag = uiState.selectedStatusTag,
                onSelectTag = stateHolder::setStatusTag
            )
        }

        // Media Entries
        if (visibleEntries.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No public titles in this list", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                }
            }
        } else {
            items(visibleEntries, key = { it.media.id }) { entry ->
                LibraryCardRow(
                    entry = entry,
                    onMediaClick = { entry.media.anilistId?.let(onMediaSelect) },
                    onIncrementProgress = null,
                    onEditEntry = null
                )
            }
        }
    }
}

@Composable
private fun UserProfileHeaderCard(
    user: com.crimson.touch.core.model.User?,
    modifier: Modifier = Modifier
) {
    var isFollowing by remember { mutableStateOf(user?.isFollowing ?: false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Profile Avatar with Silver Ring
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .border(BorderStroke(2.dp, Brush.linearGradient(listOf(MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.primary))), CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (user?.avatar != null) {
                    AsyncImage(
                        model = user.avatar,
                        contentDescription = user.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = user?.name?.firstOrNull()?.uppercase() ?: "👤",
                        fontSize = 32.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.width(16.dp))

            // User Info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user?.name?.ifBlank { "User" } ?: "User",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                user?.about?.takeIf { it.isNotBlank() }?.let { bio ->
                    Text(
                        text = bio,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            // Follow Button
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .border(
                        BorderStroke(1.dp, if (isFollowing) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.secondary),
                        CircleShape
                    )
                    .background(if (isFollowing) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                    .clickable { isFollowing = !isFollowing }
                    .padding(horizontal = 20.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isFollowing) "Following" else "Follow",
                    color = if (isFollowing) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        // Stats Row (Following | Followers | Anime | Manga)
        val stats = user?.stats
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileStatItem(count = "${user?.followingCount ?: 0}", label = "Following")
            Text("│", color = MaterialTheme.colorScheme.outline, fontSize = 12.sp)
            ProfileStatItem(count = formatCount(user?.followersCount ?: 0), label = "Followers")
            Text("│", color = MaterialTheme.colorScheme.outline, fontSize = 12.sp)
            ProfileStatItem(count = "${stats?.animeCount ?: 0}", label = "Anime")
            Text("│", color = MaterialTheme.colorScheme.outline, fontSize = 12.sp)
            ProfileStatItem(count = "${stats?.mangaCount ?: 0}", label = "Manga")
        }
    }
}

@Composable
private fun ProfileStatItem(count: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = count, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(2.dp))
        Text(text = label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LibraryTopBar(
    title: String,
    isSearchVisible: Boolean,
    userAvatar: String? = null,
    onToggleSearch: () -> Unit,
    onOpenFilter: () -> Unit,
    onProfileClick: (() -> Unit)? = null,
    notificationCount: Int = 0,
    notificationAccent: Brush
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 24.sp,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.onSurface,
            letterSpacing = 1.sp
        )
        Spacer(Modifier.weight(1f))
        // Search Toggle Icon
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (isSearchVisible) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                .clickable(onClick = onToggleSearch),
            contentAlignment = Alignment.Center
        ) {
            Text("⌕", fontSize = 22.sp, color = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(Modifier.width(8.dp))
        // Sort/Filter Icon
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(onClick = onOpenFilter),
            contentAlignment = Alignment.Center
        ) {
            Text("☵", fontSize = 18.sp, color = MaterialTheme.colorScheme.secondary)
        }
        if (onProfileClick != null) {
            Spacer(Modifier.width(8.dp))
            // Profile Avatar Button
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(
                        BorderStroke(1.2.dp, Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary))),
                        CircleShape
                    )
                    .clickable(onClick = onProfileClick),
                contentAlignment = Alignment.Center
            ) {
                if (!userAvatar.isNullOrBlank()) {
                    AsyncImage(
                        model = userAvatar,
                        contentDescription = "Profile",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = SidebarIcon.Profile.imageVector(),
                        contentDescription = "Profile",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (notificationCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 1.dp, end = 1.dp)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(notificationAccent)
                            .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaKindSegmentedControl(
    selectedKind: MediaType,
    onSelectKind: (MediaType) -> Unit,
    modifier: Modifier = Modifier
) {
    val silverGradient = Brush.linearGradient(
        listOf(MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(CircleShape)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), CircleShape)
            .padding(4.dp)
    ) {
        Row(Modifier.fillMaxSize()) {
            listOf(MediaType.ANIME to "Anime", MediaType.MANGA to "Manga").forEach { (kind, label) ->
                val selected = selectedKind == kind
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .then(
                            if (selected) Modifier
                                .background(MaterialTheme.colorScheme.background)
                                .border(BorderStroke(1.dp, silverGradient), CircleShape)
                            else Modifier
                        )
                        .clickable { onSelectKind(kind) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusFilterChips(
    tags: List<LibraryStatusTag>,
    selectedTag: LibraryStatusTag,
    onSelectTag: (LibraryStatusTag) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tags.forEach { tag ->
            val selected = selectedTag.id == tag.id
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .border(
                        BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                        ),
                        CircleShape
                    )
                    .clickable { onSelectTag(tag) }
                    .padding(horizontal = 18.dp, vertical = 9.dp)
            ) {
                Text(
                    text = tag.label,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun LibraryCardRow(
    entry: LibraryEntry,
    onMediaClick: () -> Unit,
    onIncrementProgress: (() -> Unit)?,
    onEditEntry: (() -> Unit)?
) {
    val media = entry.media
    val progressRatio = entry.progressRatio

    val buttonScale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), RoundedCornerShape(16.dp))
            .clickable(onClick = onMediaClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Thumbnail Cover Image
        Box(
            modifier = Modifier
                .size(width = 60.dp, height = 80.dp)
                .clip(RoundedCornerShape(10.dp))
                .then(
                    if (onEditEntry != null) {
                        Modifier.combinedClickable(
                            onClick = onMediaClick,
                            onLongClick = { onEditEntry() }
                        )
                    } else {
                        Modifier.clickable(onClick = onMediaClick)
                    }
                )
        ) {
            AsyncImage(
                model = media.coverImage.extraLarge ?: media.coverImage.large ?: media.coverImage.medium,
                contentDescription = media.title.displayTitle,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }

        Spacer(Modifier.width(14.dp))

        // Title & Progress Info
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = media.title.displayTitle,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(4.dp))

            val progressText = buildString {
                val format = media.format ?: if (media.type == MediaType.ANIME) "EP" else "Ch"
                append("$format ${entry.currentProgress}")
                entry.maxProgress?.let { max -> if (max > 0) append(" / $max") }
                entry.subtitleExtra?.let { extra -> if (extra.isNotBlank()) append(" • $extra") }
            }

            Text(
                text = progressText,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(10.dp))

            // Animated Modern Progress Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outline)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progressRatio)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.82f),
                                    MaterialTheme.colorScheme.tertiary
                                )
                            )
                        )
                )
            }
        }

        Spacer(Modifier.width(14.dp))

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            if (onEditEntry != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), RoundedCornerShape(12.dp))
                        .clickable(onClick = onEditEntry)
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Edit", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                }
            }

            if (onIncrementProgress != null) {
                // Quick progress remains a one-tap AniList update.
                Box(
                    modifier = Modifier
                        .scale(buttonScale.value)
                        .size(36.dp)
                        .clip(CircleShape)
                        .border(BorderStroke(1.dp, MaterialTheme.colorScheme.secondary), CircleShape)
                        .clickable {
                            scope.launch {
                                buttonScale.animateTo(1.25f, tween(100, easing = FastOutSlowInEasing))
                                buttonScale.animateTo(1f, spring(dampingRatio = 0.6f))
                            }
                            onIncrementProgress()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+1",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun SortAndFilterSheetContent(
    uiState: com.crimson.touch.core.repository.LibraryUiState,
    onSelectSort: (LibrarySort) -> Unit,
    onSelectFormat: (String?) -> Unit,
    onToggleGenre: (String) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Sheet Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Sort & Filter",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "✕",
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onClose)
                    .padding(8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 18.sp
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Sort By Column
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Sort By",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                LibrarySort.entries.forEach { sort ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectSort(sort) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = uiState.filterOptions.sort == sort,
                            onClick = { onSelectSort(sort) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = MaterialTheme.colorScheme.secondary,
                                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = sort.label,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (uiState.filterOptions.sort == sort) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            // Filter By Column
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Filter By",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))

                // Format Section
                Text("Format", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                val formats = if (uiState.kind == MediaType.ANIME)
                    listOf("All", "TV", "Movie", "OVA", "Special", "ONA")
                else
                    listOf("All", "Manga", "Novel", "One Shot")

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    formats.forEach { fmt ->
                        val selected = (fmt == "All" && uiState.filterOptions.format == null) || uiState.filterOptions.format == fmt
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.surface)
                                .border(
                                    BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline),
                                    CircleShape
                                )
                                .clickable { onSelectFormat(fmt) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = fmt,
                                fontSize = 11.sp,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Genre Section
                Text("Genre", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                val genres = listOf("All", "Action", "Adventure", "Comedy", "Drama", "Fantasy", "Romance")

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    genres.chunked(3).forEach { rowGenres ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowGenres.forEach { genre ->
                                val selected = (genre == "All" && uiState.filterOptions.genres.isEmpty()) || genre in uiState.filterOptions.genres
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.surface)
                                        .border(
                                            BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline),
                                            CircleShape
                                        )
                                        .clickable { onToggleGenre(genre) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = genre,
                                        fontSize = 11.sp,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

private fun formatCount(count: Int): String {
    return when {
        count >= 1_000_000 -> "${(count / 100_000) / 10.0}M"
        count >= 1_000 -> "${(count / 100) / 10.0}k"
        else -> count.toString()
    }
}
