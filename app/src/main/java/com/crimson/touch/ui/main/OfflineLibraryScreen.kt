package com.crimson.touch.ui.main

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.crimson.touch.AndroidMediaDownloadManager
import com.crimson.touch.AndroidOfflineMediaLibrary
import com.crimson.touch.MediaDownloadKind
import com.crimson.touch.MediaDownloadRecord
import com.crimson.touch.MediaDownloadStatus
import com.crimson.touch.OfflineImportKind
import com.crimson.touch.OfflineLocalMedia
import com.crimson.touch.OfflineLocalMediaActions
import com.crimson.touch.ui.theme.AccentBase
import com.crimson.touch.ui.theme.AccentBright
import com.crimson.touch.ui.theme.AccentShadow
import com.crimson.touch.ui.theme.Ink
import com.crimson.touch.ui.theme.Line
import com.crimson.touch.ui.theme.Muted
import com.crimson.touch.ui.theme.SilverBright
import com.crimson.touch.ui.theme.Surface
import com.crimson.touch.ui.theme.SurfaceRaised
import com.crimson.touch.ui.theme.White
import com.crimson.touch.ui.theme.rememberSubtleSilverShimmer
import com.crimson.touch.core.ui.theme.rememberReducedMotionFloat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private enum class MangaImportChoice { FILES, FOLDER }

