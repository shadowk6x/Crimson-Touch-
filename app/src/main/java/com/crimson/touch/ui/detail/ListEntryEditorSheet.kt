package com.crimson.touch.ui.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crimson.touch.core.model.FuzzyDate
import com.crimson.touch.core.model.MediaListEntry
import com.crimson.touch.core.model.MediaListStatus
import com.crimson.touch.core.model.UserProgress
import com.crimson.touch.core.network.anilist.AniListApi
import com.crimson.touch.core.network.anilist.AniListResult
import com.crimson.touch.core.repository.LibraryEntry
import com.crimson.touch.core.repository.LibraryStateHolder
import com.crimson.touch.core.ui.shell.DetailIcons
import com.crimson.touch.core.ui.theme.rememberReducedMotionFloat
import com.crimson.touch.ui.auth.toDisplayMessage
import com.crimson.touch.ui.model.MediaKind
import com.crimson.touch.ui.model.TitleCard
import com.crimson.touch.ui.model.toMedia
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

private val EditorWhite = Color.White
private val EditorBackground = Color.Black
private val EditorCard = Color.Black
private val EditorLine = EditorWhite.copy(alpha = 0.22f)
private val EditorError = EditorWhite

@Composable
private fun editorAccentColor() = MaterialTheme.colorScheme.tertiary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ListEntryEditorSheet(
    title: TitleCard,
    anilistToken: String,
    libraryStateHolder: LibraryStateHolder?,
    onDismiss: () -> Unit,
    onSaveSuccess: () -> Unit
) {
    val mediaId = title.anilistId ?: 0L
    val api = remember { AniListApi() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val existingLocal = remember(mediaId, libraryStateHolder) {
        libraryStateHolder?.state?.value?.allEntries?.firstOrNull { it.media.anilistId == mediaId }
    }

    var isLoading by remember(mediaId) { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    var entryLoaded by remember(mediaId) { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var errorMessage by remember(mediaId) { mutableStateOf<String?>(null) }
    var entryId by remember(mediaId) { mutableStateOf<Long?>(null) }
    var status by remember(mediaId) { mutableStateOf(MediaListStatus.PLANNING) }
    var statusMenuExpanded by remember { mutableStateOf(false) }
    var progressText by remember(mediaId) { mutableStateOf("0") }
    var volumeProgressText by remember(mediaId) { mutableStateOf("") }
    var scoreText by remember(mediaId) { mutableStateOf("") }
    var startedDateText by remember(mediaId) { mutableStateOf("") }
    var completedDateText by remember(mediaId) { mutableStateOf("") }
    var repeatText by remember(mediaId) { mutableStateOf("0") }
    var priorityText by remember(mediaId) { mutableStateOf("0") }
    var notesText by remember(mediaId) { mutableStateOf("") }
    var isPrivate by remember(mediaId) { mutableStateOf(false) }
    var hiddenFromStatusLists by remember(mediaId) { mutableStateOf(false) }
    var hideInHomeScreen by remember(mediaId) { mutableStateOf(existingLocal?.hideInHomeScreen ?: false) }
    var customListNames by remember(mediaId) { mutableStateOf(emptyList<String>()) }
    var selectedCustomLists by remember(mediaId) { mutableStateOf(emptySet<String>()) }
    var listOptionsLoaded by remember(mediaId) { mutableStateOf(false) }
    var preservedCustomLists by remember(mediaId) { mutableStateOf(emptyList<String>()) }
    var advancedScoringNames by remember(mediaId) { mutableStateOf(emptyList<String>()) }
    var advancedScoreTexts by remember(mediaId) { mutableStateOf(emptyList<String>()) }
    var preservedAdvancedScores by remember(mediaId) { mutableStateOf(emptyMap<String, Float>()) }
    var detailsExpanded by remember(mediaId) { mutableStateOf(false) }
    var customListsExpanded by remember(mediaId) { mutableStateOf(false) }
    var advancedScoresExpanded by remember(mediaId) { mutableStateOf(false) }
    var visibilityExpanded by remember(mediaId) { mutableStateOf(false) }

    val maxProgress = title.count?.takeIf { it > 0 }
        ?: if (title.kind == MediaKind.Anime) title.rawMedia?.episodes else title.rawMedia?.chapters
    val maxVolumes = title.rawMedia?.volumes

    fun incrementMainProgress() {
        val current = progressText.toIntOrNull() ?: 0
        val next = if (maxProgress != null && maxProgress > 0) {
            (current + 1).coerceAtMost(maxProgress)
        } else {
            current + 1
        }
        if (next <= current) return

        progressText = next.toString()
        if (status == MediaListStatus.PLANNING) {
            status = MediaListStatus.CURRENT
            if (startedDateText.isBlank()) startedDateText = editorTodayText()
        }
        if (maxProgress != null && maxProgress > 0 && next >= maxProgress) {
            status = MediaListStatus.COMPLETED
            if (startedDateText.isBlank()) startedDateText = editorTodayText()
            if (completedDateText.isBlank()) completedDateText = editorTodayText()
        }
    }

    fun decrementMainProgress() {
        progressText = ((progressText.toIntOrNull() ?: 0) - 1).coerceAtLeast(0).toString()
    }

    LaunchedEffect(mediaId, anilistToken) {
        isLoading = true
        entryLoaded = false
        errorMessage = null
        if (mediaId <= 0L || anilistToken.isBlank()) {
            errorMessage = "This title is missing a valid AniList ID or signed-in account."
            isLoading = false
            return@LaunchedEffect
        }

        when (val optionsResult = api.getAuthenticatedListOptions(anilistToken)) {
            is AniListResult.Success -> {
                listOptionsLoaded = true
                val options = optionsResult.value
                customListNames = if (title.kind == MediaKind.Anime) options.animeCustomLists else options.mangaCustomLists
                advancedScoringNames = if (title.kind == MediaKind.Anime && options.animeAdvancedScoringEnabled) options.animeAdvancedScoring
                    else if (title.kind == MediaKind.Manga && options.mangaAdvancedScoringEnabled) options.mangaAdvancedScoring
                    else emptyList()
            }
            is AniListResult.Failure -> Unit
        }
        advancedScoreTexts = advancedScoringNames.map { "" }

        when (val result = api.getMediaListEntry(anilistToken, mediaId)) {
            is AniListResult.Success -> {
                entryLoaded = true
                val entry = result.value
                if (entry != null) {
                    entryId = entry.id.takeIf { it > 0L }
                    status = entry.status ?: MediaListStatus.PLANNING
                    progressText = entry.progress.toString()
                    volumeProgressText = entry.progressVolumes?.toString().orEmpty()
                    scoreText = entry.score?.editorScoreText().orEmpty()
                    startedDateText = entry.startedAt.editorDateText()
                    completedDateText = entry.completedAt.editorDateText()
                    repeatText = entry.repeat.toString()
                    priorityText = entry.priority.toString()
                    notesText = entry.notes.orEmpty()
                    isPrivate = entry.isPrivate
                    hiddenFromStatusLists = entry.hiddenFromStatusLists
                    selectedCustomLists = entry.customLists.toSet()
                    preservedCustomLists = entry.customLists
                    // AniList returns advanced scores as an ordered array. The API parser
                    // keeps those positions as numeric keys, so resolve by setting name
                    // first and array position second.
                    advancedScoreTexts = advancedScoringNames.mapIndexed { index, scoreName ->
                        (entry.advancedScores[scoreName] ?: entry.advancedScores[index.toString()])
                            ?.editorAdvancedScoreText().orEmpty()
                    }
                    preservedAdvancedScores = entry.advancedScores
                } else {
                    entryId = null
                    status = MediaListStatus.PLANNING
                    progressText = "0"
                    volumeProgressText = ""
                    scoreText = ""
                    startedDateText = ""
                    completedDateText = ""
                    repeatText = "0"
                    priorityText = "0"
                    notesText = ""
                    isPrivate = false
                    hiddenFromStatusLists = false
                    selectedCustomLists = emptySet()
                    preservedCustomLists = emptyList()
                    advancedScoreTexts = advancedScoringNames.map { "" }
                    preservedAdvancedScores = emptyMap()
                }
            }
            is AniListResult.Failure -> errorMessage = result.error.toDisplayMessage()
        }
        isLoading = false
    }

    CompositionLocalProvider(LocalOverscrollFactory provides null) {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            sheetGesturesEnabled = true,
            containerColor = EditorBackground,
            scrimColor = Color.Black.copy(alpha = 0.78f),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .width(38.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(EditorLine)
                    )
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.94f)
                    .padding(horizontal = 14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(EditorCard)
                            .border(1.dp, EditorLine.copy(alpha = 0.72f), RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(DetailIcons.Layers, contentDescription = null, tint = editorAccentColor(), modifier = Modifier.size(20.dp))
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 10.dp, end = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text("List Editor", color = EditorWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(
                            title.title,
                            color = EditorWhite,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(EditorCard)
                            .border(1.dp, EditorLine.copy(alpha = 0.72f), CircleShape)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(DetailIcons.Close, contentDescription = "Close editor", tint = EditorWhite, modifier = Modifier.size(16.dp))
                    }
                }

                SilverSweepRule(Modifier.padding(bottom = 7.dp))

                if (isLoading) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = editorAccentColor(), strokeWidth = 2.dp, modifier = Modifier.size(30.dp))
                    }
                } else {
                    val noBounceNestedScrollConnection = remember {
                        object : NestedScrollConnection {
                            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                                return available
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .nestedScroll(noBounceNestedScrollConnection)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                    errorMessage?.let { message ->
                        Text(
                            message,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(15.dp))
                                .background(Color.Black)
                                .border(1.dp, EditorLine, RoundedCornerShape(15.dp))
                                .padding(10.dp),
                            color = EditorError,
                            fontSize = 12.sp
                        )
                    }

                    Box {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(EditorCard)
                                .border(1.dp, EditorLine.copy(alpha = 0.78f), RoundedCornerShape(18.dp))
                                .clickable { statusMenuExpanded = true }
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                        ) {
                            Text("STATUS", color = EditorWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                            Row(
                                modifier = Modifier.padding(top = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    status.editorLabel(title.kind),
                                    modifier = Modifier.weight(1f),
                                    color = EditorWhite,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Icon(DetailIcons.ChevronDown, contentDescription = "Choose status", tint = editorAccentColor(), modifier = Modifier.size(18.dp))
                            }
                        }
                        DropdownMenu(expanded = statusMenuExpanded, onDismissRequest = { statusMenuExpanded = false }) {
                            MediaListStatus.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.editorLabel(title.kind)) },
                                    onClick = {
                                        status = option
                                        if (option == MediaListStatus.COMPLETED) {
                                            maxProgress?.takeIf { it > 0 }?.let { progressText = it.toString() }
                                            if (completedDateText.isBlank()) completedDateText = editorTodayText()
                                            if (startedDateText.isBlank()) startedDateText = editorTodayText()
                                        } else if (option == MediaListStatus.CURRENT && startedDateText.isBlank()) {
                                            startedDateText = editorTodayText()
                                        }
                                        statusMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    if (title.kind == MediaKind.Anime) {
                        ProgressEditorCard(
                            label = "EPISODE PROGRESS",
                            value = progressText,
                            maxValue = maxProgress,
                            onValueChange = { progressText = it },
                            modifier = Modifier.fillMaxWidth(),
                            onIncrement = { incrementMainProgress() },
                            onDecrement = { decrementMainProgress() }
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ProgressEditorCard(
                                label = "CHAPTERS",
                                value = progressText,
                                maxValue = maxProgress,
                                onValueChange = { progressText = it },
                                modifier = Modifier.weight(1f),
                                onIncrement = { incrementMainProgress() },
                                onDecrement = { decrementMainProgress() }
                            )
                            ProgressEditorCard(
                                label = "VOLUMES",
                                value = volumeProgressText,
                                maxValue = maxVolumes,
                                onValueChange = { volumeProgressText = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    EditorCard {
                        Text("SCORE", color = EditorWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                        Row(
                            modifier = Modifier.padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            Icon(DetailIcons.Star, contentDescription = null, tint = editorAccentColor(), modifier = Modifier.size(22.dp))
                            OutlinedTextField(
                                value = scoreText,
                                onValueChange = { value -> scoreText = value.filter(Char::isDigit).take(3) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                placeholder = { Text("Not rated", color = EditorWhite) },
                                suffix = { Text("/ 100", color = EditorWhite, fontSize = 12.sp) },
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = editorFieldColors()
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        SectionCaption("DATES")
                        DateEditorCard("Started", startedDateText, { startedDateText = it })
                        DateEditorCard("Completed", completedDateText, { completedDateText = it })
                    }

                    ExpandableEditorSection(
                        title = "DETAILS",
                        expanded = detailsExpanded,
                        onToggle = { detailsExpanded = !detailsExpanded }
                    ) {
                        EditorCard {
                            Text("TOTAL REPEATS", color = EditorWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                            OutlinedTextField(
                                value = repeatText,
                                onValueChange = { repeatText = it.filter(Char::isDigit) },
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                singleLine = true,
                                placeholder = { Text("0", color = EditorWhite) },
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = editorFieldColors()
                            )
                        }
                        EditorCard {
                            Text("PLANNING PRIORITY", color = EditorWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                            OutlinedTextField(
                                value = priorityText,
                                onValueChange = { priorityText = it.filter(Char::isDigit).take(3) },
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                singleLine = true,
                                placeholder = { Text("0", color = EditorWhite) },
                                suffix = { Text("0–255", color = EditorWhite, fontSize = 12.sp) },
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = editorFieldColors()
                            )
                        }
                        EditorCard {
                            Text("NOTE", color = EditorWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                            OutlinedTextField(
                                value = notesText,
                                onValueChange = { notesText = it.take(6000) },
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                minLines = 3,
                                maxLines = 5,
                                placeholder = { Text("Add a note about this title", color = EditorWhite) },
                                shape = RoundedCornerShape(14.dp),
                                colors = editorFieldColors()
                            )
                        }
                    }

                    if (customListNames.isNotEmpty()) {
                        ExpandableEditorSection(
                            title = "CUSTOM LISTS",
                            expanded = customListsExpanded,
                            onToggle = { customListsExpanded = !customListsExpanded }
                        ) {
                            customListNames.forEach { listName ->
                                VisibilityEditorRow(
                                    title = listName,
                                    description = "Include this title in your AniList custom list",
                                    checked = listName in selectedCustomLists,
                                    onCheckedChange = { enabled ->
                                        selectedCustomLists = if (enabled) selectedCustomLists + listName else selectedCustomLists - listName
                                    }
                                )
                            }
                        }
                    }

                    if (advancedScoringNames.isNotEmpty()) {
                        ExpandableEditorSection(
                            title = "ADVANCED SCORES",
                            expanded = advancedScoresExpanded,
                            onToggle = { advancedScoresExpanded = !advancedScoresExpanded }
                        ) {
                            advancedScoringNames.forEachIndexed { index, scoreName ->
                                EditorCard {
                                    Text(scoreName.uppercase(Locale.ROOT), color = EditorWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                                    OutlinedTextField(
                                        value = advancedScoreTexts.getOrNull(index).orEmpty(),
                                        onValueChange = { value ->
                                            advancedScoreTexts = advancedScoreTexts.toMutableList().also { values ->
                                                while (values.size <= index) values.add("")
                                                values[index] = value.filter { it.isDigit() || it == '.' }.take(6)
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                        singleLine = true,
                                        placeholder = { Text("Not rated", color = EditorWhite) },
                                        suffix = { Text("/ 100", color = EditorWhite, fontSize = 12.sp) },
                                        shape = RoundedCornerShape(14.dp),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        colors = editorFieldColors()
                                    )
                                }
                            }
                        }
                    }

                    ExpandableEditorSection(
                        title = "VISIBILITY",
                        expanded = visibilityExpanded,
                        onToggle = { visibilityExpanded = !visibilityExpanded }
                    ) {
                        VisibilityEditorRow(
                            title = "Private entry",
                            description = "Keep this AniList entry private",
                            checked = isPrivate,
                            onCheckedChange = { isPrivate = it }
                        )
                        VisibilityEditorRow(
                            title = "Hide from home",
                            description = "Keep this title out of Home continue rows",
                            checked = hideInHomeScreen,
                            onCheckedChange = { hideInHomeScreen = it }
                        )
                        VisibilityEditorRow(
                            title = "Hide from status lists",
                            description = "Hide this entry from public list views",
                            checked = hiddenFromStatusLists,
                            onCheckedChange = { hiddenFromStatusLists = it }
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (entryId != null) {
                        OutlinedButton(
                            onClick = { showDeleteConfirmation = true },
                            enabled = !isSaving && !isDeleting,
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(15.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, EditorLine),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = EditorWhite)
                        ) {
                            Text(if (isDeleting) "Deleting…" else "Delete", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Button(
                        enabled = entryLoaded && !isLoading && !isSaving && !isDeleting,
                        onClick = {
                            val parsedProgress = progressText.toIntOrNull()
                            val parsedVolumes = volumeProgressText.takeIf(String::isNotBlank)?.toIntOrNull()
                            val parsedScore = scoreText.takeIf(String::isNotBlank)?.toFloatOrNull()
                            val parsedRepeats = repeatText.toIntOrNull()
                            val parsedPriority = priorityText.toIntOrNull()
                            val parsedAdvancedScores = advancedScoreTexts.map { value -> value.takeIf(String::isNotBlank)?.toFloatOrNull() }
                            val startedAt = runCatching { parseEditorDate(startedDateText) }
                            val completedAt = runCatching { parseEditorDate(completedDateText) }
                            when {
                                parsedProgress == null || parsedProgress < 0 -> errorMessage = "Enter a valid progress value."
                                maxProgress != null && maxProgress > 0 && parsedProgress > maxProgress -> errorMessage = "Progress cannot be greater than $maxProgress."
                                volumeProgressText.isNotBlank() && (parsedVolumes == null || parsedVolumes < 0) -> errorMessage = "Enter a valid volume count."
                                parsedVolumes != null && maxVolumes != null && maxVolumes > 0 && parsedVolumes > maxVolumes -> errorMessage = "Volumes cannot be greater than $maxVolumes."
                                scoreText.isNotBlank() && (parsedScore == null || parsedScore !in 0f..100f) -> errorMessage = "Score must be between 0 and 100."
                                parsedRepeats == null || parsedRepeats !in 0..1000 -> errorMessage = "Repeat count must be between 0 and 1000."
                                parsedPriority == null || parsedPriority !in 0..255 -> errorMessage = "Priority must be between 0 and 255."
                                advancedScoreTexts.indices.any { index ->
                                    val value = parsedAdvancedScores.getOrNull(index)
                                    advancedScoreTexts[index].isNotBlank() && (value == null || value !in 0f..100f)
                                } -> errorMessage = "Advanced scores must be between 0 and 100."
                                startedAt.isFailure -> errorMessage = startedAt.exceptionOrNull()?.message ?: "Check the started date."
                                completedAt.isFailure -> errorMessage = completedAt.exceptionOrNull()?.message ?: "Check the completed date."
                                else -> scope.launch {
                                    isSaving = true
                                    errorMessage = null
                                    val requestedEntry = MediaListEntry(
                                        id = entryId ?: 0L,
                                        mediaId = mediaId,
                                        status = status,
                                        score = parsedScore,
                                        progress = parsedProgress,
                                        progressVolumes = parsedVolumes,
                                        repeat = parsedRepeats,
                                        isPrivate = isPrivate,
                                        notes = notesText.takeIf(String::isNotBlank),
                                        hiddenFromStatusLists = hiddenFromStatusLists,
                                        priority = parsedPriority ?: 0,
                                        customLists = if (listOptionsLoaded) customListNames.filter { it in selectedCustomLists } else preservedCustomLists,
                                        advancedScores = if (advancedScoringNames.isNotEmpty()) {
                                            if (advancedScoreTexts.any(String::isNotBlank)) {
                                                advancedScoringNames.mapIndexed { index, name -> name to (parsedAdvancedScores.getOrNull(index) ?: 0f) }.toMap()
                                            } else emptyMap()
                                        } else preservedAdvancedScores,
                                        startedAt = startedAt.getOrThrow(),
                                        completedAt = completedAt.getOrThrow()
                                    )
                                    when (val result = api.saveFullMediaListEntry(anilistToken, requestedEntry)) {
                                        is AniListResult.Success -> {
                                            val saved = result.value
                                            val media = (title.rawMedia ?: title.toMedia()).copy(
                                                anilistId = mediaId,
                                                userProgress = UserProgress(
                                                    progress = saved.progress,
                                                    status = saved.status ?: status,
                                                    score = saved.score,
                                                    customLists = saved.customLists,
                                                    isFavorite = title.rawMedia?.userProgress?.isFavorite ?: false
                                                )
                                            )
                                            libraryStateHolder?.saveFullEntryLocally(
                                                LibraryEntry(
                                                    media = media,
                                                    currentProgress = saved.progress,
                                                    maxProgress = maxProgress,
                                                    status = saved.status ?: status,
                                                    volumeProgress = saved.progressVolumes ?: 0,
                                                    maxVolumes = maxVolumes,
                                                    score = saved.score,
                                                    startedAtEpoch = saved.startedAt.toEditorEpochMillis(),
                                                    completedAtEpoch = saved.completedAt.toEditorEpochMillis(),
                                                    totalRepeats = saved.repeat,
                                                    note = saved.notes.orEmpty(),
                                                    isPrivate = saved.isPrivate,
                                                    hideInHomeScreen = hideInHomeScreen
                                                )
                                            )
                                            onSaveSuccess()
                                            onDismiss()
                                        }
                                        is AniListResult.Failure -> {
                                            errorMessage = result.error.toDisplayMessage()
                                            isSaving = false
                                        }
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1.35f)
                            .height(46.dp)
                            .border(1.dp, editorAccentColor().copy(alpha = 0.72f), RoundedCornerShape(15.dp)),
                        shape = RoundedCornerShape(15.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EditorBackground, contentColor = EditorWhite)
                    ) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            if (isSaving) {
                                CircularProgressIndicator(color = EditorWhite, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else {
                                Text("Save changes", fontWeight = FontWeight.Bold)
                            }
                            SilverShimmerOverlay()
                        }
                    }
                }
            }
        }
        }
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { if (!isDeleting) showDeleteConfirmation = false },
            title = { Text("Remove from your list?", color = EditorWhite) },
            text = { Text("This removes the AniList entry for ${title.title}.", color = EditorWhite) },
            confirmButton = {
                TextButton(
                    enabled = !isDeleting,
                    onClick = {
                        val id = entryId ?: return@TextButton
                        scope.launch {
                            isDeleting = true
                            errorMessage = null
                            when (val result = api.deleteMediaListEntry(anilistToken, id)) {
                                is AniListResult.Success -> {
                                    libraryStateHolder?.removeEntryLocally(mediaId)
                                    onSaveSuccess()
                                    onDismiss()
                                }
                                is AniListResult.Failure -> {
                                    errorMessage = result.error.toDisplayMessage()
                                    isDeleting = false
                                    showDeleteConfirmation = false
                                }
                            }
                        }
                    }
                ) { Text(if (isDeleting) "Removing…" else "Remove", color = EditorError) }
            },
            dismissButton = {
                TextButton(enabled = !isDeleting, onClick = { showDeleteConfirmation = false }) {
                    Text("Cancel", color = EditorWhite)
                }
            },
            containerColor = EditorCard
        )
    }
}

@Composable
private fun ProgressEditorCard(
    label: String,
    value: String,
    maxValue: Int?,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    onIncrement: (() -> Unit)? = null,
    onDecrement: (() -> Unit)? = null
) {
    EditorCard(modifier) {
        Text(label, color = EditorWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
        Row(
            modifier = Modifier.padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = { onValueChange(it.filter(Char::isDigit)) },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text("0", color = EditorWhite) },
                suffix = { Text("/ ${maxValue?.takeIf { it > 0 } ?: "?"}", color = EditorWhite, fontSize = 11.sp) },
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = editorFieldColors()
            )
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                CounterButton("+", "Increase $label") {
                    val current = value.toIntOrNull() ?: 0
                    val next = current + 1
                    if (onIncrement != null) {
                        onIncrement()
                    } else {
                        onValueChange(if (maxValue != null && maxValue > 0) next.coerceAtMost(maxValue).toString() else next.toString())
                    }
                }
                CounterButton("−", "Decrease $label") {
                    if (onDecrement != null) {
                        onDecrement()
                    } else {
                        onValueChange(((value.toIntOrNull() ?: 0) - 1).coerceAtLeast(0).toString())
                    }
                }
            }
        }
    }
}

@Composable
private fun CounterButton(label: String, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(Color.Black)
            .border(1.dp, EditorLine.copy(alpha = 0.8f), RoundedCornerShape(11.dp))
            .semantics { contentDescription = description }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = EditorWhite, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun DateEditorCard(label: String, value: String, onValueChange: (String) -> Unit) {
    EditorCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label.uppercase(Locale.ROOT), color = EditorWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
        Text("Optional date", color = EditorWhite, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 2.dp))
            }
            TextButton(onClick = { onValueChange(editorTodayText()) }) { Text("Today", color = editorAccentColor(), fontSize = 11.sp) }
            TextButton(onClick = { onValueChange("") }) { Text("Clear", color = EditorWhite, fontSize = 11.sp) }
        }
        OutlinedTextField(
            value = value,
            onValueChange = { onValueChange(formatEditorDateInput(it)) },
            modifier = Modifier.fillMaxWidth().padding(top = 5.dp),
            singleLine = true,
            placeholder = { Text("YYYY-MM-DD", color = EditorWhite) },
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = editorFieldColors()
        )
    }
}

@Composable
private fun VisibilityEditorRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(EditorCard)
            .border(1.dp, EditorLine.copy(alpha = 0.78f), RoundedCornerShape(15.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = EditorWhite, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(description, color = EditorWhite, fontSize = 10.sp, lineHeight = 14.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = EditorWhite,
                checkedBorderColor = EditorWhite,
                uncheckedThumbColor = EditorWhite,
                uncheckedTrackColor = Color.Black,
                uncheckedBorderColor = EditorLine
            )
        )
    }
}

@Composable
private fun EditorCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(EditorCard)
            .border(1.dp, EditorLine.copy(alpha = 0.78f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        content = content
    )
}

@Composable
private fun SilverSweepRule(modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.tertiary
    val accentHighlight = MaterialTheme.colorScheme.tertiary
    val phase = rememberReducedMotionFloat(
        initialValue = 0f,
        targetValue = 1f,
        durationMillis = 2400,
        easing = LinearEasing,
        repeatMode = RepeatMode.Restart,
        label = "list-editor-silver-rule-phase",
    )

    Canvas(modifier.fillMaxWidth().height(2.dp)) {
        drawRect(color = EditorWhite.copy(alpha = 0.12f))
        val bandWidth = size.width * 0.42f
        val bandStart = -bandWidth + ((size.width + bandWidth) * phase)
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    accent.copy(alpha = 0.68f),
                    accentHighlight,
                    accent.copy(alpha = 0.68f),
                    Color.Transparent
                ),
                start = Offset(bandStart, 0f),
                end = Offset(bandStart + bandWidth, size.height)
            ),
            size = size
        )
    }
}

@Composable
private fun BoxScope.SilverShimmerOverlay() {
    val accentHighlight = MaterialTheme.colorScheme.tertiary
    val phase = rememberReducedMotionFloat(
        initialValue = 0f,
        targetValue = 1f,
        durationMillis = 2100,
        easing = LinearEasing,
        repeatMode = RepeatMode.Restart,
        label = "list-editor-save-sheen-phase",
    )

    Canvas(Modifier.matchParentSize().clip(RoundedCornerShape(17.dp))) {
        val bandWidth = size.width * 0.36f
        val bandStart = -bandWidth + ((size.width + bandWidth) * phase)
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    accentHighlight.copy(alpha = 0.025f),
                    accentHighlight.copy(alpha = 0.16f),
                    accentHighlight.copy(alpha = 0.025f),
                    Color.Transparent
                ),
                start = Offset(bandStart, 0f),
                end = Offset(bandStart + bandWidth, size.height)
            ),
            size = size
        )
    }
}

@Composable
private fun SectionCaption(text: String) {
    Text(
        text,
        modifier = Modifier.padding(start = 2.dp),
        color = editorAccentColor(),
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.6.sp
    )
}

@Composable
private fun ExpandableEditorSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(EditorCard)
                .border(1.dp, EditorLine.copy(alpha = 0.78f), RoundedCornerShape(14.dp))
                .clickable(onClick = onToggle)
                .padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                title,
                modifier = Modifier.weight(1f),
                color = editorAccentColor(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp
            )
            Text(
                if (expanded) "Hide" else "Show",
                color = EditorWhite.copy(alpha = 0.72f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.width(7.dp))
            Text(if (expanded) "−" else "+", color = editorAccentColor(), fontSize = 17.sp, lineHeight = 18.sp)
        }
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
        }
    }
}

@Composable
private fun editorFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = EditorWhite,
    unfocusedBorderColor = EditorLine.copy(alpha = 0.85f),
    focusedContainerColor = Color.Black,
    unfocusedContainerColor = Color.Black,
    focusedTextColor = EditorWhite,
    unfocusedTextColor = EditorWhite,
    cursorColor = editorAccentColor()
)

private fun MediaListStatus.editorLabel(kind: MediaKind): String = when (this) {
    MediaListStatus.CURRENT -> if (kind == MediaKind.Anime) "Watching" else "Reading"
    MediaListStatus.PLANNING -> "Planning"
    MediaListStatus.COMPLETED -> "Completed"
    MediaListStatus.DROPPED -> "Dropped"
    MediaListStatus.PAUSED -> "Paused"
    MediaListStatus.REPEATING -> if (kind == MediaKind.Anime) "Rewatching" else "Rereading"
}

private fun Float.editorScoreText(): String = roundToInt().toString()

private fun Float.editorAdvancedScoreText(): String = toString().removeSuffix(".0")

private fun FuzzyDate?.editorDateText(): String = when {
    this == null || year == null -> ""
    month == null -> year.toString()
    day == null -> "%04d-%02d".format(Locale.ROOT, year, month)
    else -> "%04d-%02d-%02d".format(Locale.ROOT, year, month, day)
}

private fun formatEditorDateInput(value: String): String {
    val digits = value.filter(Char::isDigit).take(8)
    return when {
        digits.length <= 4 -> digits
        digits.length <= 6 -> "${digits.take(4)}-${digits.drop(4)}"
        else -> "${digits.take(4)}-${digits.substring(4, 6)}-${digits.drop(6)}"
    }
}

private fun parseEditorDate(value: String): FuzzyDate? {
    if (value.isBlank()) return null
    val parts = value.split('-')
    require(parts.size in 1..3 && parts.all(String::isNotBlank)) { "Enter a date as YYYY, YYYY-MM, or YYYY-MM-DD." }
    require(parts[0].length == 4) { "Enter a four-digit year." }
    val year = parts[0].toIntOrNull()?.takeIf { it in 1..9999 } ?: error("Enter a valid year.")
    val month = parts.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1..12 }
    if (parts.size > 1 && month == null) error("Month must be between 1 and 12.")
    val day = parts.getOrNull(2)?.toIntOrNull()
    if (parts.size > 2 && day == null) error("Enter a valid day.")
    if (day != null) {
        require(month != null) { "Include a month before the day." }
        val calendar = GregorianCalendar(TimeZone.getTimeZone("UTC"), Locale.ROOT).apply {
            isLenient = false
            clear()
            set(year, month - 1, day)
        }
        runCatching { calendar.timeInMillis }.getOrElse { error("That date is not valid.") }
    }
    return FuzzyDate(year = year, month = month, day = day)
}

private fun editorTodayText(): String = GregorianCalendar.getInstance().let { calendar ->
    "%04d-%02d-%02d".format(Locale.ROOT, calendar.get(GregorianCalendar.YEAR), calendar.get(GregorianCalendar.MONTH) + 1, calendar.get(GregorianCalendar.DAY_OF_MONTH))
}

private fun editorDateFromEpoch(epochMillis: Long?): String = epochMillis?.let {
    val calendar = GregorianCalendar(TimeZone.getTimeZone("UTC"), Locale.ROOT).apply { timeInMillis = it }
    "%04d-%02d-%02d".format(Locale.ROOT, calendar.get(GregorianCalendar.YEAR), calendar.get(GregorianCalendar.MONTH) + 1, calendar.get(GregorianCalendar.DAY_OF_MONTH))
}.orEmpty()

private fun FuzzyDate?.toEditorEpochMillis(): Long? {
    val date = this ?: return null
    val year = date.year ?: return null
    val month = date.month ?: return null
    val day = date.day ?: return null
    return runCatching {
        GregorianCalendar(TimeZone.getTimeZone("UTC"), Locale.ROOT).apply {
            isLenient = false
            clear()
            set(year, month - 1, day, 12, 0, 0)
        }.timeInMillis
    }.getOrNull()
}
