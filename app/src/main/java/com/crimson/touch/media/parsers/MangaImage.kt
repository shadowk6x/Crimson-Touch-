package com.crimson.touch.media.parsers

import java.io.Serializable

data class MangaImage(
    val url: String,
    val headers: Map<String, String>? = null,
    val pageNumber: Int = 0
) : Serializable