@Composable
internal fun OfflineLibraryScreen(
    tab: String,
    onGoOnline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val library = remember(context) { AndroidOfflineMediaLibrary(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var localItems by remember { mutableStateOf<List<OfflineLocalMedia>>(emptyList()) }
    var downloads by remember { mutableStateOf<List<MediaDownloadRecord>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    var mangaPickerChoice by remember { mutableStateOf<MangaImportChoice?>(null) }
    var pendingPageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var pageSetTitle by remember { mutableStateOf("") }
    val shimmer = rememberSubtleSilverShimmer()
    val localMovieCount = localItems.count { it.kind == OfflineImportKind.ANIME_VIDEO }
    val localMangaCount = localItems.count { it.kind != OfflineImportKind.ANIME_VIDEO }
    val completedVideos = downloads.filter { it.kind == MediaDownloadKind.VIDEO && it.status == MediaDownloadStatus.COMPLETED }
    val completedChapters = downloads.filter { it.kind == MediaDownloadKind.CHAPTER && it.status == MediaDownloadStatus.COMPLETED }

    suspend fun refresh() {
        val snapshot = withContext(Dispatchers.IO) {
            library.all() to AndroidMediaDownloadManager.all(context.applicationContext)
        }
        localItems = snapshot.first
        downloads = snapshot.second
    }

    LaunchedEffect(library, tab) { refresh() }
    DisposableEffect(lifecycleOwner, library) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) scope.launch { refresh() }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun persist(item: OfflineLocalMedia) {
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { library.save(item) } }
                .onSuccess {
                    refresh()
                    Toast.makeText(context, "Added to your local library", Toast.LENGTH_SHORT).show()
                }
                .onFailure { Toast.makeText(context, it.message ?: "Could not add this item", Toast.LENGTH_LONG).show() }
        }
    }

    val animePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) scope.launch {
            val imported = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri ->
                    val mime = context.contentResolver.getType(uri).orEmpty()
                    if (mime.startsWith("video/") || uri.lastPathSegment.orEmpty().substringAfterLast('.', "").lowercase() in setOf("mp4", "mkv", "webm", "avi", "mov", "m4v", "3gp")) {
                        runCatching { OfflineLocalMediaActions.importVideo(context, uri) }.getOrNull()
                    } else null
                }
            }
            imported.forEach { withContext(Dispatchers.IO) { library.save(it) } }
            refresh()
            if (imported.isEmpty()) Toast.makeText(context, "Choose video files to add anime", Toast.LENGTH_LONG).show()
            else Toast.makeText(context, "Added ${imported.size} video${if (imported.size == 1) "" else "s"}", Toast.LENGTH_SHORT).show()
        }
    }

    val mangaFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) scope.launch {
            val imageUris = mutableListOf<Uri>()
            val archives = mutableListOf<OfflineLocalMedia>()
            withContext(Dispatchers.IO) {
                uris.forEach { uri ->
                    val mime = context.contentResolver.getType(uri).orEmpty()
                    val extension = uri.lastPathSegment.orEmpty().substringAfterLast('.', "").lowercase(Locale.ROOT)
                    when {
                        mime.startsWith("image/") || extension in setOf("jpg", "jpeg", "png", "webp", "avif", "bmp", "gif") -> imageUris += uri
                        extension in setOf("cbz", "zip") || mime in setOf("application/zip", "application/x-cbz") -> {
                            runCatching { OfflineLocalMediaActions.importMangaArchive(context, uri) }.getOrNull()?.let(archives::add)
                        }
                    }
                }
            }
            archives.forEach { withContext(Dispatchers.IO) { library.save(it) } }
            if (archives.isNotEmpty()) refresh()
            if (imageUris.isNotEmpty()) {
                pendingPageUris = imageUris
                pageSetTitle = ""
            } else {
                refresh()
                if (archives.isEmpty()) Toast.makeText(context, "Choose manga images or a CBZ / ZIP archive", Toast.LENGTH_LONG).show()
                else Toast.makeText(context, "Added ${archives.size} manga archive${if (archives.size == 1) "" else "s"}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val mangaFolderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val item = withContext(Dispatchers.IO) { OfflineLocalMediaActions.importMangaFolder(context, uri) }
                withContext(Dispatchers.IO) { library.save(item) }
                refresh()
                Toast.makeText(context, "Manga folder added", Toast.LENGTH_SHORT).show()
            }.onFailure { Toast.makeText(context, it.message ?: "Could not add that folder", Toast.LENGTH_LONG).show() }
        }
    }

    Column(modifier.fillMaxSize().background(Ink)) {
        OfflineTopBar(tab = tab, onGoOnline = onGoOnline)
        when (tab) {
            "Anime" -> OfflineDownloadsPage(
                title = "Offline anime",
                subtitle = "Episodes downloaded in Crimson Touch, ready to play.",
                records = completedVideos,
                imported = localItems.filter { it.kind == OfflineImportKind.ANIME_VIDEO },
                query = search,
                onQuery = { search = it },
                onOpenImport = { animePicker.launch(arrayOf("video/*")) },
                onOpenImported = { item -> scope.launch { OfflineLocalMediaActions.open(context, item) } },
                onRemoveImported = { item -> scope.launch { withContext(Dispatchers.IO) { library.remove(item.id) }; refresh() } },
                onOpenDownload = { AndroidMediaDownloadManager.open(context, it) }
            )
            "Manga" -> OfflineDownloadsPage(
                title = "Offline manga",
                subtitle = "Downloaded chapters and manga you brought with you.",
                records = completedChapters,
                imported = localItems.filter { it.kind != OfflineImportKind.ANIME_VIDEO },
                query = search,
                onQuery = { search = it },
                onOpenImport = { mangaPickerChoice = MangaImportChoice.FILES },
                onOpenFolder = { mangaPickerChoice = MangaImportChoice.FOLDER },
                onOpenImported = { item -> scope.launch { OfflineLocalMediaActions.open(context, item) } },
                onRemoveImported = { item -> scope.launch { withContext(Dispatchers.IO) { library.remove(item.id) }; refresh() } },
                onOpenDownload = { AndroidMediaDownloadManager.open(context, it) }
            )
            else -> OfflineHomePage(
                localItems = localItems,
                animeDownloads = completedVideos.size,
                mangaDownloads = completedChapters.size,
                query = search,
                onQuery = { search = it },
                shimmer = shimmer,
                onAddAnime = { animePicker.launch(arrayOf("video/*")) },
                onAddManga = { mangaPickerChoice = MangaImportChoice.FILES },
                onAddMangaFolder = { mangaPickerChoice = MangaImportChoice.FOLDER },
                onOpen = { item -> scope.launch { OfflineLocalMediaActions.open(context, item) } },
                onRemove = { item -> scope.launch { withContext(Dispatchers.IO) { library.remove(item.id) }; refresh() } }
            )
        }
    }

    if (mangaPickerChoice != null) {
        AlertDialog(
            onDismissRequest = { mangaPickerChoice = null },
            containerColor = Surface,
            title = { Text("Add manga", color = White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Choose how your pages are stored.", color = Muted, fontSize = 13.sp)
                    ChoiceRow("Manga folder", "Scan image pages and chapter folders", Icons.Rounded.FolderOpen) {
                        mangaPickerChoice = null
                        mangaFolderPicker.launch(null)
                    }
                    ChoiceRow("Images or CBZ", "Select page images or a comic archive", Icons.AutoMirrored.Rounded.MenuBook) {
                        mangaPickerChoice = null
                        mangaFilePicker.launch(arrayOf("image/*", "application/zip", "application/x-cbz", "application/octet-stream"))
                    }
                }
            },
            confirmButton = { TextButton(onClick = { mangaPickerChoice = null }) { Text("Close", color = SilverBright) } }
        )
    }

    if (pendingPageUris.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { pendingPageUris = emptyList() },
            containerColor = Surface,
            title = { Text("Name this manga", color = White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("${pendingPageUris.size} selected pages will open in the Crimson reader.", color = Muted, fontSize = 13.sp)
                    OutlinedTextField(
                        value = pageSetTitle,
                        onValueChange = { pageSetTitle = it },
                        placeholder = { Text("Manga title", color = Muted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = White,
                            unfocusedTextColor = White,
                            focusedBorderColor = AccentBright,
                            unfocusedBorderColor = Line,
                            cursorColor = AccentBright
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val selectedPages = pendingPageUris
                    pendingPageUris = emptyList()
                    scope.launch {
                        runCatching {
                            val item = withContext(Dispatchers.IO) {
                                OfflineLocalMediaActions.importMangaPages(context, pageSetTitle, selectedPages)
                            }
                            withContext(Dispatchers.IO) { library.save(item) }
                            refresh()
                            Toast.makeText(context, "Manga pages added", Toast.LENGTH_SHORT).show()
                        }.onFailure { Toast.makeText(context, it.message ?: "Could not add those pages", Toast.LENGTH_LONG).show() }
                    }
                }) { Text("Add pages", color = AccentBright, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { pendingPageUris = emptyList() }) { Text("Cancel", color = Muted) } }
        )
    }
}

@Composable
private fun OfflineTopBar(tab: String, onGoOnline: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(42.dp).clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(AccentShadow.copy(alpha = 0.7f), SurfaceRaised, Surface)))
                .border(1.dp, rememberSubtleSilverShimmer(), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.CloudOff, contentDescription = "Offline mode", tint = AccentBright, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text("CRIMSON TOUCH", color = White, fontSize = 14.sp, fontWeight = FontWeight.Black, letterSpacing = 0.7.sp)
            Text(if (tab == "Home") "LOCAL LIBRARY" else "OFFLINE ${tab.uppercase(Locale.ROOT)}", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
        }
        Row(
            Modifier.clip(CircleShape).background(SurfaceRaised).border(1.dp, Line, CircleShape)
                .clickable(onClick = onGoOnline).padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Wifi, contentDescription = null, tint = AccentBright, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text("Go online", color = AccentBright, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun OfflineHomePage(
    localItems: List<OfflineLocalMedia>,
    animeDownloads: Int,
    mangaDownloads: Int,
    query: String,
    onQuery: (String) -> Unit,
    shimmer: Brush,
    onAddAnime: () -> Unit,
    onAddManga: () -> Unit,
    onAddMangaFolder: () -> Unit,
    onOpen: (OfflineLocalMedia) -> Unit,
    onRemove: (OfflineLocalMedia) -> Unit
) {
    val drift = rememberReducedMotionFloat(
        initialValue = -2f,
        targetValue = 3f,
        durationMillis = 2400,
        repeatMode = RepeatMode.Reverse,
        label = "offline-silver-drift"
    )
    val filtered = localItems.filter { it.title.contains(query, true) || it.displayName.contains(query, true) }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        item {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF181A20), Color(0xFF0D0E12), Color(0xFF17191E))))
                    .border(1.dp, shimmer, RoundedCornerShape(28.dp)).padding(21.dp)
            ) {
                Box(
                    Modifier.align(Alignment.TopEnd).offset(x = 21.dp, y = drift.dp).size(110.dp)
                        .background(Brush.radialGradient(listOf(AccentBright.copy(alpha = 0.16f), AccentBase.copy(alpha = 0.045f), Color.Transparent)), CircleShape)
                )
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.clip(CircleShape).background(AccentBase.copy(alpha = 0.18f)).border(1.dp, AccentBright.copy(alpha = 0.34f), CircleShape).padding(horizontal = 10.dp, vertical = 5.dp)) {
                            Text("✦  YOUR FILES · YOUR PLAYER", color = AccentBright, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp)
                        }
                    }
                    Spacer(Modifier.height(15.dp))
                    Text("Your library,\nanywhere.", color = White, fontSize = 27.sp, lineHeight = 31.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(8.dp))
                    Text("Bring your own anime and manga. Play and read it with Crimson Touch, even without a connection.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                    Spacer(Modifier.height(17.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ImportAction("Add anime", Icons.Rounded.Movie, onAddAnime, Modifier.weight(1f))
                        ImportAction("Add manga", Icons.AutoMirrored.Rounded.MenuBook, onAddManga, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(
                        "Choose page images, CBZ files, or a manga folder",
                        Modifier.clip(CircleShape).clickable(onClick = onAddMangaFolder).padding(vertical = 5.dp, horizontal = 3.dp),
                        color = AccentBright,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LocalCountTile("Anime", "${localItems.count { it.kind == OfflineImportKind.ANIME_VIDEO }} files · $animeDownloads downloads", Icons.Rounded.Movie, Modifier.weight(1f))
                LocalCountTile("Manga", "${localItems.count { it.kind != OfflineImportKind.ANIME_VIDEO }} books · $mangaDownloads chapters", Icons.AutoMirrored.Rounded.MenuBook, Modifier.weight(1f))
            }
        }
        item { SearchBox(query, onQuery) }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("From your files", color = White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("Private to this device · ${localItems.size} item${if (localItems.size == 1) "" else "s"}", color = Muted, fontSize = 11.sp)
                }
                if (localItems.isNotEmpty()) Text("LOCAL", color = AccentBright, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
            }
        }
        if (localItems.isEmpty()) {
            item { EmptyLocalCard(onAddAnime, onAddManga) }
        } else if (filtered.isEmpty()) {
            item { EmptySearchCard() }
        } else {
            items(filtered, key = { it.id }) { item ->
                ImportedMediaRow(item, onClick = { onOpen(item) }, onRemove = { onRemove(item) })
            }
        }
        item {
            Text(
                "CRIMSON DOWNLOADS", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.4.sp, modifier = Modifier.padding(top = 3.dp)
            )
        }
        item {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(Surface).border(1.dp, Line, RoundedCornerShape(17.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = AccentBright, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("Downloaded episodes and chapters live in the Anime and Manga tabs.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp, modifier = Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = Muted, modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
private fun OfflineDownloadsPage(
    title: String,
    subtitle: String,
    records: List<MediaDownloadRecord>,
    imported: List<OfflineLocalMedia>,
    query: String,
    onQuery: (String) -> Unit,
    onOpenImport: () -> Unit,
    onOpenFolder: (() -> Unit)? = null,
    onOpenImported: (OfflineLocalMedia) -> Unit,
    onRemoveImported: (OfflineLocalMedia) -> Unit,
    onOpenDownload: (MediaDownloadRecord) -> Unit
) {
    OfflineDownloadsPageContent(
        title, subtitle, records, imported, query, onQuery, onOpenImport, onOpenFolder,
        onOpenImported, onRemoveImported, onOpenDownload
    )
}

@Composable
private fun OfflineDownloadsPageContent(
    title: String,
    subtitle: String,
    records: List<MediaDownloadRecord>,
    imported: List<OfflineLocalMedia>,
    query: String,
    onQuery: (String) -> Unit,
    onOpenImport: () -> Unit,
    onOpenFolder: (() -> Unit)?,
    onOpenImported: (OfflineLocalMedia) -> Unit,
    onRemoveImported: (OfflineLocalMedia) -> Unit,
    onOpenDownload: (MediaDownloadRecord) -> Unit
) {
    val matchingImports = imported.filter { it.title.contains(query, true) || it.displayName.contains(query, true) }
    val matchingRecords = records.filter { it.mediaTitle.contains(query, true) || it.itemTitle.contains(query, true) || it.itemNumber.contains(query, true) }
    val collections = matchingRecords.groupBy { it.localLibraryId ?: it.mediaId.ifBlank { it.mediaTitle } }
        .values.sortedBy { group -> group.first().mediaTitle.lowercase(Locale.ROOT) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Column { Text(title, color = White, fontSize = 24.sp, fontWeight = FontWeight.Black); Spacer(Modifier.height(3.dp)); Text(subtitle, color = Muted, fontSize = 12.sp, lineHeight = 17.sp) } }
        item { SearchBox(query, onQuery) }
        item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ImportAction("Import from device", if (title.contains("anime", true)) Icons.Rounded.Movie else Icons.AutoMirrored.Rounded.MenuBook, onOpenImport, Modifier.weight(1f))
            if (onOpenFolder != null) CompactFolderAction(onOpenFolder)
        } }
        if (matchingImports.isNotEmpty()) {
            item { SectionHeading("YOUR FILES", "${matchingImports.size}") }
            items(matchingImports, key = { "local:${it.id}" }) { item -> ImportedMediaRow(item, onClick = { onOpenImported(item) }, onRemove = { onRemoveImported(item) }) }
        }
        item { SectionHeading(if (title.contains("anime", true)) "DOWNLOADED EPISODES" else "DOWNLOADED CHAPTERS", "${matchingRecords.size}") }
        if (collections.isEmpty() && matchingImports.isEmpty()) {
            item { EmptyDownloadsCard(title.contains("anime", true), onOpenImport, onOpenFolder) }
        } else if (collections.isEmpty()) {
            item { CompactNotice("Your Crimson Touch downloads will appear here when ready.") }
        } else {
            items(collections, key = { group -> "download:${group.first().localLibraryId ?: group.first().mediaId.ifBlank { group.first().mediaTitle }}" }) { group -> DownloadCollection(group, onOpenDownload) }
        }
    }
}

@Composable
private fun DownloadCollection(records: List<MediaDownloadRecord>, onOpen: (MediaDownloadRecord) -> Unit) {
    var expanded by remember(records.firstOrNull()?.mediaId) { mutableStateOf(false) }
    val first = records.first()
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Surface).border(1.dp, Line, RoundedCornerShape(20.dp))) {
        Row(
            Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(SurfaceRaised), contentAlignment = Alignment.Center) {
                Icon(if (first.kind == MediaDownloadKind.VIDEO) Icons.Rounded.Movie else Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = AccentBright, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(first.mediaTitle, color = White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${records.size} ${if (first.kind == MediaDownloadKind.VIDEO) "episode" else "chapter"}${if (records.size == 1) "" else "s"} · ${formatBytes(records.sumOf { it.downloadedBytes })}", color = Muted, fontSize = 10.sp)
            }
            Text("DOWNLOADED", color = AccentBright, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.7.sp)
            Icon(Icons.Rounded.ExpandMore, contentDescription = if (expanded) "Collapse" else "Expand", tint = Muted, modifier = Modifier.padding(start = 3.dp).size(19.dp).rotate(if (expanded) 180f else 0f))
        }
        if (expanded) {
            records.sortedWith(compareBy<MediaDownloadRecord> { it.itemNumber.toFloatOrNull() ?: Float.MAX_VALUE }.thenBy { it.itemNumber }).forEachIndexed { index, record ->
                if (index > 0) Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(1.dp).background(Line.copy(alpha = 0.55f)))
                Row(Modifier.fillMaxWidth().clickable { onOpen(record) }.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = AccentBright, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(7.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${if (record.kind == MediaDownloadKind.VIDEO) "Episode" else "Chapter"} ${record.itemNumber}", color = White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        if (record.itemTitle.isNotBlank()) Text(record.itemTitle, color = Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(formatBytes(record.downloadedBytes), color = Muted, fontSize = 9.sp)
                }
            }
        }
    }
}

