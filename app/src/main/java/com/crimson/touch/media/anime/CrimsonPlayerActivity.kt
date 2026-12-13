package com.crimson.touch.media.anime

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.PictureInPictureParams
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.Rect
import android.graphics.Typeface
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.MotionEvent
import android.view.Menu
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.PopupMenu
import android.widget.SeekBar
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import androidx.media3.ui.TrackSelectionDialogBuilder
import androidx.compose.ui.graphics.toArgb
import com.crimson.touch.R
import com.crimson.touch.BuildConfig
import com.crimson.touch.AndroidProgressReporter
import com.crimson.touch.core.model.AniSkipInterval
import com.crimson.touch.core.model.ResolvedMediaSource
import com.crimson.touch.core.network.ProviderResult
import com.crimson.touch.core.network.aniskip.AniSkipApi
import com.crimson.touch.media.CrimsonMediaBridge
import com.crimson.touch.media.MediaProgressStore
import com.crimson.touch.databinding.ActivityExoplayerBinding
import androidx.activity.result.contract.ActivityResultContracts
import com.crimson.touch.media.anime.player.PlayerSubtitleManager
import com.crimson.touch.media.hideSystemBarsExtendView
import com.crimson.touch.media.Media
import com.crimson.touch.media.parsers.Video
import com.crimson.touch.media.player.CrimsonPlayerManager
import com.crimson.touch.ui.theme.AccentOptions
import android.animation.ObjectAnimator
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import okhttp3.OkHttpClient
import okhttp3.Request
import eu.kanade.tachiyomi.network.DohSettings
import java.util.Locale

@OptIn(UnstableApi::class)
@SuppressLint("ClickableViewAccessibility")
class CrimsonPlayerActivity : AppCompatActivity(), Player.Listener {

    private lateinit var binding: ActivityExoplayerBinding
    private lateinit var playerView: PlayerView
    private lateinit var playerManager: CrimsonPlayerManager
    private lateinit var subManager: PlayerSubtitleManager
    private val handler = Handler(Looper.getMainLooper())
    private var progressSynced = false
    private var isUserSeeking = false
    private var isEpisodeLoading = false
    private var controlsVisible = true
    private var controlsLocked = false
    private var subtitleSelectionInitialized = false
    private var sourcePreparationJob: Job? = null
    private var episodeLoadingJob: Job? = null
    private var externalAudioFallbackUrl: String? = null
    private var videoEffectsFallbackUrl: String? = null
    private var activeVideoUrl: String? = null
    private var activeRequestHeaders: Map<String, String> = emptyMap()
    private var skipTimesJob: Job? = null
    private var autoSkipIntervals: List<AniSkipInterval> = emptyList()
    private var skipTimesLoaded = false
    private val skippedIntervals = mutableSetOf<String>()
    private var touchDownX = 0f
    private var touchDownY = 0f
    private var lastTouchY = 0f
    private var touchMoved = false
    private var lastTapAt = 0L
    private var lastTapSide = 0
    private var heldSpeed = false
    private var basePlaybackSpeed = 1f
    private var holdSpeedBoostActive = false
    private var resumePlaybackAfterStop = false
    private var playerClosing = false
    private var lastResumeCheckpointAtMs = 0L
    private lateinit var appearancePreferences: SharedPreferences
    private val visualizerAnimators = mutableListOf<ObjectAnimator>()
    private val appearancePreferenceListener = SharedPreferences.OnSharedPreferenceChangeListener { preferences, key ->
        when (key) {
            "accent_color" -> updateVisualizerAccent(preferences.getString("accent_color", "native") ?: "native")
            "appearance_reduced_motion" -> updateVisualizerPlaybackState()
        }
    }

    private val holdSpeedRunnable = Runnable {
        if (getSharedPreferences("crimson_touch_ui", MODE_PRIVATE).getBoolean("player_hold_to_speed_up", true)) {
            playerManager.exoPlayer?.let { player ->
                if (!holdSpeedBoostActive) {
                    holdSpeedBoostActive = true
                    heldSpeed = true
                    player.setPlaybackSpeed(HOLD_SPEED_BOOST)
                    updatePlaybackSpeedLabel()
                }
            }
        }
    }

