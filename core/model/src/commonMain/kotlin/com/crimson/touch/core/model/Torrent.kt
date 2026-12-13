package com.crimson.touch.core.model

import kotlinx.serialization.Serializable

@Serializable
data class Torrent(
    val name: String,
    val infoHash: String,
    val magnetUrl: String,
    val size: String? = null,
    val seeders: Int? = null,
    val leechers: Int? = null,
    val date: String? = null,
    val quality: String? = null,
    val uploader: String? = null
)