@Composable
private fun ImportedMediaRow(item: OfflineLocalMedia, onClick: () -> Unit, onRemove: () -> Unit) {
    val icon = when (item.kind) {
        OfflineImportKind.ANIME_VIDEO -> Icons.Rounded.Movie
        else -> Icons.AutoMirrored.Rounded.MenuBook
    }
    val detail = when (item.kind) {
        OfflineImportKind.ANIME_VIDEO -> "Local video · ${formatBytes(item.sizeBytes)}"
        OfflineImportKind.MANGA_FOLDER -> "Manga folder · image pages"
        OfflineImportKind.MANGA_PAGES -> "${item.displayName} · ${formatBytes(item.sizeBytes)}"
        OfflineImportKind.MANGA_ARCHIVE -> "CBZ / ZIP · ${formatBytes(item.sizeBytes)}"
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Surface).border(1.dp, Line, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick).padding(start = 12.dp, end = 5.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(AccentShadow.copy(alpha = 0.35f), SurfaceRaised))), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = AccentBright, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, color = Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onRemove, modifier = Modifier.size(38.dp)) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove from local library", tint = Muted, modifier = Modifier.size(18.dp))
        }
        Icon(Icons.Rounded.PlayArrow, contentDescription = "Open", tint = AccentBright, modifier = Modifier.padding(end = 4.dp).size(18.dp))
    }
}