    private val localSubPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { subManager.applyLocalSubtitleUri(it) }
    }

    private val updateProgressRunnable = object : Runnable {
        override fun run() {
            updateProgress()
            saveResumePosition(force = false)
            syncAniListProgress()
            handler.postDelayed(this, 500L)
        }
    }

    private val autoHideRunnable = Runnable {
        setControlsVisibility(false)
    }

    companion object {
        private const val RESUME_CHECKPOINT_INTERVAL_MS = 5_000L
        private const val HOLD_SPEED_BOOST = 2f
        private const val HOLD_SPEED_DELAY_MS = 450L
        var initialized = false
        var media: Media? = null
        var videoUrl: String? = null
        var headers: Map<String, String> = emptyMap()
        var streamError: String? = null
        var offlineOnly: Boolean = false
        var offlineCacheKey: String? = null
        var offlineCacheDirectory: String? = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!initialized && media == null && videoUrl == null) {
            finish()
            return
        }
        CrimsonMediaBridge.onPlayerActivityCreated()

        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (::binding.isInitialized && binding.playerSettingsOverlay.visibility == View.VISIBLE) {
                    hidePlayerSettingsPanel()
                } else {
                    closePlayerAndFinish()
                }
            }
        })

        hideSystemBarsExtendView()
        val playerPreferences = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
        appearancePreferences = playerPreferences
        requestedOrientation = playerPreferences.getInt("player_orientation", ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE)
        binding = ActivityExoplayerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        playerView = binding.playerView
        playerView.resizeMode = aspectRatioMode(
            getSharedPreferences("crimson_touch_ui", MODE_PRIVATE).getString("player_aspect_mode", "Fit") ?: "Fit"
        )
        // Use Media3's native subtitle renderer as the single visible cue layer.
        playerView.subtitleView?.visibility = View.VISIBLE
        playerManager = CrimsonPlayerManager(this)
        subManager = PlayerSubtitleManager(this, playerView) { playerManager.exoPlayer }

        val subtitleColor = when (playerPreferences.getString("subtitle_color", "White")) {
            "Yellow" -> Color.YELLOW
            "Cyan" -> Color.CYAN
            else -> Color.WHITE
        }
        val subtitleOpacity = playerPreferences.getInt("subtitle_opacity", 100).coerceIn(25, 100)
        val subtitleSize = playerPreferences.getInt("subtitle_size_sp", 18).coerceIn(14, 30)
        val styledSubtitleColor = Color.argb(subtitleOpacity * 255 / 100, Color.red(subtitleColor), Color.green(subtitleColor), Color.blue(subtitleColor))
        val captionStyle = CaptionStyleCompat(
            styledSubtitleColor,
            Color.TRANSPARENT,
            Color.TRANSPARENT,
            CaptionStyleCompat.EDGE_TYPE_OUTLINE,
            Color.BLACK,
            Typeface.create("sans-serif-medium", Typeface.NORMAL)
        )
        binding.exoSubtitleView.setApplyEmbeddedStyles(false)
        binding.exoSubtitleView.setApplyEmbeddedFontSizes(false)
        binding.exoSubtitleView.setStyle(captionStyle)
        binding.exoSubtitleView.setFixedTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, subtitleSize.toFloat())
        // This secondary overlay duplicated every cue above Media3's native view.
        binding.exoSubtitleView.visibility = View.GONE
        playerView.subtitleView?.apply {
            setApplyEmbeddedStyles(false)
            setApplyEmbeddedFontSizes(false)
            setStyle(captionStyle)
            setFixedTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, subtitleSize.toFloat())
        }
        binding.exoTapTarget.setOnTouchListener { view, event -> handlePlayerTouch(view, event) }
        binding.exoCustomControls.setOnTouchListener { view, event -> handlePlayerTouch(view, event) }
        configurePlaybackVisualizer()
        configurePlayerSettingsPanel()
        appearancePreferences.registerOnSharedPreferenceChangeListener(appearancePreferenceListener)

        val mediaSnapshot = media
        val selectedEp = mediaSnapshot?.selectedEpisode
        val incognito = playerPreferences.getBoolean("incognito_mode", false)
        if (!incognito) mediaSnapshot?.selectedEpisode?.number?.let { episodeNumber ->
            getSharedPreferences("crimson_touch_ui", MODE_PRIVATE).edit()
                .putString(lastEpisodeKey(mediaSnapshot), episodeNumber).apply()
        }
        binding.exoAnimeTitle.text = mediaSnapshot?.title ?: "Your Name."
        binding.exoVideoInfo.text = formatEpisodeHeader(selectedEp)

        binding.exoBack.setOnClickListener { closePlayerAndFinish() }
        binding.exoUnavailableBack.setOnClickListener { closePlayerAndFinish() }

        // Top bar action buttons
        binding.exoCast.setOnClickListener {
            resetAutoHide()
            Toast.makeText(this, "Coming soon", Toast.LENGTH_SHORT).show()
        }
        binding.exoCast.visibility = if (playerPreferences.getBoolean("player_show_cast_button", true)) View.VISIBLE else View.GONE
        binding.crimsonPlayerPip.visibility = if (playerPreferences.getBoolean("player_show_pip_button", true)) View.VISIBLE else View.GONE

        binding.crimsonPlayerLock.setOnClickListener {
            controlsLocked = true
            binding.crimsonPlayerLock.setImageResource(R.drawable.ic_lock_closed)
            binding.exoCustomControls.visibility = View.GONE
            binding.crimsonPlayerUnlock.visibility = View.VISIBLE
            handler.removeCallbacks(autoHideRunnable)
            Toast.makeText(this, "Controls locked · tap the lock to unlock", Toast.LENGTH_SHORT).show()
        }
        binding.crimsonPlayerUnlock.setOnClickListener {
            controlsLocked = false
            binding.crimsonPlayerUnlock.visibility = View.GONE
            binding.crimsonPlayerLock.setImageResource(R.drawable.ic_lock_open)
            setControlsVisibility(true)
        }
        binding.crimsonPlayerEpisodeList.setOnClickListener { resetAutoHide(); showEpisodeListDialog() }

        val videos = selectedEp?.videos.orEmpty()
        val skipSeconds = playerPreferences.getInt("player_skip_seconds", 85).coerceIn(30, 120)
        binding.crimsonPlayerSkipLabel.text = "+$skipSeconds"
        if (videos.isNotEmpty()) {
            val firstQuality = videos.first().quality.ifBlank { "1080p" }
            binding.crimsonPlayerQuality.text = firstQuality
        }

        binding.crimsonPlayerQuality.setOnClickListener {
            resetAutoHide()
            showQualityOrServerPicker()
        }

        binding.exoServer.setOnClickListener {
            resetAutoHide()
            showQualityOrServerPicker()
        }

        // Center Controls
        binding.crimsonPlayerPlayPause.setOnClickListener {
            resetAutoHide()
            val player = playerManager.exoPlayer ?: return@setOnClickListener
            // isPlaying is false while a stream is buffering even though play is
            // already requested. Use playWhenReady so the button can pause then.
            if (player.playWhenReady) {
                playerManager.pause()
            } else {
                playerManager.play()
            }
            updatePlayPauseButton()
        }

        binding.crimsonPlayerPreviousEpisode.setOnClickListener { resetAutoHide(); stepEpisode(-1) }
        binding.crimsonPlayerNextEpisode.setOnClickListener { resetAutoHide(); stepEpisode(1) }
        binding.crimsonPlayerOpeningSkip.setOnClickListener {
            resetAutoHide()
            val seconds = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE).getInt("player_skip_seconds", 85).coerceIn(30, 120)
            skipForward(seconds)
        }

        // Bottom Bar Pill Buttons
        binding.crimsonPlayerSpeed.setOnClickListener {
            resetAutoHide()
            showPlaybackSpeedPicker()
        }

        // Bottom Right Actions
        binding.crimsonPlayerPip.setOnClickListener {
            resetAutoHide()
            enterPipMode()
        }

        binding.crimsonPlayerFit.setOnClickListener {
            resetAutoHide()
            toggleFitMode()
        }

        binding.crimsonPlayerFullscreen.visibility = if (playerPreferences.getBoolean("player_show_rotate_button", true)) View.VISIBLE else View.GONE
        binding.crimsonPlayerFullscreen.setOnClickListener {
            resetAutoHide()
            requestedOrientation = if (requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            }
            playerPreferences.edit().putInt("player_orientation", requestedOrientation).apply()
        }

        binding.crimsonPlayerEpisodes.setOnClickListener {
            resetAutoHide()
            showEpisodeListDialog()
        }
        binding.crimsonPlayerSkipOptions.setOnClickListener { view ->
            resetAutoHide()
            showSkipOptionsMenu(view)
        }

        // Seekbar
        binding.crimsonPlayerSeekBar.max = 1000
        binding.crimsonPlayerSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val player = playerManager.exoPlayer ?: return
                    val duration = player.duration.coerceAtLeast(1L)
                    val targetMs = (progress.toFloat() / 1000f * duration).toLong()
                    binding.crimsonPlayerTime.text = "${formatTime(targetMs)} / ${formatTime(duration)}"
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {
                isUserSeeking = true
                resetAutoHide()
            }

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                val player = playerManager.exoPlayer ?: return
                val progress = seekBar?.progress ?: 0
                val duration = player.duration.coerceAtLeast(1L)
                val targetMs = (progress.toFloat() / 1000f * duration).toLong()
                player.seekTo(targetMs)
                isUserSeeking = false
                resetAutoHide()
            }
        })

        val urlToPlay = videoUrl ?: selectedEp?.streamUrl ?: selectedEp?.videos?.firstOrNull()?.videoUrl
        val headersToUse = headers.ifEmpty { selectedEp?.headers ?: selectedEp?.videos?.firstOrNull()?.headers ?: emptyMap() }

        if (!urlToPlay.isNullOrBlank()) {
            val incognito = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE).getBoolean("incognito_mode", false)
            val continuePosition = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE).getBoolean("player_continue_position", true)
            if (!incognito && !continuePosition) clearResumePosition()
            val resumePosition = if (incognito || !continuePosition) 0L else {
                MediaProgressStore.readLong(
                    context = this,
                    key = resumeKey(mediaSnapshot),
                    legacyPreferences = getPreferences(MODE_PRIVATE),
                    legacyKey = legacyResumeKey(mediaSnapshot)
                )
            }
            playVideo(urlToPlay, headersToUse, resumePosition)
        } else {
            binding.exoUnavailable.visibility = View.VISIBLE
            binding.exoUnavailableMessage.text = streamError
                ?: "No playable stream was returned by this extension. Go back to episodes to retry or choose another source."
            binding.exoCustomControls.visibility = View.GONE
        }
    }

    private fun updateProgress() {
        maybeAutoSkipMarkedSegment()
        val player = playerManager.exoPlayer ?: return
        val duration = player.duration.coerceAtLeast(1L)
        val position = player.currentPosition.coerceAtLeast(0L)

        if (!isUserSeeking) {
            val progress = ((position.toFloat() / duration.toFloat()) * 1000f).toInt()
            binding.crimsonPlayerSeekBar.progress = progress
            binding.crimsonPlayerTime.text = "${formatTime(position)} / ${formatTime(duration)}"
        }

        updatePlayPauseButton(player)
    }

    private fun setControlsVisibility(visible: Boolean) {
        if (controlsLocked) return
        if (!visible && ::binding.isInitialized && binding.playerSettingsOverlay.visibility == View.VISIBLE) return
        controlsVisible = visible
        val visibility = if (visible) View.VISIBLE else View.GONE
        binding.exoCustomControls.visibility = visibility
        if (visible) {
            hideSystemBarsExtendView()
            resetAutoHide()
        } else {
            handler.removeCallbacks(autoHideRunnable)
        }
        updateVisualizerPlaybackState()
    }

    private fun configurePlaybackVisualizer() {
        val bars = listOf(
            binding.crimsonVisualizerBarOne,
            binding.crimsonVisualizerBarTwo,
            binding.crimsonVisualizerBarThree,
            binding.crimsonVisualizerBarFour
        )
        val density = resources.displayMetrics.density
        val peaks = listOf(0.88f, 0.58f, 1f, 0.72f)
        bars.forEachIndexed { index, bar ->
            bar.pivotY = 16f * density
            bar.scaleY = 0.18f
            bar.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 2f * density
            }
            visualizerAnimators += ObjectAnimator.ofFloat(
                bar,
                View.SCALE_Y,
                0.18f,
                peaks[index],
                0.18f
            ).apply {
                duration = 420L + index * 95L
                startDelay = index * 105L
                repeatCount = ObjectAnimator.INFINITE
                repeatMode = ObjectAnimator.REVERSE
                interpolator = AccelerateDecelerateInterpolator()
            }
        }
        updateVisualizerAccent(appearancePreferences.getString("accent_color", "native") ?: "native")
        updateVisualizerPlaybackState()
    }

    private fun updateVisualizerAccent(accentKey: String) {
        if (!::binding.isInitialized) return
        val color = AccentOptions.firstOrNull { it.key.equals(accentKey, ignoreCase = true) }
            ?.darkBright?.toArgb() ?: Color.WHITE
        listOf(
            binding.crimsonVisualizerBarOne,
            binding.crimsonVisualizerBarTwo,
            binding.crimsonVisualizerBarThree,
            binding.crimsonVisualizerBarFour
        ).forEach { bar ->
            (bar.background as? GradientDrawable)?.setColor(color)
        }
    }

    private fun updateVisualizerPlaybackState() {
        if (!::binding.isInitialized) return
        val isPlaying = ::playerManager.isInitialized && playerManager.exoPlayer?.isPlaying == true
        val reducedMotion = ::appearancePreferences.isInitialized &&
            appearancePreferences.getBoolean("appearance_reduced_motion", false)
        binding.crimsonPlayerVisualizer.visibility = if (isPlaying) View.VISIBLE else View.GONE
        val shouldAnimate = isPlaying && controlsVisible && !reducedMotion && !isFinishing && !isDestroyed
        visualizerAnimators.forEach { animator ->
            when {
                shouldAnimate && !animator.isStarted -> animator.start()
                shouldAnimate && animator.isPaused -> animator.resume()
                !shouldAnimate && animator.isStarted && !animator.isPaused -> animator.pause()
            }
        }
    }

    private fun formatEpisodeHeader(episode: Episode?): String {
        if (episode == null) return ""
        val number = episode.number.trim().removePrefix("Episode ").ifBlank { "1" }
        val comparableNumber = number.trimStart('0').ifBlank { "0" }
        val duplicatePrefix = Regex(
            "^episode\\s+0*${Regex.escape(comparableNumber)}(?=$|\\s|[:·–—-])(?:\\s*[:·–—-]\\s*|\\s+)?",
            RegexOption.IGNORE_CASE
        )
        val title = duplicatePrefix.replace(episode.title.orEmpty().trim(), "").trim()
        return if (title.isBlank()) "Episode $number" else "Episode $number · $title"
    }

    private fun resetAutoHide() {
        handler.removeCallbacks(autoHideRunnable)
        val settingsOpen = ::binding.isInitialized && binding.playerSettingsOverlay.visibility == View.VISIBLE
        if (controlsVisible && !controlsLocked && !settingsOpen) {
            handler.postDelayed(autoHideRunnable, 4000L)
        }
    }

    private fun playVideo(
        url: String,
        requestHeaders: Map<String, String>,
        startPositionMs: Long,
        includeExternalAudio: Boolean = true,
        enableVideoEffects: Boolean? = null
    ) {
        if (url.isBlank() || playerClosing || isFinishing || isDestroyed) {
            isEpisodeLoading = false
            if (::binding.isInitialized) binding.exoLoadingOverlay.visibility = View.GONE
            return
        }
        isEpisodeLoading = true
        if (::binding.isInitialized) {
            binding.exoLoadingOverlay.visibility = View.VISIBLE
            binding.exoLoadingText.visibility = View.GONE
        }
        if (includeExternalAudio) externalAudioFallbackUrl = null
        if (enableVideoEffects == null) videoEffectsFallbackUrl = null
        activeVideoUrl = url
        activeRequestHeaders = requestHeaders
        subtitleSelectionInitialized = false
        val selectedEpisode = media?.selectedEpisode
        val configuredVideoEffects = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
            .getBoolean("player_4k_shader_enabled", false)
        val shouldEnableVideoEffects = enableVideoEffects ?: configuredVideoEffects
        val selectedVideo = selectedEpisode?.videos?.firstOrNull { it.videoUrl == url }
        val quality = selectedVideo?.quality
        if (!quality.isNullOrBlank()) {
            binding.crimsonPlayerQuality.text = quality
        }

        val epSubtitles = selectedVideo?.subtitles.orEmpty().ifEmpty {
            selectedEpisode?.videos.orEmpty().flatMap { video -> video.subtitles.orEmpty() }
        }

        sourcePreparationJob?.cancel()
        sourcePreparationJob = lifecycleScope.launch {
            val preparedSubtitles = withContext(Dispatchers.IO) {
                prepareSubtitleFormats(epSubtitles, requestHeaders)
            }
            val player = playerManager.initPlayer(
                url,
                requestHeaders,
                startPositionMs = startPositionMs,
                listener = this@CrimsonPlayerActivity,
                subtitles = preparedSubtitles,
                extractorsFactory = subManager.createExtractorsFactory(),
                offlineOnly = offlineOnly,
                offlineCacheKey = offlineCacheKey,
                offlineCacheDirectory = offlineCacheDirectory,
                externalAudioTracks = if (includeExternalAudio) selectedVideo?.audioTracks.orEmpty() else emptyList(),
                audioMode = selectedVideo?.audioMode,
                enableVideoEffects = shouldEnableVideoEffects,
                mimeType = selectedVideo?.mimeType
            )

            playerView.player = player
            val defaultSpeed = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
                .getFloat("player_default_speed", 1f).coerceIn(0.5f, 2f)
            basePlaybackSpeed = defaultSpeed
            player.setPlaybackSpeed(defaultSpeed)
            binding.crimsonPlayerSpeed.text = "${defaultSpeed}x"
            handler.post(updateProgressRunnable)
            resetAutoHide()
            loadAutoSkipIntervals()
        }
    }

    private fun toggleFitMode() {
        playerView.resizeMode = when (playerView.resizeMode) {
            AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_FILL
            else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        }
        val mode = when (playerView.resizeMode) {
            AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> "Zoom"
            AspectRatioFrameLayout.RESIZE_MODE_FILL -> "Stretch"
            else -> "Fit"
        }
        getSharedPreferences("crimson_touch_ui", MODE_PRIVATE).edit().putString("player_aspect_mode", mode).apply()
        val modeLabel = when (playerView.resizeMode) {
            AspectRatioFrameLayout.RESIZE_MODE_FIT -> "Fit"
            AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> "Zoom"
            else -> "Stretch"
        }
        Toast.makeText(this, "Aspect ratio: $modeLabel", Toast.LENGTH_SHORT).show()
    }

    private fun enterPipMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val params = buildPictureInPictureParams()
                enterPictureInPictureMode(params)
            } catch (e: Exception) {
                Toast.makeText(this, "Picture-in-Picture not supported", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(this, "Picture-in-Picture requires Android 8.0+", Toast.LENGTH_SHORT).show()
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun buildPictureInPictureParams(): PictureInPictureParams {
        val builder = PictureInPictureParams.Builder()
        val visibleRect = Rect()
        if (::playerView.isInitialized && playerView.getGlobalVisibleRect(visibleRect)) {
            builder.setSourceRectHint(visibleRect)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(playerManager.exoPlayer?.isPlaying == true)
        }
        return builder.build()
    }

    private fun showSubtitlePicker() {
        val player = playerManager.exoPlayer ?: return
        AlertDialog.Builder(this)
            .setTitle("Subtitle tools")
            .setItems(arrayOf("Playback track", "Open subtitle file", "Timing and language tools")) { _, which ->
                when (which) {
                    0 -> {
                        val builder = TrackSelectionDialogBuilder(this, "Select Subtitles", player, C.TRACK_TYPE_TEXT)
                        builder.setShowDisableOption(true)
                        builder.setTrackNameProvider { format ->
                            val lang = format.language?.uppercase()?.takeIf(String::isNotBlank) ?: ""
                            val label = format.label?.takeIf(String::isNotBlank) ?: ""
                            when {
                                label.isNotBlank() && lang.isNotBlank() -> "$label [$lang]"
                                label.isNotBlank() -> label
                                lang.isNotBlank() -> lang
                                else -> "Subtitle Track ${format.id ?: ""}".trim()
                            }
                        }
                        builder.build().show()
                    }
                    1 -> localSubPicker.launch("*/*")
                    2 -> AlertDialog.Builder(this)
                        .setTitle("Timing and language")
                        .setItems(arrayOf("Adjust subtitle timing", "Sync with playback", "Translate subtitles", "Reset timing")) { _, action ->
                            when (action) {
                                0 -> showSubtitleDelayDialog()
                                1 -> showInteractiveCueSyncDialog()
                                2 -> showTranslateDialog()
                                3 -> { subManager.setSubtitleDelay(0L); Toast.makeText(this, "Subtitle timing reset", Toast.LENGTH_SHORT).show() }
                            }
                        }.show()
                }
            }
            .show()
    }

    private fun showTranslateDialog() {
        val languages = arrayOf("English (en)", "Spanish (es)", "French (fr)", "German (de)", "Indonesian (id)", "Japanese (ja)")
        val codes = arrayOf("en", "es", "fr", "de", "id", "ja")
        AlertDialog.Builder(this)
            .setTitle("Translate Subtitles To")
            .setItems(languages) { _, which ->
                val targetLang = codes[which]
                lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                    val cues = subManager.currentParsedCues
                    val success = subManager.translator.preTranslateCues(cues, targetLang)
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        if (success) {
                            Toast.makeText(this@CrimsonPlayerActivity, "Subtitles translated to $targetLang!", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(this@CrimsonPlayerActivity, "Translation failed or empty", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showInteractiveCueSyncDialog() {
        val player = playerManager.exoPlayer ?: return
        val dialog = android.app.Dialog(this, android.R.style.Theme_Translucent_NoTitleBar)
        val composeView = androidx.compose.ui.platform.ComposeView(this).apply {
            setContent {
                com.crimson.touch.media.anime.ui.InteractiveCueSyncPanel(
                    cues = subManager.currentParsedCues,
                    currentPositionMs = player.currentPosition,
                    subtitleDelayMs = subManager.subtitleDelayMs,
                    onAdjustDelay = { delta -> subManager.setSubtitleDelay(subManager.subtitleDelayMs + delta) },
                    onSeekTo = { pos -> player.seekTo(pos) },
                    onClose = { dialog.dismiss() }
                )
            }
        }
        dialog.setContentView(composeView)
        dialog.show()
    }

    private fun showSubtitleDelayDialog() {
        val delays = listOf(-2000L, -1000L, -500L, -200L, 200L, 500L, 1000L, 2000L)
        val labels = delays.map { if (it > 0) "+${it}ms" else "${it}ms" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Adjust Subtitle Delay (Current: ${subManager.subtitleDelayMs}ms)")
            .setItems(labels) { _, which ->
                val chosen = delays[which]
                val newDelay = subManager.subtitleDelayMs + chosen
                subManager.setSubtitleDelay(newDelay)
                Toast.makeText(this, "Subtitle delay set to ${newDelay}ms", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showQualityOrServerPicker() {
        val player = playerManager.exoPlayer ?: return
        val currentEp = media?.selectedEpisode
        val videos = currentEp?.videos.orEmpty()

        val options = mutableListOf<String>()
        val actions = mutableListOf<() -> Unit>()

        if (videos.isNotEmpty()) {
            videos.forEachIndexed { index, video ->
                val q = video.quality.ifBlank { "Server ${index + 1}" }
                val isCurrent = (video.videoUrl == videoUrl)
                options.add(if (isCurrent) "✓ $q (Current Stream)" else q)
                actions.add {
                    binding.crimsonPlayerQuality.text = video.quality.ifBlank { "Auto" }
                    val position = player.currentPosition
                    videoUrl = video.videoUrl
                    val detectedMode = video.audioMode ?: detectAudioMode(video.quality)
                    if (!detectedMode.isNullOrBlank()) {
                        val mediaId = media?.id ?: 0L
                        getSharedPreferences("crimson_touch_ui", MODE_PRIVATE).edit()
                            .putString("anime_audio_mode_$mediaId", detectedMode)
                            .putString("anime_global_audio_mode", detectedMode)
                            .apply()
                    }
                    playVideo(video.videoUrl, video.headers ?: emptyMap(), position)
                }
            }
        }

        val hasVideoTracks = player.currentTracks.groups.any { it.type == C.TRACK_TYPE_VIDEO && it.length > 0 }
        if (hasVideoTracks) {
            options.add("Stream Resolution (ExoPlayer)...")
            actions.add {
                val builder = TrackSelectionDialogBuilder(this, "Select Resolution", player, C.TRACK_TYPE_VIDEO)
                builder.setAllowAdaptiveSelections(true)
                builder.setTrackNameProvider { format ->
                    if (format.height > 0) "${format.height}p (${(format.bitrate / 1000).coerceAtLeast(0)} kbps)"
                    else format.label ?: "Auto"
                }
                builder.build().show()
            }
        }

        if (options.isEmpty()) {
            Toast.makeText(this, "Quality: ${binding.crimsonPlayerQuality.text}", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Select Quality / Server")
            .setItems(options.toTypedArray()) { _, which ->
                actions[which].invoke()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showPlaybackSpeedPicker() {
        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
        val labels = speeds.map { if (it == 1.0f) "1.0x (Normal)" else "${it}x" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Playback Speed")
            .setItems(labels) { _, which ->
                setBasePlaybackSpeed(speeds[which])
            }
            .show()
    }

    private fun setBasePlaybackSpeed(speed: Float) {
        basePlaybackSpeed = speed.coerceIn(0.5f, 2f)
        if (!holdSpeedBoostActive) {
            playerManager.exoPlayer?.setPlaybackSpeed(basePlaybackSpeed)
        }
        updatePlaybackSpeedLabel()
    }

    private fun updatePlaybackSpeedLabel() {
        if (!::binding.isInitialized) return
        val displayedSpeed = if (holdSpeedBoostActive) HOLD_SPEED_BOOST else basePlaybackSpeed
        binding.crimsonPlayerSpeed.text = "${displayedSpeed}x"
    }

    private fun endHoldSpeedBoost() {
        handler.removeCallbacks(holdSpeedRunnable)
        if (!holdSpeedBoostActive) return
        holdSpeedBoostActive = false
        playerManager.exoPlayer?.setPlaybackSpeed(basePlaybackSpeed)
        updatePlaybackSpeedLabel()
    }

    private fun configurePlayerSettingsPanel() {
        val density = resources.displayMetrics.density
        val panelWidth = minOf(
            (380f * density).toInt(),
            (resources.displayMetrics.widthPixels * 0.78f).toInt()
        ).coerceAtLeast(1)
        binding.playerSettingsPanel.layoutParams = binding.playerSettingsPanel.layoutParams.apply {
            width = panelWidth
        }
        binding.playerSettingsScrim.setOnClickListener { hidePlayerSettingsPanel() }
        binding.playerSettingsClose.setOnClickListener { hidePlayerSettingsPanel() }
        binding.playerSettingsQuality.setOnClickListener {
            hidePlayerSettingsPanel { showQualityOrServerPicker() }
        }
        binding.playerSettingsAspect.setOnClickListener {
            hidePlayerSettingsPanel { toggleFitMode() }
        }
        binding.playerSettingsSpeed.setOnClickListener {
            hidePlayerSettingsPanel { showPlaybackSpeedPicker() }
        }
        binding.playerSettingsAudio.setOnClickListener {
            hidePlayerSettingsPanel {
                playerManager.exoPlayer?.let { player ->
                    TrackSelectionDialogBuilder(this, "Select Audio Track", player, C.TRACK_TYPE_AUDIO).build().show()
                } ?: Toast.makeText(this, "Audio tracks are not ready yet", Toast.LENGTH_SHORT).show()
            }
        }
        binding.playerSettingsSubtitle.setOnClickListener {
            hidePlayerSettingsPanel { showSubtitlePicker() }
        }
    }

    private fun showPlayerSettingsPanel() {
        if (controlsLocked || binding.playerSettingsOverlay.visibility == View.VISIBLE) return
        setControlsVisibility(true)
        handler.removeCallbacks(autoHideRunnable)
        val panel = binding.playerSettingsPanel
        binding.playerSettingsOverlay.visibility = View.VISIBLE
        binding.playerSettingsOverlay.bringToFront()
        panel.animate().cancel()
        val width = panel.width.takeIf { it > 0 } ?: panel.layoutParams.width
        panel.translationX = width.toFloat()
        panel.animate()
            .translationX(0f)
            .setDuration(240L)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    private fun hidePlayerSettingsPanel(afterClosed: (() -> Unit)? = null) {
        if (!::binding.isInitialized || binding.playerSettingsOverlay.visibility != View.VISIBLE) {
            afterClosed?.invoke()
            return
        }
        handler.removeCallbacks(autoHideRunnable)
        val panel = binding.playerSettingsPanel
        panel.animate().cancel()
        val width = panel.width.takeIf { it > 0 } ?: panel.layoutParams.width
        panel.animate()
            .translationX(width.toFloat())
            .setDuration(200L)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction {
                binding.playerSettingsOverlay.visibility = View.GONE
                panel.translationX = 0f
                if (!isFinishing && !isDestroyed) setControlsVisibility(true)
                afterClosed?.invoke()
            }
            .start()
    }

    private fun showMoreOptionsDialog() {
        val skipSeconds = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
            .getInt("player_skip_seconds", 85).coerceIn(30, 120)
        val preferences = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
        val upscaleEnabled = preferences.getBoolean("player_4k_shader_enabled", false)
        val options = arrayOf("Skip opening · $skipSeconds seconds", "4K GPU upscale · ${if (upscaleEnabled) "On" else "Off"}", "Share Stream", "Copy Stream URL", "Refresh Player")
        AlertDialog.Builder(this)
            .setTitle("More Options")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        val seconds = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE).getInt("player_skip_seconds", 85).coerceIn(30, 120)
                        skipForward(seconds)
                    }
                    1 -> {
                        val enabled = !preferences.getBoolean("player_4k_shader_enabled", false)
                        preferences.edit().putBoolean("player_4k_shader_enabled", enabled).apply()
                        playerManager.setUpscaleEnabled(enabled)
                        Toast.makeText(this, if (enabled) "4K GPU upscaling enabled" else "4K GPU upscaling disabled", Toast.LENGTH_SHORT).show()
                    }
                    2 -> shareCurrentStream()
                    3 -> copyCurrentStreamUrl()
                    4 -> {
                        val pos = playerManager.exoPlayer?.currentPosition ?: 0L
                        val url = videoUrl ?: media?.selectedEpisode?.streamUrl.orEmpty()
                        if (url.isNotBlank()) playVideo(url, headers, pos)
                    }
                }
            }
            .show()
    }

    private fun currentStreamUrl(): String = videoUrl
        ?.takeIf(String::isNotBlank)
        ?: media?.selectedEpisode?.streamUrl?.takeIf(String::isNotBlank).orEmpty()

    private fun shareCurrentStream() {
        val streamUrl = currentStreamUrl()
        if (streamUrl.isBlank()) {
            Toast.makeText(this, "Stream URL unavailable", Toast.LENGTH_SHORT).show()
            return
        }
        val currentMedia = media
        val episode = currentMedia?.selectedEpisode?.let { "Episode ${it.number}" }
        val subject = listOfNotNull(currentMedia?.title, episode).joinToString(" · ")
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject.ifBlank { "Video stream" })
            putExtra(Intent.EXTRA_TEXT, listOfNotNull(subject.takeIf(String::isNotBlank), streamUrl).joinToString("\n"))
        }
        startActivity(Intent.createChooser(shareIntent, "Share stream"))
    }

    private fun copyCurrentStreamUrl() {
        val streamUrl = currentStreamUrl()
        if (streamUrl.isBlank()) {
            Toast.makeText(this, "Stream URL unavailable", Toast.LENGTH_SHORT).show()
            return
        }
        val clipboard = getSystemService(ClipboardManager::class.java)
        if (clipboard == null) {
            Toast.makeText(this, "Clipboard unavailable", Toast.LENGTH_SHORT).show()
            return
        }
        clipboard.setPrimaryClip(ClipData.newPlainText("Stream URL", streamUrl))
        Toast.makeText(this, "Stream URL copied", Toast.LENGTH_SHORT).show()
    }

    private fun showEpisodeListDialog() {
        if (isEpisodeLoading) {
            Toast.makeText(this, "Please be patient, next episode is on the way.", Toast.LENGTH_SHORT).show()
            return
        }
        val episodes = media?.episodes.orEmpty()
        if (episodes.isEmpty()) {
            Toast.makeText(this, "Episode list unavailable", Toast.LENGTH_SHORT).show()
            return
        }
        val items = episodes.map { ep ->
            val epTitle = ep.title.orEmpty()
            if (epTitle.isNotBlank()) "Episode ${ep.number} $epTitle" else "Episode ${ep.number}"
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Select Episode")
            .setItems(items) { _, which ->
                playEpisode(episodes[which])
            }
            .show()
    }

    private fun stepEpisode(offset: Int) {
        if (isEpisodeLoading) {
            Toast.makeText(this, "Please be patient, next episode is on the way.", Toast.LENGTH_SHORT).show()
            return
        }
        val episodes = media?.episodes.orEmpty()
        val current = episodes.indexOfFirst { it.number == media?.selectedEpisode?.number }
        val target = episodes.getOrNull(current + offset)
        if (target == null) Toast.makeText(this, if (offset < 0) "This is the first episode" else "This is the latest episode", Toast.LENGTH_SHORT).show()
        else playEpisode(target)
    }

    private fun playEpisode(episode: Episode) {
        if (isEpisodeLoading) {
            Toast.makeText(this, "Please be patient, next episode is on the way.", Toast.LENGTH_SHORT).show()
            return
        }
        isEpisodeLoading = true
        if (::binding.isInitialized) {
            binding.exoLoadingOverlay.visibility = View.VISIBLE
            binding.exoLoadingText.visibility = View.GONE
        }
        // Pause current playback immediately so previous episode stops playing while loading next episode
        if (::playerManager.isInitialized) {
            playerManager.exoPlayer?.pause()
        }

        val currentMedia = media ?: run {
            isEpisodeLoading = false
            if (::binding.isInitialized) binding.exoLoadingOverlay.visibility = View.GONE
            return
        }
        // Flush progress for the episode being left before selectedEpisode changes.
        syncAniListProgress()
        if (!getSharedPreferences("crimson_touch_ui", MODE_PRIVATE).getBoolean("incognito_mode", false)) {
            clearResumePosition()
        }
        progressSynced = false
        media = currentMedia.copy(selectedEpisode = episode)
        if (!getSharedPreferences("crimson_touch_ui", MODE_PRIVATE).getBoolean("incognito_mode", false)) {
            getSharedPreferences("crimson_touch_ui", MODE_PRIVATE).edit()
                .putString(lastEpisodeKey(currentMedia), episode.number).apply()
        }
        binding.exoVideoInfo.text = formatEpisodeHeader(episode)
        val directVideo = episode.videos?.firstOrNull { it.videoUrl.isNotBlank() }
        val url = episode.streamUrl.orEmpty().ifBlank { directVideo?.videoUrl.orEmpty() }
        if (directVideo != null || (url.isNotBlank() && episode.extensionEpisodeId == null)) {
            playVideo(url, directVideo?.headers ?: episode.headers.orEmpty(), 0L)
            return
        }
        val extensionEpisodeId = episode.extensionEpisodeId ?: run {
            if (url.isNotBlank()) playVideo(url, episode.headers.orEmpty(), 0L)
            else {
                isEpisodeLoading = false
                if (::binding.isInitialized) binding.exoLoadingOverlay.visibility = View.GONE
                Toast.makeText(this, "Could not load the next episode from this source.", Toast.LENGTH_LONG).show()
            }
            return
        }
        episodeLoadingJob?.cancel()
        episodeLoadingJob = lifecycleScope.launch {
            val sources = CrimsonMediaBridge.resolveEpisodeSources(extensionEpisodeId)
            if (sources.isEmpty()) {
                if (url.isNotBlank()) playVideo(url, episode.headers.orEmpty(), 0L)
                else {
                    isEpisodeLoading = false
                    if (::binding.isInitialized) binding.exoLoadingOverlay.visibility = View.GONE
                    Toast.makeText(this@CrimsonPlayerActivity, "Could not load the next episode from this source.", Toast.LENGTH_LONG).show()
                }
                return@launch
            }
            val preferences = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
            val mediaId = media?.id ?: 0L
            val activeAudioMode = preferences.getString("anime_audio_mode_$mediaId", null)
                ?: preferences.getString("anime_global_audio_mode", null)
                ?: media?.selectedEpisode?.videos?.firstOrNull { it.videoUrl == activeVideoUrl }?.audioMode
                ?: "SUB"

            val targetSource = selectPreferredSource(sources, activeAudioMode)

            val videos = sources.map { source ->
                Video(
                    quality = source.quality ?: "Auto",
                    videoUrl = source.uri,
                    headers = source.headers,
                    subtitles = source.subtitles.map { subtitle ->
                        com.crimson.touch.media.parsers.Subtitle(subtitle.url, subtitle.language, subtitle.format)
                    },
                    audioTracks = source.audioTracks.map { track ->
                        com.crimson.touch.media.parsers.ExternalAudioTrack(track.url, track.language, track.label)
                    },
                    audioMode = source.audioMode ?: detectAudioMode(source.quality.orEmpty())
                )
            }
            val playableEpisode = episode.copy(
                streamUrl = targetSource.uri,
                headers = targetSource.headers,
                videos = videos
            )
            media = media?.let { playing ->
                playing.copy(
                    episodes = playing.episodes.map { if (it.number == playableEpisode.number) playableEpisode else it },
                    selectedEpisode = playableEpisode
                )
            }
            playVideo(targetSource.uri, targetSource.headers, 0L)
        }
    }

    private fun aspectRatioMode(value: String): Int = when (value) {
        "Zoom" -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        "Stretch" -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    }

    private fun formatTime(ms: Long): String {
        val totalSeconds = (ms / 1000).coerceAtLeast(0)
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    override fun onCues(cueGroup: CueGroup) {
        if (BuildConfig.DEBUG) {
            Log.i("SubtitleTrace", "onCues count=${cueGroup.cues.size} " +
                "texts=${cueGroup.cues.take(3).map { it.text?.length ?: 0 }}")
        }
        playerView.subtitleView?.apply {
            visibility = View.VISIBLE
            setCues(cueGroup.cues)
        }
    }

    override fun onTracksChanged(tracks: Tracks) {
        val player = playerManager.exoPlayer
        if (player != null) {
            val textGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT && it.length > 0 }
            if (BuildConfig.DEBUG) {
                Log.i("SubtitleTrace", "tracks changed: groups=${textGroups.size}, " +
                    "textDisabled=${player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)}")
                textGroups.forEach { group ->
                    for (index in 0 until group.length) {
                        val format = group.getTrackFormat(index)
                        Log.i("SubtitleTrace", "track id=${format.id} mime=${format.sampleMimeType} " +
                            "language=${format.language} label=${format.label} supported=${group.isTrackSupported(index)} " +
                            "selected=${group.isTrackSelected(index)}")
                    }
                }
            }
            if (textGroups.isNotEmpty() && !subtitleSelectionInitialized) {
                // Media3 1.5 doesn't expose selectTextByDefault. Prefer a
                // supported English track, then the first supported text track.
                val candidates = textGroups.flatMap { group ->
                    (0 until group.length).filter(group::isTrackSupported).map { index -> group to index }
                }
                val selected = candidates.firstOrNull { (group, index) ->
                    val format = group.getTrackFormat(index)
                    val lang = format.language?.lowercase().orEmpty()
                    val label = format.label?.lowercase().orEmpty()
                    lang == "en" || lang.startsWith("en-") || lang == "eng" ||
                        label.contains("english")
                } ?: candidates.firstOrNull()

                if (selected != null) {
                    val (group, index) = selected
                    val override = androidx.media3.common.TrackSelectionOverride(group.mediaTrackGroup, index)
                    player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        .setOverrideForType(override)
                        .build()
                    subtitleSelectionInitialized = true
                    if (BuildConfig.DEBUG) {
                        Log.i("SubtitleTrace", "applied text override id=${group.getTrackFormat(index).id} " +
                            "mime=${group.getTrackFormat(index).sampleMimeType} " +
                            "language=${group.getTrackFormat(index).language} index=$index")
                    }
                }
            }
        }

        val selectedVideo = tracks.groups
            .filter { it.type == C.TRACK_TYPE_VIDEO && it.isSelected }
            .flatMap { group -> (0 until group.length).filter { group.isTrackSelected(it) }.map { group.getTrackFormat(it) } }
            .firstOrNull()
        if (selectedVideo != null && selectedVideo.height > 0) {
            binding.crimsonPlayerQuality.text = "${selectedVideo.height}p"
        }
    }

    private fun prepareSubtitleFormats(
        subtitles: List<com.crimson.touch.media.parsers.Subtitle>,
        headers: Map<String, String>
    ): List<com.crimson.touch.media.parsers.Subtitle> {
        val knownFormats = setOf("vtt", "srt", "subrip", "ass", "ssa", "ttml", "dfxp")
        val unknownIndices = subtitles.indices.filter { index ->
            subtitles[index].format.lowercase().substringAfterLast('/').substringAfterLast('.').let { it !in knownFormats }
        }
        if (unknownIndices.isEmpty()) return subtitles

        // Subtitle tracks from a provider share one encoding. Probe its English
        // track (or first track) once, then use the detected encoding for opaque
        // URLs that have no extension or declared format.
        val probeIndex = unknownIndices.firstOrNull { subtitles[it].lang.contains("english", true) }
            ?: unknownIndices.first()
        val detectedFormat = probeSubtitle(probeIndex, subtitles[probeIndex], headers) ?: return subtitles
        return subtitles.mapIndexed { index, subtitle ->
            if (index in unknownIndices) subtitle.copy(format = detectedFormat) else subtitle
        }
    }

    private fun probeSubtitle(index: Int, subtitle: com.crimson.touch.media.parsers.Subtitle, headers: Map<String, String>): String? {
        val client = DohSettings.applyTo(OkHttpClient.Builder().followRedirects(true), this).build()
        val safeUrl = safeSubtitleUrl(subtitle.url)
        try {
            val requestBuilder = Request.Builder().url(subtitle.url).header("Range", "bytes=0-2047")
            headers.forEach { (name, value) ->
                if (!name.equals("Range", ignoreCase = true)) requestBuilder.header(name, value)
            }
            client.newCall(requestBuilder.get().build()).execute().use { response ->
                val sample = response.body?.source()?.let { source ->
                    source.request(4096)
                    source.buffer.clone().readUtf8(minOf(source.buffer.size, 4096L))
                }.orEmpty().trimStart('\uFEFF', ' ', '\t', '\r', '\n')
                val detected = when {
                    sample.startsWith("WEBVTT", ignoreCase = true) -> "vtt"
                    sample.startsWith("[Script Info]", ignoreCase = true) ||
                        (sample.contains("[Events]", ignoreCase = true) && sample.contains("Dialogue:", ignoreCase = true)) -> "ass"
                    Regex("(?m)^\\d{1,2}:\\d{2}:\\d{2}[,.]\\d{3}\\s*-->").containsMatchIn(sample) -> "SRT"
                    sample.startsWith("<?xml", ignoreCase = true) || sample.contains("<tt", ignoreCase = true) -> "ttml"
                    else -> "unknown"
                }
                if (BuildConfig.DEBUG) {
                    Log.i("SubtitleTrace", "probe index=$index url=$safeUrl status=${response.code} " +
                        "contentType=${response.header("Content-Type").orEmpty().substringBefore(';').take(80)} " +
                        "declaredFormat=${subtitle.format.ifBlank { "unknown" }} lang=${subtitle.lang} detected=$detected")
                }
                return detected.takeIf { response.isSuccessful && it != "unknown" }
            }
        } catch (error: Exception) {
            if (BuildConfig.DEBUG) Log.w("SubtitleTrace", "probe index=$index url=$safeUrl failed=${error.javaClass.simpleName}")
        } finally {
            client.dispatcher.executorService.shutdown()
            client.connectionPool.evictAll()
        }
        return null
    }

    private fun safeSubtitleUrl(value: String): String = runCatching {
        val uri = android.net.Uri.parse(value)
        val extension = uri.lastPathSegment?.substringAfterLast('.', "endpoint")
            ?.takeIf { it.matches(Regex("[A-Za-z0-9]{1,5}")) } ?: "endpoint"
        "${uri.scheme}://${uri.host}/….$extension"
    }.getOrDefault("<invalid-url>")

    override fun onPlaybackStateChanged(playbackState: Int) {
        if (playbackState == Player.STATE_READY || playbackState == Player.STATE_ENDED) {
            isEpisodeLoading = false
            if (::binding.isInitialized) {
                binding.exoLoadingOverlay.visibility = View.GONE
            }
        }
        if (playbackState == Player.STATE_ENDED) {
            if (!getSharedPreferences("crimson_touch_ui", MODE_PRIVATE).getBoolean("incognito_mode", false)) {
                clearResumePosition()
            }
            syncAniListProgress()
            val autoplay = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
                .getBoolean("player_autoplay_next", true)
            val currentMedia = media
            val currentEpisode = currentMedia?.selectedEpisode
            val episodes = currentMedia?.episodes.orEmpty()
            val currentIndex = episodes.indexOfFirst { it.number == currentEpisode?.number }
            val nextEpisode = episodes.getOrNull(currentIndex + 1)
            if (autoplay && currentIndex >= 0 && nextEpisode != null) {
                playEpisode(nextEpisode)
                return
            }
        }
        updateProgress()
    }

    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
        isEpisodeLoading = false
        if (::binding.isInitialized) {
            binding.exoLoadingOverlay.visibility = View.GONE
        }
        val player = playerManager.exoPlayer
        val url = activeVideoUrl ?: videoUrl ?: media?.selectedEpisode?.streamUrl.orEmpty()
        val selectedVideo = media?.selectedEpisode?.videos.orEmpty().firstOrNull { it.videoUrl == url }
        if (error.errorCodeName == "ERROR_CODE_VIDEO_FRAME_PROCESSOR_INIT_FAILED" && videoEffectsFallbackUrl != url) {
            videoEffectsFallbackUrl = url
            getSharedPreferences("crimson_touch_ui", MODE_PRIVATE).edit()
                .putBoolean("player_4k_shader_enabled", false)
                .apply()
            Log.w("CrimsonPlayer", "Disabling GPU video effects and retrying after ${error.errorCodeName}")
            playVideo(
                url,
                activeRequestHeaders,
                player?.currentPosition?.coerceAtLeast(0L) ?: 0L,
                includeExternalAudio = externalAudioFallbackUrl != url,
                enableVideoEffects = false
            )
            return
        }
        if (selectedVideo?.audioTracks.orEmpty().isNotEmpty() && externalAudioFallbackUrl != url) {
            externalAudioFallbackUrl = url
            Log.w("CrimsonPlayer", "Retrying stream without extension audio tracks after ${error.errorCodeName}")
            playVideo(
                url,
                activeRequestHeaders,
                player?.currentPosition?.coerceAtLeast(0L) ?: 0L,
                includeExternalAudio = false,
                enableVideoEffects = videoEffectsFallbackUrl != url &&
                    getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
                        .getBoolean("player_4k_shader_enabled", false)
            )
            return
        }

        val httpError = generateSequence<Throwable>(error) { it.cause }
            .filterIsInstance<androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException>()
            .firstOrNull()
        Log.e("CrimsonPlayer", "Playback failed: ${error.errorCodeName}; HTTP ${httpError?.responseCode ?: "n/a"}", error)
        Toast.makeText(
            this,
            "Could not start this stream (${error.errorCodeName}). Try another server or episode.",
            Toast.LENGTH_LONG
        ).show()
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        updatePlayPauseButton()
        updateVisualizerPlaybackState()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && ::playerView.isInitialized) {
            setPictureInPictureParams(buildPictureInPictureParams())
        }
    }

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        updatePlayPauseButton()
    }

    private fun updatePlayPauseButton(player: androidx.media3.common.Player? = playerManager.exoPlayer) {
        val shouldShowPause = player?.playWhenReady == true
        binding.crimsonPlayerPlayPause.setImageResource(
            if (shouldShowPause) R.drawable.ic_pause else R.drawable.ic_play_arrow
        )
        binding.crimsonPlayerPlayPause.contentDescription = if (shouldShowPause) "Pause" else "Play"
    }

    override fun onPause() {
        endHoldSpeedBoost()
        heldSpeed = false
        handler.removeCallbacks(updateProgressRunnable)
        handler.removeCallbacks(autoHideRunnable)
        saveResumePosition()
        syncAniListProgress()
        if (isFinishing) releasePlayback()
        super.onPause()
    }

    override fun onStop() {
        saveResumePosition()
        // Leaving the player should silence playback immediately. Keep playback
        // alive only while this activity is visibly in picture-in-picture.
        if (isFinishing || !isInPictureInPictureMode) {
            if (::playerManager.isInitialized) {
                if (isFinishing) {
                    releasePlayback()
                } else {
                    val player = playerManager.exoPlayer
                    resumePlaybackAfterStop = player?.playWhenReady == true
                    playerManager.pause()
                }
            }
        }
        super.onStop()
    }

    override fun onStart() {
        super.onStart()
        if (resumePlaybackAfterStop && !isFinishing && !playerClosing) {
            playerManager.exoPlayer?.play()
        }
        resumePlaybackAfterStop = false
    }

    override fun onResume() {
        super.onResume()
        handler.post(updateProgressRunnable)
        resetAutoHide()
    }

    override fun onDestroy() {
        endHoldSpeedBoost()
        if (::appearancePreferences.isInitialized) {
            appearancePreferences.unregisterOnSharedPreferenceChangeListener(appearancePreferenceListener)
        }
        visualizerAnimators.forEach { it.cancel() }
        visualizerAnimators.clear()
        saveResumePosition()
        handler.removeCallbacksAndMessages(null)
        releasePlayback()
        if (isFinishing) clearSession()
        if (!isChangingConfigurations) CrimsonMediaBridge.onPlayerActivityDestroyed()
        super.onDestroy()
    }

    /** Stop decoding as soon as the player is leaving, before its exit animation completes. */
    private fun releasePlayback() {
        if (playerClosing) return
        playerClosing = true
        resumePlaybackAfterStop = false
        sourcePreparationJob?.cancel()
        sourcePreparationJob = null
        if (::playerManager.isInitialized) {
            playerManager.pause()
            if (::playerView.isInitialized) playerView.player = null
            playerManager.release()
        }
    }

    private fun closePlayerAndFinish() {
        releasePlayback()
        finish()
    }

    private fun saveResumePosition(force: Boolean = true) {
        if (getSharedPreferences("crimson_touch_ui", MODE_PRIVATE).getBoolean("incognito_mode", false)) return
        if (!::playerManager.isInitialized) return
        val currentMedia = media ?: return
        val player = playerManager.exoPlayer ?: return
        if (player.playbackState == Player.STATE_ENDED) return
        val now = android.os.SystemClock.elapsedRealtime()
        if (!force && now - lastResumeCheckpointAtMs < RESUME_CHECKPOINT_INTERVAL_MS) return
        val position = player.currentPosition.coerceAtLeast(0L)
        if (position <= 0L) return
        val duration = player.duration.takeIf { it > 0L } ?: 0L
        val safePosition = if (duration > 0L) position.coerceAtMost(duration) else position
        val selectedEpisode = currentMedia.selectedEpisode ?: return
        val titleKey = MediaProgressStore.titleKey(currentMedia.localLibraryId, currentMedia.id)
        val episodeIdentity = selectedEpisode.extensionEpisodeId?.takeIf(String::isNotBlank)
            ?: selectedEpisode.number
        MediaProgressStore.saveVideoPosition(
            context = this,
            key = resumeKey(currentMedia),
            durationKey = MediaProgressStore.episodeDurationKey(titleKey, episodeIdentity),
            positionMs = safePosition,
            durationMs = duration
        )
        getSharedPreferences("crimson_touch_ui", MODE_PRIVATE).edit()
            .putString(lastEpisodeKey(currentMedia), selectedEpisode.number)
            .apply()
        lastResumeCheckpointAtMs = now
    }

    private fun clearResumePosition() {
        val currentMedia = media ?: return
        val selectedEpisode = currentMedia.selectedEpisode ?: return
        val titleKey = MediaProgressStore.titleKey(currentMedia.localLibraryId, currentMedia.id)
        val episodeIdentity = selectedEpisode.extensionEpisodeId?.takeIf(String::isNotBlank)
            ?: selectedEpisode.number
        MediaProgressStore.clearVideoPosition(
            context = this,
            key = resumeKey(currentMedia),
            durationKey = MediaProgressStore.episodeDurationKey(titleKey, episodeIdentity),
            legacyPreferences = getPreferences(MODE_PRIVATE),
            legacyKey = legacyResumeKey(currentMedia)
        )
        lastResumeCheckpointAtMs = 0L
    }

    private fun syncAniListProgress() {
        val mediaSnapshot = media ?: return
        if (progressSynced) return
        val episodeNumber = mediaSnapshot.selectedEpisode?.number?.toFloatOrNull()?.toInt() ?: return
        val player = playerManager.exoPlayer ?: return
        val threshold = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
            .getInt("player_mark_watched_threshold", 90).coerceIn(50, 100)
        if (player.duration <= 0L || player.currentPosition * 100 < player.duration * threshold) return
        progressSynced = true
        lifecycleScope.launch {
            AndroidProgressReporter.report(this@CrimsonPlayerActivity, mediaSnapshot, episodeNumber)
        }
    }

    private fun loadAutoSkipIntervals(force: Boolean = false) {
        skipTimesJob?.cancel()
        autoSkipIntervals = emptyList()
        skippedIntervals.clear()
        skipTimesLoaded = false
        val preferences = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
        if (!force && !preferences.getBoolean("player_auto_skip_opening", false) && !preferences.getBoolean("player_auto_skip_ending", false)) {
            skipTimesLoaded = true
            return
        }
        val malId = media?.malId?.takeIf { it > 0L } ?: run {
            skipTimesLoaded = true
            return
        }
        val episode = media?.selectedEpisode?.number?.toFloatOrNull()?.toInt()?.takeIf { it > 0 } ?: run {
            skipTimesLoaded = true
            return
        }
        skipTimesJob = lifecycleScope.launch {
            when (val result = AniSkipApi().getSkipTimes(malId, episode)) {
                is ProviderResult.Success -> autoSkipIntervals = result.value
                is ProviderResult.Failure -> Unit
            }
            skipTimesLoaded = true
        }
    }

    private fun skipForward(seconds: Int) {
        if (isEpisodeLoading) return
        val player = playerManager.exoPlayer ?: return
        if (player.playbackState == Player.STATE_ENDED || player.playbackState == Player.STATE_IDLE) return
        val duration = player.duration
        if (duration <= 0L) return

        val safeMaxPosition = (duration - 1_000L).coerceAtLeast(0L)
        val targetPosition = (player.currentPosition + seconds * 1_000L).coerceAtMost(safeMaxPosition)
        player.seekTo(targetPosition)
        updateProgress()
    }

    private fun showSkipOptionsMenu(anchor: View) {
        val preferences = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
        val seconds = preferences.getInt("player_skip_seconds", 85).coerceIn(30, 120)
        val menu = PopupMenu(this, anchor)
        menu.menu.add(Menu.NONE, 1, 0, "Skip opening · +${seconds}s")
        menu.menu.add(Menu.NONE, 2, 1, "Skip to ending marker")
        menu.menu.add(Menu.NONE, 3, 2, "Auto-skip openings").apply {
            isCheckable = true
            isChecked = preferences.getBoolean("player_auto_skip_opening", false)
        }
        menu.menu.add(Menu.NONE, 4, 3, "Auto-skip endings").apply {
            isCheckable = true
            isChecked = preferences.getBoolean("player_auto_skip_ending", false)
        }
        loadAutoSkipIntervals(force = true)
        menu.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> {
                    skipForward(seconds)
                    true
                }
                2 -> {
                    skipToEndingMarker()
                    true
                }
                3 -> {
                    preferences.edit().putBoolean("player_auto_skip_opening", !preferences.getBoolean("player_auto_skip_opening", false)).apply()
                    loadAutoSkipIntervals()
                    true
                }
                4 -> {
                    preferences.edit().putBoolean("player_auto_skip_ending", !preferences.getBoolean("player_auto_skip_ending", false)).apply()
                    loadAutoSkipIntervals()
                    true
                }
                else -> false
            }
        }
        menu.show()
    }

    private fun skipToEndingMarker() {
        if (isEpisodeLoading) return
        val player = playerManager.exoPlayer ?: return
        if (player.playbackState == Player.STATE_ENDED || player.playbackState == Player.STATE_IDLE) return
        val duration = player.duration
        if (duration <= 0L) return

        val currentSeconds = player.currentPosition / 1_000f
        val ending = autoSkipIntervals
            .filter { it.type.equals("ed", ignoreCase = true) }
            .firstOrNull { currentSeconds >= it.start && currentSeconds < it.end }
            ?: autoSkipIntervals
                .filter { it.type.equals("ed", ignoreCase = true) && it.start >= currentSeconds }
                .minByOrNull(AniSkipInterval::start)
        if (ending != null) {
            val safeMaxPosition = (duration - 1_000L).coerceAtLeast(0L)
            val targetMs = (ending.end * 1_000f).toLong().coerceAtMost(safeMaxPosition)
            player.seekTo(targetMs)
            updateProgress()
        } else {
            val message = if (!skipTimesLoaded) "Loading AniSkip markers…" else "No ending marker found for this episode"
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun maybeAutoSkipMarkedSegment() {
        if (isEpisodeLoading) return
        val player = playerManager.exoPlayer ?: return
        if (player.playbackState == Player.STATE_ENDED || player.playbackState == Player.STATE_IDLE) return
        val duration = player.duration
        if (duration <= 0L) return

        val preferences = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
        val position = player.currentPosition / 1000f
        autoSkipIntervals.forEach { interval ->
            val type = interval.type.lowercase()
            val enabled = when (type) {
                "op" -> preferences.getBoolean("player_auto_skip_opening", false)
                "ed" -> preferences.getBoolean("player_auto_skip_ending", false)
                else -> false
            }
            val key = "${media?.selectedEpisode?.number}:$type:${interval.start}"
            if (enabled && key !in skippedIntervals && position >= interval.start && position < interval.end) {
                skippedIntervals += key
                val safeMaxPosition = (duration - 1_000L).coerceAtLeast(0L)
                val targetMs = (interval.end * 1000f).toLong().coerceAtMost(safeMaxPosition)
                player.seekTo(targetMs)
                return
            }
        }
    }

    private fun handlePlayerTouch(view: View, event: MotionEvent): Boolean {
        val preferences = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                endHoldSpeedBoost()
                touchDownX = event.x
                touchDownY = event.y
                lastTouchY = event.y
                touchMoved = false
                heldSpeed = false
                if (preferences.getBoolean("player_hold_to_speed_up", true)) {
                    handler.postDelayed(holdSpeedRunnable, HOLD_SPEED_DELAY_MS)
                }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val deltaX = event.x - touchDownX
                val deltaY = event.y - touchDownY
                if (kotlin.math.abs(deltaX) > 24f || kotlin.math.abs(deltaY) > 24f) {
                    touchMoved = true
                    handler.removeCallbacks(holdSpeedRunnable)
                    if (preferences.getBoolean("player_volume_brightness_gesture", true) && kotlin.math.abs(deltaY) > kotlin.math.abs(deltaX)) {
                        val incrementalY = event.y - lastTouchY
                        lastTouchY = event.y
                        if (touchDownX < view.width / 2f) {
                            val current = window.attributes.screenBrightness.takeIf { it >= 0f } ?: 0.5f
                            val adjusted = (current - incrementalY / view.height.coerceAtLeast(1) * 1.6f).coerceIn(0.05f, 1f)
                            window.attributes = window.attributes.apply { screenBrightness = adjusted }
                        } else {
                            val audio = getSystemService(AUDIO_SERVICE) as AudioManager
                            val maxVolume = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                            val change = (-incrementalY / view.height.coerceAtLeast(1) * maxVolume * 2f).toInt()
                            val volume = (audio.getStreamVolume(AudioManager.STREAM_MUSIC) + change).coerceIn(0, maxVolume)
                            audio.setStreamVolume(AudioManager.STREAM_MUSIC, volume, 0)
                        }
                    }
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                endHoldSpeedBoost()
                if (event.actionMasked == MotionEvent.ACTION_UP && !touchMoved && !heldSpeed) {
                    val side = when {
                        event.x < view.width / 3f -> -1
                        event.x > view.width * 2f / 3f -> 1
                        else -> 0
                    }
                    val now = android.os.SystemClock.elapsedRealtime()
                    if (preferences.getBoolean("player_double_tap_seek", true) && side != 0 && side == lastTapSide && now - lastTapAt < 320L) {
                        val player = playerManager.exoPlayer
                        val seekMs = preferences.getInt("player_seek_seconds", 10).coerceIn(5, 60) * 1_000L
                        if (player != null && !isEpisodeLoading && player.playbackState != Player.STATE_ENDED && player.playbackState != Player.STATE_IDLE) {
                            val duration = player.duration
                            val targetPosition = if (side < 0) {
                                (player.currentPosition - seekMs).coerceAtLeast(0L)
                            } else {
                                val forwardPosition = player.currentPosition + seekMs
                                if (duration > 0L) {
                                    val safeMaxPosition = (duration - 1_000L).coerceAtLeast(0L)
                                    forwardPosition.coerceAtMost(safeMaxPosition)
                                } else forwardPosition
                            }
                            player.seekTo(targetPosition)
                            updateProgress()
                        }
                        lastTapAt = 0L
                        lastTapSide = 0
                    } else {
                        lastTapAt = now
                        lastTapSide = side
                        setControlsVisibility(!controlsVisible)
                    }
                    resetAutoHide()
                }
                return true
            }
        }
        return true
    }

    private fun resumeKey(value: Media?): String {
        val currentMedia = value ?: return "resume_video_anilist:0_unknown"
        val selectedEpisode = currentMedia.selectedEpisode
        val titleKey = MediaProgressStore.titleKey(currentMedia.localLibraryId, currentMedia.id)
        val episodeIdentity = selectedEpisode?.extensionEpisodeId?.takeIf(String::isNotBlank)
            ?: selectedEpisode?.number
            ?: "unknown"
        return MediaProgressStore.episodePositionKey(titleKey, episodeIdentity)
    }

    private fun legacyResumeKey(value: Media?): String =
        "player_resume_${value?.id ?: 0L}_${value?.selectedEpisode?.number ?: "unknown"}"

    private fun lastEpisodeKey(value: Media?): String =
        "player_last_episode_${value?.localLibraryId ?: value?.id ?: 0L}"

    private fun clearSession() {
        episodeLoadingJob?.cancel()
        episodeLoadingJob = null
        initialized = false
        media = null
        videoUrl = null
        headers = emptyMap()
        streamError = null
        offlineOnly = false
        offlineCacheKey = null
        offlineCacheDirectory = null
        CrimsonMediaBridge.setEpisodeSourceResolver(null)
    }

    private fun selectPreferredSource(
        sources: List<ResolvedMediaSource>,
        targetAudioMode: String
    ): ResolvedMediaSource {
        if (sources.isEmpty()) error("No sources available")
        if (sources.size == 1) return sources.first()

        val labeledSources = sources.filter { !it.audioMode.isNullOrBlank() }
        val matchingLabeledSources = labeledSources.filter {
            it.audioMode.equals(targetAudioMode, ignoreCase = true)
        }
        val externalAudioSources = when (targetAudioMode.uppercase()) {
            "DUB" -> sources.filter { source ->
                source.audioTracks.any { isEnglishAudioLanguage(it.language) } ||
                    detectAudioMode(source.quality.orEmpty()) == "DUB"
            }
            "SUB" -> sources.filter { source ->
                source.audioMode.equals("SUB", ignoreCase = true) ||
                    detectAudioMode(source.quality.orEmpty()) == "SUB" ||
                    source.audioMode.isNullOrBlank()
            }
            else -> emptyList()
        }
        val preferredSources = when {
            matchingLabeledSources.isNotEmpty() -> matchingLabeledSources
            externalAudioSources.isNotEmpty() -> externalAudioSources
            else -> emptyList()
        }
        return preferredSources.firstOrNull() ?: sources.first()
    }

    private fun detectAudioMode(title: String): String? {
        val value = title.lowercase()
        return when {
            Regex("\\b(dub|dubbed|english\\s*dub)\\b").containsMatchIn(value) -> "DUB"
            Regex("\\b(sub|subbed|subtitle)\\b").containsMatchIn(value) -> "SUB"
            else -> null
        }
    }

    private fun isEnglishAudioLanguage(language: String): Boolean {
        val value = language.trim().lowercase()
        return value == "en" || value == "eng" || value == "english" || value.startsWith("en-")
    }
}
