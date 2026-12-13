package com.crimson.touch.media.anime

import com.crimson.touch.media.parsers.Video
import java.io.Serializable

data class Episode(
    val number: String,
    var title: String? = null,
    var desc: String? = null,
    var streamUrl: String? = null,
    var headers: Map<String, String>? = null,
    var videos: List<Video>? = null,
    var extensionEpisodeId: String? = null
) : Serializable
