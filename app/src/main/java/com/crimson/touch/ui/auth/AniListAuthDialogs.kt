package com.crimson.touch.ui.auth

import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.crimson.touch.core.model.User
import com.crimson.touch.core.network.anilist.AniListError
import com.crimson.touch.ui.theme.Muted
import com.crimson.touch.ui.theme.Ink
import com.crimson.touch.ui.theme.SetupBorder
import com.crimson.touch.ui.theme.Silver
import com.crimson.touch.ui.theme.SilverBright
import com.crimson.touch.ui.theme.Surface as AppSurface
import com.crimson.touch.ui.theme.SurfaceRaised

internal fun AniListError.toDisplayMessage(): String = when (this) {
    AniListError.AuthenticationRequired -> "AniList requires an account for this request."
    is AniListError.ApiError -> if (httpStatus == 429) {
        val seconds = retryAfterSeconds ?: 60L
        "Too many requests. Try again in $seconds ${if (seconds == 1L) "second" else "seconds"}."
    } else buildString {
        httpStatus?.let { append("HTTP $it. ") }
        append(messages.firstOrNull()?.take(180) ?: "AniList returned an API error.")
    }
    AniListError.NetworkFailure -> "Could not reach graphql.anilist.co. Check this device’s internet or DNS connection."
    AniListError.Timeout -> "AniList took too long to respond. Try again."
    is AniListError.MalformedResponse -> detail
    is AniListError.InvalidRequest -> detail
}

@Composable
internal fun AniListInAppLoginDialog(
    onDismiss: () -> Unit,
    onTokenReceived: (String) -> Unit
) {
    val context = LocalContext.current
    var isCaptured by remember { mutableStateOf(false) }
    val authUrl = "https://anilist.co/api/v2/oauth/authorize?client_id=55092&response_type=token"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, SilverBright, RoundedCornerShape(24.dp)),
            color = Color.Black
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(AppSurface)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "◎",
                        color = SilverBright,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "AniList Authorization",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "In-App Web Authorization",
                            color = Silver,
                            fontSize = 11.sp
                        )
                    }
                    Text(
                        "✕",
                        Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss)
                            .padding(8.dp),
                        color = SilverBright,
                        fontSize = 18.sp
                    )
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.userAgentString =
                                    "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(
                                        view: WebView?,
                                        url: String?,
                                        favicon: android.graphics.Bitmap?
                                    ) {
                                        super.onPageStarted(view, url, favicon)
                                        url?.let { checkUrl(it) }
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        url?.let { checkUrl(it) }
                                    }

                                    override fun doUpdateVisitedHistory(
                                        view: WebView?,
                                        url: String?,
                                        isReload: Boolean
                                    ) {
                                        super.doUpdateVisitedHistory(view, url, isReload)
                                        url?.let { checkUrl(it) }
                                    }

                                    private fun checkUrl(url: String) {
                                        if (isCaptured) return
                                        val uri = Uri.parse(url)
                                        if (!uri.scheme.equals("https", ignoreCase = true) ||
                                            uri.host?.lowercase() !in setOf("anilist.co", "www.anilist.co") ||
                                            uri.path?.trimEnd('/') != "/api/v2/oauth/pin"
                                        ) return
                                        val fragment = uri.fragment ?: return
                                        val token = Uri.parse("https://token.invalid/?$fragment")
                                            .getQueryParameter("access_token")
                                        if (!token.isNullOrBlank()) {
                                            isCaptured = true
                                            onTokenReceived(token)
                                            onDismiss()
                                        }
                                    }
                                }
                                loadUrl(authUrl)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(AppSurface)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Log in & authorize Crimson Touch",
                        color = Silver,
                        fontSize = 12.sp
                    )
                    Text(
                        "Open in Browser ↗",
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, SetupBorder, RoundedCornerShape(8.dp))
                            .clickable {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(authUrl)))
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        color = SilverBright,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
internal fun AniListAccountDialog(
    anilistUser: User?,
    anilistToken: String?,
    isVerifying: Boolean,
    tokenError: String?,
    onSaveToken: (String) -> Unit,
    onLogout: () -> Unit,
    onDismiss: () -> Unit
) {
    var showInAppLogin by remember { mutableStateOf(false) }
    var inputToken by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current

    if (showInAppLogin) {
        AniListInAppLoginDialog(
            onDismiss = { showInAppLogin = false },
            onTokenReceived = { token ->
                onSaveToken(token)
                showInAppLogin = false
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (anilistUser != null) "AniList Account" else "Connect AniList",
                color = SilverBright,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (anilistUser != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!anilistUser.avatar.isNullOrBlank()) {
                            AsyncImage(
                                model = anilistUser.avatar,
                                contentDescription = "Avatar",
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, SilverBright, CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(
                                Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(SurfaceRaised)
                                    .border(1.dp, SilverBright, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("◎", color = SilverBright, fontSize = 22.sp)
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(
                                "@${anilistUser.name}",
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "✓ Connected & Synced",
                                color = Silver,
                                fontSize = 12.sp
                            )
                        }
                    }
                } else {
                    Text(
                        "Connect your AniList account to sync watch/read progress across your devices.",
                        color = Silver,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    OutlinedTextField(
                        value = inputToken,
                        onValueChange = { inputToken = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Paste AniList Access Token", color = Muted, fontSize = 12.sp) },
                        singleLine = true,
                        trailingIcon = {
                            Text(
                                "Paste",
                                Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(AppSurface)
                                    .clickable {
                                        clipboard.getText()?.text?.let { inputToken = it.trim() }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                color = SilverBright,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SilverBright,
                            unfocusedBorderColor = SetupBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Silver
                        )
                    )
                    if (isVerifying) {
                        Text("Verifying token with AniList...", color = Silver, fontSize = 12.sp)
                    }
                    if (tokenError != null) {
                        Text(tokenError, color = Color(0xFFFF6B6B), fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            if (anilistUser != null) {
                TextButton(onClick = {
                    onLogout()
                    onDismiss()
                }) {
                    Text("Disconnect Account", color = Color(0xFFFF6B6B))
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { showInAppLogin = true }) {
                        Text("In-App Login", color = SilverBright)
                    }
                    Button(
                        onClick = {
                            if (inputToken.isNotBlank()) {
                                onSaveToken(inputToken.trim())
                            }
                        },
                        enabled = inputToken.isNotBlank() && !isVerifying,
                        colors = ButtonDefaults.buttonColors(containerColor = SilverBright, contentColor = Ink)
                    ) {
                        Text("Verify & Save", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = Silver) }
        },
        containerColor = AppSurface
    )
}
