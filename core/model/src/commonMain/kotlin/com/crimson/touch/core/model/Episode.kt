package com.crimson.touch.core.model

import kotlinx.serialization.Serializable

@Serializable
data class Episode(
    val id: String,
    val number: Float,
    val title: String? = null,
    val thumbnail: String? = null,
    val description: String? = null,
    val airDate: String? = null,
    val durationMinutes: Int? = null,
    val streamUrl: String? = null
)

@Serializable
data class Chapter(
    val id: String,
    val number: Float,
    val title: String? = null,
    val scanlationGroup: String? = null,
    val pagesCount: Int? = null,
    val releaseDate: String? = null
)

/** A source selected by a provider. The URI is data for the caller and must never be logged. */
@Serializable
data class ResolvedMediaSource(
    val uri: String,
    val mimeType: String? = null,
    val quality: String? = null,
    val headers: Map<String, String> = emptyMap(),
    val subtitles: List<ResolvedSubtitle> = emptyList(),
    /** Provider-reported audio mode: "SUB", "DUB", or null when unknown. */
    val audioMode: String? = null,
    /** External audio alternatives supplied with this stream by the provider. */
    val audioTracks: List<ResolvedAudioTrack> = emptyList()
) {
    init { require(uri.isNotBlank()) { "Source URI must not be blank." } }
}

@Serializable
data class ResolvedSubtitle(val url: String, val language: String, val format: String = "")

@Serializable
data class ResolvedAudioTrack(val url: String, val language: String, val label: String = language)

/** Provider-neutral identity passed to episode/chapter and source operations. */
@Serializable
data class ProviderMediaReference(
    val providerId: String,
    val mediaId: String,
    val itemId: String? = null
) {
    init {
        require(providerId.isNotBlank()) { "Provider ID must not be blank." }
        require(mediaId.isNotBlank()) { "Media ID must not be blank." }
        require(itemId == null || itemId.isNotBlank()) { "Item ID must be null or nonblank." }
    }
}

@Serializable
data class AniSkipInterval(
    val start: Float,
    val end: Float,
    val type: String // "op" or "ed"
)
