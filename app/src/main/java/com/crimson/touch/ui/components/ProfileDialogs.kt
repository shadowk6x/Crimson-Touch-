package com.crimson.touch.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import com.crimson.touch.AndroidMediaDownloadManager
import com.crimson.touch.MediaDownloadKind
import com.crimson.touch.MediaDownloadRecord
import com.crimson.touch.MediaDownloadStatus
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.crimson.touch.ui.theme.Ink
import com.crimson.touch.ui.theme.Line
import com.crimson.touch.ui.theme.Muted
import com.crimson.touch.ui.theme.Silver
import com.crimson.touch.ui.theme.SilverBright
import com.crimson.touch.ui.theme.Surface
import com.crimson.touch.ui.theme.White

private val AmoledBackground get() = Ink
private val AmoledSurface get() = Surface
private val BorderSubtle get() = Line
private val SilverPrimary get() = Silver
private val SilverHighlight get() = SilverBright
private val TextWhite get() = White
private val TextMuted get() = Muted

@Composable
fun ServiceSelectionDialog(
    activeService: String,
    onSelectService: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(AmoledBackground)
                .border(BorderStroke(1.dp, BorderSubtle), RoundedCornerShape(22.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = ProfileVectorIcons.ChangeService,
                    contentDescription = null,
                    tint = SilverHighlight,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Tracking Service",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextWhite
                )
            }

            Text(
                text = "AniList is available now. More services coming soon.",
                fontSize = 12.sp,
                color = TextMuted,
                lineHeight = 16.sp
            )

            val isAniListActive = activeService == "AniList"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isAniListActive) AmoledSurface else Color.Transparent)
                    .border(
                        BorderStroke(1.dp, if (isAniListActive) SilverPrimary else BorderSubtle),
                        RoundedCornerShape(14.dp)
                    )
                    .clickable { onSelectService("AniList") }
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "AniList",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextWhite,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (isAniListActive) "ACTIVE" else "AVAILABLE",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = SilverHighlight,
                    letterSpacing = 0.8.sp
                )
                if (isAniListActive) {
                    Box(
                        modifier = Modifier
                            .padding(start = 9.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(SilverHighlight)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.End)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(text = "Close", fontSize = 13.sp, color = SilverPrimary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun DownloadsLocalMediaDialog(
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    DownloadManagerScreen(
        onDismiss = onDismiss,
        onOpenSettings = onOpenSettings
    )
}
