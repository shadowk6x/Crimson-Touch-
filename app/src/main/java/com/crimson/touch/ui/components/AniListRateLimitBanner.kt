package com.crimson.touch.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import kotlinx.coroutines.delay
import kotlinx.datetime.Clock
import com.crimson.touch.core.network.anilist.AniListRateLimitCooldown
import com.crimson.touch.ui.theme.SilverBright
import com.crimson.touch.ui.theme.SurfaceRaised
import com.crimson.touch.ui.theme.White

@Composable
internal fun AniListRateLimitBanner(modifier: Modifier = Modifier) {
    val cooldownUntil by AniListRateLimitCooldown.cooldownUntilEpochSeconds.collectAsState()
    var nowEpochSeconds by remember { mutableLongStateOf(Clock.System.now().epochSeconds) }

    LaunchedEffect(cooldownUntil) {
        nowEpochSeconds = Clock.System.now().epochSeconds
        while (nowEpochSeconds < cooldownUntil) {
            delay(1_000L)
            nowEpochSeconds = Clock.System.now().epochSeconds
        }
    }

    val secondsRemaining = (cooldownUntil - nowEpochSeconds).coerceAtLeast(0L)
    if (secondsRemaining == 0L) return

    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SurfaceRaised)
            .border(1.dp, SilverBright.copy(alpha = 0.42f), shape)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Too many requests. Try again in $secondsRemaining ${if (secondsRemaining == 1L) "second" else "seconds"}.",
            modifier = Modifier.fillMaxWidth(),
            color = White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}
