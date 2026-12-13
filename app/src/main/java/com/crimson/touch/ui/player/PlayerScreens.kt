package com.crimson.touch.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.crimson.touch.ui.components.PrimaryButton
import com.crimson.touch.ui.model.TitleCard
import com.crimson.touch.ui.theme.Ink
import com.crimson.touch.ui.theme.Muted
import com.crimson.touch.ui.theme.SilverBright
import com.crimson.touch.ui.theme.Surface
import com.crimson.touch.ui.theme.White

@Composable
internal fun MediaPlayerScreen(title: TitleCard, onBack: () -> Unit, onSources: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Ink)) {
        Box(Modifier.fillMaxWidth().weight(1f).background(Color.Black), contentAlignment = Alignment.Center) {
            Text("▶", Modifier.size(60.dp).clip(CircleShape).background(Color.White.copy(alpha = .12f)).wrapContentSize(Alignment.Center), color = White, fontSize = 24.sp)
            Text("‹", Modifier.align(Alignment.TopStart).statusBarsPadding().padding(15.dp).clickable(onClick = onBack), color = White, fontSize = 28.sp)
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color.Black.copy(alpha = .85f)).padding(16.dp)) {
                Text("No stream selected", color = White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("Install a compatible anime source, then choose an episode source to play.", color = Muted, fontSize = 11.sp)
                Spacer(Modifier.height(12.dp))
                PrimaryButton("Manage extensions", onClick = onSources)
            }
        }
        Row(Modifier.fillMaxWidth().background(Surface).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = White)
                Text(title.info, color = Muted, fontSize = 11.sp)
            }
            Text("‹   Previous      Next   ›", color = SilverBright, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
internal fun MangaReaderScreen(title: TitleCard, onBack: () -> Unit) {
    var page by remember { mutableIntStateOf(1) }
    Column(Modifier.fillMaxSize().background(Color.Black)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().background(Color.Black.copy(alpha = .85f)).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("‹", Modifier.clickable(onClick = onBack), color = White, fontSize = 26.sp)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(title.title, color = White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                Text("Chapter $page  •  $page / 24", color = Muted, fontSize = 10.sp)
            }
            Text("⋮", color = White, fontSize = 20.sp)
        }
        Box(Modifier.weight(1f).fillMaxWidth().clickable { page = (page + 1).coerceAtMost(24) }.background(Brush.verticalGradient(title.colors)), contentAlignment = Alignment.Center) {
            AsyncImage(model = title.coverUrl, contentDescription = "Chapter page preview", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
            Text("Chapter page preview\nChoose a manga source to load the chapter", Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color.Black.copy(alpha = .75f)).padding(14.dp), color = White, fontSize = 12.sp)
        }
        Row(Modifier.fillMaxWidth().background(Surface).padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { page = (page - 1).coerceAtLeast(1) }) { Text("Previous", color = SilverBright, fontSize = 12.sp) }
            Text("$page / 24", color = Muted, fontSize = 11.sp)
            TextButton(onClick = { page = (page + 1).coerceAtMost(24) }) { Text("Next", color = SilverBright, fontSize = 12.sp) }
        }
    }
}
