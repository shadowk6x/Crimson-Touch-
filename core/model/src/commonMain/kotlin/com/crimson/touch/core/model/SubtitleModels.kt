package com.crimson.touch.core.model

import kotlinx.serialization.Serializable

@Serializable
data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

@Serializable
enum class SubtitleOutlineType {
    HARD_ANIME,
    OUTLINE,
    BOLD_OUTLINE,
    DOUBLE_OUTLINE,
    DROP_SHADOW,
    SOFT_SHADOW,
    GLOW,
    NONE
}

@Serializable
data class SubtitleStyle(
    val fontFamily: String = "Poppins",
    val fontSizeSp: Float = 18f,
    val textColor: Long = 0xFFFFFFFFL,
    val backgroundColor: Long = 0x00000000L,
    val outlineType: SubtitleOutlineType = SubtitleOutlineType.DROP_SHADOW,
    val outlineColor: Long = 0xFF000000L,
    val outlineWidth: Float = 2f,
    val opacity: Float = 1.0f,
    val bottomMarginSp: Float = 16f
)
