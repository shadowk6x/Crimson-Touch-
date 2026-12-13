package com.crimson.touch.media.parsers

import java.io.Serializable

data class Video(
    val quality: String,
    val videoUrl: String,
    val headers: Map<String, String>? = null,
    val subtitles: List<Subtitle>? = null,
    val audioTracks: List<ExternalAudioTrack>? = null,
    val audioMode: String? = null,
    val mimeType: String? = null
) : Serializable

data class ExternalAudioTrack(
    val url: String,
    val language: String,
    val label: String = language
) : Serializable
