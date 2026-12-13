package com.crimson.touch.ui.welcome

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.crimson.touch.R
import com.crimson.touch.ui.theme.Silver
import com.crimson.touch.ui.theme.SilverBright
import com.crimson.touch.ui.theme.rememberSubtleSilverShimmer

private const val INTRO_COMPLETED_PREFERENCE = "app_intro_completed"
private const val INTRO_DURATION_MILLIS = 2500

@Composable
internal fun AppIntroSplashOverlay(onIntroFinished: () -> Unit) {
    val introProgress = remember { Animatable(0f) }
    val latestOnIntroFinished = rememberUpdatedState(onIntroFinished)
    val didFinish = remember { mutableStateOf(false) }
    val finishIntro = {
        if (!didFinish.value) {
            didFinish.value = true
            latestOnIntroFinished.value()
        }
    }

    LaunchedEffect(introProgress) {
        introProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = INTRO_DURATION_MILLIS),
        )
        finishIntro()
    }

    val progress = introProgress.value
    val logoEntrance = FastOutSlowInEasing.transform((progress / 0.78f).coerceIn(0f, 1f))
    val logoScale = 0.76f + logoEntrance * 0.24f
    val logoAlpha = (progress / 0.3f).coerceIn(0f, 1f)
    val textAlpha = ((progress - 0.16f) / 0.48f).coerceIn(0f, 1f)
    val taglineAlpha = ((progress - 0.34f) / 0.42f).coerceIn(0f, 1f)
    val skipHintAlpha = ((progress - 0.58f) / 0.18f).coerceIn(0f, 1f)

    val shimmer = rememberSubtleSilverShimmer()

    Box(
        Modifier.fillMaxSize().background(Color(0xFF000000)).clickable(onClick = finishIntro),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.crimson_touch_logo),
                contentDescription = "Crimson Touch logo",
                modifier = Modifier
                    .width(138.dp)
                    .height(92.dp)
                    .graphicsLayer(scaleX = logoScale, scaleY = logoScale, alpha = logoAlpha)
                    .clip(RoundedCornerShape(22.dp)),
                contentScale = ContentScale.Fit,
            )

            Spacer(Modifier.height(18.dp))

            Text(
                "CRIMSON TOUCH",
                style = TextStyle(brush = shimmer, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 4.5.sp),
                maxLines = 1,
                modifier = Modifier.graphicsLayer(alpha = textAlpha),
            )

            Spacer(Modifier.height(8.dp))

            Text(
                "Anime & Manga, Unified",
                color = Silver,
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.graphicsLayer(alpha = taglineAlpha),
            )
        }

        Text(
            "Tap anywhere to skip",
            color = Silver.copy(alpha = 0.68f),
            fontSize = 12.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 42.dp)
                .graphicsLayer(alpha = skipHintAlpha),
        )
    }
}

