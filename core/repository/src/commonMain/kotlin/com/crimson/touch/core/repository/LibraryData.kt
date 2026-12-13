package com.crimson.touch.core.repository

import com.crimson.touch.core.model.Media
import com.crimson.touch.core.model.MediaListStatus
import com.crimson.touch.core.model.MediaType
import com.crimson.touch.core.model.User
import com.crimson.touch.core.model.UserProgress
import com.crimson.touch.core.network.anilist.AniListApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class LibrarySort(val label: String) {
    TITLE_ASC("Title (A → Z)"),
    TITLE_DESC("Title (Z → A)"),
    SCORE_DESC("Score (High → Low)"),
    UPDATED_DESC("Last Updated (New → Old)")
}

data class LibraryStatusTag(
    val id: String,
    val label: String,
    val status: MediaListStatus? = null,
    val isCustom: Boolean = false,
    val customListName: String? = null
) {
    companion object {
        val ANIME_DEFAULT_TAGS = listOf(
            LibraryStatusTag("all", "All"),
            LibraryStatusTag("favourite", "Favourite"),
            LibraryStatusTag("watching", "Watching", MediaListStatus.CURRENT),
            LibraryStatusTag("completed", "Completed", MediaListStatus.COMPLETED),
            LibraryStatusTag("planning", "Planning", MediaListStatus.PLANNING),
            LibraryStatusTag("paused", "Paused", MediaListStatus.PAUSED),
            LibraryStatusTag("dropped", "Dropped", MediaListStatus.DROPPED),
            LibraryStatusTag("rewatching", "Rewatching", MediaListStatus.REPEATING)
        )

        val MANGA_DEFAULT_TAGS = listOf(
            LibraryStatusTag("all", "All"),
            LibraryStatusTag("favourite", "Favourite"),
            LibraryStatusTag("reading", "Reading", MediaListStatus.CURRENT),
            LibraryStatusTag("completed", "Completed", MediaListStatus.COMPLETED),
            LibraryStatusTag("planning", "Planning", MediaListStatus.PLANNING),
            LibraryStatusTag("paused", "Paused", MediaListStatus.PAUSED),
            LibraryStatusTag("dropped", "Dropped", MediaListStatus.DROPPED),
            LibraryStatusTag("rereading", "Rereading", MediaListStatus.REPEATING)
        )
    }
}

data class LibraryEntry(
    val media: Media,
    val currentProgress: Int = 0,
    val maxProgress: Int? = null,
    val status: MediaListStatus? = null,
    val subtitleExtra: String? = null,
    val lastUpdatedEpoch: Long = 0L,
    val volumeProgress: Int = 0,
    val maxVolumes: Int? = null,
    val score: Float? = null,
    val startedAtEpoch: Long? = null,
    val completedAtEpoch: Long? = null,
    val totalRepeats: Int = 0,
    val note: String = "",
    val isPrivate: Boolean = false,
    val hideInHomeScreen: Boolean = false,
    val lastConsumedAtEpoch: Long? = null
) {
    val progressRatio: Float
        get() {
            val max = maxProgress ?: return 0f
            if (max <= 0) return 0f
            return (currentProgress.toFloat() / max.toFloat()).coerceIn(0f, 1f)
        }
}

data class LibraryFilterOptions(
    val format: String? = null, // null = All, or "TV", "Movie", "OVA", "Special", etc.
    val genres: Set<String> = emptySet(),
    val sort: LibrarySort = LibrarySort.UPDATED_DESC
) {
    val hasActiveFilters: Boolean
        get() = format != null || genres.isNotEmpty() || sort != LibrarySort.UPDATED_DESC
}

data class LibraryUiState(
    val kind: MediaType = MediaType.ANIME,
    val statusTags: List<LibraryStatusTag> = LibraryStatusTag.ANIME_DEFAULT_TAGS,
    val selectedStatusTag: LibraryStatusTag = LibraryStatusTag.ANIME_DEFAULT_TAGS.first(),
    val animeCustomLists: List<String> = emptyList(),
    val mangaCustomLists: List<String> = emptyList(),
    val animeFavorites: List<LibraryEntry> = emptyList(),
    val mangaFavorites: List<LibraryEntry> = emptyList(),
    val filterOptions: LibraryFilterOptions = LibraryFilterOptions(),
    val allEntries: List<LibraryEntry> = emptyList(),
    val displayedEntries: List<LibraryEntry> = emptyList(),
    val searchQuery: String = "",
    val isSearchVisible: Boolean = false,
    val isFilterSheetOpen: Boolean = false,
    val isLoading: Boolean = false,
    val userProfile: User? = null, // null when viewing local/own user library, non-null for specific user ID profile
    val errorMessage: String? = null
)

