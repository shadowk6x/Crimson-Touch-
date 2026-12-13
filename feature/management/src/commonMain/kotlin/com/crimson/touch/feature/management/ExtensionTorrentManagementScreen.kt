package com.crimson.touch.feature.management

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crimson.touch.core.model.ExtensionType
import com.crimson.touch.core.model.DefaultRepositories
import com.crimson.touch.core.model.Media
import com.crimson.touch.core.model.SourceRepositorySetting
import com.crimson.touch.core.model.Torrent
import com.crimson.touch.core.model.deriveRepositoryName
import com.crimson.touch.core.model.normalizeRepositoryUrl
import com.crimson.touch.core.network.ProviderError
import com.crimson.touch.core.network.ProviderResult
import com.crimson.touch.core.network.anilist.AniListApi
import com.crimson.touch.core.network.createHttpClient
import com.crimson.touch.core.network.extension.AniListMediaExtension
import com.crimson.touch.core.network.extension.ExtensionCapability
import com.crimson.touch.core.network.extension.ExtensionPackageValidator
import com.crimson.touch.core.network.extension.ExtensionRegistry
import com.crimson.touch.core.repository.ExtensionPackageManager
import com.crimson.touch.core.repository.InstalledExtensionPackage
import com.crimson.touch.core.repository.InstalledExtensionPackageStore
import com.crimson.touch.core.repository.ManagementSettingsStore
import com.crimson.touch.core.repository.PlatformExtensionLoader
import com.crimson.touch.core.repository.ProviderMediaMappingStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class SourceRepository(
    val name: String,
    val url: String,
    val builtIn: Boolean,
    val status: String = if (builtIn) "Ready" else "Not refreshed",
    val lastRefreshed: String? = null,
    val error: String? = null
)

data class CatalogItem(
    val id: String,
    val name: String,
    val version: String,
    val description: String,
    val packageUrl: String? = null,
    val type: ExtensionType = ExtensionType.ANIME,
    val repositoryUrl: String? = null,
    val isNsfw: Boolean = false,
    val lang: String = "en",
    val iconUrl: String? = null,
    val hasSub: Boolean = true,
    val hasDub: Boolean = false
)