@Composable
internal fun WelcomeVectorIcon(type: Int, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.0f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val color = Color(0xFFF1F2F3)

        when (type) {
            0 -> {
                val b1 = Path().apply {
                    addRoundRect(RoundRect(rect = Rect(w * 0.12f, h * 0.50f, w * 0.30f, h * 0.88f), cornerRadius = CornerRadius(2.5f, 2.5f)))
                }
                val b2 = Path().apply {
                    addRoundRect(RoundRect(rect = Rect(w * 0.40f, h * 0.20f, w * 0.58f, h * 0.88f), cornerRadius = CornerRadius(2.5f, 2.5f)))
                }
                val b3 = Path().apply {
                    addRoundRect(RoundRect(rect = Rect(w * 0.68f, h * 0.36f, w * 0.86f, h * 0.88f), cornerRadius = CornerRadius(2.5f, 2.5f)))
                }
                drawPath(b1, color, style = stroke)
                drawPath(b2, color, style = stroke)
                drawPath(b3, color, style = stroke)
            }
            1 -> {
                val path = Path().apply {
                    moveTo(w * 0.24f, h * 0.12f)
                    lineTo(w * 0.76f, h * 0.12f)
                    lineTo(w * 0.76f, h * 0.88f)
                    lineTo(w * 0.50f, h * 0.68f)
                    lineTo(w * 0.24f, h * 0.88f)
                    close()
                }
                drawPath(path, color, style = stroke)
            }
            2 -> {
                drawCircle(color, radius = w * 0.17f, center = Offset(w * 0.38f, h * 0.30f), style = stroke)
                val body1 = Path().apply {
                    moveTo(w * 0.14f, h * 0.85f)
                    cubicTo(w * 0.14f, h * 0.60f, w * 0.24f, h * 0.54f, w * 0.38f, h * 0.54f)
                    cubicTo(w * 0.52f, h * 0.54f, w * 0.62f, h * 0.60f, w * 0.62f, h * 0.85f)
                }
                drawPath(body1, color, style = stroke)

                drawCircle(color, radius = w * 0.13f, center = Offset(w * 0.70f, h * 0.36f), style = stroke)
                val body2 = Path().apply {
                    moveTo(w * 0.54f, h * 0.85f)
                    cubicTo(w * 0.56f, h * 0.68f, w * 0.65f, h * 0.62f, w * 0.76f, h * 0.62f)
                    cubicTo(w * 0.85f, h * 0.62f, w * 0.90f, h * 0.68f, w * 0.90f, h * 0.85f)
                }
                drawPath(body2, color, style = stroke)
            }
            3 -> {
                val path = Path()
                val center = Offset(w * 0.5f, h * 0.5f)
                val outerR = w * 0.42f
                val innerR = w * 0.18f
                val points = 5
                for (i in 0 until points * 2) {
                    val r = if (i % 2 == 0) outerR else innerR
                    val angle = (i * Math.PI / points - Math.PI / 2).toFloat()
                    val x = center.x + r * kotlin.math.cos(angle)
                    val y = center.y + r * kotlin.math.sin(angle)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(path, color, style = stroke)
            }
        }
    }
}

