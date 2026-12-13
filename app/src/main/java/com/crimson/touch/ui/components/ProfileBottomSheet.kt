package com.crimson.touch.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.crimson.touch.core.model.User
import com.crimson.touch.ui.theme.Ink
import com.crimson.touch.ui.theme.AccentBase
import com.crimson.touch.ui.theme.AccentBright
import com.crimson.touch.ui.theme.Line
import com.crimson.touch.ui.theme.Muted
import com.crimson.touch.ui.theme.Silver
import com.crimson.touch.ui.theme.SilverBright
import com.crimson.touch.ui.settings.SettingsVectorIcons
import com.crimson.touch.ui.theme.SurfaceRaised
import com.crimson.touch.ui.theme.White
import com.crimson.touch.ui.theme.rememberSubtleSilverShimmer
import kotlinx.coroutines.launch

private val AmoledBackground get() = Ink
private val AmoledSurfaceRaised get() = SurfaceRaised
private val BorderSubtle get() = Line
private val SilverPrimary get() = Silver
private val SilverHighlight get() = SilverBright
private val TextWhite get() = White
private val TextMuted get() = Muted

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileBottomSheet(
    user: User?,
    unreadNotificationCount: Int = 0,
    incognitoMode: Boolean,
    onIncognitoToggle: (Boolean) -> Unit,
    offlineMode: Boolean,
    onOfflineModeToggle: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onViewProfile: () -> Unit,
    onExtensions: () -> Unit,
    onDownloads: () -> Unit,
    onFriendsFollowing: () -> Unit = {},
    onActivities: () -> Unit,
    onSettings: () -> Unit,
    onLogout: () -> Unit,
    onNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    CompositionLocalProvider(LocalOverscrollFactory provides null) {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            sheetGesturesEnabled = true,
            containerColor = AmoledBackground,
            scrimColor = Color.Black.copy(alpha = 0.6f),
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            dragHandle = {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .width(42.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(BorderSubtle)
                    )
                }
            },
            modifier = modifier
        ) {
            val scrollState = rememberScrollState()
            val noBounceNestedScrollConnection = remember {
                object : NestedScrollConnection {
                    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                        // Consume remaining fling velocity so ModalBottomSheet doesn't absorb list fling momentum and bounce
                        return available
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .nestedScroll(noBounceNestedScrollConnection)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 36.dp, top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Card (User Info + Logout + Notifications)
                HeaderCard(
                    user = user,
                    unreadNotificationCount = unreadNotificationCount,
                    onLogout = {
                        scope.launch {
                            sheetState.hide()
                            onDismiss()
                        }
                        onLogout()
                    },
                    onNotifications = {
                        scope.launch {
                            sheetState.hide()
                            onDismiss()
                        }
                        onNotifications()
                    }
                )

                // Quick Mode Toggles Section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .border(BorderStroke(1.dp, rememberSubtleSilverShimmer()), RoundedCornerShape(20.dp))
                        .padding(vertical = 6.dp)
                ) {
                    ToggleRow(
                        icon = ProfileVectorIcons.Incognito,
                        title = "Incognito Mode",
                        subtitle = "Pause saving and syncing watch or reading progress",
                        checked = incognitoMode,
                        onCheckedChange = onIncognitoToggle
                    )

                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .padding(horizontal = 16.dp)
                            .background(BorderSubtle)
                    )

                    ToggleRow(
                        icon = ProfileVectorIcons.OfflineMode,
                        title = "Offline Mode",
                        subtitle = "Pause browsing and keep the last synced AniList list available",
                        checked = offlineMode,
                        onCheckedChange = onOfflineModeToggle
                    )
                }

                // Main Action Menu Items
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .border(BorderStroke(1.dp, BorderSubtle), RoundedCornerShape(20.dp))
                        .padding(vertical = 4.dp)
                ) {
                    MenuActionRow(
                        icon = ProfileVectorIcons.ViewProfile,
                        title = "View Profile",
                        subtitle = "Anime & manga stats, activity",
                        onClick = {
                            scope.launch { sheetState.hide(); onDismiss() }
                            onViewProfile()
                        }
                    )

                    DividerLine()

                    MenuActionRow(
                        icon = ProfileVectorIcons.Extensions,
                        title = "Extensions",
                        subtitle = "Anime & manga sources",
                        onClick = {
                            scope.launch { sheetState.hide(); onDismiss() }
                            onExtensions()
                        }
                    )

                    DividerLine()

                    MenuActionRow(
                        icon = ProfileVectorIcons.Downloads,
                        title = "Downloads & Local Media",
                        subtitle = "Offline episodes, chapters, files",
                        onClick = {
                            scope.launch { sheetState.hide(); onDismiss() }
                            onDownloads()
                        }
                    )

                    DividerLine()

                    MenuActionRow(
                        icon = SettingsVectorIcons.Friends,
                        title = "Friends & Following",
                        subtitle = "View and manage AniList connections",
                        onClick = {
                            scope.launch { sheetState.hide(); onDismiss() }
                            onFriendsFollowing()
                        }
                    )

                    DividerLine()

                    MenuActionRow(
                        icon = ProfileVectorIcons.Activities,
                        title = "Activities & Forums",
                        subtitle = "Community updates & discussions",
                        onClick = {
                            scope.launch { sheetState.hide(); onDismiss() }
                            onActivities()
                        }
                    )

                    DividerLine()

                    MenuActionRow(
                        icon = ProfileVectorIcons.Settings,
                        title = "Settings",
                        subtitle = "App appearance, playback, account",
                        onClick = {
                            scope.launch { sheetState.hide(); onDismiss() }
                            onSettings()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderCard(
    user: User?,
    unreadNotificationCount: Int,
    onLogout: () -> Unit,
    onNotifications: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(BorderStroke(1.dp, BorderSubtle), RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // User Avatar with Silver Border Ring
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .border(
                    BorderStroke(1.5.dp, Brush.linearGradient(listOf(SilverHighlight, SilverPrimary))),
                    CircleShape
                )
                .background(AmoledSurfaceRaised),
            contentAlignment = Alignment.Center
        ) {
            if (user?.avatar != null) {
                AsyncImage(
                    model = user.avatar,
                    contentDescription = user.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    imageVector = ProfileVectorIcons.ViewProfile,
                    contentDescription = "Profile",
                    tint = SilverPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        Spacer(Modifier.width(14.dp))

        // Username & Action Subtitle
        Column(modifier = Modifier.weight(1f)) {
            Text(
            text = user?.name?.ifBlank { "Guest User" } ?: "Guest User",
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onLogout),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (user != null) "Tap to logout" else "Tap to login",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = SilverPrimary
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = ProfileVectorIcons.Logout,
                    contentDescription = null,
                    tint = SilverPrimary,
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        // Notification Bell Button
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(AmoledSurfaceRaised)
                .border(BorderStroke(1.dp, BorderSubtle), CircleShape)
                .clickable(onClick = onNotifications),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = ProfileVectorIcons.Bell,
                contentDescription = "Notifications",
                tint = TextWhite,
                modifier = Modifier.size(20.dp)
            )
            if (unreadNotificationCount > 0) {
                Text(
                    text = if (unreadNotificationCount > 99) "99+" else unreadNotificationCount.toString(),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 1.dp, end = 1.dp)
                        .clip(CircleShape)
                        .background(rememberSubtleSilverShimmer())
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                    color = Color.Black,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 10.sp
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(AmoledSurfaceRaised),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (checked) AccentBright else TextMuted,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = TextWhite
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 11.5.sp,
                color = TextMuted
            )
        }

        Spacer(Modifier.width(8.dp))

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AmoledBackground,
                checkedTrackColor = AccentBase,
                uncheckedThumbColor = TextMuted,
                uncheckedTrackColor = AmoledSurfaceRaised,
                uncheckedBorderColor = BorderSubtle,
                checkedBorderColor = AccentBright
            )
        )
    }
}

@Composable
private fun MenuActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val scaleAnim = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                scope.launch {
                    scaleAnim.animateTo(0.98f, tween(70, easing = FastOutSlowInEasing))
                    scaleAnim.animateTo(1f, tween(100, easing = FastOutSlowInEasing))
                }
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(AmoledSurfaceRaised),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = SilverPrimary,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = TextWhite
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 11.5.sp,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.width(8.dp))

        Icon(
            imageVector = ProfileVectorIcons.ChevronRight,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun DividerLine() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .padding(horizontal = 16.dp)
            .background(BorderSubtle)
    )
}