class ExtensionTorrentManagementState(
    private val settingsStore: ManagementSettingsStore,
    packageStore: InstalledExtensionPackageStore,
    val allowLoopbackHttp: Boolean = false,
    platformLoader: PlatformExtensionLoader? = null,
    var onPlatformInstallApk: (suspend (pkgName: String, packageUrl: String) -> Boolean)? = null,
    var onPlatformUninstallApk: (suspend (pkgName: String) -> Unit)? = null
) {
    val providerMediaMappings = ProviderMediaMappingStore(settingsStore)
    val registry = ExtensionRegistry()
    val anilist = AniListApi()
    val packageManager = ExtensionPackageManager(createHttpClient(), settingsStore, packageStore, allowLoopbackHttp, platformLoader)
    val installedPackages = mutableStateListOf<InstalledExtensionPackage>()
    val extensionEnabledMap = mutableStateMapOf<String, Boolean>()
    var anilistInstalled by mutableStateOf(false)
    val repositories = mutableStateListOf(SourceRepository("Crimson Touch Built-in", "builtin://crimson-touch", true))
    var repositoryUrl by mutableStateOf("")
    var repositoryMessage by mutableStateOf("Extension catalogue ready.")
    var catalog by mutableStateOf<List<CatalogItem>>(emptyList())
    var catalogLoading by mutableStateOf(false)
    var section by mutableStateOf("Extensions")
    var torznabEndpoint by mutableStateOf("")
    var torznabApiKey by mutableStateOf("")
    var torznabCategory by mutableStateOf("")
    var torrentQuery by mutableStateOf("")
    var torrentResults by mutableStateOf<List<Torrent>>(emptyList())
    var torrentSearchMessage by mutableStateOf("Search an enabled provider to see releases.")
    var selectedTorrent by mutableStateOf<Torrent?>(null)
    var torrentMessage by mutableStateOf("Connect an indexer you are authorized to use.")
    var animeQuery by mutableStateOf("")
    var animeResults by mutableStateOf<List<Media>>(emptyList())
    var selectedAnime by mutableStateOf<Media?>(null)
    var animeMessage by mutableStateOf("Search anime from your connected catalogue.")
    var loading by mutableStateOf(false)
    var settingsReady by mutableStateOf(false)
    var torznabCredentialReady by mutableStateOf(false)
    var settingsError by mutableStateOf<String?>(null)
    var installedError by mutableStateOf<String?>(null)
    var catalogError by mutableStateOf<String?>(null)

    // Category & Language Filters for Installed & Available.
    var installedCategory by mutableStateOf("All")
    var availableCategory by mutableStateOf("All")
    // Never hide an installed source just because it doesn't match English.
    // Users can narrow this list from the language chip when they want to.
    var installedLanguage by mutableStateOf("All")
    var availableLanguage by mutableStateOf("All")

    // Live Search State
    var searchQuery by mutableStateOf("")
    var isSearching by mutableStateOf(false)

    // Filter State ("All" default)
    var filterNsfw by mutableStateOf("All")
    var filterInstall by mutableStateOf("All")

    // Dialog States
    var apiKeyVisible by mutableStateOf(false)
    var showFilterDialog by mutableStateOf(false)
    var showAddRepoDialog by mutableStateOf(false)
    var showEndpointDialog by mutableStateOf(false)
    var showCategoryDialog by mutableStateOf(false)
    var showApiKeyDialog by mutableStateOf(false)
    var showLanguageDialogTarget by mutableStateOf<String?>(null)
    var testingEndpointConnection by mutableStateOf(false)
    var endpointConnectionActive by mutableStateOf(false)
    var endpointConnectionMessage by mutableStateOf("Not connected")

    suspend fun discoverAllRepositories() {
        catalogLoading = true
        try {
            val items = mutableListOf<CatalogItem>()
            var lastError: String? = null
            for (repo in repositories) {
                if (repo.builtIn) continue
                when (val result = packageManager.discover(repo.url)) {
                    is ProviderResult.Success -> {
                        val mapped = result.value.map { pkg ->
                            CatalogItem(
                                id = pkg.id,
                                name = pkg.name,
                                version = pkg.version,
                                description = pkg.description,
                                packageUrl = pkg.packageUrl,
                                type = pkg.type,
                                repositoryUrl = pkg.repositoryUrl ?: repo.url.removePrefix("https://").removePrefix("raw.githubusercontent.com/"),
                                isNsfw = pkg.isNsfw,
                                lang = pkg.lang,
                                iconUrl = pkg.iconUrl,
                                hasSub = pkg.hasSub,
                                hasDub = pkg.hasDub
                            )
                        }
                        items += mapped
                    }
                    is ProviderResult.Failure -> lastError = result.error.toString()
                }
            }
            catalog = items.distinctBy { it.id.lowercase() }
            repositoryMessage = if (items.isEmpty()) {
                lastError ?: "No extension catalogues are available. Check the repository URLs and connection."
            } else {
                "Loaded ${catalog.size} extensions."
            }
        } finally {
            catalogLoading = false
        }
    }

    suspend fun restoreSettings() {
        try {
            val settings = settingsStore.readSettings()
            val savedExternalRepositories = settings.repositories.filterNot { it.builtIn }
            val restoredRepositories = if (savedExternalRepositories.isEmpty()) {
                listOf(SourceRepositorySetting("Crimson Touch Built-in", "builtin://crimson-touch", true)) + DefaultRepositories.ALL
            } else {
                listOf(SourceRepositorySetting("Crimson Touch Built-in", "builtin://crimson-touch", true)) + savedExternalRepositories
            }
            repositories.clear()
            repositories.addAll(restoredRepositories.map { SourceRepository(it.name, it.url, it.builtIn) })
            if (registry.extensions().none { it.id == "anilist.catalog" }) {
                registry.register(AniListMediaExtension(anilist))
                anilistInstalled = true
            }
            when (val activation = packageManager.activateInstalled(registry)) {
                is ProviderResult.Success -> {
                    installedPackages.clear()
                    installedPackages.addAll(activation.value)
                    val disabledIds = settings.disabledProviderIds
                    (activation.value.map { it.id } + registry.extensions().map { it.id }).distinct().forEach { id ->
                        val enabled = id !in disabledIds
                        extensionEnabledMap[id] = enabled
                        registry.setEnabled(id, enabled)
                    }
                    installedError = null
                }
                is ProviderResult.Failure -> {
                    installedError = activation.error.toString()
                    repositoryMessage = activation.error.toString()
                }
            }
            torznabEndpoint = sanitizeIndexerEndpoint(settings.torznabEndpoint)
            torznabCategory = settings.torznabCategory
            section = settings.extensionSection.takeIf { it in setOf("Extensions", "Torrents") } ?: "Extensions"
            installedCategory = settings.installedExtensionCategory.takeIf { it in setOf("All", "Anime", "Manga") } ?: "All"
            availableCategory = settings.availableExtensionCategory.takeIf { it in setOf("All", "Anime", "Manga") } ?: "All"
            installedLanguage = settings.installedExtensionLanguage.ifBlank { "All" }
            availableLanguage = settings.availableExtensionLanguage.ifBlank { "All" }
            filterNsfw = settings.extensionNsfwFilter.takeIf { it in setOf("18- Safe", "18+ NSFW", "All") } ?: "All"
            filterInstall = settings.extensionInstallFilter.takeIf { it in setOf("All", "Installed", "Not Installed") } ?: "All"
            try {
                torznabApiKey = settingsStore.readTorznabApiKey().orEmpty()
                torznabCredentialReady = true
            } catch (_: Exception) {
                torznabApiKey = ""
                torznabCredentialReady = false
            }
            settingsReady = true
            settingsError = null

            if (settings.repositories != restoredRepositories) persistSettings()
            if (repositories.any { !it.builtIn }) {
                discoverAllRepositories()
            }
        } catch (_: Exception) {
            repositoryMessage = "Could not restore saved management settings or credentials."
            settingsError = repositoryMessage
            settingsReady = false
        }
    }

    suspend fun persistSettings() {
        try {
            settingsStore.updateSettings { currentSettings ->
                currentSettings.copy(
                    repositories = repositories.map { SourceRepositorySetting(it.name, it.url, it.builtIn) },
                    installedProviderIds = installedPackages.map { it.id }.toSet() +
                        if (anilistInstalled) setOf("anilist.catalog") else emptySet(),
                    disabledProviderIds = extensionEnabledMap.filterValues { !it }.keys intersect (
                        installedPackages.map { it.id }.toSet() + if (anilistInstalled) setOf("anilist.catalog") else emptySet()
                    ),
                    torznabEndpoint = sanitizeIndexerEndpoint(torznabEndpoint),
                    torznabCategory = torznabCategory,
                    extensionSection = section,
                    installedExtensionCategory = installedCategory,
                    availableExtensionCategory = availableCategory,
                    installedExtensionLanguage = installedLanguage,
                    availableExtensionLanguage = availableLanguage,
                    extensionNsfwFilter = filterNsfw,
                    extensionInstallFilter = filterInstall
                )
            }
        } catch (_: Exception) {
            repositoryMessage = "Could not save management settings."
        }
    }

    suspend fun persistTorznabApiKey(value: String) {
        try {
            settingsStore.writeTorznabApiKey(value.takeIf(String::isNotBlank))
        } catch (_: Exception) {
            repositoryMessage = "Could not protect or save the indexer API key on this platform."
        }
    }

    fun markTorznabCredentialEdited() {
        torznabCredentialReady = true
    }

    suspend fun discoverRepository(url: String) = packageManager.discover(url)
    suspend fun installPackage(id: String, version: String, packageUrl: String, displayName: String? = null, type: ExtensionType = ExtensionType.ANIME) =
        packageManager.installFromUrl(packageUrl, id, version, displayName, type)
    suspend fun uninstallPackage(id: String) = packageManager.uninstall(id, registry)

    fun setExtensionEnabled(id: String, enabled: Boolean) {
        extensionEnabledMap[id] = enabled
        registry.setEnabled(id, enabled)
    }

    suspend fun testTorznabConnection() =
        packageManager.testTorznabConnection(torznabEndpoint, torznabApiKey, torznabCategory)

    suspend fun searchTorrents(query: String): com.crimson.touch.core.network.extension.ExtensionTorrentSearchReport {
        if (query.isBlank()) {
            return com.crimson.touch.core.network.extension.ExtensionTorrentSearchReport(emptyList(), emptyMap())
        }
        val extensionReport = registry.searchTorrents(query)
        val results = extensionReport.results.toMutableList()
        val failures = extensionReport.failures.toMutableMap()
        if (torznabEndpoint.isNotBlank()) {
            when (val result = packageManager.searchTorznab(torznabEndpoint, torznabApiKey, torznabCategory, query)) {
                is ProviderResult.Success -> results += result.value
                is ProviderResult.Failure -> failures["Torznab"] = result.error
            }
        } else if (results.isEmpty()) {
            failures["Torznab"] = ProviderError.InvalidRequest("Torznab", "Add a Torznab endpoint to search releases.")
        }
        return com.crimson.touch.core.network.extension.ExtensionTorrentSearchReport(
            results.distinctBy { it.infoHash.lowercase() },
            failures
        )
    }

    suspend fun refreshInstalledPackages() {
        when (val result = packageManager.activateInstalled(registry)) {
            is ProviderResult.Success -> {
                installedPackages.clear()
                installedPackages.addAll(result.value)
                val disabledIds = settingsStore.readSettings().disabledProviderIds
                (result.value.map { it.id } + registry.extensions().map { it.id }).distinct().forEach { id ->
                    val enabled = id !in disabledIds
                    extensionEnabledMap[id] = enabled
                    registry.setEnabled(id, enabled)
                }
                installedError = null
            }
            is ProviderResult.Failure -> {
                installedError = result.error.toString()
                repositoryMessage = result.error.toString()
            }
        }
    }
}

