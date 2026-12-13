package com.crimson.touch.core.ui.navigation

import androidx.compose.runtime.mutableStateListOf

sealed interface AppDestination {
    data object Home : AppDestination
    data object Anime : AppDestination
    data object Manga : AppDestination
    data object Library : AppDestination
    data object Extensions : AppDestination
    data object Profile : AppDestination
    data class UserLibrary(val username: String) : AppDestination
    data class Detail(val anilistId: Long) : AppDestination
    data class SearchResults(val query: String) : AppDestination
}

class AppNavigationState(start: AppDestination = AppDestination.Home) {
    private val backStack = mutableStateListOf(start)
    val current: AppDestination get() = backStack.last()
    val selectedSection: AppDestination
        get() = backStack.lastOrNull { it.isSidebarSection() } ?: AppDestination.Home

    fun openDetail(anilistId: Long) {
        if (anilistId > 0L) navigate(AppDestination.Detail(anilistId))
    }

    fun navigate(destination: AppDestination) {
        if (current != destination) backStack.add(destination)
    }

    fun back() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    fun selectSection(destination: AppDestination) {
        backStack.clear()
        backStack.add(destination)
    }
}

private fun AppDestination.isSidebarSection(): Boolean = when (this) {
    AppDestination.Home, AppDestination.Anime, AppDestination.Manga,
    AppDestination.Library, AppDestination.Extensions, AppDestination.Profile -> true
    is AppDestination.Detail, is AppDestination.SearchResults, is AppDestination.UserLibrary -> false
}
