package com.crimson.touch.ui.main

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.crimson.touch.core.model.MediaListStatus
import com.crimson.touch.core.model.MediaType
import com.crimson.touch.core.model.User
import com.crimson.touch.core.network.anilist.AniListApi
import com.crimson.touch.core.network.anilist.AniListResult
import com.crimson.touch.core.repository.LibraryEntry
import com.crimson.touch.ui.auth.toDisplayMessage
import com.crimson.touch.ui.model.TitleCard
import com.crimson.touch.ui.model.toTitleCard
import com.crimson.touch.ui.theme.Ink
import com.crimson.touch.ui.theme.AccentBase
import com.crimson.touch.ui.theme.AccentBright
import com.crimson.touch.ui.theme.Line
import com.crimson.touch.ui.theme.Muted
import com.crimson.touch.ui.theme.SilverBright
import com.crimson.touch.ui.theme.Surface
import com.crimson.touch.ui.theme.SurfaceRaised
import com.crimson.touch.ui.theme.White
import com.crimson.touch.ui.theme.rememberSubtleSilverShimmer

@Composable
internal fun ProfileLibraryScreen(
    user: User,
    initialType: MediaType?,
    localEntries: List<LibraryEntry>?,
    localLoading: Boolean,
    offlineMode: Boolean,
    includeAdultContent: Boolean,
    api: AniListApi,
    onBack: () -> Unit,
    onSelect: (TitleCard) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedType by remember(user.id, initialType) {
        mutableStateOf(if (initialType == MediaType.MANGA) MediaType.MANGA else MediaType.ANIME)
    }
    var remoteEntries by remember(user.id, selectedType) { mutableStateOf<List<LibraryEntry>>(emptyList()) }
    var remoteLoading by remember(user.id, selectedType) { mutableStateOf(false) }
    var remoteError by remember(user.id, selectedType) { mutableStateOf<String?>(null) }
    var refreshKey by remember(user.id, selectedType) { mutableIntStateOf(0) }
    var searchQuery by remember(user.id) { mutableStateOf("") }
    var selectedStatus by remember(user.id, selectedType) { mutableStateOf<MediaListStatus?>(null) }

    LaunchedEffect(user.id, selectedType, refreshKey, localEntries == null, offlineMode) {
        if (localEntries != null) return@LaunchedEffect
        remoteEntries = emptyList()
        remoteError = null
        if (offlineMode) {
            remoteLoading = false
            return@LaunchedEffect
        }
        remoteLoading = true
        when (val result = api.getUserMediaLibraryResult(user.id, selectedType)) {
            is AniListResult.Success -> {
                remoteEntries = result.value.map { media ->
                    LibraryEntry(
                        media = media,
                        currentProgress = media.userProgress?.progress ?: 0,
                        maxProgress = if (selectedType == MediaType.ANIME) media.episodes else media.chapters,
                        status = media.userProgress?.status,
                        score = media.userProgress?.score
                    )
                }
            }
            is AniListResult.Failure -> remoteError = result.error.toDisplayMessage()
        }
        remoteLoading = false
    }

    val allEntries = remember(localEntries, remoteEntries, includeAdultContent, selectedType) {
        (localEntries ?: remoteEntries).filter { entry ->
            (includeAdultContent || !entry.media.isAdult) && (
                if (selectedType == MediaType.ANIME) entry.media.type == MediaType.ANIME
                else entry.media.type == MediaType.MANGA || entry.media.type == MediaType.NOVEL
            )
        }
    }
    val filteredEntries = remember(allEntries, selectedStatus, searchQuery) {
        allEntries.filter { entry ->
            val status = entry.status ?: entry.media.userProgress?.status
            (selectedStatus == null || status == selectedStatus) &&
                (searchQuery.isBlank() || entry.media.title.displayTitle.contains(searchQuery, ignoreCase = true) ||
                    entry.media.title.english.orEmpty().contains(searchQuery, ignoreCase = true) ||
                    entry.media.title.romaji.orEmpty().contains(searchQuery, ignoreCase = true))
        }
    }
    val loading = if (localEntries != null) localLoading else remoteLoading
    val error = if (localEntries != null) null else remoteError
    val animeCount = user.stats?.animeCount ?: allEntries.count { it.media.type == MediaType.ANIME }.takeIf { selectedType == MediaType.ANIME }
    val mangaCount = user.stats?.mangaCount ?: allEntries.count { it.media.type == MediaType.MANGA || it.media.type == MediaType.NOVEL }.takeIf { selectedType == MediaType.MANGA }
    val statuses = listOf(
        null to "All",
        MediaListStatus.CURRENT to if (selectedType == MediaType.ANIME) "Watching" else "Reading",
        MediaListStatus.COMPLETED to "Completed",
        MediaListStatus.PLANNING to "Planning",
        MediaListStatus.PAUSED to "Paused",
        MediaListStatus.DROPPED to "Dropped",
        MediaListStatus.REPEATING to if (selectedType == MediaType.ANIME) "Rewatching" else "Rereading"
    )
    val gridState = rememberLazyGridState()
    val shimmer = rememberSubtleSilverShimmer()
    val accent = AccentBase
    val brightAccent = AccentBright
    val displayedCount = (if (selectedType == MediaType.ANIME) animeCount else mangaCount) ?: allEntries.size

    Column(modifier.fillMaxSize().background(Ink)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(Surface)
                    .border(1.dp, shimmer, CircleShape).clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to profile", tint = brightAccent, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(12.dp))
            val avatar = user.avatar
            if (!avatar.isNullOrBlank()) {
                Box(Modifier.size(48.dp).border(1.5.dp, shimmer, CircleShape).padding(2.dp).clip(CircleShape).background(SurfaceRaised)) {
                    AsyncImage(model = avatar, contentDescription = "${user.name}'s avatar", modifier = Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
                }
                Spacer(Modifier.width(10.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("USER LIBRARY", color = White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp)
                Text("@${user.name} · ${if (selectedType == MediaType.ANIME) "Anime" else "Manga"}", color = Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.clip(CircleShape).background(Surface).border(1.dp, Line, CircleShape).padding(horizontal = 10.dp, vertical = 7.dp)) {
                Text("$displayedCount ENTRIES", color = brightAccent, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp).clip(RoundedCornerShape(14.dp))
                .border(1.dp, Line, RoundedCornerShape(14.dp)).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LibraryTypeTab("Anime", animeCount, selectedType == MediaType.ANIME, Icons.Rounded.Movie, shimmer, accent, brightAccent, Modifier.weight(1f)) { selectedType = MediaType.ANIME }
            LibraryTypeTab("Manga", mangaCount, selectedType == MediaType.MANGA, Icons.AutoMirrored.Rounded.MenuBook, shimmer, accent, brightAccent, Modifier.weight(1f)) { selectedType = MediaType.MANGA }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
            placeholder = { Text("Search ${if (selectedType == MediaType.ANIME) "anime" else "manga"}…", color = Muted, fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Muted, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            shape = RoundedCornerShape(13.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = brightAccent,
                unfocusedBorderColor = Line,
                focusedContainerColor = Surface,
                unfocusedContainerColor = Surface,
                focusedTextColor = White,
                unfocusedTextColor = White
            )
        )

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Spacer(Modifier.width(11.dp))
            statuses.forEach { (status, label) ->
                val selected = selectedStatus == status
                Box(
                    Modifier.clip(CircleShape)
                        .then(if (selected) Modifier.background(SurfaceRaised).border(1.dp, shimmer, CircleShape) else Modifier.border(1.dp, Line, CircleShape))
                        .clickable { selectedStatus = status }
                        .padding(start = 11.dp, end = 13.dp, top = 8.dp, bottom = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (status == null) Icon(Icons.Rounded.FilterList, contentDescription = null, tint = if (selected) brightAccent else Muted, modifier = Modifier.size(13.dp))
                        Text(label, color = if (selected) White else Muted, fontSize = 10.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }
            Spacer(Modifier.width(11.dp))
        }

        when {
            loading -> Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                CircularProgressIndicator(color = brightAccent, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
                Spacer(Modifier.height(12.dp))
                Text("Loading ${if (selectedType == MediaType.ANIME) "anime" else "manga"} list…", color = Muted, fontSize = 12.sp)
            }
            error != null -> Column(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(error.orEmpty(), color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
                Text("Retry", Modifier.clip(CircleShape).background(SurfaceRaised).border(1.dp, shimmer, CircleShape)
                    .clickable { refreshKey++ }.padding(horizontal = 16.dp, vertical = 8.dp), color = brightAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            offlineMode && localEntries == null -> LibraryEmptyState(Icons.Rounded.WifiOff, "You're offline", "Connect to the internet to view @${user.name}'s library.", shimmer, Modifier.weight(1f), accent)
            filteredEntries.isEmpty() -> LibraryEmptyState(
                if (searchQuery.isBlank()) if (selectedType == MediaType.ANIME) Icons.Rounded.Movie else Icons.AutoMirrored.Rounded.MenuBook else Icons.Rounded.Search,
                if (searchQuery.isBlank()) "No entries yet" else "No matches found",
                if (searchQuery.isBlank()) "There are no ${if (selectedType == MediaType.ANIME) "anime" else "manga"} entries in this list." else "Try another title or clear your search.",
                shimmer,
                Modifier.weight(1f),
                accent
            )
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 104.dp),
                state = gridState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredEntries, key = { it.media.anilistId ?: it.media.id }) { entry ->
                    ProfileLibraryGridCard(entry, shimmer, accent, brightAccent) { entry.media.toTitleCard().let(onSelect) }
                }
            }
        }
    }
}

@Composable
private fun LibraryTypeTab(
    label: String,
    count: Int?,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    shimmer: Brush,
    accent: Color,
    brightAccent: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier.clip(RoundedCornerShape(11.dp))
            .then(if (selected) Modifier.background(SurfaceRaised).border(1.dp, shimmer, RoundedCornerShape(11.dp)) else Modifier)
            .clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) brightAccent else Muted, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = if (selected) White else Muted, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
        Spacer(Modifier.width(5.dp))
        Text(count?.toString() ?: "—", color = if (selected) accent else Muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ProfileLibraryGridCard(entry: LibraryEntry, shimmer: Brush, accent: Color, brightAccent: Color, onClick: () -> Unit) {
    val media = entry.media
    val status = entry.status ?: media.userProgress?.status
    val progress = entry.currentProgress.takeIf { it > 0 }
    val count = if (media.type == MediaType.ANIME) media.episodes else media.chapters
    val progressFraction = if (count != null && count > 0) ((entry.currentProgress.toFloat() / count).coerceIn(0f, 1f)) else 0f
    val score = entry.score ?: media.userProgress?.score
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .border(1.dp, shimmer, RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(7.dp)
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(0.69f).clip(RoundedCornerShape(11.dp))) {
            val cover = media.coverImage.extraLarge ?: media.coverImage.large ?: media.coverImage.medium
            if (!cover.isNullOrBlank()) {
                AsyncImage(model = cover, contentDescription = media.title.displayTitle, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF35383F), Color(0xFF111317)))), contentAlignment = Alignment.Center) {
                    Text(media.title.displayTitle.take(1).uppercase(), color = SilverBright, fontSize = 30.sp, fontWeight = FontWeight.Black)
                }
            }
            if (status != null) {
                Row(
                    Modifier.align(Alignment.BottomStart).padding(6.dp).clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.78f)).border(0.7.dp, shimmer, CircleShape)
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(statusIcon(status), contentDescription = null, tint = brightAccent, modifier = Modifier.size(10.dp))
                    Text(listStatusLabel(status, media.type), color = White, fontSize = 7.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (score != null && score > 0f) {
                Row(
                    Modifier.align(Alignment.TopEnd).padding(6.dp).clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.78f)).padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(Icons.Rounded.Star, contentDescription = null, tint = brightAccent, modifier = Modifier.size(10.dp))
                    Text(if (score % 1f == 0f) score.toInt().toString() else "%.1f".format(score), color = White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(media.title.displayTitle, color = White, fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(if (media.type == MediaType.ANIME) Icons.Rounded.Movie else Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = accent, modifier = Modifier.size(11.dp))
            Text(
                if (progress == null) "${media.format ?: "Title"}" else if (count != null) "$progress / $count" else progress.toString(),
                color = Muted,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (progressFraction > 0f) {
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().height(2.dp).clip(CircleShape).background(Line)) {
                Box(Modifier.fillMaxWidth(progressFraction).height(2.dp).clip(CircleShape).background(shimmer))
            }
        }
    }
}

@Composable
private fun LibraryEmptyState(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, message: String, shimmer: Brush, modifier: Modifier, accent: Color) {
    Column(modifier.fillMaxWidth().padding(horizontal = 32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(58.dp).clip(CircleShape).background(Surface).border(1.dp, shimmer, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(25.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(title, color = White, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(5.dp))
        Text(message, color = Muted, fontSize = 11.sp, lineHeight = 16.sp, textAlign = TextAlign.Center)
    }
}

private fun statusIcon(status: MediaListStatus) = when (status) {
    MediaListStatus.CURRENT -> Icons.Rounded.PlayArrow
    MediaListStatus.PLANNING -> Icons.Rounded.Schedule
    MediaListStatus.COMPLETED -> Icons.Rounded.CheckCircle
    MediaListStatus.DROPPED -> Icons.Rounded.Pause
    MediaListStatus.PAUSED -> Icons.Rounded.Pause
    MediaListStatus.REPEATING -> Icons.Rounded.Replay
}

private fun listStatusLabel(status: MediaListStatus, type: MediaType): String = when (status) {
    MediaListStatus.CURRENT -> if (type == MediaType.ANIME) "Watching" else "Reading"
    MediaListStatus.PLANNING -> "Planning"
    MediaListStatus.COMPLETED -> "Completed"
    MediaListStatus.DROPPED -> "Dropped"
    MediaListStatus.PAUSED -> "Paused"
    MediaListStatus.REPEATING -> if (type == MediaType.ANIME) "Rewatching" else "Rereading"
}
