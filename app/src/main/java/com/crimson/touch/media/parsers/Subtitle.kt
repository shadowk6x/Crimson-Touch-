package com.crimson.touch.media.parsers

import java.io.Serializable

data class Subtitle(
    val url: String,
    val lang: String,
    val format: String = "vtt"
) : Serializable
