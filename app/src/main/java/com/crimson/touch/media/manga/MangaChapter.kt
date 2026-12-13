package com.crimson.touch.media.manga

import com.crimson.touch.media.parsers.MangaImage
import java.io.Serializable

data class MangaChapter(
    val number: String,
    var title: String? = null,
    val images: List<MangaImage> = emptyList()
) : Serializable