class LibraryStateHolder(
    private val scope: CoroutineScope,
    private val api: AniListApi = AniListApi(),
    private val localStore: LocalLibraryStore? = null
) {
    private val _state = MutableStateFlow(LibraryUiState())
    val state: StateFlow<LibraryUiState> = _state.asStateFlow()
    private var accessToken: String? = null
    private var networkEnabled: Boolean = true
    private var autoSyncEnabled: Boolean = true
    private var libraryRefreshJob: Job? = null
    private var refreshPendingAfterCurrent = false
    private var lastLibraryRefreshStartedAtMillis = 0L

    fun setAccessToken(token: String?) {
        val nextToken = token?.takeIf(String::isNotBlank)
        val tokenChanged = accessToken != nextToken
        if (tokenChanged) {
            libraryRefreshJob?.cancel()
            libraryRefreshJob = null
            refreshPendingAfterCurrent = false
            lastLibraryRefreshStartedAtMillis = 0L
            _state.update { current ->
                val tags = statusTagsFor(current.kind, emptyList(), emptyList())
                current.copy(
                    allEntries = emptyList(),
                    displayedEntries = emptyList(),
                    animeCustomLists = emptyList(),
                    mangaCustomLists = emptyList(),
                    animeFavorites = emptyList(),
                    mangaFavorites = emptyList(),
                    statusTags = tags,
                    selectedStatusTag = tags.first(),
                    isLoading = false,
                    errorMessage = null
                )
            }
        }
        accessToken = nextToken
        val currentToken = accessToken
        if (tokenChanged && currentToken != null && networkEnabled) {
            refreshFromAniList()
            if (autoSyncEnabled && localStore is LocalFirstProgressStore) scope.launch { retryPendingAniList(currentToken) }
        }
    }

    fun setNetworkEnabled(enabled: Boolean) {
        if (networkEnabled == enabled) return
        networkEnabled = enabled
        val currentToken = accessToken
        if (!enabled) {
            libraryRefreshJob?.cancel()
            libraryRefreshJob = null
            refreshPendingAfterCurrent = false
            _state.update { it.copy(isLoading = false) }
        }
        if (enabled && currentToken != null) {
            refreshFromAniList()
            if (autoSyncEnabled && localStore is LocalFirstProgressStore) scope.launch { retryPendingAniList(currentToken) }
        }
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        if (autoSyncEnabled == enabled) return
        autoSyncEnabled = enabled
        val token = accessToken
        if (enabled && networkEnabled && token != null && localStore is LocalFirstProgressStore) {
            scope.launch { retryPendingAniList(token) }
        }
    }

    private suspend fun retryPendingAniList(token: String) {
        if (!autoSyncEnabled || !networkEnabled) return
        val store = localStore as? LocalFirstProgressStore ?: return
        store.getPending().filter { it.providerId == "anilist" }.forEach { update ->
            val title = store.find(update.localId) ?: return@forEach
            val anilistId = title.anilistId ?: return@forEach
            when (api.saveMediaListEntry(token, anilistId, update.status?.name, update.progress ?: title.progress)) {
                is com.crimson.touch.core.network.anilist.AniListResult.Success -> store.remove(update)
                is com.crimson.touch.core.network.anilist.AniListResult.Failure -> Unit
            }
        }
    }

    fun refreshFromAniList(force: Boolean = true) {
        val token = accessToken?.takeIf { networkEnabled } ?: return
        if (libraryRefreshJob?.isActive == true) {
            if (force) refreshPendingAfterCurrent = true
            return
        }
        val now = System.currentTimeMillis()
        if (!force && lastLibraryRefreshStartedAtMillis > 0L &&
            now - lastLibraryRefreshStartedAtMillis < 5 * 60_000L
        ) return
        lastLibraryRefreshStartedAtMillis = now
        refreshPendingAfterCurrent = false
        val refreshJob = scope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            withContext(Dispatchers.IO) {
                val animeDeferred = async { api.getAuthenticatedAnimeLibrary(token) }
                val mangaDeferred = async { api.getAuthenticatedMangaLibrary(token) }
                val optionsDeferred = async {
                    when (val result = api.getAuthenticatedListOptions(token)) {
                        is com.crimson.touch.core.network.anilist.AniListResult.Success -> result.value
                        is com.crimson.touch.core.network.anilist.AniListResult.Failure -> null
                    }
                }
                val favoritesDeferred = async { api.getAuthenticatedFavorites(token) }

                val anime = animeDeferred.await()
                val manga = mangaDeferred.await()
                val options = optionsDeferred.await()
                val favorites = favoritesDeferred.await()

                val localRows = localStore?.getAll().orEmpty()
                val localByAniListId = localRows.mapNotNull { row -> row.anilistId?.let { it to row } }.toMap()
                val pendingAniListByLocalId = (localStore as? PendingTrackerUpdateStore)?.getPending()
                    .orEmpty().filter { it.providerId == "anilist" }.associateBy { it.localId }
                val previousByAniListId = _state.value.allEntries.mapNotNull { entry ->
                    entry.media.anilistId?.let { it to entry }
                }.toMap()
                val remoteEntries = buildList {
                    if (anime is com.crimson.touch.core.network.anilist.AniListResult.Success) addAll(anime.value)
                    if (manga is com.crimson.touch.core.network.anilist.AniListResult.Success) addAll(manga.value)
                }.map { media ->
                    val anilistId = media.anilistId
                    val local = anilistId?.let(localByAniListId::get)
                    val pending = local?.let { pendingAniListByLocalId[it.localId] }
                    val remoteProgress = media.userProgress?.progress ?: 0
                    val remoteUpdatedAt = media.userProgress?.updatedAtEpochMillis?.takeIf { it > 0L }
                    val localUpdatedAt = local?.updatedAtEpochMillis?.takeIf { it > 0L }
                    val localProgressIsNewer = local != null &&
                        (localUpdatedAt != null && (remoteUpdatedAt == null || localUpdatedAt > remoteUpdatedAt))
                    val progress = if (pending != null) {
                        maxOf(remoteProgress, pending.progress ?: local?.progress ?: 0)
                    } else if (localProgressIsNewer) {
                        local!!.progress
                    } else {
                        remoteProgress
                    }
                    val status = if (pending != null) pending.status ?: local?.status ?: media.userProgress?.status
                        else if (localProgressIsNewer) local?.status ?: media.userProgress?.status
                        else media.userProgress?.status
                    val mergedMedia = media.copy(
                        userProgress = (media.userProgress ?: UserProgress()).copy(progress = progress, status = status)
                    )
                    val previous = anilistId?.let(previousByAniListId::get)
                    val progressOrStatusChanged = when {
                        local != null -> local.progress != progress || local.status != status
                        previous != null -> previous.currentProgress != progress || previous.status != status
                        else -> false
                    }
                    val previousUpdatedAt = localUpdatedAt
                        ?: previous?.lastUpdatedEpoch?.takeIf { it > 0L }
                    val lastUpdatedAt = when {
                        pending != null -> local?.updatedAtEpochMillis?.takeIf { it > 0L }
                            ?: remoteUpdatedAt ?: previousUpdatedAt ?: System.currentTimeMillis()
                        localProgressIsNewer -> localUpdatedAt ?: remoteUpdatedAt ?: previousUpdatedAt ?: System.currentTimeMillis()
                        remoteUpdatedAt != null -> remoteUpdatedAt
                        progressOrStatusChanged -> System.currentTimeMillis()
                        else -> previousUpdatedAt ?: System.currentTimeMillis()
                    }
                    LibraryEntry(
                        media = mergedMedia,
                        currentProgress = progress,
                        maxProgress = if (media.type == MediaType.ANIME) media.episodes else media.chapters,
                        status = status,
                        score = media.userProgress?.score,
                        lastUpdatedEpoch = lastUpdatedAt,
                        lastConsumedAtEpoch = local?.lastConsumedAtEpochMillis ?: previous?.lastConsumedAtEpoch
                    )
                }
                val rowsToUpsert = mutableListOf<LocalLibraryTitle>()
                val entries = if (localStore == null) remoteEntries else {
                    val imported = remoteEntries.map { entry ->
                        val existing = entry.media.anilistId?.let(localByAniListId::get)
                        // AniList's media collection response includes status, progress, and
                        // score, but not the rest of our editor fields. Preserve those local
                        // fields while refreshing the remote list so a sync cannot erase them.
                        val mergedEntry = if (existing == null) entry else entry.copy(
                            volumeProgress = existing.volumeProgress,
                            maxVolumes = existing.maxVolumes ?: entry.maxVolumes,
                            score = entry.score ?: existing.score,
                            startedAtEpoch = existing.startedAtEpochMillis,
                            completedAtEpoch = existing.completedAtEpochMillis,
                            totalRepeats = existing.totalRepeats,
                            note = existing.note,
                            isPrivate = existing.isPrivate,
                            hideInHomeScreen = existing.hideInHomeScreen
                        )
                        val row = mergedEntry.toLocalLibraryTitle(existing)
                        rowsToUpsert.add(row)
                        row.toLibraryEntry()
                    }
                    localStore.upsertAll(rowsToUpsert)
                    imported
                }
                val favoriteData = (favorites as? com.crimson.touch.core.network.anilist.AniListResult.Success)?.value
                fun favoriteEntries(media: List<Media>): List<LibraryEntry> {
                    val entriesByAniListId = entries.mapNotNull { entry ->
                        entry.media.anilistId?.let { it to entry }
                    }.toMap()
                    return media.mapNotNull { favorite ->
                        val id = favorite.anilistId ?: return@mapNotNull null
                        val listEntry = entriesByAniListId[id]
                        if (listEntry != null) {
                            listEntry.copy(media = listEntry.media.copy(isFavourite = true))
                        } else {
                            val local = localByAniListId[id]
                            if (local != null) {
                                local.toLibraryEntry().copy(media = local.media.copy(isFavourite = true))
                            } else {
                                LibraryEntry(
                                    media = favorite.copy(isFavourite = true),
                                    maxProgress = if (favorite.type == MediaType.ANIME) favorite.episodes else favorite.chapters,
                                    maxVolumes = favorite.volumes
                                )
                            }
                        }
                    }.distinctBy { it.media.anilistId }
                }
                val fetchedAnimeFavorites = favoriteData?.let { favoriteEntries(it.anime) }
                val fetchedMangaFavorites = favoriteData?.let { favoriteEntries(it.manga) }
                val firstFailure = listOf(
                    anime as? com.crimson.touch.core.network.anilist.AniListResult.Failure,
                    manga as? com.crimson.touch.core.network.anilist.AniListResult.Failure
                ).filterNotNull().firstOrNull()
                val favoriteFailure = favorites as? com.crimson.touch.core.network.anilist.AniListResult.Failure
                val error = firstFailure?.error?.let { "Unable to sync AniList library: $it" }
                    ?: favoriteFailure?.error?.let { "Unable to sync AniList favourites: $it" }
                _state.update { current ->
                    // A transient failure for one media type must not make that half of
                    // the AniList list disappear. Keep its last synced rows until a
                    // successful response replaces them.
                    val refreshedIds = entries.mapNotNullTo(mutableSetOf()) { it.media.anilistId }
                    val retainedAfterPartialFailure = current.allEntries.filter { entry ->
                        val failedType = when (entry.media.type) {
                            MediaType.ANIME -> anime is com.crimson.touch.core.network.anilist.AniListResult.Failure
                            MediaType.MANGA -> manga is com.crimson.touch.core.network.anilist.AniListResult.Failure
                            MediaType.NOVEL -> false
                        }
                        failedType && (entry.media.anilistId == null || entry.media.anilistId !in refreshedIds)
                    }
                    val visibleEntries = entries + retainedAfterPartialFailure
                    val animeCustomLists = options?.animeCustomLists.orEmpty().ifEmpty {
                        visibleEntries.filter { it.media.type == MediaType.ANIME }.flatMap { it.media.userProgress?.customLists.orEmpty() }.distinct()
                    }
                    val mangaCustomLists = options?.mangaCustomLists.orEmpty().ifEmpty {
                        visibleEntries.filter { it.media.type == MediaType.MANGA }.flatMap { it.media.userProgress?.customLists.orEmpty() }.distinct()
                    }
                    val tags = statusTagsFor(current.kind, animeCustomLists, mangaCustomLists)
                    val selected = tags.firstOrNull { it.id == current.selectedStatusTag.id } ?: tags.first()
                    val next = current.copy(
                        allEntries = visibleEntries,
                        animeCustomLists = animeCustomLists,
                        mangaCustomLists = mangaCustomLists,
                        animeFavorites = fetchedAnimeFavorites ?: current.animeFavorites,
                        mangaFavorites = fetchedMangaFavorites ?: current.mangaFavorites,
                        statusTags = tags,
                        selectedStatusTag = selected,
                        isLoading = false,
                        errorMessage = error
                    )
                    next.copy(displayedEntries = filterAndSortEntries(next))
                }
            }
        }
        libraryRefreshJob = refreshJob
        refreshJob.invokeOnCompletion {
            scope.launch {
                if (libraryRefreshJob !== refreshJob) return@launch
                libraryRefreshJob = null
                if (refreshPendingAfterCurrent && accessToken == token && networkEnabled) {
                    refreshPendingAfterCurrent = false
                    refreshFromAniList(force = true)
                }
            }
        }
    }

    fun setKind(kind: MediaType) {
        _state.update { current ->
            val defaultTags = statusTagsFor(kind, current.animeCustomLists, current.mangaCustomLists)
            val newSelectedTag = defaultTags.first()
            val newState = current.copy(
                kind = kind,
                statusTags = defaultTags,
                selectedStatusTag = newSelectedTag,
                filterOptions = current.filterOptions.copy(format = null)
            )
            newState.copy(displayedEntries = filterAndSortEntries(newState))
        }
    }

    fun setStatusTag(tag: LibraryStatusTag) {
        _state.update { current ->
            val newState = current.copy(selectedStatusTag = tag)
            newState.copy(displayedEntries = filterAndSortEntries(newState))
        }
    }

    fun setFormat(format: String?) {
        _state.update { current ->
            val newFilters = current.filterOptions.copy(format = if (format == "All") null else format)
            val newState = current.copy(filterOptions = newFilters)
            newState.copy(displayedEntries = filterAndSortEntries(newState))
        }
    }

    fun toggleGenre(genre: String) {
        _state.update { current ->
            val currentGenres = current.filterOptions.genres
            val newGenres = if (genre == "All") emptySet() else if (genre in currentGenres) currentGenres - genre else currentGenres + genre
            val newFilters = current.filterOptions.copy(genres = newGenres)
            val newState = current.copy(filterOptions = newFilters)
            newState.copy(displayedEntries = filterAndSortEntries(newState))
        }
    }

    fun setSort(sort: LibrarySort) {
        _state.update { current ->
            val newFilters = current.filterOptions.copy(sort = sort)
            val newState = current.copy(filterOptions = newFilters)
            newState.copy(displayedEntries = filterAndSortEntries(newState))
        }
    }

    fun setSearchQuery(query: String) {
        _state.update { current ->
            val newState = current.copy(searchQuery = query)
            newState.copy(displayedEntries = filterAndSortEntries(newState))
        }
    }

    fun setSearchVisible(visible: Boolean) {
        _state.update { current ->
            if (!visible) current.copy(isSearchVisible = false, searchQuery = "").let { it.copy(displayedEntries = filterAndSortEntries(it)) }
            else current.copy(isSearchVisible = true)
        }
    }

    fun toggleFilterSheet(open: Boolean) {
        _state.update { it.copy(isFilterSheetOpen = open) }
    }

    fun clearFilters() {
        _state.update { current ->
            val newFilters = LibraryFilterOptions()
            val newState = current.copy(filterOptions = newFilters)
            newState.copy(displayedEntries = filterAndSortEntries(newState))
        }
    }

    fun setAllEntries(entries: List<LibraryEntry>) {
        _state.update { current ->
            val animeCustomLists = current.animeCustomLists.ifEmpty {
                entries.filter { it.media.type == MediaType.ANIME }.flatMap { it.media.userProgress?.customLists.orEmpty() }.distinct()
            }
            val mangaCustomLists = current.mangaCustomLists.ifEmpty {
                entries.filter { it.media.type == MediaType.MANGA }.flatMap { it.media.userProgress?.customLists.orEmpty() }.distinct()
            }
            val tags = statusTagsFor(current.kind, animeCustomLists, mangaCustomLists)
            val selected = tags.firstOrNull { it.id == current.selectedStatusTag.id } ?: tags.first()
            val newState = current.copy(
                allEntries = entries,
                animeCustomLists = animeCustomLists,
                mangaCustomLists = mangaCustomLists,
                statusTags = tags,
                selectedStatusTag = selected
            )
            newState.copy(displayedEntries = filterAndSortEntries(newState))
        }
    }

    fun updateEntryLocally(anilistId: Long, status: MediaListStatus?, progress: Int, maxProgress: Int? = null) {
        val now = System.currentTimeMillis()
        _state.update { current ->
            val existing = current.allEntries.firstOrNull { it.media.anilistId == anilistId }
            val updatedList = if (existing != null) {
                current.allEntries.map { entry ->
                    if (entry.media.anilistId == anilistId) {
                        entry.copy(
                            currentProgress = progress,
                            status = status,
                            maxProgress = maxProgress ?: entry.maxProgress,
                            lastUpdatedEpoch = now,
                            lastConsumedAtEpoch = if (progress != entry.currentProgress) now else entry.lastConsumedAtEpoch
                        )
                    } else entry
                }
            } else current.allEntries
            current.copy(allEntries = updatedList).let { it.copy(displayedEntries = filterAndSortEntries(it)) }
        }
    }

    fun saveFullEntryLocally(updatedEntry: LibraryEntry) {
        val mediaId = updatedEntry.media.id
        val existing = _state.value.allEntries.firstOrNull {
            it.media.id == mediaId || (it.media.anilistId != null && it.media.anilistId == updatedEntry.media.anilistId)
        }
        val contentUnchanged = existing?.copy(lastUpdatedEpoch = updatedEntry.lastUpdatedEpoch) == updatedEntry
        val now = System.currentTimeMillis()
        val progressChanged = existing != null && existing.currentProgress != updatedEntry.currentProgress
        val entryToPersist = updatedEntry.copy(
            lastUpdatedEpoch = when {
                existing == null -> now
                contentUnchanged -> existing.lastUpdatedEpoch
                else -> now
            },
            lastConsumedAtEpoch = if (progressChanged) now else updatedEntry.lastConsumedAtEpoch ?: existing?.lastConsumedAtEpoch
        )
        _state.update { current ->
            val updatedList = if (existing != null) {
                current.allEntries.map { entry ->
                    if (entry.media.id == mediaId || (entry.media.anilistId != null && entry.media.anilistId == updatedEntry.media.anilistId)) {
                        entryToPersist
                    } else entry
                }
            } else {
                current.allEntries + entryToPersist
            }
            current.copy(allEntries = updatedList).let { it.copy(displayedEntries = filterAndSortEntries(it)) }
        }
        persist(entryToPersist)
    }

    fun removeEntryLocally(anilistId: Long) {
        val removed = _state.value.allEntries.firstOrNull { it.media.anilistId == anilistId }
        _state.update { current ->
            val updatedList = current.allEntries.filterNot { it.media.anilistId == anilistId }
            current.copy(allEntries = updatedList).let { it.copy(displayedEntries = filterAndSortEntries(it)) }
        }
        if (removed != null && localStore != null) scope.launch {
            val row = localStore.getAll().firstOrNull { it.anilistId == anilistId }
            row?.let { localStore.remove(it.localId) }
        }
    }

    fun incrementProgress(mediaId: String) {
        val entry = _state.value.allEntries.firstOrNull { it.media.id == mediaId }
            ?: _state.value.animeFavorites.firstOrNull { it.media.id == mediaId }
            ?: _state.value.mangaFavorites.firstOrNull { it.media.id == mediaId }
            ?: return
        val next = entry.currentProgress + 1
        val currentStatus = entry.status ?: entry.media.userProgress?.status
        val nextStatus = when {
            currentStatus == MediaListStatus.REPEATING -> MediaListStatus.REPEATING
            else -> MediaListStatus.CURRENT
        }
        if (next == entry.currentProgress && nextStatus == currentStatus) return
        val now = System.currentTimeMillis()
        val updatedEntry = entry.copy(
            currentProgress = next,
            status = nextStatus,
            startedAtEpoch = entry.startedAtEpoch ?: now,
            completedAtEpoch = entry.completedAtEpoch,
            media = entry.media.copy(
                userProgress = (entry.media.userProgress ?: com.crimson.touch.core.model.UserProgress())
                    .copy(progress = next, status = nextStatus, updatedAtEpochMillis = now)
            ),
            lastUpdatedEpoch = now,
            lastConsumedAtEpoch = now
        )
        _state.update { current ->
            val hasLibraryEntry = current.allEntries.any { it.media.id == mediaId }
            val updated = current.allEntries.map { if (it.media.id == mediaId) updatedEntry else it }
            val updatedAnimeFavorites = current.animeFavorites.map { if (it.media.id == mediaId) updatedEntry else it }
            val updatedMangaFavorites = current.mangaFavorites.map { if (it.media.id == mediaId) updatedEntry else it }
            current.copy(
                allEntries = if (hasLibraryEntry) updated else updated + updatedEntry,
                animeFavorites = updatedAnimeFavorites,
                mangaFavorites = updatedMangaFavorites
            ).let { it.copy(displayedEntries = filterAndSortEntries(it)) }
        }
        scope.launch {
            val store = localStore
            if (store is LocalFirstProgressStore) {
                val existing = store.getAll().firstOrNull {
                    it.media.id == mediaId || (entry.media.anilistId != null && it.anilistId == entry.media.anilistId)
                }
                val row = updatedEntry.toLocalLibraryTitle(existing).copy(
                    revision = (existing?.revision ?: 0L) + 1L,
                    progress = maxOf(existing?.progress ?: 0, next)
                )
                val now = row.updatedAtEpochMillis
                val queued = buildList {
                    if (row.anilistId != null) add(PendingTrackerUpdate(row.localId, "anilist", row.revision, row.progress, row.status, now))
                }
                store.commitProgress(row, queued)
                val token = accessToken
                val anilistUpdate = queued.firstOrNull { it.providerId == "anilist" }
                if (token != null && networkEnabled && autoSyncEnabled && row.anilistId != null && anilistUpdate != null) {
                    when (api.saveMediaListEntry(token, row.anilistId, row.status?.name, row.progress)) {
                        is com.crimson.touch.core.network.anilist.AniListResult.Success -> store.remove(anilistUpdate)
                        is com.crimson.touch.core.network.anilist.AniListResult.Failure -> Unit
                    }
                }
            } else {
                persist(updatedEntry)
                val token = accessToken
                val anilistId = updatedEntry.media.anilistId
                if (token != null && networkEnabled && autoSyncEnabled && anilistId != null) {
                    api.saveMediaListEntry(token, anilistId, updatedEntry.status?.name, next)
                }
            }
        }
    }

    private fun persist(entry: LibraryEntry) {
        val store = localStore ?: return
        scope.launch {
            val currentRows = store.getAll()
            val existing = currentRows.firstOrNull { row ->
                row.media.id == entry.media.id ||
                    (entry.media.anilistId != null && row.anilistId == entry.media.anilistId) ||
                    (entry.media.malId != null && row.malId == entry.media.malId)
            }
            store.upsert(entry.toLocalLibraryTitle(existing))
        }
    }

    fun loadUserProfile(username: String) {
        scope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            val user = api.getUserProfile(username)
            _state.update { current ->
                current.copy(
                    userProfile = user,
                    isLoading = false,
                    errorMessage = if (user == null) "User '$username' not found" else null
                )
            }
        }
    }

    private fun filterAndSortEntries(state: LibraryUiState): List<LibraryEntry> {
        val query = state.searchQuery.trim()
        val selectedTag = state.selectedStatusTag
        val sourceEntries = if (selectedTag.id == "favourite") {
            val favorites = if (state.kind == MediaType.ANIME) state.animeFavorites else state.mangaFavorites
            if (favorites.isNotEmpty()) favorites else state.allEntries
        } else {
            state.allEntries
        }
        var filtered = sourceEntries.filter { entry ->
            entry.media.type == state.kind
        }

        // Filter by Status
        if (selectedTag.id == "favourite") {
            filtered = filtered.filter { it.media.isFavourite }
        } else if (selectedTag.isCustom) {
            val customListName = selectedTag.customListName
            filtered = if (customListName == null) emptyList() else filtered.filter {
                customListName in it.media.userProgress?.customLists.orEmpty()
            }
        } else if (selectedTag.status != null) {
            filtered = filtered.filter { it.status == selectedTag.status || it.media.userProgress?.status == selectedTag.status }
        } else if (selectedTag.id != "all") {
            filtered = emptyList()
        }

        // Filter by Format
        state.filterOptions.format?.let { format ->
            filtered = filtered.filter { entry ->
                entry.media.format?.equals(format, ignoreCase = true) == true
            }
        }

        // Filter by Genre
        if (state.filterOptions.genres.isNotEmpty()) {
            filtered = filtered.filter { entry ->
                entry.media.genres.any { it in state.filterOptions.genres }
            }
        }

        // Filter by Search
        if (query.isNotBlank()) {
            filtered = filtered.filter { entry ->
                val titlePreferred = entry.media.title.userPreferred
                val titleEng = entry.media.title.english.orEmpty()
                val titleRom = entry.media.title.romaji.orEmpty()
                titlePreferred.contains(query, ignoreCase = true) ||
                        titleEng.contains(query, ignoreCase = true) ||
                        titleRom.contains(query, ignoreCase = true)
            }
        }

        // Sort with deterministic tie-breakers so a refresh or tab switch cannot
        // reshuffle entries that share the same sort value.
        fun titleKey(entry: LibraryEntry): String =
            entry.media.title.userPreferred.ifBlank { entry.media.title.displayTitle }.trim().lowercase()

        fun stableTitleSort(descending: Boolean): Comparator<LibraryEntry> =
            if (descending) {
                compareByDescending<LibraryEntry> { titleKey(it) }.thenBy { it.media.id }
            } else {
                compareBy<LibraryEntry> { titleKey(it) }.thenBy { it.media.id }
            }

        return when (state.filterOptions.sort) {
            LibrarySort.TITLE_ASC -> filtered.sortedWith(stableTitleSort(descending = false))
            LibrarySort.TITLE_DESC -> filtered.sortedWith(stableTitleSort(descending = true))
            LibrarySort.SCORE_DESC -> filtered.sortedWith(
                compareByDescending<LibraryEntry> {
                    it.score ?: it.media.averageScore?.toFloat() ?: it.media.meanScore?.toFloat() ?: 0f
                }.thenBy { titleKey(it) }.thenBy { it.media.id }
            )
            LibrarySort.UPDATED_DESC -> filtered.sortedWith(
                compareByDescending<LibraryEntry> {
                    maxOf(
                        it.lastUpdatedEpoch,
                        it.lastConsumedAtEpoch ?: 0L,
                        it.media.userProgress?.updatedAtEpochMillis ?: 0L
                    )
                }.thenBy { titleKey(it) }.thenBy { it.media.id }
            )
        }
    }
}

