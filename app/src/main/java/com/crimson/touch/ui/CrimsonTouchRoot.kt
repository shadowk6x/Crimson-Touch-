package com.crimson.touch.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Typography
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import com.crimson.touch.core.ui.theme.LocalReducedMotion
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowInsetsControllerCompat
import android.widget.Toast
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crimson.touch.AndroidExtensionInstaller
import com.crimson.touch.AndroidLocalLibraryDatabase
import com.crimson.touch.AndroidManagementSettingsStore
import com.crimson.touch.AndroidProgressReporter
import com.crimson.touch.AniListTokenStore
import com.crimson.touch.BuildConfig
import com.crimson.touch.core.model.DefaultRepositories
import com.crimson.touch.core.model.MediaType
import com.crimson.touch.core.model.MediaStatus
import com.crimson.touch.core.model.SourceRepositorySetting
import com.crimson.touch.core.model.User
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.crimson.touch.core.network.anilist.AniListApi
import com.crimson.touch.core.network.anilist.AniListConnectionDirection
import com.crimson.touch.core.network.anilist.AniListBrowseQuery
import com.crimson.touch.core.network.anilist.AniListNotification
import com.crimson.touch.core.network.anilist.AniListOfficialNewsItem
import com.crimson.touch.core.network.anilist.AniListResult
import com.crimson.touch.core.network.extension.ExtensionRegistry
import com.crimson.touch.core.repository.LibraryEntry
import com.crimson.touch.core.repository.LibraryStateHolder
import com.crimson.touch.core.repository.AniListSearchProvider
import com.crimson.touch.core.repository.SearchProviderRegistry
import com.crimson.touch.core.repository.ExtensionLoader
import com.crimson.touch.core.repository.AniyomiAnimeMediaExtension
import com.crimson.touch.core.repository.TachiyomiMangaMediaExtension
import com.crimson.touch.core.repository.PlatformExtensionLoader
import com.crimson.touch.core.network.extension.MediaExtension
import com.crimson.touch.feature.management.ExtensionTorrentManagementScreen
import com.crimson.touch.feature.management.ExtensionTorrentManagementState
import com.crimson.touch.feature.management.SourceRepository
import com.crimson.touch.ui.auth.AniListAccountDialog
import com.crimson.touch.ui.auth.toDisplayMessage
import com.crimson.touch.ui.components.DownloadsLocalMediaDialog
import com.crimson.touch.ui.components.AniListRateLimitBanner
import com.crimson.touch.ui.components.MobileNavigation
import com.crimson.touch.ui.components.AniListNotificationsScreen
import com.crimson.touch.ui.components.AniListNewsArticleDialog
import com.crimson.touch.ui.components.ProfileBottomSheet
import com.crimson.touch.ui.components.ServiceSelectionDialog
import com.crimson.touch.ui.detail.DetailPage
import com.crimson.touch.ui.detail.ListEntryEditorSheet
import com.crimson.touch.ui.extensions.ExtensionBrowseScreen
import com.crimson.touch.ui.main.MainPage
import com.crimson.touch.ui.main.ProfileLibraryScreen
import com.crimson.touch.ui.main.CategoryViewAllScreen
import com.crimson.touch.ui.main.CategoryViewRequest
import com.crimson.touch.ui.model.TitleCard
import com.crimson.touch.ui.model.toMedia
import com.crimson.touch.ui.model.toTitleCard
import com.crimson.touch.ui.settings.SettingsScreen
import com.crimson.touch.ui.settings.FriendsFollowingScreen
import com.crimson.touch.ui.settings.AppLockGate
import com.crimson.touch.ui.settings.AppLockStore
import com.crimson.touch.ui.setup.SetupFlow
import coil3.compose.AsyncImage
import com.crimson.touch.ui.theme.appearanceBackgroundStyle
import com.crimson.touch.ui.theme.appearanceBackgroundUri
import com.crimson.touch.ui.theme.appearanceFontScale
import com.crimson.touch.ui.theme.appearanceFontFamilyName
import com.crimson.touch.ui.theme.appearanceDensityScale
import com.crimson.touch.ui.theme.Ink
import com.crimson.touch.ui.theme.Line
import com.crimson.touch.ui.theme.Muted
import com.crimson.touch.ui.theme.Silver
import com.crimson.touch.ui.theme.SilverBright
import com.crimson.touch.ui.theme.SilverAccent
import com.crimson.touch.ui.theme.AccentBright
import com.crimson.touch.ui.theme.SilverShimmerProvider
import com.crimson.touch.ui.theme.Surface
import com.crimson.touch.ui.theme.SurfaceRaised
import com.crimson.touch.ui.theme.White
import com.crimson.touch.ui.theme.reducedMotionEnabled
import com.crimson.touch.ui.theme.isLightTheme
import com.crimson.touch.ui.theme.setAppearanceBackground
import com.crimson.touch.ui.theme.updateAppearanceFontScale
import com.crimson.touch.ui.theme.updateAppearanceFontFamily
import com.crimson.touch.ui.theme.setCrimsonAccent
import com.crimson.touch.ui.theme.setCrimsonTheme
import com.crimson.touch.ui.theme.setReducedMotion
import com.crimson.touch.ui.theme.setHighContrast
import com.crimson.touch.ui.theme.updateAppearanceDensity
import com.crimson.touch.ui.theme.updateShowScrollbars
import com.crimson.touch.ui.theme.setTransparency
import com.crimson.touch.ui.theme.transparencyEnabled

private fun Typography.withFontFamily(fontFamily: FontFamily): Typography = Typography(
    displayLarge = displayLarge.copy(fontFamily = fontFamily),
    displayMedium = displayMedium.copy(fontFamily = fontFamily),
    displaySmall = displaySmall.copy(fontFamily = fontFamily),
    headlineLarge = headlineLarge.copy(fontFamily = fontFamily),
    headlineMedium = headlineMedium.copy(fontFamily = fontFamily),
    headlineSmall = headlineSmall.copy(fontFamily = fontFamily),
    titleLarge = titleLarge.copy(fontFamily = fontFamily),
    titleMedium = titleMedium.copy(fontFamily = fontFamily),
    titleSmall = titleSmall.copy(fontFamily = fontFamily),
    bodyLarge = bodyLarge.copy(fontFamily = fontFamily),
    bodyMedium = bodyMedium.copy(fontFamily = fontFamily),
    bodySmall = bodySmall.copy(fontFamily = fontFamily),
    labelLarge = labelLarge.copy(fontFamily = fontFamily),
    labelMedium = labelMedium.copy(fontFamily = fontFamily),
    labelSmall = labelSmall.copy(fontFamily = fontFamily),
)

private data class ProfileLibraryTarget(val user: User, val type: MediaType?)
private data class ProfileConnectionsTarget(val user: User, val direction: AniListConnectionDirection)

