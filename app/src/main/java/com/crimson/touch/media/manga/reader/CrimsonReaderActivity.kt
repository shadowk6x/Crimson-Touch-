package com.crimson.touch.media.manga.reader

import android.app.AlertDialog
import android.app.Dialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.KeyEvent
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.SeekBar
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.crimson.touch.AndroidProgressReporter
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.crimson.touch.R
import com.crimson.touch.core.model.Chapter
import com.crimson.touch.databinding.ActivityMangaReaderBinding
import com.crimson.touch.media.hideSystemBarsExtendView
import com.crimson.touch.media.Media
import com.crimson.touch.media.MediaProgressStore
import com.crimson.touch.media.parsers.MangaImage
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView
import eu.kanade.tachiyomi.source.model.Page
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class CrimsonReaderActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMangaReaderBinding
    private lateinit var recyclerView: RecyclerView
    private lateinit var thumbnailAdapter: ReaderThumbnailAdapter
    private val handler = Handler(Looper.getMainLooper())

    private var changingSlider = false
    private var progressKey = ""
    private var legacyProgressKey = ""
    private var restoringPosition = false
    private var imagesToLoad: List<MangaImage> = emptyList()
    private var currentChapterNumber = ""
    private var currentChapterId = ""
    private var chapterTransitioning = false
    private var progressSynced = false
    private var controlsVisible = true
    private var readerBackgroundMode = "AMOLED"
    private var fitPagesToWidth = true
    private var horizontalPages = false
    private var reversePageOrder = false
    private var autoScrollSpeed = 0f
    private var autoScrollRunnable: Runnable? = null
    private var pagerSnapHelper: PagerSnapHelper? = null
    private var pullThresholdReached = false
    private val chapterPullThresholdPx by lazy { 108f * resources.displayMetrics.density }
    private val chapterPullHideRunnable = Runnable { hideChapterPullPopup() }

    private val autoHideRunnable = Runnable {
        setControlsVisible(false)
    }

    companion object {
        var initialized = false
        var media: Media? = null
        var pageList: List<MangaImage> = emptyList()
        var chapterList: List<Chapter> = emptyList()
        var chapterLoader: (suspend (Chapter) -> List<Page>?)? = null
        var pageHeaders: Map<String, String> = emptyMap()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!initialized && media == null && pageList.isEmpty()) {
            finish()
            return
        }

        val settings = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
        applyReaderImmersive(settings.getBoolean("reader_immersive_mode", true))
        readerBackgroundMode = settings.getString("reader_background", "AMOLED") ?: "AMOLED"
        fitPagesToWidth = settings.getBoolean("reader_fit_to_width", true) && !settings.getBoolean("reader_crop_borders", false)
        if (settings.getBoolean("reader_keep_screen_on", true)) {
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        binding = ActivityMangaReaderBinding.inflate(layoutInflater)
        setContentView(binding.root)

        recyclerView = binding.mangaReaderRecycler
        applyReaderBackground(readerBackgroundMode)

        binding.mangaReaderBack.setOnClickListener { finish() }
        binding.mangaReaderSettings.setOnClickListener {
            resetAutoHide()
            showReaderSettingsDialog()
        }

        val mediaSnapshot = media
        val selectedCh = mediaSnapshot?.selectedChapter
        binding.mangaReaderTitle.text = mediaSnapshot?.title ?: "Sousou no Frieren"
        binding.mangaReaderSource.text = chapterHeader(selectedCh?.number ?: "126", selectedCh?.title ?: "The Journey Continues")

        imagesToLoad = pageList.ifEmpty { selectedCh?.images ?: emptyList() }
        currentChapterNumber = selectedCh?.number.orEmpty()
        currentChapterId = chapterList.firstOrNull { chapter ->
            sameChapterNumber(chapter.number, currentChapterNumber)
        }?.id.orEmpty()
        saveLastChapter(currentChapterNumber)
        binding.mangaReaderPageNumber.text = "${pageNumberAt(0)} / ${imagesToLoad.size.coerceAtLeast(1)}"
        updateProgressKeys(currentChapterId, currentChapterNumber.ifBlank { "unknown" })
        restoringPosition = true
        binding.mangaReaderPageSlider.max = (imagesToLoad.size - 1).coerceAtLeast(0)
        binding.mangaReaderPageNumber.visibility = if (settings.getBoolean("reader_hide_page_numbers", false)) View.GONE else View.VISIBLE
        binding.mangaReaderPageSlider.visibility = if (settings.getBoolean("reader_horizontal_page_bar", true)) View.VISIBLE else View.GONE

        binding.mangaReaderChapters.setOnClickListener { resetAutoHide(); showChapterPicker() }

        // Bottom Bar Controls
        binding.mangaReaderPageNumber.setOnClickListener {
            resetAutoHide()
            showPageJumpDialog()
        }


        binding.mangaReaderPreviousChapter.setOnClickListener {
            resetAutoHide()
            navigateChapter(-1)
        }

        binding.mangaReaderNextChapter.setOnClickListener {
            resetAutoHide()
            navigateChapter(1)
        }

        val direction = settings.getString("reader_direction", "Top to bottom") ?: "Top to bottom"
        horizontalPages = direction == "Left to right" || direction == "Right to left"
        reversePageOrder = direction == "Right to left" || direction == "Bottom to top"
        configureChapterOverscrollGesture()
        val orientation = if (horizontalPages) RecyclerView.HORIZONTAL else RecyclerView.VERTICAL
        val showScrollBar = !settings.getBoolean("reader_hide_scrollbar", false)
        recyclerView.isVerticalScrollBarEnabled = showScrollBar && !horizontalPages
        recyclerView.isHorizontalScrollBarEnabled = showScrollBar && horizontalPages
        val dualPageMode = settings.getString("reader_dual_page", "No") ?: "No"
        val dualPage = dualPageMode == "Always" ||
            (dualPageMode == "Landscape only" && resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE)
        val layoutManager: LinearLayoutManager = if (dualPage) {
            GridLayoutManager(this, 2, orientation, reversePageOrder)
        } else {
            LinearLayoutManager(this, orientation, reversePageOrder)
        }
        recyclerView.layoutManager = layoutManager
        val isPaged = settings.getString("reader_page_layout", "Continuous") == "Paged" && !dualPage
        if (isPaged) {
            if (pagerSnapHelper == null) pagerSnapHelper = PagerSnapHelper()
            recyclerView.onFlingListener = null
            pagerSnapHelper?.attachToRecyclerView(recyclerView)
        } else {
            recyclerView.onFlingListener = null
            pagerSnapHelper?.attachToRecyclerView(null)
            pagerSnapHelper = null
        }
        recyclerView.setItemViewCacheSize(6)
        recyclerView.adapter = createPageAdapter(imagesToLoad)
        if (settings.getString("reader_mark_read_behavior", "On finish") == "On open") {
            syncAniListProgress()
        }

        binding.mangaReaderThumbnails.layoutManager = LinearLayoutManager(this, RecyclerView.HORIZONTAL, false)
        thumbnailAdapter = ReaderThumbnailAdapter(imagesToLoad) { page ->
            resetAutoHide()
            (recyclerView.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(page, 0)
            binding.mangaReaderPageSlider.progress = page
            thumbnailAdapter.select(page)
        }
        binding.mangaReaderThumbnails.adapter = thumbnailAdapter

        setControlsVisible(true)

        recyclerView.post {
            val initialPage = 0
            val savedPage = if (isIncognito()) initialPage else MediaProgressStore.readInt(
                context = this,
                key = progressKey,
                defaultValue = initialPage,
                legacyPreferences = getPreferences(MODE_PRIVATE),
                legacyKey = legacyProgressKey
            ).coerceIn(0, imagesToLoad.lastIndex.coerceAtLeast(0))
            (recyclerView.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(savedPage, 0)
            binding.mangaReaderPageSlider.progress = savedPage
            binding.mangaReaderPageNumber.text = "${pageNumberAt(savedPage)} / ${imagesToLoad.size}"
            recyclerView.post {
                restoringPosition = false
                saveCurrentReaderPage()
            }
        }

        binding.mangaReaderPageSlider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    resetAutoHide()
                    changingSlider = true
                    (recyclerView.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(progress, 0)
                    changingSlider = false
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) { resetAutoHide() }
            override fun onStopTrackingTouch(seekBar: SeekBar?) { resetAutoHide() }
        })

        // Real-time vertical scroll tracking
        recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(rv, dx, dy)
                val activeLayoutManager = rv.layoutManager as? LinearLayoutManager ?: return
                val pos = activeLayoutManager.findFirstVisibleItemPosition()
                if (pos >= 0 && imagesToLoad.isNotEmpty()) {
                    val prefs = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
                    binding.mangaReaderPageNumber.visibility = if (prefs.getBoolean("reader_hide_page_numbers", false)) View.GONE else View.VISIBLE
                    binding.mangaReaderPageNumber.text = "${pageNumberAt(pos)} / ${imagesToLoad.size}"
                    if (!isIncognito() && !restoringPosition) {
                        MediaProgressStore.saveReaderPage(this@CrimsonReaderActivity, progressKey, pos)
                    }
                    if (!changingSlider && binding.mangaReaderPageSlider.progress != pos) {
                        binding.mangaReaderPageSlider.progress = pos
                    }
                    thumbnailAdapter.select(pos)
                    binding.mangaReaderThumbnails.smoothScrollToPosition(pos)
                }
            }
        })

    }

    private fun configureChapterOverscrollGesture() {
        binding.mangaReaderOverscrollHost.apply {
            verticalPages = !horizontalPages
            pullEnabled = {
                getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
                    .getBoolean("reader_overscroll_chapter", true) &&
                    !chapterTransitioning && autoScrollSpeed <= 0f
            }
            canStartPull = { x, y -> !isZoomedUnderPointer(recyclerView, x, y) }
            onPullStart = {
                handler.removeCallbacks(chapterPullHideRunnable)
                pullThresholdReached = false
                hideChapterPullPopup(animated = false)
            }
            onPullChanged = { edge, distance -> updateChapterPullPopup(edge, distance) }
            onPullReleased = { edge, distance -> finishChapterPull(edge, distance) }
            onPullCancelled = {
                pullThresholdReached = false
                hideChapterPullPopup()
            }
        }
    }

    private fun isZoomedUnderPointer(rv: RecyclerView, x: Float, y: Float): Boolean {
        val child = rv.findChildViewUnder(x - rv.left, y - rv.top) ?: return false
        val image = child.findViewById<SubsamplingScaleImageView>(R.id.mangaPageImage) ?: return false
        return image.isReady && image.scale > image.minScale * 1.02f
    }

    private fun chapterOffsetForPullEdge(edge: Int): Int =
        if ((edge > 0) != reversePageOrder) 1 else -1

    private fun adjacentChapter(offset: Int): Chapter? {
        val current = chapterList.indexOfFirst { it.id == currentChapterId }
            .takeIf { it >= 0 }
            ?: chapterList.indexOfFirst { sameChapterNumber(it.number, currentChapterNumber) }
        if (current < 0) return null
        return chapterList.getOrNull(current + offset)
    }

    private fun updateChapterPullPopup(edge: Int, distancePx: Float) {
        val card = binding.mangaReaderPullCard
        handler.removeCallbacks(chapterPullHideRunnable)
        val offset = chapterOffsetForPullEdge(edge)
        val target = adjacentChapter(offset)
        binding.mangaReaderPullDirection.text = if (offset > 0) "NEXT CHAPTER" else "PREVIOUS CHAPTER"
        binding.mangaReaderPullIcon.setImageResource(
            if (offset > 0) R.drawable.ic_skip_next else R.drawable.ic_skip_previous
        )
        binding.mangaReaderPullChapter.text = target?.let(::chapterLabel)
            ?: if (offset > 0) "No next chapter" else "No previous chapter"

        val progress = (distancePx / chapterPullThresholdPx * 100f).toInt().coerceIn(0, 100)
        binding.mangaReaderPullProgress.isIndeterminate = false
        binding.mangaReaderPullProgress.progress = progress
        val thresholdReached = distancePx >= chapterPullThresholdPx
        binding.mangaReaderPullStatus.text = when {
            target == null -> "You’ve reached the end of the chapter list"
            thresholdReached -> "Release to open chapter"
            else -> "Pull farther to preview"
        }
        if (thresholdReached && !pullThresholdReached) {
            card.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            pullThresholdReached = true
        }

        val params = card.layoutParams as? FrameLayout.LayoutParams
            ?: FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        params.gravity = when {
            horizontalPages && edge < 0 -> Gravity.LEFT or Gravity.CENTER_VERTICAL
            horizontalPages -> Gravity.RIGHT or Gravity.CENTER_VERTICAL
            edge < 0 -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
            else -> Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        }
        params.topMargin = if (!horizontalPages && edge < 0) dp(64) else 0
        params.bottomMargin = if (!horizontalPages && edge > 0) dp(132) else 0
        params.leftMargin = if (horizontalPages && edge < 0) dp(12) else 0
        params.rightMargin = if (horizontalPages && edge > 0) dp(12) else 0
        card.layoutParams = params

        val translation = (distancePx * 0.12f).coerceAtMost(dp(20).toFloat())
        card.translationX = if (horizontalPages) -edge * translation else 0f
        card.translationY = if (horizontalPages) 0f else -edge * translation
        if (card.visibility != View.VISIBLE) {
            card.animate().cancel()
            card.alpha = 0f
            card.scaleX = 0.94f
            card.scaleY = 0.94f
            card.visibility = View.VISIBLE
            card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(180L).start()
        }
    }

    private fun chapterLabel(chapter: Chapter): String {
        val number = if (chapter.number % 1f == 0f) chapter.number.toInt().toString() else chapter.number.toString()
        return "Chapter $number${chapter.title?.takeIf(String::isNotBlank)?.let { " · $it" }.orEmpty()}"
    }

    private fun finishChapterPull(edge: Int, distance: Float) {
        pullThresholdReached = false
        if (distance < chapterPullThresholdPx || chapterTransitioning) {
            hideChapterPullPopup()
            return
        }

        val offset = chapterOffsetForPullEdge(edge)
        val target = adjacentChapter(offset)
        if (target == null) {
            binding.mangaReaderPullStatus.text = "You’ve reached the end of the chapter list"
            handler.postDelayed(chapterPullHideRunnable, 650L)
            return
        }

        binding.mangaReaderPullStatus.text = "Opening chapter…"
        binding.mangaReaderPullProgress.isIndeterminate = true
        navigateChapter(offset) { opened ->
            if (opened) {
                hideChapterPullPopup()
            } else {
                binding.mangaReaderPullProgress.isIndeterminate = false
                binding.mangaReaderPullProgress.progress = 0
                binding.mangaReaderPullStatus.text = "Couldn’t load chapter · Pull to retry"
                handler.postDelayed(chapterPullHideRunnable, 1800L)
            }
        }
    }

    private fun hideChapterPullPopup(animated: Boolean = true) {
        if (!::binding.isInitialized) return
        val card = binding.mangaReaderPullCard
        if (card.visibility != View.VISIBLE) return
        card.animate().cancel()
        if (animated) {
            card.animate().alpha(0f).scaleX(0.94f).scaleY(0.94f).setDuration(150L).withEndAction {
                card.visibility = View.GONE
                card.alpha = 1f
                card.scaleX = 1f
                card.scaleY = 1f
                card.translationX = 0f
                card.translationY = 0f
                binding.mangaReaderPullProgress.isIndeterminate = false
                binding.mangaReaderPullProgress.progress = 0
            }.start()
        } else {
            card.visibility = View.GONE
            card.alpha = 1f
            card.scaleX = 1f
            card.scaleY = 1f
            card.translationX = 0f
            card.translationY = 0f
            binding.mangaReaderPullProgress.isIndeterminate = false
            binding.mangaReaderPullProgress.progress = 0
        }
    }

    private fun toggleControls() {
        setControlsVisible(!controlsVisible)
    }

    private fun setControlsVisible(visible: Boolean) {
        controlsVisible = visible
        val visibility = if (visible) View.VISIBLE else View.GONE
        binding.mangaReaderTopLayout.visibility = visibility
        binding.mangaReaderBottomContainer.visibility = visibility
        if (visible) {
            val immersive = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE).getBoolean("reader_immersive_mode", true)
            applyReaderImmersive(immersive)
            resetAutoHide()
        } else {
            handler.removeCallbacks(autoHideRunnable)
        }
    }

    private fun resetAutoHide() {
        handler.removeCallbacks(autoHideRunnable)
        if (controlsVisible) {
            handler.postDelayed(autoHideRunnable, 4000L)
        }
    }

    private fun showPageJumpDialog() {
        if (imagesToLoad.isEmpty()) return
        val total = imagesToLoad.size
        val items = (1..total).map { "Page $it" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Jump to Page")
            .setItems(items) { _, which ->
                val lm = recyclerView.layoutManager as? LinearLayoutManager ?: return@setItems
                val adapterPosition = if (reversePageOrder) total - which - 1 else which
                lm.scrollToPositionWithOffset(adapterPosition, 0)
                binding.mangaReaderPageSlider.progress = adapterPosition
                thumbnailAdapter.select(adapterPosition)
            }
            .show()
    }

    private fun showAutoScrollPicker() {
        val options = arrayOf("Off", "1.0x Auto-Scroll", "1.5x Fast", "2.0x Super-Fast")
        AlertDialog.Builder(this)
            .setTitle("Auto-Read Speed")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> stopAutoScroll()
                    1 -> startAutoScroll(1.0f)
                    2 -> startAutoScroll(1.5f)
                    3 -> startAutoScroll(2.0f)
                }
            }
            .show()
    }

    private fun startAutoScroll(speed: Float) {
        stopAutoScroll()
        autoScrollSpeed = speed
        binding.mangaReaderAutoMode.text = "Auto ${speed}x v"
        Toast.makeText(this, "Auto-scroll ${speed}x started", Toast.LENGTH_SHORT).show()
        val delay = (3000 / speed).toLong()
        val runnable = object : Runnable {
            override fun run() {
                val lm = recyclerView.layoutManager as? LinearLayoutManager ?: return
                val current = lm.findFirstVisibleItemPosition().coerceAtLeast(0)
                if (current < imagesToLoad.lastIndex) {
                    lm.smoothScrollToPosition(recyclerView, RecyclerView.State(), current + 1)
                    handler.postDelayed(this, delay)
                } else {
                    stopAutoScroll()
                }
            }
        }
        autoScrollRunnable = runnable
        handler.postDelayed(runnable, delay)
    }

    private fun stopAutoScroll() {
        autoScrollSpeed = 0f
        autoScrollRunnable?.let { handler.removeCallbacks(it) }
        autoScrollRunnable = null
        binding.mangaReaderAutoMode.text = "Auto v"
    }

    private fun showReaderSettingsDialog() {
        val preferences = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
        val silver = Color.rgb(205, 210, 218)
        val muted = Color.rgb(155, 160, 168)
        val dialog = Dialog(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(12), dp(14), dp(12))
            background = silverRipple()
        }
        val close = TextView(this).apply {
            text = "‹"
            textSize = 36f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            contentDescription = "Close reader settings"
            background = silverRipple()
            setOnClickListener { dialog.dismiss() }
        }
        header.addView(close, LinearLayout.LayoutParams(dp(44), dp(48)))
        val heading = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(10), 0, 0, 0) }
        heading.addView(TextView(this).apply {
            text = "Reader settings"
            setTextColor(Color.WHITE)
            textSize = 21f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        heading.addView(TextView(this).apply {
            text = "Page flow · display · controls · data"
            setTextColor(muted)
            textSize = 12f
        })
        header.addView(heading, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val done = TextView(this).apply {
            text = "DONE"
            textSize = 12f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(silver)
            gravity = Gravity.CENTER
            background = silverRipple()
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setOnClickListener { dialog.dismiss() }
        }
        header.addView(done)
        root.addView(header)

        val scroll = ScrollView(this).apply { isFillViewport = true }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(6), dp(20), dp(28))
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        fun section(title: String, hint: String) {
            val block = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, dp(20), 0, dp(8))
            }
            block.addView(TextView(this).apply {
                text = title.uppercase()
                setTextColor(silver)
                textSize = 12f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                letterSpacing = 0.12f
            })
            block.addView(TextView(this).apply {
                text = hint
                setTextColor(muted)
                textSize = 12f
                setPadding(0, dp(4), 0, 0)
            })
            content.addView(block)
            val divider = View(this).apply { setBackgroundColor(Color.rgb(48, 51, 56)) }
            content.addView(divider, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)))
        }

        fun saveAndApply(key: String, value: String) {
            preferences.edit().putString(key, value).apply()
            applyReaderSettings()
        }
        fun saveAndApply(key: String, value: Boolean) {
            preferences.edit().putBoolean(key, value).apply()
            applyReaderSettings()
        }
        fun choice(title: String, key: String, options: List<Pair<String, String>>, default: String) {
            val block = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(12), 0, dp(6)) }
            block.addView(TextView(this).apply {
                text = title
                setTextColor(Color.WHITE)
                textSize = 15f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            })
            val rail = android.widget.HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
                clipToPadding = false
            }
            val chips = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(8), 0, dp(4)) }
            options.forEach { (label, value) ->
                val chip = TextView(this).apply {
                    text = label
                    textSize = 12f
                    gravity = Gravity.CENTER
                    setPadding(dp(13), dp(9), dp(13), dp(9))
                    setOnClickListener {
                        saveAndApply(key, value)
                        updateChoiceChips(chips, options, preferences.getString(key, default), silver)
                    }
                }
                chips.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)).apply {
                    marginEnd = dp(8)
                })
            }
            rail.addView(chips)
            block.addView(rail)
            content.addView(block)
            updateChoiceChips(chips, options, preferences.getString(key, default), silver)
        }
        fun toggle(title: String, key: String, default: Boolean = false, hint: String? = null, onChange: ((Boolean) -> Unit)? = null) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(4), dp(12), dp(4), dp(12))
                background = silverRipple()
            }
            val labels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 0, dp(12), 0) }
            labels.addView(TextView(this).apply {
                text = title
                setTextColor(Color.WHITE)
                textSize = 14f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            })
            if (hint != null) labels.addView(TextView(this).apply {
                text = hint
                setTextColor(muted)
                textSize = 11f
                setPadding(0, dp(3), 0, 0)
            })
            row.addView(labels, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            val control = Switch(this).apply {
                isChecked = preferences.getBoolean(key, default)
                isClickable = false
                isFocusable = false
                val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
                thumbTintList = ColorStateList(states, intArrayOf(silver, Color.rgb(140, 145, 152)))
                trackTintList = ColorStateList(states, intArrayOf(Color.rgb(94, 99, 107), Color.rgb(48, 50, 55)))
            }
            row.addView(control)
            row.setOnClickListener {
                val newChecked = !control.isChecked
                control.isChecked = newChecked
                if (key == "reader_crop_borders") {
                    preferences.edit().putBoolean("reader_fit_to_width", !newChecked).apply()
                }
                saveAndApply(key, newChecked)
                onChange?.invoke(newChecked)
            }
            content.addView(row)
        }
        fun slider(title: String, key: String, min: Int, max: Int, default: Int) {
            val block = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(12), 0, dp(8)) }
            val label = TextView(this).apply {
                setTextColor(Color.WHITE)
                textSize = 14f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
            val seek = SeekBar(this).apply {
                this.max = max - min
                progress = preferences.getInt(key, default).coerceIn(min, max) - min
                progressTintList = ColorStateList.valueOf(silver)
                thumbTintList = ColorStateList.valueOf(silver)
            }
            fun updateLabel(value: Int) { label.text = "$title · $value%" }
            updateLabel(seek.progress + min)
            seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val value = progress + min
                    updateLabel(value)
                }
                override fun onStartTrackingTouch(bar: SeekBar?) = Unit
                override fun onStopTrackingTouch(bar: SeekBar?) {
                    preferences.edit().putInt(key, seek.progress + min).apply()
                    applyReaderSettings()
                }
            })
            block.addView(label)
            block.addView(seek)
            content.addView(block)
        }

        section("Page flow", "Choose how pages move and pair together")
        choice("Page layout", "reader_page_layout", listOf("Continuous" to "Continuous", "Paged" to "Paged"), "Continuous")
        choice("Reading direction", "reader_direction", listOf(
            "Down" to "Top to bottom", "Right" to "Left to right", "Left" to "Right to left", "Up" to "Bottom to top"
        ), "Top to bottom")
        choice("Two-page view", "reader_dual_page", listOf(
            "Off" to "No", "Landscape" to "Landscape only", "Always" to "Always"
        ), "No")
        toggle("Wrap at the first or last page", "reader_wrap_images", hint = "Jump to the other end of this chapter")
        toggle("Overscroll to adjacent chapter", "reader_overscroll_chapter", default = true, hint = "Pull past the first or last page to preview a chapter")

        section("Page appearance", "Tune image fit, color, and on-screen markers")
        choice("Image rotation", "reader_image_rotation", listOf("0°" to "0°", "90°" to "90°", "180°" to "180°", "270°" to "270°"), "0°")
        toggle("Crop page edges", "reader_crop_borders", hint = "Fill the screen by trimming outer edges")
        toggle("True color", "reader_true_hd_colors", default = true, hint = "Keep full color depth; uses more memory")
        toggle("Space between pages", "reader_spaced_pages", hint = "Add a small gap between images")
        toggle("Hide scroll bar", "reader_hide_scrollbar")
        toggle("Hide page count", "reader_hide_page_numbers")
        toggle("Show page scrubber", "reader_horizontal_page_bar", default = true)

        section("Reading controls", "Set up the device and touch gestures")
        toggle("Keep screen awake", "reader_keep_screen_on", default = true)
        toggle("Turn pages with volume buttons", "reader_volume_page_turns")
        toggle("Open image on long press", "reader_open_image_on_long_press")

        dialog.setContentView(root)
        dialog.window?.let { window ->
            window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            window.setDimAmount(0.72f)
        }
        dialog.show()
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
    }

    private fun updateChoiceChips(
        row: LinearLayout,
        options: List<Pair<String, String>>,
        selected: String?,
        silver: Int
    ) {
        options.forEachIndexed { index, (_, value) ->
            val chip = row.getChildAt(index) as? TextView ?: return@forEachIndexed
            val active = selected == value
            chip.setTextColor(if (active) Color.BLACK else Color.WHITE)
            chip.background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(if (active) silver else Color.rgb(22, 22, 22))
                setStroke(dp(1), if (active) silver else Color.rgb(75, 78, 84))
            }
            chip.foreground = silverRippleMask()
        }
    }

    private fun silverRipple(): RippleDrawable = RippleDrawable(
        ColorStateList.valueOf(Color.argb(70, 205, 210, 218)),
        ColorDrawable(Color.TRANSPARENT),
        null
    )

    private fun silverRippleMask(): RippleDrawable = RippleDrawable(
        ColorStateList.valueOf(Color.argb(85, 205, 210, 218)),
        ColorDrawable(Color.TRANSPARENT),
        GradientDrawable().apply { cornerRadius = dp(18).toFloat(); setColor(Color.WHITE) }
    )

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun applyReaderSettings() {
        val preferences = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
        if (preferences.getBoolean("reader_keep_screen_on", true)) {
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        binding.mangaReaderPageNumber.visibility = if (preferences.getBoolean("reader_hide_page_numbers", false)) View.GONE else View.VISIBLE
        binding.mangaReaderPageSlider.visibility = if (preferences.getBoolean("reader_horizontal_page_bar", true)) View.VISIBLE else View.GONE
        fitPagesToWidth = preferences.getBoolean("reader_fit_to_width", true) && !preferences.getBoolean("reader_crop_borders", false)
        val direction = preferences.getString("reader_direction", "Top to bottom") ?: "Top to bottom"
        horizontalPages = direction == "Left to right" || direction == "Right to left"
        reversePageOrder = direction == "Right to left" || direction == "Bottom to top"
        binding.mangaReaderOverscrollHost.verticalPages = !horizontalPages
        val dualPageMode = preferences.getString("reader_dual_page", "No") ?: "No"
        val dualPage = dualPageMode == "Always" ||
            (dualPageMode == "Landscape only" && resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE)
        val orientation = if (horizontalPages) RecyclerView.HORIZONTAL else RecyclerView.VERTICAL
        recyclerView.isVerticalScrollBarEnabled = !preferences.getBoolean("reader_hide_scrollbar", false) && !horizontalPages
        recyclerView.isHorizontalScrollBarEnabled = !preferences.getBoolean("reader_hide_scrollbar", false) && horizontalPages
        val position = (recyclerView.layoutManager as? LinearLayoutManager)?.findFirstVisibleItemPosition()?.coerceAtLeast(0) ?: 0
        val manager: LinearLayoutManager = if (dualPage) {
            GridLayoutManager(this, 2, orientation, reversePageOrder)
        } else {
            LinearLayoutManager(this, orientation, reversePageOrder)
        }
        recyclerView.onFlingListener = null
        recyclerView.layoutManager = manager
        val isPaged = preferences.getString("reader_page_layout", "Continuous") == "Paged" && !dualPage
        if (isPaged) {
            if (pagerSnapHelper == null) pagerSnapHelper = PagerSnapHelper()
            recyclerView.onFlingListener = null
            pagerSnapHelper?.attachToRecyclerView(recyclerView)
        } else {
            recyclerView.onFlingListener = null
            pagerSnapHelper?.attachToRecyclerView(null)
            pagerSnapHelper = null
        }
        recyclerView.adapter = createPageAdapter(imagesToLoad)
        manager.scrollToPositionWithOffset(position.coerceAtMost(imagesToLoad.lastIndex.coerceAtLeast(0)), 0)
        binding.mangaReaderPageSlider.max = (imagesToLoad.size - 1).coerceAtLeast(0)
        binding.mangaReaderPageSlider.progress = position.coerceAtMost(imagesToLoad.lastIndex.coerceAtLeast(0))
    }

    private fun showChapterPicker() {
        if (chapterList.isEmpty()) {
            Toast.makeText(this, "Chapter list unavailable", Toast.LENGTH_SHORT).show()
            return
        }
        val current = chapterList.indexOfFirst { it.id == currentChapterId }
            .takeIf { it >= 0 } ?: chapterList.indexOfFirst { sameChapterNumber(it.number, currentChapterNumber) }
        val labels = chapterList.map { chapter ->
            val number = if (chapter.number % 1f == 0f) chapter.number.toInt().toString() else chapter.number.toString()
            "Chapter $number${chapter.title?.takeIf(String::isNotBlank)?.let { " · $it" }.orEmpty()}"
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Jump to chapter")
            .setSingleChoiceItems(labels, current) { dialog, selected ->
                dialog.dismiss()
                navigateChapter(selected - current)
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun showMoreOptionsDialog() {
        val options = arrayOf("Share Chapter", "Reload Chapter", "Download Chapter")
        AlertDialog.Builder(this)
            .setTitle("More Options")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> Toast.makeText(this, "Chapter ready to share", Toast.LENGTH_SHORT).show()
                    1 -> navigateChapter(0)
                    2 -> Toast.makeText(this, "Chapter download queued", Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }

    private fun goToPage(offset: Int) {
        val lm = recyclerView.layoutManager as? LinearLayoutManager ?: return
        val current = lm.findFirstVisibleItemPosition().coerceAtLeast(0)
        val target = current + offset
        if (target in imagesToLoad.indices) {
            lm.smoothScrollToPosition(recyclerView, RecyclerView.State(), target)
        } else {
            val prefs = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
            if (prefs.getBoolean("reader_wrap_images", false) && imagesToLoad.isNotEmpty()) {
                val wrapped = if (target < 0) imagesToLoad.lastIndex else 0
                lm.smoothScrollToPosition(recyclerView, RecyclerView.State(), wrapped)
            } else if (prefs.getBoolean("reader_overscroll_chapter", true)) {
                navigateChapter(offset)
            }
        }
    }

    private fun navigateChapter(offset: Int, onComplete: ((Boolean) -> Unit)? = null) {
        if (chapterTransitioning) {
            onComplete?.invoke(false)
            return
        }
        val current = chapterList.indexOfFirst { it.id == currentChapterId }
            .takeIf { it >= 0 }
            ?: chapterList.indexOfFirst { sameChapterNumber(it.number, currentChapterNumber) }
        if (current == -1) {
            onComplete?.invoke(false)
            return
        }
        val targetIndex = (current + offset).coerceIn(chapterList.indices)
        if (targetIndex == current && offset != 0) {
            onComplete?.invoke(false)
            return
        }
        val target = chapterList.getOrNull(targetIndex) ?: run {
            onComplete?.invoke(false)
            return
        }
        val loader = chapterLoader ?: run {
            onComplete?.invoke(false)
            return
        }
        saveCurrentReaderPage()
        chapterTransitioning = true
        lifecycleScope.launch {
            var opened = false
            try {
                val pages = loader(target) ?: return@launch
                val mapped = pages.sortedBy { it.index }.mapNotNull { page ->
                    val url = page.imageUrl?.takeIf(String::isNotBlank)
                        ?: page.url.takeIf(String::isNotBlank)
                        ?: return@mapNotNull null
                    MangaImage(url, pageHeaders, page.number)
                }
                if (mapped.isEmpty()) return@launch
                // Only crossing forward completes the chapter we
                // are leaving. Going back must never mark that chapter as read.
                if (isMovingForward(current, targetIndex)) {
                    syncAniListProgress(forceComplete = true)
                }
                progressSynced = false
                currentChapterNumber = if (target.number % 1f == 0f) target.number.toInt().toString() else target.number.toString()
                currentChapterId = target.id
                saveLastChapter(currentChapterNumber)
                media = media?.copy(
                    selectedChapter = com.crimson.touch.media.manga.MangaChapter(
                        number = currentChapterNumber,
                        title = target.title,
                        images = mapped
                    )
                )
                binding.mangaReaderSource.text = chapterHeader(currentChapterNumber, target.title.orEmpty())
                imagesToLoad = mapped
                pageList = mapped
                updateProgressKeys(currentChapterId, currentChapterNumber)
                binding.mangaReaderPageSlider.max = (mapped.size - 1).coerceAtLeast(0)
                val initialPage = 0
                val savedPage = if (isIncognito()) initialPage else MediaProgressStore.readInt(
                    context = this@CrimsonReaderActivity,
                    key = progressKey,
                    defaultValue = initialPage,
                    legacyPreferences = getPreferences(MODE_PRIVATE),
                    legacyKey = legacyProgressKey
                ).coerceIn(0, mapped.lastIndex.coerceAtLeast(0))
                restoringPosition = true
                binding.mangaReaderPageSlider.progress = savedPage
                binding.mangaReaderPageNumber.text = "${pageNumberAt(savedPage)} / ${mapped.size}"
                recyclerView.adapter = createPageAdapter(mapped)
                thumbnailAdapter = ReaderThumbnailAdapter(mapped) { page ->
                    (recyclerView.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(page, 0)
                    binding.mangaReaderPageSlider.progress = page
                    thumbnailAdapter.select(page)
                }
                binding.mangaReaderThumbnails.adapter = thumbnailAdapter
                (recyclerView.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(savedPage, 0)
                recyclerView.post {
                    restoringPosition = false
                    saveCurrentReaderPage()
                }
                if (getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
                        .getString("reader_mark_read_behavior", "On finish") == "On open") {
                    syncAniListProgress()
                }
                opened = true
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (onComplete == null) {
                    Toast.makeText(this@CrimsonReaderActivity, "Couldn’t load chapter", Toast.LENGTH_SHORT).show()
                }
            } finally {
                chapterTransitioning = false
                if (!isDestroyed) onComplete?.invoke(opened)
            }
        }
    }

    private fun sameChapterNumber(number: Float, text: String): Boolean {
        val value = text.toFloatOrNull() ?: return false
        return kotlin.math.abs(number - value) < 0.05f
    }

    private fun isMovingForward(fromIndex: Int, toIndex: Int): Boolean {
        val from = chapterList.getOrNull(fromIndex) ?: return toIndex > fromIndex
        val to = chapterList.getOrNull(toIndex) ?: return toIndex > fromIndex
        return if (kotlin.math.abs(from.number - to.number) > 0.0001f) {
            to.number > from.number
        } else {
            toIndex > fromIndex
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val turnPages = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
            .getBoolean("reader_volume_page_turns", false)
        val isVolumeKey = event.keyCode == KeyEvent.KEYCODE_VOLUME_UP || event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
        if (turnPages && isVolumeKey) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                val prefs = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
                val dualPageMode = prefs.getString("reader_dual_page", "No") ?: "No"
                val dualPage = dualPageMode == "Always" ||
                    (dualPageMode == "Landscape only" && resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE)
                val isPaged = prefs.getString("reader_page_layout", "Continuous") == "Paged" && !dualPage

                if (!horizontalPages && !isPaged) {
                    val scrollAmount = (recyclerView.height * 0.75f).toInt().coerceAtLeast(200)
                    if (event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                        recyclerView.smoothScrollBy(0, scrollAmount)
                    } else {
                        recyclerView.smoothScrollBy(0, -scrollAmount)
                    }
                } else {
                    if (event.repeatCount == 0) {
                        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                            goToPage(1)
                        } else {
                            goToPage(-1)
                        }
                    }
                }
            }
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    private fun isIncognito(): Boolean = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
        .getBoolean("incognito_mode", false)

    private fun createPageAdapter(pages: List<MangaImage>): BaseImageAdapter {
        val prefs = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
        val dualPageMode = prefs.getString("reader_dual_page", "No") ?: "No"
        val dualPage = dualPageMode == "Always" ||
            (dualPageMode == "Landscape only" && resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE)
        val isPaged = prefs.getString("reader_page_layout", "Continuous") == "Paged" && !dualPage

        return BaseImageAdapter(
            activity = this,
            images = pages,
            isPaged = isPaged,
            fitToWidth = fitPagesToWidth,
            cropBorders = prefs.getBoolean("reader_crop_borders", false),
            pageSpacingPx = if (prefs.getBoolean("reader_spaced_pages", false)) (8 * resources.displayMetrics.density).toInt() else 0,
            horizontalPages = horizontalPages,
            rotationDegrees = prefs.getString("reader_image_rotation", "0°").orEmpty().substringBefore('°').toFloatOrNull() ?: 0f,
            highColor = prefs.getBoolean("reader_true_hd_colors", true),
            openImageOnLongPress = prefs.getBoolean("reader_open_image_on_long_press", false)
        ) { toggleControls() }
    }

    private fun chapterHeader(number: String, title: String): String {
        val chapterTitle = title.trim().takeIf {
            it.isNotBlank() && !it.equals("Chapter $number", ignoreCase = true)
        }
        val chapterText = chapterTitle?.let { "Chapter $number · $it" } ?: "Chapter $number"
        val preferences = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
        if (!preferences.getBoolean("reader_show_source_name", true)) return chapterText
        val sourceName = media?.extensionName?.takeIf(String::isNotBlank)
            ?: return chapterText
        return "$sourceName · $chapterText"
    }

    private fun pageNumberAt(adapterPosition: Int): Int = adapterPosition + 1

    private fun updateProgressKeys(chapterIdentity: String, legacyChapterNumber: String) {
        val currentMedia = media ?: return
        val titleKey = MediaProgressStore.titleKey(currentMedia.localLibraryId, currentMedia.id)
        val identity = chapterIdentity.ifBlank { legacyChapterNumber.ifBlank { "unknown" } }
        progressKey = MediaProgressStore.chapterPageKey(titleKey, identity)
        legacyProgressKey = "reader_page_${currentMedia.id}_${legacyChapterNumber.ifBlank { "unknown" }}"
    }

    private fun saveCurrentReaderPage() {
        if (isIncognito() || restoringPosition || progressKey.isBlank() || !::recyclerView.isInitialized) return
        val layout = recyclerView.layoutManager as? LinearLayoutManager ?: return
        val position = layout.findFirstVisibleItemPosition()
        if (position !in imagesToLoad.indices) return
        MediaProgressStore.saveReaderPage(this, progressKey, position)
    }

    private fun saveLastChapter(number: String) {
        if (isIncognito()) return
        val key = media?.localLibraryId ?: media?.id ?: return
        getSharedPreferences("crimson_touch_ui", MODE_PRIVATE).edit()
            .putString("reader_last_chapter_$key", number).apply()
    }

    private fun isAtChapterEnd(): Boolean {
        if (imagesToLoad.isEmpty() || !::recyclerView.isInitialized) return false
        val layout = recyclerView.layoutManager as? LinearLayoutManager ?: return false
        val direction = if (reversePageOrder) -1 else 1
        val boundaryPageVisible = if (reversePageOrder) {
            layout.findFirstVisibleItemPosition() == 0
        } else {
            layout.findLastVisibleItemPosition() >= imagesToLoad.lastIndex
        }
        if (!boundaryPageVisible) return false
        return if (horizontalPages) !recyclerView.canScrollHorizontally(direction)
        else !recyclerView.canScrollVertically(direction)
    }

    private fun applyReaderImmersive(enabled: Boolean) {
        if (enabled) {
            hideSystemBarsExtendView()
        } else {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun applyReaderBackground(mode: String) {
        val color = when (mode) {
            "Dark" -> Color.parseColor("#17191D")
            "White" -> Color.WHITE
            else -> Color.BLACK
        }
        recyclerView.setBackgroundColor(color)
    }

    override fun onPause() {
        saveCurrentReaderPage()
        stopAutoScroll()
        handler.removeCallbacks(autoHideRunnable)
        handler.removeCallbacks(chapterPullHideRunnable)
        binding.mangaReaderOverscrollHost.cancelPullGesture()
        hideChapterPullPopup(animated = false)
        syncAniListProgress()
        super.onPause()
    }

    override fun onDestroy() {
        saveCurrentReaderPage()
        stopAutoScroll()
        handler.removeCallbacksAndMessages(null)
        if (isFinishing) {
            initialized = false
            media = null
            pageList = emptyList()
            chapterList = emptyList()
            chapterLoader = null
            pageHeaders = emptyMap()
        }
        super.onDestroy()
    }

    private fun syncAniListProgress(forceComplete: Boolean = false) {
        if (isIncognito()) return
        val mediaSnapshot = media ?: return
        if (progressSynced && !forceComplete) return
        val chapterNumber = currentChapterNumber.toFloatOrNull()?.toInt() ?: return
        val preferences = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
        if (!preferences.getBoolean("reader_auto_update_progress", true)) return
        val behavior = preferences.getString("reader_mark_read_behavior", "On finish")
        val chapterComplete = forceComplete || isAtChapterEnd()
        if (behavior != "On open" && !chapterComplete && !forceComplete) return
        progressSynced = true
        val titleKey = mediaSnapshot.localLibraryId ?: mediaSnapshot.id.toString()
        val askKey = "reader_progress_dont_ask_$titleKey"
        val shouldAsk = chapterComplete && preferences.getBoolean("reader_ask_progress_each_title", false) &&
            !preferences.getBoolean(askKey, false)
        if (shouldAsk) {
            val rememberChoice = CheckBox(this).apply {
                text = "Don't ask again for ${mediaSnapshot.title}"
                setTextColor(Color.LTGRAY)
            }
            AlertDialog.Builder(this)
                .setTitle("Update reading progress?")
                .setMessage("Mark chapter $currentChapterNumber as read in your list?")
                .setView(rememberChoice)
                .setPositiveButton("Yes") { _, _ ->
                    if (rememberChoice.isChecked) preferences.edit().putBoolean(askKey, true).apply()
                    reportReadingProgress(mediaSnapshot, chapterNumber)
                }
                .setNegativeButton("No") { _, _ ->
                    if (rememberChoice.isChecked) preferences.edit().putBoolean(askKey, true).apply()
                }
                .show()
            return
        }
        reportReadingProgress(mediaSnapshot, chapterNumber)
    }

    private fun reportReadingProgress(mediaSnapshot: Media, chapterNumber: Int) {
        AndroidProgressReporter.reportAsync(this, mediaSnapshot, chapterNumber)
    }
}