private fun statusTagsFor(
    kind: MediaType,
    animeCustomLists: List<String>,
    mangaCustomLists: List<String>
): List<LibraryStatusTag> {
    val defaults = if (kind == MediaType.ANIME) LibraryStatusTag.ANIME_DEFAULT_TAGS else LibraryStatusTag.MANGA_DEFAULT_TAGS
    val customLists = if (kind == MediaType.ANIME) animeCustomLists else mangaCustomLists
    return defaults + customLists.map { name ->
        LibraryStatusTag(
            id = "custom:$name",
            label = name,
            isCustom = true,
            customListName = name
        )
    }
}

private fun LibraryEntry.toLocalLibraryTitle(existing: LocalLibraryTitle? = null): LocalLibraryTitle {
    val anilistId = media.anilistId ?: existing?.anilistId
    val malId = media.malId ?: existing?.malId
    return LocalLibraryTitle(
        localId = existing?.localId ?: anilistId?.let { "anilist:$it" } ?: malId?.let { "mal:$it" }
            ?: "catalog:${media.id}",
        media = media,
        anilistId = anilistId,
        malId = malId,
        extensionId = existing?.extensionId,
        extensionMediaId = existing?.extensionMediaId,
        progress = currentProgress,
        maxProgress = maxProgress,
        status = status ?: existing?.status,
        volumeProgress = volumeProgress,
        maxVolumes = maxVolumes,
        score = score,
        note = note,
        isPrivate = isPrivate,
        hideInHomeScreen = hideInHomeScreen,
        startedAtEpochMillis = startedAtEpoch,
        completedAtEpochMillis = completedAtEpoch,
        totalRepeats = totalRepeats,
        lastConsumedAtEpochMillis = lastConsumedAtEpoch ?: existing?.lastConsumedAtEpochMillis,
        updatedAtEpochMillis = lastUpdatedEpoch,
        revision = (existing?.revision ?: 0L) + 1L
    )
}

private fun LocalLibraryTitle.toLibraryEntry(): LibraryEntry = LibraryEntry(
    media = media.copy(anilistId = anilistId ?: media.anilistId, malId = malId ?: media.malId),
    currentProgress = progress,
    maxProgress = maxProgress,
    status = status,
    lastUpdatedEpoch = updatedAtEpochMillis,
    volumeProgress = volumeProgress,
    maxVolumes = maxVolumes,
    score = score,
    startedAtEpoch = startedAtEpochMillis,
    completedAtEpoch = completedAtEpochMillis,
    totalRepeats = totalRepeats,
    note = note,
    isPrivate = isPrivate,
    hideInHomeScreen = hideInHomeScreen,
    lastConsumedAtEpoch = lastConsumedAtEpochMillis
)
