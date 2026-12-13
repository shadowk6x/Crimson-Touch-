package com.crimson.touch.core.model

import kotlinx.serialization.Serializable

@Serializable
data class SourceRepositorySetting(
    val name: String,
    val url: String,
    val builtIn: Boolean = false
)

/** Recommended repository indexes added during Auto setup. */
object DefaultRepositories {
    val KEIYOUSHI = SourceRepositorySetting("Keiyoushi", "https://raw.githubusercontent.com/keiyoushi/extensions/repo/index.pb")
    val YUZONO_ANIME = SourceRepositorySetting("Yuzono Anime", "https://raw.githubusercontent.com/yuzono/anime-repo/repo/index.min.json")

    val ALL = listOf(KEIYOUSHI, YUZONO_ANIME)
}

fun normalizeRepositoryUrl(input: String): String {
    val trimmed = input.trim().trimEnd('/')
    if (trimmed.isEmpty()) return ""
    var url = trimmed
    if (url.startsWith("https://github.com/", ignoreCase = true)) {
        url = url.replace("https://github.com/", "https://raw.githubusercontent.com/").replace("/raw/", "/")
    }
    if (url.startsWith("http://", ignoreCase = true) ||
        url.startsWith("https://", ignoreCase = true) ||
        url.startsWith("builtin://", ignoreCase = true)
    ) {
        return url
    }
    // Convert GitHub shorthand: username/repository/branch -> raw github url
    val parts = url.split("/").filter { it.isNotBlank() }
    return when (parts.size) {
        2 -> "https://raw.githubusercontent.com/${parts[0]}/${parts[1]}/main/index.min.json"
        3 -> "https://raw.githubusercontent.com/${parts[0]}/${parts[1]}/${parts[2]}/index.min.json"
        else -> "https://raw.githubusercontent.com/$url"
    }
}

fun deriveRepositoryName(url: String): String {
    val clean = url.removePrefix("https://").removePrefix("http://").trimEnd('/')
    val parts = clean.split("/").filter { it.isNotBlank() }
    if (parts.contains("raw.githubusercontent.com") || parts.contains("github.com")) {
        val userIndex = parts.indexOfFirst { it != "raw.githubusercontent.com" && it != "github.com" }
        if (userIndex != -1 && userIndex + 1 < parts.size) {
            val repoName = parts[userIndex + 1]
                .replace("-", " ")
                .replace("_", " ")
                .split(" ")
                .joinToString(" ") { word -> word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() } }
            if (repoName.isNotBlank()) return repoName
        }
    }
    return parts.lastOrNull()
        ?.removeSuffix(".json")
        ?.removeSuffix(".pb")
        ?.removeSuffix(".min")
        ?.replace("-", " ")
        ?.replace("_", " ")
        ?.split(" ")
        ?.joinToString(" ") { word -> word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() } }
        ?.ifBlank { "Custom Repository" }
        ?: "Custom Repository"
}

/** Persisted management preferences. Credentials deliberately live outside this model. */
@Serializable
data class ManagementSettings(
    val repositories: List<SourceRepositorySetting> = listOf(
        SourceRepositorySetting("Crimson Touch Built-in", "builtin://crimson-touch", true)
    ) + DefaultRepositories.ALL,
    val installedProviderIds: Set<String> = emptySet(),
    val disabledProviderIds: Set<String> = emptySet(),
    val providerMediaMappings: Map<String, String> = emptyMap(),
    val preferredMediaProviders: Map<String, String> = emptyMap(),
    val torznabEndpoint: String = "",
    val torznabCategory: String = "",
    val extensionSection: String = "Extensions",
    val installedExtensionCategory: String = "All",
    val availableExtensionCategory: String = "All",
    val installedExtensionLanguage: String = "All",
    val availableExtensionLanguage: String = "All",
    val extensionNsfwFilter: String = "All",
    val extensionInstallFilter: String = "All"
)
