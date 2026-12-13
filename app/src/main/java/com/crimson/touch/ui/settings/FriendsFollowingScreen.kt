package com.crimson.touch.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.crimson.touch.core.model.User
import com.crimson.touch.core.ui.theme.rememberReducedMotionFloat
import com.crimson.touch.core.network.anilist.AniListApi
import com.crimson.touch.core.network.anilist.AniListConnectionDirection
import com.crimson.touch.core.network.anilist.AniListConnectionUser
import com.crimson.touch.core.network.anilist.AniListError
import com.crimson.touch.core.network.anilist.AniListResult
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val FriendsBlack = Color.Black
private val FriendsWhite = Color(0xFFF7F7F7)
private val FriendsSilver = Color(0xFFB8B8B8)
private val FriendsMuted = Color(0xFF777777)
private val FriendsLine = Color(0xFF303030)

@Composable
internal fun FriendsFollowingScreen(
    accessToken: String?,
    viewer: User?,
    initialDirection: AniListConnectionDirection = AniListConnectionDirection.FOLLOWING,
    isProfileView: Boolean = false,
    onManageAniList: () -> Unit,
    onOpenUserProfile: (User) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val api = remember { AniListApi() }
    val scope = rememberCoroutineScope()
    var searchText by remember { mutableStateOf("") }
    var followingUsers by remember(viewer?.id) { mutableStateOf<List<AniListConnectionUser>>(emptyList()) }
    var followerUsers by remember(viewer?.id) { mutableStateOf<List<AniListConnectionUser>>(emptyList()) }
    var searchUsers by remember { mutableStateOf<List<AniListConnectionUser>>(emptyList()) }
    var selectedTab by remember(viewer?.id, initialDirection) {
        mutableStateOf(if (initialDirection == AniListConnectionDirection.FOLLOWERS) ConnectionTab.FOLLOWERS else ConnectionTab.FOLLOWING)
    }
    var mutualsOnly by remember { mutableStateOf(false) }
    var alphabetical by remember { mutableStateOf(false) }
    var connectionLoading by remember { mutableStateOf(false) }
    var searchLoading by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var followingHasNextPage by remember { mutableStateOf(false) }
    var followersHaveNextPage by remember { mutableStateOf(false) }
    var searchHasNextPage by remember { mutableStateOf(false) }
    var followingPage by remember { mutableIntStateOf(1) }
    var followersPage by remember { mutableIntStateOf(1) }
    var searchPage by remember { mutableIntStateOf(1) }
    var followingCount by remember(viewer?.id) { mutableStateOf<Int?>(null) }
    var followersCount by remember(viewer?.id) { mutableStateOf<Int?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var searchError by remember { mutableStateOf<String?>(null) }
    var busyUserId by remember { mutableStateOf<Long?>(null) }
    val query = searchText.trim()
    val isSearchMode = query.length >= 2

    LaunchedEffect(accessToken, viewer?.id, refreshKey) {
        val token = accessToken
        val userId = viewer?.id ?: 0L
        followingUsers = emptyList()
        followerUsers = emptyList()
        errorMessage = null
        followingCount = null
        followersCount = null
        followingPage = 1
        followersPage = 1
        followingHasNextPage = false
        followersHaveNextPage = false
        connectionLoading = false
        if (token.isNullOrBlank() || userId <= 0L) return@LaunchedEffect

        connectionLoading = true
        coroutineScope {
            val followingRequest = async {
                api.getUserConnections(token, userId, AniListConnectionDirection.FOLLOWING)
            }
            val followersRequest = async {
                api.getUserConnections(token, userId, AniListConnectionDirection.FOLLOWERS)
            }
            when (val result = followingRequest.await()) {
                is AniListResult.Success -> {
                    followingUsers = result.value.users
                    followingCount = result.value.total
                    followingHasNextPage = result.value.hasNextPage
                }
                is AniListResult.Failure -> errorMessage = result.error.toConnectionMessage()
            }
            when (val result = followersRequest.await()) {
                is AniListResult.Success -> {
                    followerUsers = result.value.users
                    followersCount = result.value.total
                    followersHaveNextPage = result.value.hasNextPage
                }
                is AniListResult.Failure -> if (errorMessage == null) errorMessage = result.error.toConnectionMessage()
            }
        }
        connectionLoading = false
    }

    LaunchedEffect(accessToken, query, refreshKey) {
        searchUsers = emptyList()
        searchError = null
        searchPage = 1
        searchHasNextPage = false
        searchLoading = false
        if (!isSearchMode || accessToken.isNullOrBlank()) return@LaunchedEffect
        searchLoading = true
        delay(350)
        when (val result = api.searchUsers(accessToken, query)) {
            is AniListResult.Success -> {
                searchUsers = result.value.users
                searchHasNextPage = result.value.hasNextPage
            }
            is AniListResult.Failure -> searchError = result.error.toConnectionMessage()
        }
        searchLoading = false
    }

    val connectionUsers = if (selectedTab == ConnectionTab.FOLLOWING) followingUsers else followerUsers
    val sourceUsers = if (isSearchMode) searchUsers else connectionUsers
    val visibleUsers = remember(sourceUsers, query, isSearchMode, selectedTab, mutualsOnly, alphabetical) {
        val filtered = sourceUsers.filter { user ->
            val matchesName = isSearchMode || query.isBlank() || user.name.contains(query, ignoreCase = true)
            matchesName && (!mutualsOnly || (user.isFollowing && user.isFollower))
        }
        if (alphabetical) filtered.sortedBy { it.name.lowercase() } else filtered
    }

    val selectedHasNextPage = if (isSearchMode) searchHasNextPage else if (selectedTab == ConnectionTab.FOLLOWING) followingHasNextPage else followersHaveNextPage
    val loading = if (isSearchMode) searchLoading else connectionLoading

    val silverAlpha = rememberReducedMotionFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        durationMillis = 1500,
        repeatMode = RepeatMode.Reverse,
        label = "friends-silver-alpha",
    )
    val accentColor = MaterialTheme.colorScheme.tertiary

    Column(
        modifier = modifier.fillMaxSize().background(FriendsBlack).statusBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(SettingsVectorIcons.ChevronLeft, contentDescription = "Back", tint = FriendsWhite, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(if (isProfileView) "Connections" else "Settings", color = FriendsWhite, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }

        val friendsListState = rememberLazyListState()
        LazyColumn(
            state = friendsListState,
            modifier = Modifier.fillMaxSize().appearanceScrollbar(friendsListState),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)) {
                    Text(
                        text = if (isProfileView) "Followers & Following" else "Friends & Following",
                        color = FriendsWhite,
                        fontFamily = FontFamily.Serif,
                        fontSize = 25.sp,
                        lineHeight = 29.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (isProfileView) "@${viewer?.name.orEmpty()} · AniList profile" else "Your AniList connections",
                        color = FriendsSilver,
                        fontFamily = FontFamily.Serif,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    Row(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .graphicsLayer { alpha = silverAlpha }
                                .background(if (accessToken.isNullOrBlank() || viewer == null) FriendsMuted else accentColor.copy(alpha = silverAlpha), CircleShape)
                        )
                        Text(
                            text = when {
                                accessToken.isNullOrBlank() -> "ANILIST NOT CONNECTED"
                                isProfileView -> "PROFILE CONNECTIONS · @${viewer?.name.orEmpty()}"
                                viewer != null -> "ANILIST CONNECTED · @${viewer.name}"
                                else -> "ANILIST CONNECTIONS"
                            },
                            color = FriendsSilver,
                            fontSize = 10.sp,
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(13.dp))
                    Box(
                        Modifier.fillMaxWidth().height(1.dp).background(
                            Brush.horizontalGradient(listOf(Color.Transparent, FriendsLine, accentColor.copy(alpha = silverAlpha), FriendsLine, Color.Transparent))
                        )
                    )
                }
            }

            if (accessToken.isNullOrBlank() || viewer == null) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                            .border(1.dp, FriendsLine, RoundedCornerShape(18.dp))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Connect AniList to continue", color = FriendsWhite, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text("Sign in to load your followers and following.", color = FriendsSilver, fontSize = 14.sp, lineHeight = 20.sp)
                        OutlineAction("Connect AniList", onClick = onManageAniList)
                    }
                }
            } else {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 13.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ConnectionTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            val count = if (tab == ConnectionTab.FOLLOWING) followingCount else followersCount
                            Column(
                                modifier = Modifier.weight(1f).clickable { selectedTab = tab; mutualsOnly = false }.padding(vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Text(
                                        text = tab.label,
                                        color = if (selected) FriendsWhite else FriendsMuted,
                                        fontSize = 16.sp,
                                        fontFamily = FontFamily.Serif,
                                        maxLines = 1
                                    )
                                    if (count != null) {
                                        Text(
                                            text = count.toString(),
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(FriendsBlack)
                                                .border(1.dp, FriendsLine, CircleShape)
                                                .padding(horizontal = 7.dp, vertical = 2.dp),
                                            color = if (selected) FriendsWhite else FriendsMuted,
                                            fontSize = 10.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Box(Modifier.fillMaxWidth().height(if (selected) 2.dp else 1.dp).background(if (selected) FriendsWhite else FriendsLine))
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .border(1.dp, FriendsLine, RoundedCornerShape(26.dp))
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = FriendsSilver, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(11.dp))
                        BasicTextField(
                            value = searchText,
                            onValueChange = { searchText = it.take(64) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            textStyle = TextStyle(color = FriendsWhite, fontSize = 15.sp),
                            cursorBrush = SolidColor(FriendsWhite),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            decorationBox = { innerTextField ->
                                Box {
                                    if (searchText.isEmpty()) Text("Search AniList users...", color = FriendsMuted, fontSize = 15.sp)
                                    innerTextField()
                                }
                            }
                        )
                        if (searchText.isNotEmpty()) {
                            Box(Modifier.size(32.dp).clip(CircleShape).clickable { searchText = "" }, contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = FriendsSilver, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 13.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        FilterPill("All", selected = !mutualsOnly) { mutualsOnly = false }
                        FilterPill("Mutuals", selected = mutualsOnly) { mutualsOnly = !mutualsOnly }
                        Spacer(Modifier.weight(1f))
                        Row(
                            modifier = Modifier.clip(RoundedCornerShape(20.dp)).clickable { alphabetical = !alphabetical }
                                .border(1.dp, FriendsLine, RoundedCornerShape(20.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.SwapVert, contentDescription = null, tint = FriendsSilver, modifier = Modifier.size(18.dp))
                            Text(if (alphabetical) "A–Z" else "Default", color = FriendsSilver, fontSize = 12.sp)
                        }
                    }
                }

                when {
                    loading -> item {
                        Box(Modifier.fillMaxWidth().padding(vertical = 34.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = FriendsSilver, strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
                        }
                    }
                    (if (isSearchMode) searchError else errorMessage) != null && sourceUsers.isEmpty() -> item {
                        EmptyConnectionsMessage(
                            (if (isSearchMode) searchError else errorMessage) ?: "AniList could not load connections.",
                            actionLabel = "Try again"
                        ) { refreshKey++ }
                    }
                    visibleUsers.isEmpty() -> item {
                        val message = when {
                            isSearchMode && searchUsers.isEmpty() -> "No AniList users matched that search."
                            isSearchMode -> "No matching users in this connection list."
                            query.isNotEmpty() -> "No connections match that name."
                            connectionUsers.isEmpty() -> if (selectedTab == ConnectionTab.FOLLOWING) "You are not following anyone yet." else "You do not have followers yet."
                            else -> "No connections match the selected filter."
                        }
                        EmptyConnectionsMessage(message)
                    }
                    else -> {
                        if ((if (isSearchMode) searchError else errorMessage) != null) item {
                            Text((if (isSearchMode) searchError else errorMessage).orEmpty(), color = FriendsSilver, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
                        }
                        itemsIndexed(visibleUsers, key = { _, user -> user.id }) { index, user ->
                            val animationDelay = (index * 45).coerceAtMost(300)
                            AnimatedVisibility(
                                visible = true,
                                enter = fadeIn(animationSpec = tween(260, delayMillis = animationDelay)) +
                                    slideInVertically(
                                        initialOffsetY = { height -> height / 5 },
                                        animationSpec = tween(280, delayMillis = animationDelay)
                                    )
                            ) {
                                ConnectionUserRow(
                                    user = user,
                                    busy = busyUserId == user.id,
                                    onOpenProfile = { onOpenUserProfile(User(id = user.id, name = user.name, avatar = user.avatar)) },
                                    onFollowClick = {
                                        val token = accessToken ?: return@ConnectionUserRow
                                        scope.launch {
                                            busyUserId = user.id
                                            val result = if (user.isFollowRequested) api.cancelFollowRequest(token, user.id)
                                            else api.toggleFollowUser(token, user.id)
                                            when (result) {
                                                is AniListResult.Success -> {
                                                    followingUsers = followingUsers.map { if (it.id == user.id) result.value else it }
                                                    followerUsers = followerUsers.map { if (it.id == user.id) result.value else it }
                                                    searchUsers = searchUsers.map { if (it.id == user.id) result.value else it }
                                                }
                                                is AniListResult.Failure -> {
                                                    if (isSearchMode) searchError = result.error.toConnectionMessage()
                                                    else errorMessage = result.error.toConnectionMessage()
                                                }
                                            }
                                            busyUserId = null
                                        }
                                    }
                                )
                            }
                        }
                        if (selectedHasNextPage) item {
                            Box(Modifier.fillMaxWidth().padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                                if (loadingMore) {
                                    CircularProgressIndicator(color = FriendsSilver, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(22.dp))
                                            .border(1.dp, FriendsLine, RoundedCornerShape(22.dp))
                                            .clickable {
                                            val token = accessToken ?: return@clickable
                                            scope.launch {
                                                loadingMore = true
                                                val nextPage = if (isSearchMode) searchPage + 1
                                                else if (selectedTab == ConnectionTab.FOLLOWING) followingPage + 1 else followersPage + 1
                                                if (isSearchMode) {
                                                    when (val result = api.searchUsers(token, query, nextPage)) {
                                                        is AniListResult.Success -> {
                                                            searchUsers = (searchUsers + result.value.users).distinctBy { it.id }
                                                            searchHasNextPage = result.value.hasNextPage
                                                            searchPage = nextPage
                                                        }
                                                        is AniListResult.Failure -> searchError = result.error.toConnectionMessage()
                                                    }
                                                } else {
                                                    val direction = if (selectedTab == ConnectionTab.FOLLOWING) AniListConnectionDirection.FOLLOWING else AniListConnectionDirection.FOLLOWERS
                                                    when (val result = api.getUserConnections(token, viewer?.id ?: return@launch, direction, nextPage)) {
                                                        is AniListResult.Success -> {
                                                            if (selectedTab == ConnectionTab.FOLLOWING) {
                                                                followingUsers = (followingUsers + result.value.users).distinctBy { it.id }
                                                                followingHasNextPage = result.value.hasNextPage
                                                                followingPage = nextPage
                                                                followingCount = result.value.total
                                                            } else {
                                                                followerUsers = (followerUsers + result.value.users).distinctBy { it.id }
                                                                followersHaveNextPage = result.value.hasNextPage
                                                                followersPage = nextPage
                                                                followersCount = result.value.total
                                                            }
                                                        }
                                                        is AniListResult.Failure -> errorMessage = result.error.toConnectionMessage()
                                                    }
                                                }
                                                loadingMore = false
                                            }
                                            }
                                            .padding(horizontal = 22.dp, vertical = 11.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("Load more users", color = FriendsWhite, fontSize = 14.sp, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Follow changes sync directly with AniList.", color = FriendsMuted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    if (viewer != null) {
                        Text(
                            "View AniList profile  ↗",
                            color = FriendsWhite,
                            fontSize = 13.sp,
                            modifier = Modifier.clickable { onOpenUserProfile(viewer) }
                        )
                    }
                }
            }
        }
    }
}

private enum class ConnectionTab(val label: String) {
    FOLLOWING("Following"), FOLLOWERS("Followers")
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = if (selected) FriendsWhite else FriendsSilver,
        fontSize = 13.sp,
        modifier = Modifier.clip(RoundedCornerShape(22.dp))
            .border(1.dp, if (selected) FriendsWhite else FriendsLine, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp)
    )
}

@Composable
private fun EmptyConnectionsMessage(message: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(message, color = FriendsSilver, fontSize = 14.sp, lineHeight = 20.sp)
        if (actionLabel != null && onAction != null) {
            Text(actionLabel, color = FriendsWhite, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onAction).padding(8.dp))
        }
    }
}

@Composable
private fun ConnectionUserRow(
    user: AniListConnectionUser,
    busy: Boolean,
    onOpenProfile: () -> Unit,
    onFollowClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenProfile).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(58.dp).clip(CircleShape).background(Color(0xFF191919)),
            contentAlignment = Alignment.Center
        ) {
            if (!user.avatar.isNullOrBlank()) {
                AsyncImage(
                    model = user.avatar,
                    contentDescription = "${user.name} profile picture",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            } else {
                Text(user.name.take(1).uppercase(), color = FriendsWhite, fontSize = 22.sp, fontFamily = FontFamily.Serif)
            }
        }
        Column(modifier = Modifier.weight(1f).padding(start = 14.dp, end = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(user.name, color = FriendsWhite, fontSize = 17.sp, fontFamily = FontFamily.Serif, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (user.isFollowing && user.isFollower) {
                    Text("MUTUAL", color = FriendsSilver, fontSize = 9.sp, letterSpacing = 0.7.sp,
                        modifier = Modifier.border(1.dp, FriendsMuted, RoundedCornerShape(5.dp)).padding(horizontal = 5.dp, vertical = 2.dp))
                }
            }
            Text("@${user.name}", color = FriendsSilver, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val relationship = when {
                user.isFollowing && user.isFollower -> "Follows you · you follow them"
                user.isFollowing -> "You follow this user"
                user.isFollower -> "Follows you"
                user.isFollowRequested -> "Follow request pending"
                else -> "AniList user"
            }
            Text(relationship, color = FriendsMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        val buttonLabel = when {
            busy -> "…"
            user.isFollowRequested -> "Requested"
            user.isFollowing -> "Following ✓"
            else -> "Follow +"
        }
        Text(
            buttonLabel,
            color = if (user.isFollowing) FriendsWhite else FriendsSilver,
            fontSize = 12.sp,
            maxLines = 1,
            modifier = Modifier.clip(RoundedCornerShape(16.dp))
                .border(1.dp, if (user.isFollowing) FriendsSilver else FriendsLine, RoundedCornerShape(16.dp))
            .clickable(enabled = !busy, onClick = onFollowClick)
                .padding(horizontal = 11.dp, vertical = 10.dp)
        )
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(FriendsLine))
}

@Composable
private fun OutlineAction(label: String, onClick: () -> Unit) {
    Text(
        label,
        color = FriendsWhite,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(22.dp))
            .border(1.dp, FriendsSilver, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    )
}

private fun AniListError.toConnectionMessage(): String = when (this) {
    AniListError.AuthenticationRequired -> "Your AniList connection expired. Reconnect and try again."
    AniListError.NetworkFailure -> "Could not reach AniList. Check your connection and retry."
    AniListError.Timeout -> "AniList took too long to respond. Try again."
    is AniListError.ApiError -> messages.firstOrNull()?.takeIf(String::isNotBlank) ?: "AniList could not load users."
    is AniListError.InvalidRequest -> detail
    is AniListError.MalformedResponse -> "AniList returned an unexpected response."
}
