package com.crimson.touch.ui.setup

import android.content.Context
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import com.crimson.touch.R
import com.crimson.touch.AppRestart
import com.crimson.touch.core.model.DefaultRepositories
import com.crimson.touch.core.model.SourceRepositorySetting
import com.crimson.touch.core.model.User
import com.crimson.touch.ui.auth.AniListInAppLoginDialog
import com.crimson.touch.ui.theme.Muted
import com.crimson.touch.ui.theme.Silver
import com.crimson.touch.ui.theme.SilverBright
import com.crimson.touch.ui.theme.rememberSubtleSilverShimmer
import com.crimson.touch.core.ui.theme.rememberReducedMotionFloat
import com.crimson.touch.ui.theme.reducedMotionEnabled
import com.crimson.touch.ui.welcome.WelcomeScreen
import eu.kanade.tachiyomi.network.DohSettings

@Composable
internal fun SetupFlow(
    page: Int,
    accepted: Boolean,
    downloadQuality: String,
    repositoryChoice: String,
    customRepos: List<SourceRepositorySetting> = emptyList(),
    anilistToken: String?,
    anilistUser: User?,
    isVerifyingToken: Boolean,
    tokenError: String?,
    onSaveToken: (String) -> Unit,
    onLogoutToken: () -> Unit,
    onAcceptedChange: (Boolean) -> Unit,
    onQualityChange: (String) -> Unit,
    onRepositoryChange: (String) -> Unit,
    onAddCustomRepo: (url: String, name: String) -> Unit = { _, _ -> },
    onRemoveCustomRepo: (url: String) -> Unit = {},
    onContinue: (Int) -> Unit,
    onFinish: () -> Unit,
) {
    if (page == 0) {
        WelcomeScreen(accepted = accepted, onAcceptedChange = onAcceptedChange, onContinue = { onContinue(1) })
        return
    }
    SetupPhaseScreen(
        page = page,
        downloadQuality = downloadQuality,
        repositoryChoice = repositoryChoice,
        customRepos = customRepos,
        anilistToken = anilistToken,
        anilistUser = anilistUser,
        isVerifyingToken = isVerifyingToken,
        tokenError = tokenError,
        onSaveToken = onSaveToken,
        onLogoutToken = onLogoutToken,
        onQualityChange = onQualityChange,
        onRepositoryChange = onRepositoryChange,
        onAddCustomRepo = onAddCustomRepo,
        onRemoveCustomRepo = onRemoveCustomRepo,
        onBack = { onContinue(page - 1) },
        onNext = { onContinue(page + 1) },
        onStepClick = { target -> onContinue(target) },
        onFinish = onFinish,
    )
}