@Composable
internal fun TermsPrivacyDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().wrapContentHeight().clip(RoundedCornerShape(24.dp))
                .border(1.dp, Color(0xFF333842), RoundedCornerShape(24.dp)),
            color = Color(0xFF0C0E12),
        ) {
            Column(Modifier.padding(24.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Terms & Privacy Policy", color = SilverBright, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("✕", Modifier.clickable(onClick = onDismiss).padding(4.dp), color = Silver, fontSize = 18.sp)
                }
                Spacer(Modifier.height(16.dp))
                LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    item {
                        Text("1. Terms of Service", color = SilverBright, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Crimson Touch is a client-side anime and manga companion. Use the app and each connected catalogue, tracker, or extension lawfully and follow that service's own terms. The app does not guarantee that third-party sources will remain available.",
                            color = Silver, fontSize = 12.sp, lineHeight = 18.sp
                        )
                        Spacer(Modifier.height(14.dp))
                        Text("2. Privacy Policy", color = SilverBright, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Your library, preferences, and progress are stored on this device. AniList credentials are encrypted with Android Keystore-backed encryption. When you use a connected service or extension, it receives the requests needed to provide that feature under its own privacy policy.",
                            color = Silver, fontSize = 12.sp, lineHeight = 18.sp
                        )
                        Spacer(Modifier.height(14.dp))
                        Text("3. Data Handling", color = SilverBright, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Progress is stored locally first and may be sent to a tracker you connect. Incognito mode prevents new progress from being recorded while it is on, but does not erase old history or change third-party logs. Crimson Touch does not upload crash reports or analytics automatically.",
                            color = Silver, fontSize = 12.sp, lineHeight = 18.sp
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                Row(
                    Modifier.fillMaxWidth().height(46.dp).clip(CircleShape)
                        .background(SilverBright).clickable(onClick = onDismiss),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("I Understand", color = Color(0xFF000000), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun WelcomeScreen(accepted: Boolean, onAcceptedChange: (Boolean) -> Unit, onContinue: () -> Unit) {
    val appContext = LocalContext.current.applicationContext
    val preferences = remember(appContext) {
        appContext.getSharedPreferences("crimson_touch_ui", android.content.Context.MODE_PRIVATE)
    }
    var showIntroSplash by remember(preferences) {
        mutableStateOf(
            !preferences.getBoolean(INTRO_COMPLETED_PREFERENCE, false) &&
                !preferences.contains("setup_page")
        )
    }
    var showTermsDialog by remember { mutableStateOf(false) }

    val shimmer = rememberSubtleSilverShimmer()

    if (showIntroSplash) {
        AppIntroSplashOverlay(onIntroFinished = {
            preferences.edit().putBoolean(INTRO_COMPLETED_PREFERENCE, true).apply()
            showIntroSplash = false
        })
    } else {
        Box(Modifier.fillMaxSize().background(Color(0xFF000000))) {
            Column(
                Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    Modifier.fillMaxWidth().weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.crimson_touch_logo),
                        contentDescription = "Crimson Touch logo",
                        modifier = Modifier.width(138.dp).height(92.dp).clip(RoundedCornerShape(22.dp)),
                        contentScale = ContentScale.Fit,
                    )

                    Spacer(Modifier.height(18.dp))

                    Text(
                        "CRIMSON TOUCH",
                        style = TextStyle(brush = shimmer, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 4.5.sp),
                        maxLines = 1,
                    )

                    Spacer(Modifier.height(8.dp))

                    Text("Anime & Manga, Unified", color = Silver, fontSize = 15.sp, fontWeight = FontWeight.Normal)

                    Spacer(Modifier.height(14.dp))

                    Text(
                        "Discover, track and enjoy your favourite\nanime and manga — powered by AniList.",
                        color = SilverBright,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center,
                    )
                }

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    WelcomeFeature(type = 0, label = "Track your\nprogress", modifier = Modifier.weight(1f))
                    WelcomeDivider()
                    WelcomeFeature(type = 1, label = "Build your\nlists", modifier = Modifier.weight(1f))
                    WelcomeDivider()
                    WelcomeFeature(type = 2, label = "Follow your\nfriends", modifier = Modifier.weight(1f))
                    WelcomeDivider()
                    WelcomeFeature(type = 3, label = "Discover\nnew series", modifier = Modifier.weight(1f))
                }

                Spacer(Modifier.weight(0.16f))

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Checkbox(
                        checked = accepted,
                        onCheckedChange = onAcceptedChange,
                        colors = CheckboxDefaults.colors(checkedColor = SilverBright, uncheckedColor = Silver, checkmarkColor = Color(0xFF000000)),
                    )
                    Column(Modifier.padding(top = 10.dp)) {
                        val annotatedTerms = buildAnnotatedString {
                            append("I agree to the ")
                            withStyle(style = SpanStyle(color = SilverBright, textDecoration = TextDecoration.Underline, fontWeight = FontWeight.Medium)) {
                                append("Terms of Service")
                            }
                            append(" and ")
                            withStyle(style = SpanStyle(color = SilverBright, textDecoration = TextDecoration.Underline, fontWeight = FontWeight.Medium)) {
                                append("Privacy Policy")
                            }
                        }
                        Text(
                            text = annotatedTerms,
                            color = SilverBright,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            modifier = Modifier.clickable { showTermsDialog = true },
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            "We respect your privacy. Your data is only used to provide and improve your experience.",
                            color = Silver.copy(alpha = .76f),
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Row(
                    Modifier.fillMaxWidth().height(52.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF000000))
                        .border(1.5.dp, if (accepted) SilverBright else Silver.copy(alpha = .35f), CircleShape)
                        .then(if (accepted) Modifier.clickable(onClick = onContinue) else Modifier),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Continue", color = if (accepted) SilverBright else Silver.copy(alpha = .5f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(10.dp))
                    Text("→", color = if (accepted) SilverBright else Silver.copy(alpha = .5f), fontSize = 22.sp)
                }

                Spacer(Modifier.height(16.dp))
            }

            if (showTermsDialog) {
                TermsPrivacyDialog(onDismiss = { showTermsDialog = false })
            }
        }
    }
}

@Composable
internal fun WelcomeFeature(type: Int, label: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        WelcomeVectorIcon(type = type)
        Spacer(Modifier.height(6.dp))
        Text(label, color = SilverBright, fontSize = 10.sp, lineHeight = 14.sp, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun WelcomeDivider() {
    Box(Modifier.width(1.dp).height(42.dp).background(Silver.copy(alpha = .35f)))
}