@Composable
internal fun CrimsonTouchRoot() {
    val uiContext = LocalContext.current
    val appContext = uiContext.applicationContext
    val preferences = remember(appContext) { appContext.getSharedPreferences("crimson_touch_ui", android.content.Context.MODE_PRIVATE) }
    val systemIsDark = isSystemInDarkTheme()
    LaunchedEffect(preferences, systemIsDark) {
        setCrimsonTheme(preferences.getString("theme_mode", "Dark") ?: "Dark", systemIsDark)
        setCrimsonAccent(preferences.getString("accent_color", "native") ?: "native")
        setReducedMotion(preferences.getBoolean("appearance_reduced_motion", false))
        setHighContrast(preferences.getBoolean("appearance_high_contrast", false))
        updateAppearanceDensity(preferences.getString("appearance_density", "Comfortable") ?: "Comfortable")
        setTransparency(preferences.getBoolean("appearance_transparency", false))
        updateShowScrollbars(preferences.getBoolean("appearance_show_scrollbar", false))
        val fontSize = preferences.getString("appearance_font_size", "Medium") ?: "Medium"
        updateAppearanceFontScale(when (fontSize) {
            "Small" -> 0.9f
            "Large" -> 1.1f
            "Extra large" -> 1.2f
            else -> 1f
        })
        updateAppearanceFontFamily(preferences.getString("appearance_font_family", "System") ?: "System")
        setAppearanceBackground(
            preferences.getString("appearance_background", "Solid") ?: "Solid",
            preferences.getString("appearance_background_uri", null),
        )
    }
    var tab by remember(preferences) { mutableStateOf(preferences.getString("default_home_tab", "Home") ?: "Home") }
    var search by remember { mutableStateOf("") }
    var searchVisible by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<TitleCard?>(null) }
    var quickEditTitle by remember { mutableStateOf<TitleCard?>(null) }
    var profileLibraryTarget by remember { mutableStateOf<ProfileLibraryTarget?>(null) }
    var profileConnectionsTarget by remember { mutableStateOf<ProfileConnectionsTarget?>(null) }
    var profileConnectionsShowingProfile by remember { mutableStateOf(false) }
    var categoryViewRequest by remember { mutableStateOf<CategoryViewRequest?>(null) }
    var relatedDetailStack by remember { mutableStateOf<List<TitleCard>>(emptyList()) }
    var autoSyncProgress by remember(preferences) { mutableStateOf(preferences.getBoolean("tracking_auto_sync", true)) }
    var incognitoMode by remember(preferences) { mutableStateOf(preferences.getBoolean("incognito_mode", false)) }
    var offlineMode by remember(preferences) { mutableStateOf(preferences.getBoolean("offline_mode", false)) }
    var adultContentEnabled by remember(preferences) { mutableStateOf(preferences.getBoolean("adult_content_enabled", false)) }
    var showAdultContentInList by remember(preferences) { mutableStateOf(preferences.getBoolean("show_adult_content_in_list", true)) }
    var mixedContentEnabled by remember(preferences) { mutableStateOf(preferences.getBoolean("mixed_content_enabled", false)) }
    val adultContentFilter: Boolean? = when {
        mixedContentEnabled -> null
        adultContentEnabled -> true
        else -> false
    }
    var appLockEnabled by remember(appContext) { mutableStateOf(AppLockStore.isEnabled(appContext)) }
    var appUnlocked by remember(appContext) { mutableStateOf(!AppLockStore.isEnabled(appContext)) }
    var autoHideBottomNavigation by remember(preferences) { mutableStateOf(preferences.getBoolean("ui_auto_hide_bottom_navigation", true)) }
    var bottomNavigationVisible by remember { mutableStateOf(true) }
    var profileSectionTarget by remember { mutableStateOf("Overview") }
    var profileTargetUser by remember { mutableStateOf<User?>(null) }
    var profileReturnTab by remember { mutableStateOf<String?>(null) }
    var profileReturnToFriendsFollowing by remember { mutableStateOf(false) }
    var profileReturnToNotifications by remember { mutableStateOf(false) }
    var openFriendsFollowing by remember { mutableStateOf(false) }
    var setupPage by remember { mutableIntStateOf(preferences.getInt("setup_page", 0)) }
    var acceptedTerms by remember { mutableStateOf(false) }
    var downloadQuality by remember(preferences) {
        mutableStateOf(preferences.getString("downloads_quality_limit", "Highest available") ?: "Highest available")
    }
    var repositoryChoice by remember { mutableStateOf("Auto") }
    var customRepos by remember { mutableStateOf<List<SourceRepositorySetting>>(emptyList()) }
    var showSettings by remember { mutableStateOf(false) }
    var showExtensions by remember { mutableStateOf(false) }
    var browsingExtension by remember { mutableStateOf<MediaExtension?>(null) }
    var previousDetailAfterExtensionBrowse by remember { mutableStateOf<TitleCard?>(null) }
    var returnToExtensionStoreAfterBrowseDetail by remember { mutableStateOf(false) }
    var extensionReturnToSettings by remember { mutableStateOf(false) }
    var extensionReturnToProfile by remember { mutableStateOf(false) }
    var downloadsReturnToProfile by remember { mutableStateOf(false) }
    var animeTitles by remember { mutableStateOf<List<TitleCard>>(emptyList()) }
    var mangaTitles by remember { mutableStateOf<List<TitleCard>>(emptyList()) }
    var animeTrendingTitles by remember { mutableStateOf<List<TitleCard>>(emptyList()) }
    var animePopularTitles by remember { mutableStateOf<List<TitleCard>>(emptyList()) }
    var animeTopRatedTitles by remember { mutableStateOf<List<TitleCard>>(emptyList()) }
    var animeFavouriteTitles by remember { mutableStateOf<List<TitleCard>>(emptyList()) }
    var animeNewReleaseTitles by remember { mutableStateOf<List<TitleCard>>(emptyList()) }
    var mangaTrendingTitles by remember { mutableStateOf<List<TitleCard>>(emptyList()) }
    var mangaPopularTitles by remember { mutableStateOf<List<TitleCard>>(emptyList()) }
    var mangaTopRatedTitles by remember { mutableStateOf<List<TitleCard>>(emptyList()) }
    var mangaFavouriteTitles by remember { mutableStateOf<List<TitleCard>>(emptyList()) }
    var mangaNewReleaseTitles by remember { mutableStateOf<List<TitleCard>>(emptyList()) }
    var catalogueLoading by remember { mutableStateOf(true) }
    var animeCatalogueError by remember { mutableStateOf<String?>(null) }
    var mangaCatalogueError by remember { mutableStateOf<String?>(null) }
    var catalogueRetry by remember { mutableIntStateOf(0) }
    val aniListApi = remember { AniListApi() }
    val scope = rememberCoroutineScope()
    val localLibraryStore = remember(appContext) { AndroidLocalLibraryDatabase(appContext) }
    val libraryStateHolder = remember(scope, aniListApi, localLibraryStore) {
        LibraryStateHolder(scope, aniListApi, localLibraryStore)
    }
    val libraryState by libraryStateHolder.state.collectAsState()
    val searchProviders = remember(aniListApi, adultContentFilter) {
        SearchProviderRegistry(listOf(AniListSearchProvider(aniListApi, includeAdult = adultContentFilter)))
    }
    val managementState = remember(appContext) {
        val store = AndroidManagementSettingsStore(appContext)
        val loader = object : PlatformExtensionLoader {
            override fun loadExtensions() = ExtensionLoader.loadAllExtensions(appContext).map { ext ->
                val iconUrl = runCatching {
                    val appInfo = appContext.packageManager.getApplicationInfo(ext.pkgName, 0)
                    appInfo.icon.takeIf { it != 0 }?.let { "android.resource://${ext.pkgName}/$it" }
                }.getOrNull()
                val animeExts = ext.animeSources.map { AniyomiAnimeMediaExtension(it, ext.versionName, iconUrl) }
                val mangaExts = ext.mangaSources.map { TachiyomiMangaMediaExtension(it, ext.versionName, iconUrl) }
                ext.pkgName to (animeExts + mangaExts)
            }

            override fun installedPackages() = ExtensionLoader.listInstalledPackages(appContext)
        }
        ExtensionTorrentManagementState(
            settingsStore = store,
            packageStore = store,
            allowLoopbackHttp = BuildConfig.DEBUG,
            platformLoader = loader,
            onPlatformInstallApk = { pkgName, packageUrl ->
                AndroidExtensionInstaller.downloadAndInstallApk(appContext, pkgName, packageUrl)
            },
            onPlatformUninstallApk = { pkgName ->
                AndroidExtensionInstaller.uninstallPackage(appContext, pkgName)
            }
        )
    }

    fun syncRepositories(choice: String, customs: List<SourceRepositorySetting>) {
        managementState.repositories.clear()
        managementState.repositories.add(SourceRepository("Crimson Touch Built-in", "builtin://crimson-touch", true))
        if (choice == "Auto") {
            DefaultRepositories.ALL.forEach { repo ->
                managementState.repositories.add(SourceRepository(repo.name, repo.url, repo.builtIn))
            }
        } else {
            customs.forEach { repo ->
                managementState.repositories.add(SourceRepository(repo.name, repo.url, repo.builtIn))
            }
        }
        scope.launch { managementState.persistSettings() }
    }

    LaunchedEffect(managementState) {
        managementState.restoreSettings()
    }

    // Extensions may be installed by Android's package installer while Crimson Touch is paused.
    // Re-scan on resume so the detail screen always sees the current installed source set.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, managementState) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch { managementState.refreshInstalledPackages() }
                libraryStateHolder.refreshFromAniList(force = false)
                scope.launch { AndroidProgressReporter.retryPending(appContext) }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val connectivityManager = remember(appContext) {
        appContext.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }
    DisposableEffect(connectivityManager) {
        val manager = connectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                scope.launch { AndroidProgressReporter.retryPending(appContext) }
            }
        }
        if (manager != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            runCatching { manager.registerDefaultNetworkCallback(callback) }
        }
        onDispose {
            if (manager != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                runCatching { manager.unregisterNetworkCallback(callback) }
            }
        }
    }

    var anilistToken by remember(preferences) { mutableStateOf<String?>(null) }
    var tokenStoreReady by remember(preferences) { mutableStateOf(false) }
    var anilistUser by remember { mutableStateOf<User?>(null) }
    var isVerifyingToken by remember { mutableStateOf(false) }
    var tokenError by remember { mutableStateOf<String?>(null) }
    var showAniListAuthDialog by remember { mutableStateOf(false) }
    val openQuickListEditor: (TitleCard) -> Unit = { card ->
        when {
            card.anilistId == null -> Toast.makeText(appContext, "This title cannot be edited in an AniList list.", Toast.LENGTH_SHORT).show()
            anilistToken.isNullOrBlank() -> showAniListAuthDialog = true
            offlineMode -> Toast.makeText(appContext, "Go online to edit your AniList list.", Toast.LENGTH_SHORT).show()
            else -> quickEditTitle = card
        }
    }

    var showProfileSheet by remember { mutableStateOf(false) }
    var showDownloadsDialog by remember { mutableStateOf(false) }
    var openDownloadSettings by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    val notificationsDialogIsOpen by rememberUpdatedState(showNotificationsDialog)
    var selectedNewsArticle by remember { mutableStateOf<AniListOfficialNewsItem?>(null) }
    var localNotificationUnreadCount by remember(anilistUser?.id) {
        mutableIntStateOf(preferences.getInt("notification_local_total_${anilistUser?.id ?: 0L}", 0))
    }
    var lastAuthenticatedUserCheckMillis by remember(anilistToken) { mutableLongStateOf(0L) }
    var authenticatedUserCheckInFlight by remember(anilistToken) { mutableStateOf(false) }
    var lastNewsCheckMillis by remember(anilistUser?.id) { mutableLongStateOf(0L) }
    var newsCheckInFlight by remember(anilistUser?.id) { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, appLockEnabled, setupPage) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && appLockEnabled && setupPage >= 4) appUnlocked = false
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val bottomNavigationScroll = remember(autoHideBottomNavigation) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (autoHideBottomNavigation) {
                    when {
                        consumed.y < -5f -> bottomNavigationVisible = false
                        consumed.y > 5f -> bottomNavigationVisible = true
                    }
                }
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(autoHideBottomNavigation) {
        if (!autoHideBottomNavigation) bottomNavigationVisible = true
    }

    LaunchedEffect(libraryStateHolder, offlineMode) {
        libraryStateHolder.setNetworkEnabled(!offlineMode)
    }
    LaunchedEffect(libraryStateHolder, autoSyncProgress) {
        libraryStateHolder.setAutoSyncEnabled(autoSyncProgress)
    }
    LaunchedEffect(autoSyncProgress, offlineMode, anilistToken) {
        if (autoSyncProgress && !offlineMode) AndroidProgressReporter.retryPending(appContext)
    }

    fun backFromSelectedDetail() {
        when {
            returnToExtensionStoreAfterBrowseDetail -> {
                returnToExtensionStoreAfterBrowseDetail = false
                previousDetailAfterExtensionBrowse = null
                selected = null
                showExtensions = true
            }
            relatedDetailStack.isNotEmpty() -> {
                selected = relatedDetailStack.last()
                relatedDetailStack = relatedDetailStack.dropLast(1)
            }
            previousDetailAfterExtensionBrowse != null -> {
                selected = previousDetailAfterExtensionBrowse
                previousDetailAfterExtensionBrowse = null
            }
            else -> selected = null
        }
    }

    val canGoBack = browsingExtension != null || selectedNewsArticle != null || showProfileSheet || showDownloadsDialog || showNotificationsDialog || showAniListAuthDialog || showExtensions || showSettings || selected != null || profileLibraryTarget != null || profileConnectionsTarget != null || categoryViewRequest != null || searchVisible || tab != "Home"

    BackHandler(enabled = canGoBack) {
        when {
            browsingExtension != null -> browsingExtension = null
            selectedNewsArticle != null -> selectedNewsArticle = null
            showProfileSheet -> showProfileSheet = false
            showDownloadsDialog -> showDownloadsDialog = false
            showNotificationsDialog -> showNotificationsDialog = false
            showAniListAuthDialog -> showAniListAuthDialog = false
            showExtensions -> {
                showExtensions = false
                if (extensionReturnToSettings) {
                    showSettings = true
                    extensionReturnToSettings = false
                } else if (extensionReturnToProfile) {
                    showProfileSheet = true
                    extensionReturnToProfile = false
                }
            }
            showSettings -> { showSettings = false; openDownloadSettings = false }
            profileConnectionsTarget != null && selected != null -> backFromSelectedDetail()
            profileConnectionsShowingProfile && profileConnectionsTarget != null -> {
                profileConnectionsShowingProfile = false
                profileTargetUser = profileConnectionsTarget?.user
                profileSectionTarget = "Overview"
            }
            profileConnectionsTarget != null -> {
                profileConnectionsTarget = null
                profileConnectionsShowingProfile = false
            }
            profileLibraryTarget != null && selected != null -> backFromSelectedDetail()
            profileLibraryTarget != null -> profileLibraryTarget = null
            profileReturnToFriendsFollowing && tab == "Profile" -> {
                profileTargetUser = null
                profileSectionTarget = "Overview"
                tab = profileReturnTab ?: "Home"
                profileReturnTab = null
                profileReturnToFriendsFollowing = false
                profileReturnToNotifications = false
                showSettings = true
                openDownloadSettings = false
                openFriendsFollowing = true
            }
            profileReturnToNotifications && tab == "Profile" -> {
                profileTargetUser = null
                profileSectionTarget = "Overview"
                tab = profileReturnTab ?: "Home"
                profileReturnTab = null
                profileReturnToNotifications = false
                showNotificationsDialog = true
            }
            profileReturnTab != null && tab == "Profile" -> {
                profileTargetUser = null
                profileSectionTarget = "Overview"
                tab = profileReturnTab ?: "Home"
                profileReturnTab = null
            }
            selected != null -> backFromSelectedDetail()
            categoryViewRequest != null -> categoryViewRequest = null
            searchVisible -> searchVisible = false
            tab != "Home" -> tab = "Home"
        }
    }

    LaunchedEffect(appContext, preferences) {
        try {
            anilistToken = withContext(Dispatchers.IO) { AniListTokenStore.readOrMigrate(appContext) }
            tokenStoreReady = true
        } catch (_: Exception) {
            tokenError = "Saved AniList credentials could not be read. Reconnect AniList."
        }
    }

    LaunchedEffect(anilistToken, tokenStoreReady, offlineMode) {
        if (!tokenStoreReady) return@LaunchedEffect
        val token = anilistToken
        if (!token.isNullOrBlank()) {
            if (offlineMode) {
                val cachedName = preferences.getString("anilist_username", null)
                anilistUser = cachedName?.let {
                    User(
                        id = preferences.getLong("anilist_user_id", 0L),
                        name = it,
                        avatar = preferences.getString("anilist_avatar", null),
                        banner = preferences.getString("anilist_banner", null)
                    )
                }
                libraryStateHolder.setAccessToken(token)
                return@LaunchedEffect
            }
            isVerifyingToken = true
            tokenError = null
            lastAuthenticatedUserCheckMillis = android.os.SystemClock.elapsedRealtime()
            when (val result = aniListApi.getAuthenticatedUser(token)) {
                is AniListResult.Success -> {
                    anilistUser = result.value
                    result.value.displayAdultContent?.takeIf { !mixedContentEnabled }?.let { enabled ->
                        adultContentEnabled = enabled
                        preferences.edit().putBoolean("adult_content_enabled", enabled).apply()
                    }
                    preferences.edit()
                        .putString("anilist_username", result.value.name)
                        .putString("anilist_avatar", result.value.avatar)
                        .putString("anilist_banner", result.value.banner)
                        .putLong("anilist_user_id", result.value.id)
                        .apply()
                }
                is AniListResult.Failure -> {
                    lastAuthenticatedUserCheckMillis = 0L
                    anilistUser = null
                    tokenError = result.error.toDisplayMessage()
                }
            }
            isVerifyingToken = false
        } else {
            anilistUser = null
            tokenError = null
            withContext(Dispatchers.IO) { AniListTokenStore.write(appContext, null) }
            preferences.edit()
                .remove("anilist_token")
                .remove("anilist_username")
                .remove("anilist_avatar")
                .remove("anilist_banner")
                .remove("anilist_user_id")
                .apply()
        }
        libraryStateHolder.setAccessToken(anilistToken)
    }

    suspend fun refreshAuthenticatedUserIfDue(token: String, force: Boolean = false) {
        if (authenticatedUserCheckInFlight || offlineMode) return
        val now = android.os.SystemClock.elapsedRealtime()
        if (!force && lastAuthenticatedUserCheckMillis > 0L &&
            now - lastAuthenticatedUserCheckMillis < 15 * 60_000L
        ) return
        authenticatedUserCheckInFlight = true
        try {
            when (val result = aniListApi.getAuthenticatedUser(token)) {
                is AniListResult.Success -> {
                    lastAuthenticatedUserCheckMillis = android.os.SystemClock.elapsedRealtime()
                    anilistUser = (anilistUser ?: result.value).copy(
                        unreadNotificationCount = result.value.unreadNotificationCount
                    )
                }
                is AniListResult.Failure -> Unit
            }
        } finally {
            authenticatedUserCheckInFlight = false
        }
    }

    suspend fun refreshOfficialNewsUnreadIfDue(userId: Long) {
        if (userId <= 0L || newsCheckInFlight || offlineMode) return
        val now = android.os.SystemClock.elapsedRealtime()
        if (lastNewsCheckMillis > 0L && now - lastNewsCheckMillis < 30 * 60_000L) return
        newsCheckInFlight = true
        val lastCheckedKey = "notification_news_latest_checked_$userId"
        val newsSeenKey = "notification_news_seen_at_$userId"
        val newsUnreadKey = "notification_news_unread_$userId"
        val localTotalKey = "notification_local_total_$userId"
        try {
            when (val result = aniListApi.getOfficialNewsResult(page = 1, perPage = 50)) {
                is AniListResult.Success -> {
                    lastNewsCheckMillis = android.os.SystemClock.elapsedRealtime()
                    val latest = result.value.items.maxOfOrNull { it.createdAt } ?: 0L
                    if (latest > 0L) {
                        val lastChecked = preferences.getLong(lastCheckedKey, 0L)
                        if (lastChecked == 0L) {
                            preferences.edit()
                                .putLong(lastCheckedKey, latest)
                                .putLong(newsSeenKey, latest)
                                .apply()
                        } else if (latest > lastChecked) {
                            val newCount = result.value.items.count { it.createdAt > lastChecked }
                            val totalNewsUnread = preferences.getInt(newsUnreadKey, 0) + newCount
                            val previousTotal = preferences.getInt(localTotalKey, 0)
                            preferences.edit()
                                .putLong(lastCheckedKey, latest)
                                .putInt(newsUnreadKey, totalNewsUnread)
                                .putInt(localTotalKey, previousTotal + newCount)
                                .apply()
                            localNotificationUnreadCount = previousTotal + newCount
                        }
                    }
                }
                is AniListResult.Failure -> Unit
            }
        } finally {
            newsCheckInFlight = false
        }
    }

    LaunchedEffect(anilistToken, tokenStoreReady, offlineMode) {
        val token = anilistToken?.takeIf(String::isNotBlank)
        if (!tokenStoreReady || offlineMode || token == null) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            refreshAuthenticatedUserIfDue(token)
            while (true) {
                delay(15 * 60_000L)
                if (!notificationsDialogIsOpen) refreshAuthenticatedUserIfDue(token)
            }
        }
    }

    LaunchedEffect(anilistToken, tokenStoreReady, offlineMode, anilistUser?.id) {
        val userId = anilistUser?.id?.takeIf { it > 0L } ?: return@LaunchedEffect
        if (!tokenStoreReady || offlineMode || anilistToken.isNullOrBlank()) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            refreshOfficialNewsUnreadIfDue(userId)
            while (true) {
                delay(30 * 60_000L)
                if (!notificationsDialogIsOpen) refreshOfficialNewsUnreadIfDue(userId)
            }
        }
    }

    LaunchedEffect(aniListApi, catalogueRetry, offlineMode, adultContentFilter) {
        if (offlineMode) {
            catalogueLoading = false
            animeCatalogueError = null
            mangaCatalogueError = null
            return@LaunchedEffect
        }
        catalogueLoading = true
        animeCatalogueError = null
        mangaCatalogueError = null
        val categoryQueries = listOf(
            AniListBrowseQuery(type = MediaType.ANIME, sort = "TRENDING_DESC", perPage = 35, includeAdult = adultContentFilter),
            AniListBrowseQuery(type = MediaType.ANIME, sort = "POPULARITY_DESC", perPage = 35, includeAdult = adultContentFilter),
            AniListBrowseQuery(type = MediaType.ANIME, sort = "SCORE_DESC", perPage = 35, includeAdult = adultContentFilter),
            AniListBrowseQuery(type = MediaType.ANIME, sort = "FAVOURITES_DESC", perPage = 35, includeAdult = adultContentFilter),
            AniListBrowseQuery(type = MediaType.MANGA, sort = "TRENDING_DESC", perPage = 35, includeAdult = adultContentFilter),
            AniListBrowseQuery(type = MediaType.MANGA, sort = "POPULARITY_DESC", perPage = 35, includeAdult = adultContentFilter),
            AniListBrowseQuery(type = MediaType.MANGA, sort = "SCORE_DESC", perPage = 35, includeAdult = adultContentFilter),
            AniListBrowseQuery(type = MediaType.MANGA, sort = "FAVOURITES_DESC", perPage = 35, includeAdult = adultContentFilter),
            AniListBrowseQuery(type = MediaType.ANIME, status = "RELEASING", sort = "START_DATE_DESC", perPage = 50, includeAdult = adultContentFilter),
            AniListBrowseQuery(type = MediaType.MANGA, status = "RELEASING", sort = "START_DATE_DESC", perPage = 50, includeAdult = adultContentFilter)
        )
        val categoryResults = coroutineScope {
            categoryQueries.map { query ->
                async { aniListApi.getBrowseMediaResult(query) }
            }.awaitAll()
        }
        fun cardsAt(index: Int, requiredStatus: MediaStatus? = null): List<TitleCard> = when (val result = categoryResults[index]) {
            is AniListResult.Success -> result.value.media
                .filter { requiredStatus == null || it.status == requiredStatus }
                .map { it.toTitleCard() }
            is AniListResult.Failure -> emptyList()
        }
        animeTrendingTitles = cardsAt(0)
        animePopularTitles = cardsAt(1)
        animeTopRatedTitles = cardsAt(2)
        animeFavouriteTitles = cardsAt(3)
        mangaTrendingTitles = cardsAt(4)
        mangaPopularTitles = cardsAt(5)
        mangaTopRatedTitles = cardsAt(6)
        mangaFavouriteTitles = cardsAt(7)
        animeNewReleaseTitles = cardsAt(8, MediaStatus.RELEASING)
        mangaNewReleaseTitles = cardsAt(9, MediaStatus.RELEASING)
        animeTitles = animeTrendingTitles.ifEmpty { animePopularTitles }
        mangaTitles = mangaTrendingTitles.ifEmpty { mangaPopularTitles }
        if (animeTitles.isEmpty()) {
            animeCatalogueError = (categoryResults[0] as? AniListResult.Failure)?.error?.toDisplayMessage()
        }
        if (mangaTitles.isEmpty()) {
            mangaCatalogueError = (categoryResults[4] as? AniListResult.Failure)?.error?.toDisplayMessage()
        }
        catalogueLoading = false
    }

    val appColorScheme = if (isLightTheme) {
        lightColorScheme(background = Ink, surface = Surface, surfaceVariant = SurfaceRaised, primary = SilverBright, secondary = Silver, tertiary = AccentBright, onBackground = White, onSurface = White, onSurfaceVariant = Muted, outline = Line)
    } else {
        darkColorScheme(background = Ink, surface = Surface, surfaceVariant = SurfaceRaised, primary = SilverBright, secondary = Silver, tertiary = AccentBright, onBackground = White, onSurface = White, onSurfaceVariant = Muted, outline = Line)
    }
    SideEffect {
        val activity = uiContext as? android.app.Activity
        if (activity != null) {
            val controller = WindowInsetsControllerCompat(activity.window, activity.window.decorView)
            val lightSystemBars = isLightTheme && !showNotificationsDialog
            controller.isAppearanceLightStatusBars = lightSystemBars
            controller.isAppearanceLightNavigationBars = lightSystemBars
        }
    }
    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity.density, baseDensity.fontScale, appearanceFontScale, appearanceDensityScale) {
        Density(baseDensity.density * appearanceDensityScale, baseDensity.fontScale * appearanceFontScale)
    }
    val fontFamily = when (appearanceFontFamilyName) {
        "Serif" -> FontFamily.Serif
        "Monospace" -> FontFamily.Monospace
        else -> FontFamily.Default
    }
    val appTypography = remember(appearanceFontFamilyName) {
        Typography().withFontFamily(fontFamily)
    }
    CompositionLocalProvider(LocalDensity provides scaledDensity, LocalReducedMotion provides reducedMotionEnabled) {
      SilverShimmerProvider {
      MaterialTheme(colorScheme = appColorScheme, typography = appTypography) {
        CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = fontFamily)) {
        Box(Modifier.fillMaxSize().background(if (showProfileSheet) Color.Transparent else Ink)) {
            if (!showProfileSheet && appearanceBackgroundStyle != "Solid") {
                val backdropUri = appearanceBackgroundUri
                if (!backdropUri.isNullOrBlank()) {
                    AsyncImage(
                        model = android.net.Uri.parse(backdropUri),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(34.dp)
                            .alpha(if (transparencyEnabled) 0.9f else 0.82f),
                    )
                } else if (appearanceBackgroundStyle == "Blurred") {
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.radialGradient(
                                listOf(SilverBright.copy(alpha = 0.16f), Color(0xFF090A0D), Ink),
                            )
                        )
                    )
                }
            }
        if (setupPage < 4) {
            SetupFlow(
                page = setupPage,
                accepted = acceptedTerms,
                downloadQuality = downloadQuality,
                repositoryChoice = repositoryChoice,
                customRepos = customRepos,
                anilistToken = anilistToken,
                anilistUser = anilistUser,
                isVerifyingToken = isVerifyingToken,
                tokenError = tokenError,
                onSaveToken = { token ->
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) { AniListTokenStore.write(appContext, token) }
                            tokenStoreReady = true
                            anilistToken = token
                        } catch (_: Exception) {
                            tokenError = "Could not securely save the AniList credential."
                        }
                    }
                },
                onLogoutToken = { anilistToken = null; anilistUser = null; profileTargetUser = null },
                onAcceptedChange = { acceptedTerms = it },
                onQualityChange = {
                    downloadQuality = it
                    preferences.edit().putString("downloads_quality_limit", it).apply()
                },
                onRepositoryChange = { choice ->
                    repositoryChoice = choice
                    if (choice == "Auto") {
                        customRepos = emptyList()
                        syncRepositories("Auto", emptyList())
                    }
                },
                onAddCustomRepo = { url, name ->
                    val newRepo = SourceRepositorySetting(name, url, false)
                    if (repositoryChoice == "Auto") {
                        repositoryChoice = "Custom"
                        customRepos = listOf(newRepo)
                    } else {
                        if (customRepos.none { it.url == url }) {
                            customRepos = customRepos + newRepo
                        }
                    }
                    syncRepositories("Custom", customRepos)
                },
                onRemoveCustomRepo = { url ->
                    val updated = customRepos.filter { it.url != url }
                    customRepos = updated
                    if (updated.isEmpty()) {
                        repositoryChoice = "Auto"
                        syncRepositories("Auto", emptyList())
                    } else {
                        syncRepositories("Custom", updated)
                    }
                },
                onContinue = { next ->
                    setupPage = next
                    preferences.edit().putInt("setup_page", next).apply()
                },
                onFinish = {
                    syncRepositories(repositoryChoice, customRepos)
                    setupPage = 4
                    preferences.edit().putInt("setup_page", 4).apply()
                },
            )
        } else {
            val currentScreenKey = when {
                showExtensions -> "extensions"
                showSettings -> "settings"
                selected != null -> "detail_${selected?.anilistId ?: selected?.title}"
                profileConnectionsTarget != null && !profileConnectionsShowingProfile -> "profile_connections_${profileConnectionsTarget?.user?.id}_${profileConnectionsTarget?.direction}"
                profileLibraryTarget != null -> "profile_library_${profileLibraryTarget?.user?.id}_${profileLibraryTarget?.type}"
                categoryViewRequest != null -> "category_${categoryViewRequest?.type}_${categoryViewRequest?.title}"
                else -> "main"
            }
            var lastSelectedDetail by remember { mutableStateOf<TitleCard?>(null) }
            if (selected != null) {
                lastSelectedDetail = selected
            }
            val currentDetail = selected ?: lastSelectedDetail

            Scaffold(
                modifier = Modifier.fillMaxSize().drawWithContent {
                    if (!showProfileSheet) drawContent()
                },
                containerColor = Color.Transparent,
                bottomBar = {
                    if (!showExtensions && selected == null && profileLibraryTarget == null && (profileConnectionsTarget == null || profileConnectionsShowingProfile) && categoryViewRequest == null) {
                        AnimatedVisibility(
                            visible = bottomNavigationVisible,
                            enter = if (reducedMotionEnabled) EnterTransition.None else fadeIn(),
                            exit = if (reducedMotionEnabled) ExitTransition.None else fadeOut(),
                        ) {
                            MobileNavigation(selected = if (showSettings) "Settings" else tab) { selectedTab ->
                                searchVisible = false
                                showSettings = false
                                showExtensions = false
                                selected = null
                                profileConnectionsTarget = null
                                profileConnectionsShowingProfile = false
                                profileReturnTab = null
                                profileReturnToFriendsFollowing = false
                                profileReturnToNotifications = false
                                openFriendsFollowing = false
                                if (selectedTab == "Profile") {
                                    profileTargetUser = null
                                    profileSectionTarget = "Overview"
                                }
                                tab = selectedTab
                            }
                        }
                    }
                },
            ) { padding ->
                Box(Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = currentScreenKey,
                        modifier = Modifier.fillMaxSize().nestedScroll(bottomNavigationScroll),
                        transitionSpec = {
                            if (reducedMotionEnabled) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else {
                                (fadeIn(animationSpec = tween(220)) + slideInHorizontally(animationSpec = tween(220)) { it / 8 })
                                    .togetherWith(fadeOut(animationSpec = tween(180)) + slideOutHorizontally(animationSpec = tween(180)) { -it / 8 })
                            }
                        },
                        label = "screen_transition"
                    ) { screenKey ->
                    when {
                        screenKey == "extensions" -> ExtensionTorrentManagementScreen(
                            modifier = Modifier.fillMaxSize().padding(padding).statusBarsPadding(),
                            state = managementState,
                            onBack = {
                                showExtensions = false
                                if (extensionReturnToSettings) {
                                    showSettings = true
                                    extensionReturnToSettings = false
                                } else if (extensionReturnToProfile) {
                                    showProfileSheet = true
                                    extensionReturnToProfile = false
                                }
                            },
                            onOpenExtension = { extensionId ->
                                browsingExtension = managementState.registry.extension(extensionId)
                            }
                        )
                        screenKey == "settings" -> SettingsScreen(
                            Modifier.fillMaxSize().padding(padding),
                            anilistUser = anilistUser,
                            anilistToken = anilistToken,
                            onManageAniList = { showAniListAuthDialog = true },
                            onOpenUserProfile = { user ->
                                profileReturnTab = tab
                                profileReturnToFriendsFollowing = true
                                profileReturnToNotifications = false
                                profileTargetUser = user
                                profileSectionTarget = "Overview"
                                tab = "Profile"
                                showSettings = false
                            },
                            incognitoMode = incognitoMode,
                            adultContentEnabled = adultContentEnabled,
                            showAdultContentInList = showAdultContentInList,
                            mixedContentEnabled = mixedContentEnabled,
                            appLockEnabled = appLockEnabled,
                            onBack = { showSettings = false; openDownloadSettings = false },
                            onExtensions = { extensionReturnToProfile = false; extensionReturnToSettings = true; showExtensions = true },
                            preferences = preferences,
                            openFriendsFollowing = openFriendsFollowing,
                            onInitialSettingsDestinationConsumed = {
                                openFriendsFollowing = false
                                openDownloadSettings = false
                            },
                            onDownloads = { showDownloadsDialog = true },
                            openDownloadSettings = openDownloadSettings,
                            onIncognitoChange = {
                                incognitoMode = it
                                preferences.edit().putBoolean("incognito_mode", it).apply()
                            },
                            onAdultContentChange = {
                                if (it) {
                                    mixedContentEnabled = false
                                    preferences.edit().putBoolean("mixed_content_enabled", false).apply()
                                }
                                val token = anilistToken?.takeIf(String::isNotBlank)
                                if (token != null && !offlineMode) {
                                    scope.launch {
                                        when (val result = aniListApi.updateDisplayAdultContent(token, it)) {
                                            is AniListResult.Success -> {
                                                adultContentEnabled = result.value
                                                preferences.edit().putBoolean("adult_content_enabled", result.value).apply()
                                                libraryStateHolder.refreshFromAniList()
                                            }
                                            is AniListResult.Failure -> Toast.makeText(
                                                appContext,
                                                "AniList could not update the 18+ setting: ${result.error.toDisplayMessage()}",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                } else {
                                    adultContentEnabled = it
                                    preferences.edit().putBoolean("adult_content_enabled", it).apply()
                                }
                            },
                            onShowAdultContentInListChange = {
                                showAdultContentInList = it
                                preferences.edit().putBoolean("show_adult_content_in_list", it).apply()
                            },
                            onMixedContentChange = {
                                mixedContentEnabled = it
                                preferences.edit().putBoolean("mixed_content_enabled", it).apply()
                                if (it) {
                                    adultContentEnabled = false
                                    preferences.edit().putBoolean("adult_content_enabled", false).apply()
                                    val token = anilistToken?.takeIf(String::isNotBlank)
                                    if (token != null && !offlineMode) {
                                        scope.launch {
                                            when (val result = aniListApi.updateDisplayAdultContent(token, false)) {
                                                is AniListResult.Success -> libraryStateHolder.refreshFromAniList()
                                                is AniListResult.Failure -> Toast.makeText(
                                                    appContext,
                                                    "AniList could not update the 18+ setting: ${result.error.toDisplayMessage()}",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }
                                    }
                                }
                            },
                            onAppLockChange = {
                                appLockEnabled = it
                                appUnlocked = true
                            },
                            onAutoHideNavigationChange = {
                                autoHideBottomNavigation = it
                                preferences.edit().putBoolean("ui_auto_hide_bottom_navigation", it).apply()
                            },
                            onAutoSyncChange = { autoSyncProgress = it },
                            onDefaultTabChange = { tab = it },
                            onBackupRestored = {
                                tab = preferences.getString("default_home_tab", "Home") ?: "Home"
                                autoSyncProgress = preferences.getBoolean("tracking_auto_sync", true)
                                incognitoMode = preferences.getBoolean("incognito_mode", false)
                                offlineMode = preferences.getBoolean("offline_mode", false)
                                adultContentEnabled = preferences.getBoolean("adult_content_enabled", false)
                                showAdultContentInList = preferences.getBoolean("show_adult_content_in_list", true)
                                mixedContentEnabled = preferences.getBoolean("mixed_content_enabled", false)
                                autoHideBottomNavigation = preferences.getBoolean("ui_auto_hide_bottom_navigation", true)
                                scope.launch { managementState.restoreSettings() }
                            },
                        )
                        screenKey.startsWith("profile_connections_") && profileConnectionsTarget != null && !profileConnectionsShowingProfile -> FriendsFollowingScreen(
                            accessToken = anilistToken,
                            viewer = profileConnectionsTarget!!.user,
                            initialDirection = profileConnectionsTarget!!.direction,
                            isProfileView = true,
                            onManageAniList = { showAniListAuthDialog = true },
                            onOpenUserProfile = { user ->
                                profileConnectionsShowingProfile = true
                                profileTargetUser = user
                                profileSectionTarget = "Overview"
                            },
                            onBack = {
                                profileConnectionsTarget = null
                                profileConnectionsShowingProfile = false
                            },
                            modifier = Modifier.fillMaxSize().padding(padding)
                        )
                        screenKey.startsWith("profile_library_") && profileLibraryTarget != null -> ProfileLibraryScreen(
                            user = profileLibraryTarget!!.user,
                            initialType = profileLibraryTarget!!.type,
                            localEntries = libraryState.allEntries.takeIf { profileLibraryTarget!!.user.id == anilistUser?.id },
                            localLoading = libraryState.isLoading,
                            offlineMode = offlineMode,
                            includeAdultContent = showAdultContentInList,
                            api = aniListApi,
                            onBack = { profileLibraryTarget = null },
                            onSelect = { selected = it },
                            modifier = Modifier.fillMaxSize().padding(padding)
                        )
                        screenKey.startsWith("category_") && categoryViewRequest != null -> CategoryViewAllScreen(
                            request = categoryViewRequest!!,
                            api = aniListApi,
                            adultContentFilter = adultContentFilter,
                            onBack = { categoryViewRequest = null },
                            onSelect = { selected = it },
                            onOpenListEditor = openQuickListEditor,
                            modifier = Modifier.fillMaxSize().padding(padding)
                        )
                        screenKey.startsWith("detail_") && currentDetail != null -> DetailPage(
                            title = currentDetail,
                            saved = libraryState.allEntries.any { it.media.title.displayTitle == currentDetail.title },
                            onBack = { backFromSelectedDetail() },
                            onSave = { Toast.makeText(appContext, "Connect AniList to manage your list", Toast.LENGTH_SHORT).show() },
                            onListEntrySaved = { libraryStateHolder.refreshFromAniList() },
                            onWatch = { },
                            onRead = { },
                            registry = managementState.registry,
                            providerMappings = managementState.providerMediaMappings,
                            onExtensions = { extensionReturnToSettings = false; extensionReturnToProfile = false; showExtensions = true },
                            onOpenExtensionBrowse = { extensionId ->
                                browsingExtension = managementState.registry.extension(extensionId)
                            },
                            anilistToken = anilistToken,
                            libraryStateHolder = libraryStateHolder,
                            onOpenRelatedMedia = { relatedId ->
                                val current = selected
                                scope.launch {
                                    when (val result = AniListApi().getMediaDetailsResult(relatedId)) {
                                        is AniListResult.Success -> result.value?.let { related ->
                                            if (current != null) relatedDetailStack = relatedDetailStack + current
                                            selected = related.toTitleCard()
                                        }
                                        is AniListResult.Failure -> Toast.makeText(appContext, result.error.toDisplayMessage(), Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        )
                        else -> MainPage(
                            tab = tab,
                            searchVisible = searchVisible,
                            onToggleSearch = { searchVisible = !searchVisible },
                            animeTitles = if (adultContentFilter != false) animeTitles else animeTitles.filterNot { it.rawMedia?.isAdult == true },
                            mangaTitles = if (adultContentFilter != false) mangaTitles else mangaTitles.filterNot { it.rawMedia?.isAdult == true },
                            animeTrendingTitles = if (adultContentFilter != false) animeTrendingTitles else animeTrendingTitles.filterNot { it.rawMedia?.isAdult == true },
                            animePopularTitles = if (adultContentFilter != false) animePopularTitles else animePopularTitles.filterNot { it.rawMedia?.isAdult == true },
                            animeTopRatedTitles = if (adultContentFilter != false) animeTopRatedTitles else animeTopRatedTitles.filterNot { it.rawMedia?.isAdult == true },
                            animeFavouriteTitles = if (adultContentFilter != false) animeFavouriteTitles else animeFavouriteTitles.filterNot { it.rawMedia?.isAdult == true },
                            animeNewReleaseTitles = if (adultContentFilter != false) animeNewReleaseTitles else animeNewReleaseTitles.filterNot { it.rawMedia?.isAdult == true },
                            mangaTrendingTitles = if (adultContentFilter != false) mangaTrendingTitles else mangaTrendingTitles.filterNot { it.rawMedia?.isAdult == true },
                            mangaPopularTitles = if (adultContentFilter != false) mangaPopularTitles else mangaPopularTitles.filterNot { it.rawMedia?.isAdult == true },
                            mangaTopRatedTitles = if (adultContentFilter != false) mangaTopRatedTitles else mangaTopRatedTitles.filterNot { it.rawMedia?.isAdult == true },
                            mangaFavouriteTitles = if (adultContentFilter != false) mangaFavouriteTitles else mangaFavouriteTitles.filterNot { it.rawMedia?.isAdult == true },
                            mangaNewReleaseTitles = if (adultContentFilter != false) mangaNewReleaseTitles else mangaNewReleaseTitles.filterNot { it.rawMedia?.isAdult == true },
                            catalogueLoading = catalogueLoading,
                            animeCatalogueError = animeCatalogueError,
                            mangaCatalogueError = mangaCatalogueError,
                            onRetryCatalogue = {
                                catalogueLoading = true
                                animeCatalogueError = null
                                mangaCatalogueError = null
                                catalogueRetry++
                                libraryStateHolder.refreshFromAniList()
                            },
                            search = search,
                            onSearch = { search = it },
                            anilistUser = anilistUser,
                            unreadNotificationCount = (anilistUser?.unreadNotificationCount ?: 0) + localNotificationUnreadCount,
                            profileUser = profileTargetUser,
                            anilistToken = anilistToken,
                            incognitoMode = incognitoMode,
                            offlineMode = offlineMode,
                            adultContentFilter = adultContentFilter,
                            showAdultContentInList = showAdultContentInList,
                            onGoOnline = {
                                offlineMode = false
                                preferences.edit().putBoolean("offline_mode", false).apply()
                            },
                            initialProfileSection = profileSectionTarget,
                            onOpenForums = {
                                runCatching {
                                    appContext.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://anilist.co/forum")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            },
                            onConnectAniList = { showAniListAuthDialog = true },
                            onManageAniListBanner = {
                                runCatching {
                                    appContext.startActivity(
                                        Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://anilist.co/settings/profile"))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            onSelect = { selected = it },
                            onOpenListEditor = openQuickListEditor,
                            onOpenProfileLibrary = { user, type -> profileLibraryTarget = ProfileLibraryTarget(user, type) },
                            onOpenProfileConnections = { user, followers ->
                                profileLibraryTarget = null
                                profileConnectionsTarget = ProfileConnectionsTarget(
                                    user = user,
                                    direction = if (followers) AniListConnectionDirection.FOLLOWERS else AniListConnectionDirection.FOLLOWING
                                )
                                profileConnectionsShowingProfile = false
                            },
                            libraryStateHolder = libraryStateHolder,
                            searchProviders = searchProviders,
                            extensionRegistry = managementState.registry,
                            onSettings = { showProfileSheet = true },
                            onExtensions = { extensionReturnToSettings = false; extensionReturnToProfile = false; showExtensions = true },
                            onOpenCategoryViewAll = { categoryViewRequest = it },
                            modifier = Modifier.fillMaxSize().padding(padding),
                        )
                    }
                    }
                    AniListRateLimitBanner(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    if (quickEditTitle != null && !anilistToken.isNullOrBlank()) {
                        ListEntryEditorSheet(
                            title = quickEditTitle!!,
                            anilistToken = anilistToken!!,
                            libraryStateHolder = libraryStateHolder,
                            onDismiss = { quickEditTitle = null },
                            onSaveSuccess = { libraryStateHolder.refreshFromAniList() }
                        )
                    }
                }
            }
            if (showProfileSheet) {
                ProfileBottomSheet(
                    user = anilistUser,
                    unreadNotificationCount = (anilistUser?.unreadNotificationCount ?: 0) + localNotificationUnreadCount,
                    incognitoMode = incognitoMode,
                    onIncognitoToggle = {
                        incognitoMode = it
                        preferences.edit().putBoolean("incognito_mode", it).apply()
                    },
                    offlineMode = offlineMode,
                    onOfflineModeToggle = {
                        offlineMode = it
                        if (it) selected = null
                        preferences.edit().putBoolean("offline_mode", it).apply()
                    },
                    onDismiss = { showProfileSheet = false },
                    onViewProfile = {
                        profileReturnTab = tab.takeIf { it != "Profile" }
                        profileReturnToFriendsFollowing = false
                        profileReturnToNotifications = false
                        profileTargetUser = null
                        profileSectionTarget = "Overview"
                        showProfileSheet = false
                        tab = "Profile"
                    },
                    onExtensions = { extensionReturnToSettings = false; extensionReturnToProfile = true; showExtensions = true },
                    onDownloads = { downloadsReturnToProfile = true; showDownloadsDialog = true },
                    onFriendsFollowing = {
                        openFriendsFollowing = true
                        openDownloadSettings = false
                        showSettings = true
                    },
                    onActivities = {
                        profileReturnTab = tab.takeIf { it != "Profile" }
                        profileReturnToFriendsFollowing = false
                        profileReturnToNotifications = false
                        profileTargetUser = null
                        profileSectionTarget = "Activity"
                        showProfileSheet = false
                        tab = "Profile"
                    },
                    onSettings = { openDownloadSettings = false; showSettings = true },
                    onLogout = {
                        if (anilistUser != null) {
                            anilistToken = null
                            anilistUser = null
                            profileTargetUser = null
                        } else {
                            showAniListAuthDialog = true
                        }
                    },
                    onNotifications = {
                        showProfileSheet = false
                        val token = anilistToken?.takeIf(String::isNotBlank)
                        if (token == null || offlineMode) {
                            showNotificationsDialog = true
                        } else {
                            scope.launch {
                                refreshAuthenticatedUserIfDue(token, force = true)
                                showNotificationsDialog = true
                            }
                        }
                    }
                )
            }
            if (showDownloadsDialog) {
                DownloadsLocalMediaDialog(
                    onDismiss = {
                        showDownloadsDialog = false
                        if (downloadsReturnToProfile) {
                            showProfileSheet = true
                            downloadsReturnToProfile = false
                        }
                    },
                    onOpenSettings = {
                        showDownloadsDialog = false
                        downloadsReturnToProfile = false
                        openDownloadSettings = true
                        showSettings = true
                    }
                )
            }
            browsingExtension?.let { extension ->
                Dialog(
                    onDismissRequest = { browsingExtension = null },
                    properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
                ) {
                    ExtensionBrowseScreen(
                        extension = extension,
                        onBack = { browsingExtension = null },
                        onOpenMedia = { media ->
                            browsingExtension = null
                            if (showExtensions) {
                                returnToExtensionStoreAfterBrowseDetail = true
                                previousDetailAfterExtensionBrowse = null
                                showExtensions = false
                            } else {
                                previousDetailAfterExtensionBrowse = selected
                            }
                            selected = media.toTitleCard().copy(
                                sourceId = extension.manifest.id,
                                sourceLabel = extension.manifest.name
                            )
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            if (showNotificationsDialog) {
                AniListNotificationsScreen(
                    api = aniListApi,
                    accessToken = anilistToken,
                    notificationAccountId = anilistUser?.id,
                    unreadNotificationCount = anilistUser?.unreadNotificationCount ?: 0,
                    offlineMode = offlineMode,
                    showAdultContent = adultContentFilter != false,
                    onDismiss = { showNotificationsDialog = false },
                    onConnectAniList = {
                        showNotificationsDialog = false
                        showAniListAuthDialog = true
                    },
                    onOpenMedia = { mediaId ->
                        scope.launch {
                            when (val result = aniListApi.getMediaDetailsResult(mediaId, anilistToken)) {
                                is AniListResult.Success -> {
                                    val media = result.value
                                    if (media != null) {
                                        selected = media.toTitleCard()
                                        showNotificationsDialog = false
                                    } else {
                                        Toast.makeText(appContext, "This AniList title is no longer available.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                is AniListResult.Failure -> Toast.makeText(
                                    appContext,
                                    result.error.toDisplayMessage(),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    },
                    onOpenUser = { notification ->
                        val userId = notification.userId
                        if (userId != null && userId > 0L) {
                            profileReturnTab = tab
                            profileReturnToFriendsFollowing = false
                            profileReturnToNotifications = true
                            profileTargetUser = User(
                                id = userId,
                                name = notification.userName?.takeIf(String::isNotBlank) ?: "AniList user",
                                avatar = notification.userAvatar
                            )
                            profileSectionTarget = "Overview"
                            showNotificationsDialog = false
                            tab = "Profile"
                        }
                    },
                    onOpenSocial = { notification: AniListNotification ->
                        val url = notification.activityId?.let { "https://anilist.co/activity/$it" }
                            ?: notification.userId?.let { "https://anilist.co/user/$it" }
                        if (url != null) runCatching {
                            uiContext.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                        }
                    },
                    onOpenNews = { item: AniListOfficialNewsItem ->
                        selectedNewsArticle = item
                        showNotificationsDialog = false
                    },
                    onUnreadCountReset = {
                        anilistUser = anilistUser?.copy(unreadNotificationCount = 0)
                    },
                    onLocalUnreadCountChanged = { count ->
                        localNotificationUnreadCount = count
                        preferences.edit()
                            .putInt("notification_local_total_${anilistUser?.id ?: 0L}", count)
                            .apply()
                    }
                )
            }
            selectedNewsArticle?.let { item ->
                AniListNewsArticleDialog(item = item, onDismiss = { selectedNewsArticle = null })
            }
            if (showAniListAuthDialog) {
                AniListAccountDialog(
                    anilistUser = anilistUser,
                    anilistToken = anilistToken,
                    isVerifying = isVerifyingToken,
                    tokenError = tokenError,
                    onSaveToken = { token ->
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) { AniListTokenStore.write(appContext, token) }
                                tokenStoreReady = true
                                anilistToken = token
                                showAniListAuthDialog = false
                            } catch (_: Exception) {
                                tokenError = "Could not securely save the AniList credential."
                            }
                        }
                    },
                    onLogout = {
                        anilistToken = null
                        anilistUser = null
                    },
                    onDismiss = { showAniListAuthDialog = false }
                )
            }
        }
        if (setupPage >= 4 && appLockEnabled && !appUnlocked) {
            AppLockGate { pin ->
                if (AppLockStore.verify(appContext, pin)) {
                    appUnlocked = true
                    true
                } else false
            }
        }
        }
        }
      }
      }
    }
}