@Composable
internal fun SetupPhaseScreen(
    page: Int,
    downloadQuality: String,
    repositoryChoice: String,
    customRepos: List<SourceRepositorySetting> = emptyList(),
    anilistToken: String?,
    anilistUser: User?,
    isVerifyingToken: Boolean,
    tokenError: String?,
    onSaveToken: (String) -> Unit,
    onLogoutToken: () -> Unit,
    onQualityChange: (String) -> Unit,
    onRepositoryChange: (String) -> Unit,
    onAddCustomRepo: (url: String, name: String) -> Unit = { _, _ -> },
    onRemoveCustomRepo: (url: String) -> Unit = {},
    onBack: () -> Unit,
    onNext: () -> Unit,
    onStepClick: (Int) -> Unit = {},
    onFinish: () -> Unit,
) {
    val logoFloat = rememberReducedMotionFloat(
        initialValue = if (reducedMotionEnabled) 0f else -3f,
        targetValue = 3f,
        durationMillis = 1800,
        easing = LinearEasing,
        repeatMode = RepeatMode.Reverse,
        label = "silver-touch-logo-float",
    )
    val wordmarkShimmer = rememberSubtleSilverShimmer()
    val appContext = LocalContext.current.applicationContext
    val preferences = remember(appContext) {
        appContext.getSharedPreferences("crimson_touch_ui", Context.MODE_PRIVATE)
    }
    var downloadStorageTarget by remember(preferences) {
        mutableStateOf(preferences.getString("downloads_storage_target", "default") ?: "default")
    }
    var dohProvider by remember(preferences) { mutableStateOf(DohSettings.selectedProvider(appContext)) }
    var customRepoUrl by remember { mutableStateOf("") }

    var showQualityDialog by remember { mutableStateOf(false) }
    var showDnsDialog by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showCustomRepoDialog by remember { mutableStateOf(false) }
    var showInAppDialog by remember { mutableStateOf(false) }

    if (showQualityDialog) {
        DownloadSettingsDialog(
            currentAnimeQuality = downloadQuality,
            onAnimeQualityChange = onQualityChange,
            onDismiss = { showQualityDialog = false },
        )
    }
    if (showDnsDialog) {
        DnsSelectionDialog(
            currentProvider = dohProvider,
            onSelect = { provider ->
                preferences.edit().putString(DohSettings.PREFERENCE_KEY, provider.key).apply()
                dohProvider = provider
                AppRestart.restart(appContext)
            },
            onDismiss = { showDnsDialog = false },
        )
    }
    if (showLocationDialog) {
        DownloadLocationDialog(
            currentTarget = downloadStorageTarget,
            onSave = { target ->
                downloadStorageTarget = target
                preferences.edit().putString("downloads_storage_target", target).apply()
                showLocationDialog = false
            },
            onDismiss = { showLocationDialog = false },
        )
    }
    if (showCustomRepoDialog) {
        CustomRepoDialog(
            currentUrl = customRepoUrl,
            onSave = { url, name ->
                customRepoUrl = url
                onAddCustomRepo(url, name)
            },
            onDismiss = { showCustomRepoDialog = false }
        )
    }
    if (showInAppDialog) {
        AniListInAppLoginDialog(
            onDismiss = { showInAppDialog = false },
            onTokenReceived = { token ->
                onSaveToken(token)
                showInAppDialog = false
            }
        )
    }

    Column(
        Modifier.fillMaxSize().background(Color(0xFF000000)).statusBarsPadding().navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 10.dp),
    ) {
        SetupPhaseHeader(step = page, onBack = onBack, onSkip = if (page == 3) onFinish else onNext, onStepClick = onStepClick)
        Spacer(Modifier.height(20.dp))

        if (page < 3) {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                SetupPhaseHero(
                    title = if (page == 1) "Configure your download settings" else "Extension Sources",
                    description = if (page == 1)
                        "Choose anime and manga download behaviour, review storage locations, and set your network preferences."
                    else "Add ready-to-use anime and manga extension sources. Extensions are installed only when you choose them.",
                )
                Spacer(Modifier.height(24.dp))

            if (page == 1) {
                SetupFeatureCard(
                    vectorType = 0,
                    title = "Download Location",
                    description = "Choose where new anime videos and manga chapters are stored.",
                    iconPillType = 5,
                    pillLabel = when (downloadStorageTarget) {
                        "internal" -> "Internal app storage"
                        "external" -> "Android app Downloads"
                        else -> "Default locations"
                    },
                    onClick = { showLocationDialog = true }
                )
                Spacer(Modifier.height(14.dp))
                SetupFeatureCard(
                    vectorType = 1,
                    title = "Download Settings",
                    description = "Open separate Anime and Manga settings for quality, network and queue limits.",
                    iconPillType = 6,
                    pillLabel = "Anime: $downloadQuality  •  Manga: Original",
                    onClick = { showQualityDialog = true }
                )
                Spacer(Modifier.height(14.dp))
                SetupFeatureCard(
                    vectorType = 2,
                    title = "DNS & Network",
                    description = "Choose the DNS provider used by Crimson Touch's shared network clients.",
                    iconPillType = 7,
                    pillLabel = dohProvider.displayName,
                    onClick = { showDnsDialog = true }
                )
            } else {
                SetupRepositoryCard(
                    vectorType = 3,
                    title = "Auto",
                    description = "Add the ready-to-use anime and manga repositories automatically.",
                    selected = repositoryChoice == "Auto",
                    recommended = true,
                    onClick = { onRepositoryChange("Auto") }
                )
                Spacer(Modifier.height(14.dp))
                SetupRepositoryCard(
                    vectorType = 4,
                    title = "Add custom repository",
                    description = "Manually add extension sources using a repository URL.",
                    selected = repositoryChoice != "Auto",
                    onClick = {
                        if (repositoryChoice == "Auto") {
                            onRepositoryChange("Custom")
                        }
                        showCustomRepoDialog = true
                    }
                )

                if (repositoryChoice == "Auto") {
                    Spacer(Modifier.height(12.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0D0E12)).border(1.dp, Color(0xFF262930), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text("READY TO USE", color = SilverBright, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                        Text(
                            DefaultRepositories.ALL.joinToString("  ·  ") { it.name },
                            color = Silver,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                        )
                        Text(
                            "Indexes are added now. Install extensions only when you choose and trust them.",
                            color = Muted,
                            fontSize = 10.sp,
                            lineHeight = 14.sp,
                        )
                    }
                }

                if (repositoryChoice != "Auto" && customRepos.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0D0E12))
                            .border(1.dp, Color(0xFF262930), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Custom Sources (${customRepos.size})",
                            color = SilverBright,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        customRepos.forEach { repo ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF16181F))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(repo.name, color = SilverBright, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text(repo.url, color = Muted, fontSize = 11.sp, maxLines = 1)
                                }
                                Text(
                                    "✕",
                                    modifier = Modifier
                                        .clickable { onRemoveCustomRepo(repo.url) }
                                        .padding(6.dp),
                                    color = Color(0xFFFF6B6B),
                                    fontSize = 14.sp
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, Color(0xFF333842), RoundedCornerShape(10.dp))
                                .clickable { showCustomRepoDialog = true }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("+ Add another repository source", color = SilverBright, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SetupCardVectorIcon(type = 8, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("You can change these later in Settings → Extensions.", color = Muted, fontSize = 12.sp)
                }
            }
            }
            Spacer(Modifier.height(12.dp))
            SetupContinueButton(label = "Next", onClick = onNext)
        } else {
            Column(
                Modifier.weight(1f).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.crimson_touch_logo),
                            contentDescription = "Crimson Touch logo",
                            modifier = Modifier.width(138.dp).height(92.dp).offset(y = logoFloat.dp),
                            contentScale = ContentScale.Fit,
                        )

                        Spacer(Modifier.height(14.dp))

                        Text(
                            "CRIMSON TOUCH",
                            style = TextStyle(brush = wordmarkShimmer, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp),
                        )

                        Spacer(Modifier.height(22.dp))

                        Text(
                            "Connect your AniList",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = SilverBright,
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            "Sync your lists, track progress,\nand follow friends.",
                            color = Silver,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            textAlign = TextAlign.Center,
                        )

                        if (anilistUser != null) {
                            Spacer(Modifier.height(22.dp))
                            Box(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                                    .background(Color(0xFF000000)).border(1.5.dp, SilverBright, RoundedCornerShape(22.dp))
                                    .padding(20.dp),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                    if (!anilistUser.avatar.isNullOrBlank()) {
                                        AsyncImage(
                                            model = anilistUser.avatar,
                                            contentDescription = "User Avatar",
                                            modifier = Modifier.size(72.dp).clip(CircleShape).border(2.dp, SilverBright, CircleShape),
                                            contentScale = ContentScale.Crop,
                                        )
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    Text("@${anilistUser.name}", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(6.dp))
                                    Text("✓ AniList Account Verified", color = SilverBright, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                    Spacer(Modifier.height(12.dp))
                                    Text("Disconnect", Modifier.clickable(onClick = onLogoutToken), color = Color(0xFFFF7B7B), fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                if (anilistUser != null) {
                    SetupContinueButton(label = "Continue to Crimson Touch", onClick = onFinish)
                    Spacer(Modifier.height(16.dp))
                } else {
                    Row(
                        Modifier.fillMaxWidth().height(54.dp).clip(CircleShape).background(Color(0xFF3B82F6))
                            .clickable { showInAppDialog = true },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.anilist_logo),
                            contentDescription = "AniList",
                            modifier = Modifier.size(24.dp).clip(CircleShape),
                            contentScale = ContentScale.Fit,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Continue with AniList", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(8.dp))
                        Text("→", color = Color.White, fontSize = 18.sp)
                    }

                    Spacer(Modifier.height(14.dp))

                    Text(
                        "Skip for now — use Crimson Touch offline",
                        Modifier.clickable(onClick = onFinish).padding(vertical = 6.dp),
                        color = SilverBright,
                        fontSize = 13.sp,
                        style = TextStyle(textDecoration = TextDecoration.Underline),
                    )

                    Spacer(Modifier.height(14.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SetupCardVectorIcon(type = 8, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("You can add your AniList account later from Profile settings.", color = Muted, fontSize = 11.sp)
                    }

                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}
