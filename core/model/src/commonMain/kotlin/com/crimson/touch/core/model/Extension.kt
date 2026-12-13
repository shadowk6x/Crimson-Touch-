package com.crimson.touch.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class ExtensionType {
    ANIME,
    MANGA,
    TORRENT,
    NOVEL
}

@Serializable
data class Extension(
    val id: String,
    val name: String,
    val version: String,
    val lang: String = "en",
    val type: ExtensionType = ExtensionType.ANIME,
    val iconUrl: String? = null,
    val repoUrl: String = "",
    val isInstalled: Boolean = false,
    val isNsfw: Boolean = false,
    val description: String = ""
)