@Composable
private fun SearchBox(query: String, onQuery: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Surface).border(1.dp, Line, RoundedCornerShape(16.dp)).padding(horizontal = 13.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = Muted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(9.dp))
        BasicTextField(
            value = query,
            onValueChange = onQuery,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            textStyle = TextStyle(color = White, fontSize = 12.sp),
            cursorBrush = Brush.linearGradient(listOf(AccentBright, AccentBase)),
            decorationBox = { inner ->
                Box {
                    if (query.isEmpty()) Text("Search your offline library", color = Muted, fontSize = 12.sp)
                    inner()
                }
            },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ImportAction(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(AccentBase.copy(alpha = 0.26f), SurfaceRaised)))
            .border(1.dp, AccentBright.copy(alpha = 0.28f), RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = AccentBright, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(7.dp))
        Text(title, color = White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.width(4.dp))
        Icon(Icons.Rounded.Add, contentDescription = null, tint = AccentBright, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun CompactFolderAction(onClick: () -> Unit) {
    Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(SurfaceRaised).border(1.dp, Line, RoundedCornerShape(14.dp)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.FolderOpen, contentDescription = "Choose manga folder", tint = AccentBright, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun LocalCountTile(title: String, detail: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Row(modifier.clip(RoundedCornerShape(17.dp)).background(Surface).border(1.dp, Line, RoundedCornerShape(17.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = AccentBright, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(title, color = White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(detail, color = Muted, fontSize = 8.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SectionHeading(title: String, count: String) {
    Row(Modifier.fillMaxWidth().padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp, modifier = Modifier.weight(1f))
        Text(count, color = AccentBright, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun EmptyLocalCard(onAddAnime: () -> Unit, onAddManga: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(21.dp)).background(Surface).border(1.dp, Line, RoundedCornerShape(21.dp)).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = AccentBright, modifier = Modifier.size(30.dp))
        Spacer(Modifier.height(9.dp))
        Text("Start with your own files", color = White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text("Select videos, page images, a CBZ, or a manga folder. Crimson Touch keeps the originals where they are.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
        Spacer(Modifier.height(13.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ImportAction("Anime", Icons.Rounded.Movie, onAddAnime)
            ImportAction("Manga", Icons.AutoMirrored.Rounded.MenuBook, onAddManga)
        }
    }
}

@Composable
private fun EmptyDownloadsCard(isAnime: Boolean, onImport: () -> Unit, onFolder: (() -> Unit)?) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(21.dp)).background(Surface).border(1.dp, Line, RoundedCornerShape(21.dp)).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(if (isAnime) Icons.Rounded.Movie else Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = AccentBright, modifier = Modifier.size(30.dp))
        Spacer(Modifier.height(8.dp))
        Text(if (isAnime) "Nothing saved for offline yet" else "Your manga library is ready", color = White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(if (isAnime) "Downloaded episodes from Crimson Touch and your imported videos will appear here." else "Downloaded chapters from Crimson Touch and your local manga will appear here.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
        Spacer(Modifier.height(12.dp))
        ImportAction(if (isAnime) "Choose video files" else "Choose manga files", if (isAnime) Icons.Rounded.Movie else Icons.AutoMirrored.Rounded.MenuBook, onImport)
        if (!isAnime && onFolder != null) {
            Spacer(Modifier.height(7.dp))
            Text("or choose a folder", Modifier.clip(CircleShape).clickable(onClick = onFolder).padding(horizontal = 10.dp, vertical = 6.dp), color = AccentBright, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun EmptySearchCard() {
    Text("No local titles match that search.", Modifier.fillMaxWidth().padding(vertical = 22.dp), color = Muted, fontSize = 12.sp)
}

@Composable
private fun CompactNotice(message: String) {
    Text(message, Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Surface).border(1.dp, Line, RoundedCornerShape(16.dp)).padding(14.dp), color = Muted, fontSize = 11.sp)
}

@Composable
private fun ChoiceRow(title: String, detail: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(SurfaceRaised).clickable(onClick = onClick).padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = AccentBright, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(detail, color = Muted, fontSize = 10.sp)
        }
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = Muted, modifier = Modifier.size(16.dp))
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes <= 0L -> "Size unavailable"
    bytes < 1_000_000L -> "${(bytes / 1_000f).toInt()} KB"
    bytes < 1_000_000_000L -> String.format(Locale.getDefault(), "%.1f MB", bytes / 1_000_000f)
    else -> String.format(Locale.getDefault(), "%.1f GB", bytes / 1_000_000_000f)
}