/** Extension and torrent management screen. */
@Composable
fun ExtensionTorrentManagementScreen(
    modifier: Modifier = Modifier,
    state: ExtensionTorrentManagementState,
    onBack: (() -> Unit)? = null,
    onOpenExtension: (String) -> Unit = {}
) {
    ExtensionManagementContent(modifier, state, onBack, onOpenExtension)
}

@Composable
private fun ExtensionManagementContent(
    modifier: Modifier,
    state: ExtensionTorrentManagementState,
    onBack: (() -> Unit)?,
    onOpenExtension: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val busyActions = remember { mutableStateMapOf<String, Boolean>() }
    var addRepositoryError by remember { mutableStateOf<String?>(null) }
    val repositories = state.repositories
    val installed = state.installedPackages
    val catalog = state.catalog
    val registryRevision by state.registry.revision.collectAsState()
    val repositorySnapshot = repositories.toList()
    val installedSnapshot = installed.toList()
    val catalogById = remember(catalog) { catalog.associateBy { it.id.lowercase() } }
    val catalogByName = remember(catalog) { catalog.associateBy { it.name.lowercase() } }
    val installedIds = remember(installedSnapshot, state.anilistInstalled) {
        installedSnapshot.mapTo(mutableSetOf()) { it.id.lowercase() }
    }
    val installedNames = remember(installedSnapshot) { installedSnapshot.mapTo(mutableSetOf()) { it.name.lowercase() } }

    val installedCatalogById = remember(catalog, installedSnapshot) {
        installedSnapshot.associate { item ->
            item.id.lowercase() to (
                catalogById[item.id.lowercase()] ?: catalogByName[item.name.lowercase()]
                    ?: catalog.firstOrNull {
                        item.id.contains(it.id, ignoreCase = true) || it.id.contains(item.id, ignoreCase = true)
                    }
                )
            }
    }
    fun catalogForInstalled(item: InstalledExtensionPackage): CatalogItem? = installedCatalogById[item.id.lowercase()]
    fun languageMatches(value: String, selected: String): Boolean {
        if (selected == "All") return true
        val language = value.trim().lowercase().replace('_', '-')
        val filter = selected.trim().lowercase()
        return language == "all" || language == filter ||
            language.startsWith("$filter-") ||
            (filter == "en" && language == "english") ||
            (filter == "multi" && (language == "multilingual" || language == "multi-language"))
    }

    LaunchedEffect(
        state, repositorySnapshot, installedSnapshot, state.anilistInstalled,
        state.torznabEndpoint, state.torznabCategory, state.settingsReady,
        state.section, state.installedCategory, state.availableCategory,
        state.installedLanguage, state.availableLanguage, state.filterNsfw, state.filterInstall
    ) {
        if (state.settingsReady) state.persistSettings()
    }
    LaunchedEffect(state, state.torznabApiKey, state.settingsReady, state.torznabCredentialReady) {
        if (state.settingsReady && state.torznabCredentialReady) state.persistTorznabApiKey(state.torznabApiKey)
    }

    fun runBusy(key: String, action: suspend () -> Unit) {
        if (busyActions[key] == true) return
        busyActions[key] = true
        scope.launch {
            try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                state.repositoryMessage = error.message ?: "Operation could not be completed."
            } finally {
                busyActions.remove(key)
            }
        }
    }

    fun addRepository() {
        val rawInput = state.repositoryUrl.trim()
        val normalized = normalizeRepositoryUrl(rawInput)
        when {
            rawInput.isBlank() -> addRepositoryError = "Enter a repository URL."
            '?' in rawInput || '#' in rawInput || '@' in rawInput -> addRepositoryError = "URLs cannot contain query credentials."
            repositories.any { it.url == normalized || it.url == rawInput } -> addRepositoryError = "Repository already added."
            else -> {
                try {
                    ExtensionPackageValidator.validateHttpsUrl(normalized, state.allowLoopbackHttp)
                    val name = deriveRepositoryName(normalized)
                    repositories += SourceRepository(name, normalized, false)
                    state.repositoryUrl = ""
                    addRepositoryError = null
                    state.showAddRepoDialog = false
                    scope.launch {
                        state.discoverAllRepositories()
                    }
                } catch (error: IllegalArgumentException) {
                    addRepositoryError = error.message ?: "Enter a valid HTTPS repository URL."
                }
            }
        }
    }



    // Installed List Filtering
    val filteredInstalled = remember(
        installedSnapshot, catalog, state.installedCategory, state.installedLanguage,
        state.searchQuery, state.filterNsfw, registryRevision
    ) { installedSnapshot.filter { item ->
        val catalogRef = catalogForInstalled(item)
        // Android extensions can bundle both anime and manga sources. The
        // package metadata has one type, so use its activated source types.
        val sourceTypes = state.registry.extensions()
            .filter { it.name.equals(item.name, ignoreCase = true) }
            .map { it.type }
        val itemTypes = item.supportedTypes.ifEmpty {
            sourceTypes.toSet().ifEmpty { setOf(item.type) }
        }
        val categoryMatch = when (state.installedCategory) {
            "Anime" -> ExtensionType.ANIME in itemTypes
            "Manga" -> ExtensionType.MANGA in itemTypes || ExtensionType.NOVEL in itemTypes
            else -> true
        }
        val itemLang = state.registry.extensions()
            .firstOrNull { it.name.equals(item.name, ignoreCase = true) }
            ?.lang
            ?.takeIf(String::isNotBlank)
            ?: catalogRef?.lang
            ?: "en"
        val languageMatch = languageMatches(itemLang, state.installedLanguage)

        val searchMatch = state.searchQuery.isBlank() ||
            item.name.contains(state.searchQuery, ignoreCase = true) ||
            item.id.contains(state.searchQuery, ignoreCase = true)

        val isNsfw = catalogRef?.isNsfw ?: com.crimson.touch.core.repository.checkIsNsfw(item.id, item.name)
        val nsfwMatch = when (state.filterNsfw) {
            "18- Safe" -> !isNsfw
            "18+ NSFW" -> isNsfw
            else -> true
        }

        categoryMatch && languageMatch && searchMatch && nsfwMatch
    } }

    // Available List Filtering
    val availableList = remember(
        catalog, installedIds, installedNames, state.availableCategory,
        state.availableLanguage, state.searchQuery, state.filterNsfw
    ) { catalog.filter { item ->
        val isInstalled = item.id.lowercase() in installedIds || item.name.lowercase() in installedNames

        val notInstalled = !isInstalled
        val categoryMatch = when (state.availableCategory) {
            "Anime" -> item.type == ExtensionType.ANIME
            "Manga" -> item.type == ExtensionType.MANGA
            else -> true
        }
        val languageMatch = languageMatches(item.lang, state.availableLanguage)

        val searchMatch = state.searchQuery.isBlank() ||
            item.name.contains(state.searchQuery, ignoreCase = true) ||
            item.id.contains(state.searchQuery, ignoreCase = true) ||
            (item.repositoryUrl?.contains(state.searchQuery, ignoreCase = true) == true)

        val nsfwMatch = when (state.filterNsfw) {
            "18- Safe" -> !item.isNsfw
            "18+ NSFW" -> item.isNsfw
            else -> true
        }

        notInstalled && categoryMatch && languageMatch && searchMatch && nsfwMatch
    } }

    val currentTitle = if (state.section == "Torrents") "Torrents" else "Extensions"
    val currentSubtitle = if (state.section == "Torrents")
        "Manage torrent indexer settings and add custom trackers."
    else
        "Manage metadata providers and torrent indexer settings."

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header with Live Real-Time Search
            ManagementTopHeader(
                title = currentTitle,
                subtitle = currentSubtitle,
                isSearching = state.isSearching,
                searchQuery = state.searchQuery,
                onSearchQueryChange = { state.searchQuery = it },
                onToggleSearch = {
                    state.isSearching = !state.isSearching
                    if (!state.isSearching) state.searchQuery = ""
                },
                onBack = onBack,
                onPlusClick = { state.showAddRepoDialog = true }
            )

            // Segmented Pill Tab Bar
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                GlassPillTabRow(
                    selectedTab = state.section,
                    onTabSelected = { state.section = it }
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.section == "Extensions") {
                    // Section 1: Installed Extensions
                    item {
                        SectionBarHeader(
                            title = "Installed",
                            count = filteredInstalled.size,
                            selectedCategory = state.installedCategory,
                            onCategorySelected = { state.installedCategory = it },
                            onLanguageClick = { state.showLanguageDialogTarget = "installed" },
                            selectedLanguage = state.installedLanguage,
                            onFilterClick = { state.showFilterDialog = true }
                        )
                    }

                    if (filteredInstalled.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, DarkGlassBorder, RoundedCornerShape(14.dp))
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No installed extensions match filters.", color = TextSecondary, fontSize = 13.sp)
                            }
                        }
                    }

                    items(filteredInstalled, key = { it.id }) { item ->
                        val enabled = state.extensionEnabledMap.getOrElse(item.id) { true }
                        val catalogRef = catalogForInstalled(item)
                        val loadedSource = state.registry.extensions().firstOrNull { source ->
                            source.name.equals(item.name, ignoreCase = true) && when (state.installedCategory) {
                                "Anime" -> source.type == ExtensionType.ANIME
                                "Manga" -> source.type == ExtensionType.MANGA || source.type == ExtensionType.NOVEL
                                else -> true
                            }
                        }
                        val isNsfw = catalogRef?.isNsfw ?: com.crimson.touch.core.repository.checkIsNsfw(item.id, item.name)
                        val key = "package:${item.id}"

                        val capabilities = mutableListOf<String>()
                        if (catalogRef?.hasSub != false) capabilities.add("Sub")
                        if (catalogRef?.hasDub == true) capabilities.add("Dub")
                        if (catalogRef?.hasSub != false && catalogRef?.hasDub == true) capabilities.add("Both")

                        val isOutdated = catalogRef != null && compareExtensionVersions(catalogRef.version, item.version) > 0

                        ExtensionItemCard(
                            name = item.name,
                            repoUrl = catalogRef?.repositoryUrl ?: "github.com/${item.name.lowercase()}-repo",
                            version = item.version,
                            iconUrl = loadedSource?.iconUrl ?: catalogRef?.iconUrl,
                            lang = catalogRef?.lang ?: "en",
                            isNsfw = isNsfw,
                            capabilities = capabilities.distinct(),
                            isEnabled = enabled,
                            isInstalled = true,
                            isOutdated = isOutdated,
                            onToggleEnabled = {
                                state.setExtensionEnabled(item.id, it)
                                scope.launch { state.persistSettings() }
                            },
                            onInstallClick = if (isOutdated && catalogRef.packageUrl != null) {
                                {
                                    state.catalogError = null
                                    runBusy(key) {
                                        when (val result = state.installPackage(catalogRef.id, catalogRef.version, catalogRef.packageUrl, catalogRef.name, catalogRef.type)) {
                                            is ProviderResult.Success -> {
                                                state.catalogError = null
                                                val installedPkg = result.value
                                                val idx = state.installedPackages.indexOfFirst { it.id.equals(installedPkg.id, ignoreCase = true) }
                                                if (idx >= 0) {
                                                    state.installedPackages[idx] = installedPkg
                                                } else {
                                                    state.installedPackages.add(installedPkg)
                                                }
                                                state.onPlatformInstallApk?.invoke(catalogRef.id, catalogRef.packageUrl)
                                                state.refreshInstalledPackages()
                                                scope.launch { state.persistSettings() }
                                            }
                                            is ProviderResult.Failure -> state.installedError = result.error.toString()
                                        }
                                    }
                                }
                            } else null,
                            onUninstallClick = {
                                runBusy(key) {
                                    state.onPlatformUninstallApk?.invoke(item.id)
                                    when (val result = state.uninstallPackage(item.id)) {
                                        is ProviderResult.Success -> {
                                            state.installedPackages.removeAll { it.id.equals(item.id, ignoreCase = true) }
                                            state.refreshInstalledPackages()
                                            scope.launch { state.persistSettings() }
                                        }
                                        is ProviderResult.Failure -> state.installedError = result.error.toString()
                                    }
                                }
                            },
                            onMoreClick = null,
                            onOpenBrowse = loadedSource?.takeIf {
                                enabled && state.registry.isEnabled(it.id) &&
                                    ExtensionCapability.POPULAR_CATALOGUE in state.registry.capabilities(it.id)
                            }?.let { source -> { onOpenExtension(source.id) } }
                        )
                    }

                    // Section 2: Available Extensions
                    item {
                        SectionBarHeader(
                            title = "Available",
                            count = availableList.size,
                            selectedCategory = state.availableCategory,
                            onCategorySelected = { state.availableCategory = it },
                            onLanguageClick = { state.showLanguageDialogTarget = "available" },
                            selectedLanguage = state.availableLanguage,
                            onFilterClick = { state.showFilterDialog = true }
                        )
                    }

                    state.catalogError?.let { error ->
                        item {
                            Text(
                                text = error,
                                color = Color(0xFFFF8A80),
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (availableList.isEmpty()) {
                        item {
                            Column {
                                ImportExtensionBannerCard(
                                    onImportClick = { state.showAddRepoDialog = true }
                                )
                                if (catalog.isEmpty()) {
                                    Text(
                                        text = state.repositoryMessage,
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                    TextButton(
                                        enabled = !state.catalogLoading,
                                        onClick = { runBusy("catalog-refresh") { state.discoverAllRepositories() } }
                                    ) {
                                        Text(if (state.catalogLoading) "Refreshing catalogues…" else "Retry catalogues")
                                    }
                                }
                            }
                        }
                    } else {
                        items(availableList, key = { it.id }) { extension ->
                            val key = "package:${extension.id}"

                            val capabilities = mutableListOf<String>()
                            if (extension.hasSub) capabilities.add("Sub")
                            if (extension.hasDub) capabilities.add("Dub")
                            if (extension.hasSub && extension.hasDub) capabilities.add("Both")

                            ExtensionItemCard(
                                name = extension.name,
                                repoUrl = extension.repositoryUrl ?: "github.com/${extension.name.lowercase()}-repo",
                                version = extension.version,
                                iconUrl = extension.iconUrl,
                                lang = extension.lang,
                                isNsfw = extension.isNsfw,
                                capabilities = capabilities.distinct(),
                                isEnabled = false,
                                isInstalled = false,
                                onToggleEnabled = null,
                                onInstallClick = {
                                    if (extension.id == "anilist.catalog") {
                                        state.registry.register(AniListMediaExtension(state.anilist))
                                        state.anilistInstalled = true
                                        state.catalogError = null
                                        scope.launch { state.persistSettings() }
                                    } else if (extension.packageUrl.isNullOrBlank()) {
                                        state.catalogError = "This extension does not have an install package."
                                    } else {
                                        state.catalogError = null
                                        runBusy(key) {
                                            when (val result = state.installPackage(extension.id, extension.version, extension.packageUrl, extension.name, extension.type)) {
                                                is ProviderResult.Success -> {
                                                    state.catalogError = null
                                                    val installedPkg = result.value
                                                    if (state.installedPackages.none { it.id.equals(installedPkg.id, ignoreCase = true) }) {
                                                        state.installedPackages.add(installedPkg)
                                                    }
                                                    state.onPlatformInstallApk?.invoke(extension.id, extension.packageUrl)
                                                    state.refreshInstalledPackages()
                                                    scope.launch { state.persistSettings() }
                                                }
                                                is ProviderResult.Failure -> state.catalogError = result.error.toString()
                                            }
                                        }
                                    }
                                },
                                onUninstallClick = null,
                                onMoreClick = null
                            )
                        }
                    }
                } else {
                    // Torrents Tab
                    item { SectionBarHeader("Endpoint Configuration") }
                    item {
                        TorznabEndpointCard(
                            endpointUrl = state.torznabEndpoint,
                            isActive = state.endpointConnectionActive,
                            statusMessage = state.endpointConnectionMessage,
                            isTesting = state.testingEndpointConnection,
                            onTestClick = {
                                scope.launch {
                                    state.testingEndpointConnection = true
                                    state.endpointConnectionActive = false
                                    state.endpointConnectionMessage = "Testing connection…"
                                    try {
                                        when (val result = state.testTorznabConnection()) {
                                            is ProviderResult.Success -> {
                                                state.endpointConnectionActive = true
                                                state.endpointConnectionMessage = "Connected to Torznab."
                                            }
                                            is ProviderResult.Failure -> {
                                                state.endpointConnectionMessage = result.error.readableMessage()
                                            }
                                        }
                                    } catch (cancelled: CancellationException) {
                                        state.endpointConnectionMessage = "Connection test cancelled."
                                        throw cancelled
                                    } finally {
                                        state.testingEndpointConnection = false
                                    }
                                }
                            },
                            onEditClick = { state.showEndpointDialog = true }
                        )
                    }

                    item { SectionBarHeader("Categories (optional)") }
                    item {
                        TorznabCategoryCard(
                            category = state.torznabCategory,
                            onEditClick = { state.showCategoryDialog = true }
                        )
                    }

                    item { SectionBarHeader("API key (protected)") }
                    item {
                        TorznabApiKeyCard(
                            apiKey = state.torznabApiKey,
                            isVisible = state.apiKeyVisible,
                            onToggleVisibility = { state.apiKeyVisible = !state.apiKeyVisible },
                            onEditClick = { state.showApiKeyDialog = true }
                        )
                    }

                    item { SectionBarHeader("Search releases") }
                    item {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = state.torrentQuery,
                                onValueChange = { state.torrentQuery = it },
                                modifier = Modifier.weight(1f),
                                placeholder = { Text("Release search", color = TextSecondary, fontSize = 13.sp) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.White,
                                    unfocusedBorderColor = DarkGlassBorder,
                                    focusedContainerColor = DarkGlassSurface,
                                    unfocusedContainerColor = DarkGlassSurface,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                shape = RoundedCornerShape(20.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFFFFFFFF), Color(0xFFD8D8D8))
                                        )
                                    )
                                    .clickable {
                                        runBusy("torrent-search") {
                                            state.loading = true
                                            try {
                                                val extensionReport = state.searchTorrents(state.torrentQuery)
                                                state.torrentResults = extensionReport.results
                                                state.torrentSearchMessage = when {
                                                    extensionReport.results.isNotEmpty() && extensionReport.failures.isNotEmpty() -> "Some providers failed: ${extensionReport.failures.values.first().readableMessage()}"
                                                    extensionReport.results.isNotEmpty() -> ""
                                                    extensionReport.failures.isNotEmpty() -> extensionReport.failures.values.first().readableMessage()
                                                    state.torrentQuery.isBlank() -> "Enter a release title to search."
                                                    else -> "No matching releases were returned."
                                                }
                                            } finally { state.loading = false }
                                        }
                                    }
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Search", color = PureBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(
                            text = "Connect an indexer you are authorized to use.",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                        )
                    }

                    item { SectionBarHeader("Recent Torrents") }

                    if (state.torrentResults.isEmpty()) {
                        item {
                            Text(
                                state.torrentSearchMessage,
                                color = TextSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                            )
                        }
                    }
                    items(state.torrentResults) { torrent ->
                        TorrentReleaseCard(
                            torrent = torrent,
                            categoryTag = "Release",
                            onDownloadClick = { state.selectedTorrent = torrent }
                        )
                    }

                    item {
                        FloatingNoticeBanner(
                            message = "Torrents are fetched from configured indexers. Make sure your endpoints are up to date."
                        )
                    }
                }
                item { Spacer(Modifier.height(32.dp)) }
            }
        }
    }

    // Modal Dialogs
    if (state.showLanguageDialogTarget != null) {
        val target = state.showLanguageDialogTarget
        val currentLang = if (target == "installed") state.installedLanguage else state.availableLanguage
        LanguageSelectorDialog(
            selectedLanguage = currentLang,
            onLanguageSelected = { lang ->
                if (target == "installed") state.installedLanguage = lang
                else state.availableLanguage = lang
            },
            onDismiss = { state.showLanguageDialogTarget = null }
        )
    }

    if (state.showFilterDialog) {
        ExtensionFilterDialog(
            selectedNsfw = state.filterNsfw,
            selectedInstall = state.filterInstall,
            onApply = { nsfw, install ->
                state.filterNsfw = nsfw
                state.filterInstall = install
            },
            onDismiss = { state.showFilterDialog = false }
        )
    }

    if (state.showAddRepoDialog) {
        AddExtensionSourceDialog(
            urlValue = state.repositoryUrl,
            onUrlChange = { state.repositoryUrl = it },
            errorMessage = addRepositoryError,
            onAdd = ::addRepository,
            onDismiss = {
                state.showAddRepoDialog = false
                addRepositoryError = null
            }
        )
    }

    if (state.showEndpointDialog) {
        var tempUrl by remember { mutableStateOf(state.torznabEndpoint) }
        AlertDialog(
            onDismissRequest = { state.showEndpointDialog = false },
            containerColor = Color(0xFF0D0D0D),
            titleContentColor = TextPrimary,
            title = { Text("Edit Endpoint", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = tempUrl,
                    onValueChange = { tempUrl = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("HTTPS Endpoint URL", color = TextSecondary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = DarkGlassBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    state.torznabEndpoint = tempUrl
                    state.endpointConnectionActive = false
                    state.endpointConnectionMessage = "Endpoint changed. Test the connection."
                    state.showEndpointDialog = false
                }) { Text("Save", color = TextPrimary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { state.showEndpointDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    if (state.showCategoryDialog) {
        var tempCat by remember { mutableStateOf(state.torznabCategory) }
        AlertDialog(
            onDismissRequest = { state.showCategoryDialog = false },
            containerColor = Color(0xFF0D0D0D),
            titleContentColor = TextPrimary,
            title = { Text("Edit Categories", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = tempCat,
                    onValueChange = { tempCat = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Categories (optional)", color = TextSecondary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = DarkGlassBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    state.torznabCategory = tempCat
                    state.endpointConnectionActive = false
                    state.endpointConnectionMessage = "Settings changed. Test the connection."
                    state.showCategoryDialog = false
                }) { Text("Save", color = TextPrimary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { state.showCategoryDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    if (state.showApiKeyDialog) {
        var tempKey by remember { mutableStateOf(state.torznabApiKey) }
        AlertDialog(
            onDismissRequest = { state.showApiKeyDialog = false },
            containerColor = Color(0xFF0D0D0D),
            titleContentColor = TextPrimary,
            title = { Text("Edit Protected API Key", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = tempKey,
                    onValueChange = { tempKey = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("API Key", color = TextSecondary) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = DarkGlassBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    state.torznabApiKey = tempKey
                    state.markTorznabCredentialEdited()
                    state.endpointConnectionActive = false
                    state.endpointConnectionMessage = "Settings changed. Test the connection."
                    state.showApiKeyDialog = false
                }) { Text("Save", color = TextPrimary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { state.showApiKeyDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    state.selectedTorrent?.let { torrent ->
        AlertDialog(
            onDismissRequest = { state.selectedTorrent = null },
            containerColor = Color(0xFF0D0D0D),
            titleContentColor = TextPrimary,
            title = { Text(torrent.name, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                val details = buildList {
                    add("Hash: ${torrent.infoHash}")
                    torrent.size?.let { add("Size: $it") }
                    torrent.seeders?.let { add("Seeders: $it") }
                    torrent.leechers?.let { add("Leechers: $it") }
                    torrent.quality?.let { add("Quality: $it") }
                    torrent.date?.let { add("Date: $it") }
                    add("\nReady to open in torrent client.")
                }.joinToString("\n")
                Text(details, color = TextSecondary, fontSize = 13.sp)
            },
            confirmButton = { TextButton(onClick = { uriHandler.openUri(torrent.magnetUrl) }) { Text("Open Torrent App", color = TextPrimary, fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { state.selectedTorrent = null }) { Text("Close", color = TextSecondary) } }
        )
    }
}

private fun compareExtensionVersions(left: String, right: String): Int {
    fun parts(version: String) = version.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
    val leftParts = parts(left)
    val rightParts = parts(right)
    for (index in 0 until maxOf(leftParts.size, rightParts.size, 3)) {
        val compared = leftParts.getOrElse(index) { 0 }.compareTo(rightParts.getOrElse(index) { 0 })
        if (compared != 0) return compared
    }
    return 0
}

private fun sanitizeIndexerEndpoint(value: String): String =
    value.trim().substringBefore('#').substringBefore('?').trimEnd('/')

private fun ProviderError.readableMessage(): String = when (this) {
    is ProviderError.ApiError -> message?.takeIf(String::isNotBlank)
        ?: "${provider} returned HTTP $httpStatus."
    is ProviderError.NetworkFailure -> "Could not reach ${provider}."
    is ProviderError.Timeout -> "${provider} request timed out."
    is ProviderError.MalformedResponse -> "${provider}: $detail"
    is ProviderError.InvalidRequest -> detail
}
