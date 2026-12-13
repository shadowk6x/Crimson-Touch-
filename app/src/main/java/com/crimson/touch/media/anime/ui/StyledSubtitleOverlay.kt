package com.crimson.touch.media.anime.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crimson.touch.core.model.SubtitleOutlineType
import com.crimson.touch.core.model.SubtitleStyle

@Composable
fun StyledSubtitleOverlay(
    text: String,
    style: SubtitleStyle,
    isVisible: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = isVisible && text.isNotBlank(),
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = style.bottomMarginSp.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            val shadows = buildShadows(style.outlineType, Color(style.outlineColor), style.outlineWidth)

            Box(
                modifier = Modifier
                    .background(
                        color = Color(style.backgroundColor),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = text,
                    textAlign = TextAlign.Center,
                    style = TextStyle(
                        color = Color(style.textColor).copy(alpha = style.opacity),
                        fontSize = style.fontSizeSp.sp,
                        fontWeight = FontWeight.Bold,
                        shadow = shadows.firstOrNull() ?: Shadow()
                    )
                )
            }
        }
    }
}

private fun buildShadows(
    type: SubtitleOutlineType,
    outlineColor: Color,
    width: Float
): List<Shadow> {
    return when (type) {
        SubtitleOutlineType.NONE -> emptyList()
        SubtitleOutlineType.DROP_SHADOW -> listOf(
            Shadow(color = Color.Black, offset = androidx.compose.ui.geometry.Offset(width * 2, width * 2), blurRadius = 2f)
        )
        SubtitleOutlineType.SOFT_SHADOW -> listOf(
            Shadow(color = Color.Black.copy(alpha = 0.7f), offset = androidx.compose.ui.geometry.Offset(0f, width * 1.5f), blurRadius = 4f)
        )
        SubtitleOutlineType.GLOW -> listOf(
            Shadow(color = outlineColor, offset = androidx.compose.ui.geometry.Offset.Zero, blurRadius = width * 4f)
        )
        SubtitleOutlineType.BOLD_OUTLINE, SubtitleOutlineType.DOUBLE_OUTLINE, SubtitleOutlineType.HARD_ANIME -> listOf(
            Shadow(color = outlineColor, offset = androidx.compose.ui.geometry.Offset(width, width), blurRadius = 1f)
        )
        else -> listOf(
            Shadow(color = outlineColor, offset = androidx.compose.ui.geometry.Offset(width, width), blurRadius = 1f)
        )
    }
}
