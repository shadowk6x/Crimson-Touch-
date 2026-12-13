package com.crimson.touch.media.anime.player

import android.content.Context
import android.net.Uri
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.text.DefaultSubtitleParserFactory
import androidx.media3.extractor.text.SubtitleParser
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.crimson.touch.core.model.SubtitleCue
import com.crimson.touch.core.network.subtitles.SubtitleTranslator
import io.github.peerless2012.ass.media.AssHandler
import io.github.peerless2012.ass.media.kt.withAssMkvSupport
import io.github.peerless2012.ass.media.parser.AssSubtitleParserFactory
import io.github.peerless2012.ass.media.type.AssRenderType
import io.github.peerless2012.ass.media.widget.AssSubtitleView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.Locale

@OptIn(UnstableApi::class)
class PlayerSubtitleManager(
    private val activity: AppCompatActivity,
    private val playerView: PlayerView,
    private val getPlayer: () -> ExoPlayer?
) {
    var assHandler: AssHandler? = null
        private set
    var assSubtitleView: AssSubtitleView? = null
        private set

    var subtitleDelayMs: Long = 0L
        private set
    var audioDelayMs: Long = 0L
        private set

    var activeSubtitleDisplayName: String? = null
        private set
    var activeSubtitleId: String? = null
        private set

    private var currentActiveSubFile: File? = null
    private var currentActiveSubRawContent: String? = null
    private var currentActiveSubFormat: String = "SRT"
    private var currentActiveSubLang: String = "en"
    private var currentActiveSubMimeType: String = MimeTypes.APPLICATION_SUBRIP
    private var delayJob: Job? = null

    val translator = SubtitleTranslator()

    private val parsedCues = mutableListOf<SubtitleCue>()
    val currentParsedCues: List<SubtitleCue> get() = parsedCues

    private val srtVttRegex = Regex("""^(\d{1,2}:\d{2}:\d{2}[,\.]\d{3}|\d{2}:\d{2}[,\.]\d{3})\s*-->\s*(\d{1,2}:\d{2}:\d{2}[,\.]\d{3}|\d{2}:\d{2}[,\.]\d{3})(.*)$""")
    private val assDialogueRegex = Regex("""^(Dialogue:\s*[^,]+,)(\d+:\d{2}:\d{2}\.\d{2}),(\d+:\d{2}:\d{2}\.\d{2})(,.*)$""", RegexOption.IGNORE_CASE)

    fun initAssHandler() {
        if (assHandler == null) {
            try {
                Log.d("PlayerSubtitleManager", "Initializing AssHandler OVERLAY_OPEN_GL")
                assHandler = AssHandler(AssRenderType.OVERLAY_OPEN_GL)
                val contentFrame = playerView.findViewById<AspectRatioFrameLayout>(androidx.media3.ui.R.id.exo_content_frame)
                val assView = AssSubtitleView(activity, assHandler!!)
                assView.layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                contentFrame?.addView(assView)
                assSubtitleView = assView
            } catch (e: Exception) {
                Log.e("PlayerSubtitleManager", "AssHandler init error: ${e.message}")
            }
        }
    }

    fun createExtractorsFactory(): ExtractorsFactory {
        initAssHandler()
        val handler = assHandler
        return if (handler != null) {
            val assSubtitleParserFactory = AssSubtitleParserFactory(handler)
            val compositeParserFactory = createSubtitleParserFactory()
            val defaultExtractorsFactory = DefaultExtractorsFactory()
                .setSubtitleParserFactory(compositeParserFactory)
            defaultExtractorsFactory.withAssMkvSupport(assSubtitleParserFactory, handler)
        } else {
            DefaultExtractorsFactory()
        }
    }

    fun createSubtitleParserFactory(): SubtitleParser.Factory {
        initAssHandler()
        val handler = assHandler
        val defaultFactory = DefaultSubtitleParserFactory()
        if (handler == null) return defaultFactory
        val assFactory = AssSubtitleParserFactory(handler)
        return object : SubtitleParser.Factory {
            override fun supportsFormat(format: Format): Boolean {
                return assFactory.supportsFormat(format) || defaultFactory.supportsFormat(format)
            }

            override fun getCueReplacementBehavior(format: Format): Int {
                return if (assFactory.supportsFormat(format)) {
                    assFactory.getCueReplacementBehavior(format)
                } else {
                    defaultFactory.getCueReplacementBehavior(format)
                }
            }

            override fun create(format: Format): SubtitleParser {
                return if (assFactory.supportsFormat(format)) {
                    assFactory.create(format)
                } else {
                    defaultFactory.create(format)
                }
            }
        }
    }

    fun setSubtitleDelay(delayMs: Long) {
        subtitleDelayMs = delayMs
        applyDelayInternal()
    }

    fun setAudioDelay(delayMs: Long) {
        audioDelayMs = delayMs
        applyDelayInternal()
    }

    private fun applyDelayInternal() {
        val rawContent = currentActiveSubRawContent ?: return
        val file = currentActiveSubFile ?: return
        val effectiveDelay = subtitleDelayMs - audioDelayMs
        val lang = currentActiveSubLang
        val mimeType = currentActiveSubMimeType
        val format = currentActiveSubFormat

        delayJob?.cancel()
        delayJob = activity.lifecycleScope.launch(Dispatchers.IO) {
            try {
                if (effectiveDelay == 0L) {
                    withContext(Dispatchers.Main) {
                        applySubtitleFileInternal(file, lang, mimeType, isShifted = false)
                    }
                    return@launch
                }

                val shiftedContent = shiftSubtitleTimestamps(rawContent, format, effectiveDelay)
                val ext = file.extension.ifBlank { "srt" }
                val shiftedFile = File(activity.cacheDir, "shifted_${file.nameWithoutExtension}_${effectiveDelay}.$ext")
                shiftedFile.writeText(shiftedContent)

                withContext(Dispatchers.Main) {
                    applySubtitleFileInternal(shiftedFile, lang, mimeType, isShifted = true)
                }
            } catch (e: Exception) {
                Log.e("PlayerSubtitleManager", "Failed to shift subtitle: ${e.message}")
            }
        }
    }

    fun shiftSubtitleTimestamps(content: String, format: String, delayMs: Long): String {
        if (delayMs == 0L) return content

        fun shiftSrtVttTime(timeStr: String): String {
            val isComma = timeStr.contains(",")
            val delimiter = if (isComma) "," else "."
            val cleanStr = timeStr.trim().replace(",", ".")
            val parts = cleanStr.split(":", ".")
            val hours: Long
            val mins: Long
            val secs: Long
            val millis: Long
            if (parts.size == 4) {
                hours = parts[0].toLongOrNull() ?: 0L
                mins = parts[1].toLongOrNull() ?: 0L
                secs = parts[2].toLongOrNull() ?: 0L
                millis = parts[3].padEnd(3, '0').take(3).toLongOrNull() ?: 0L
            } else if (parts.size == 3) {
                hours = 0L
                mins = parts[0].toLongOrNull() ?: 0L
                secs = parts[1].toLongOrNull() ?: 0L
                millis = parts[2].padEnd(3, '0').take(3).toLongOrNull() ?: 0L
            } else return timeStr

            val totalMs = (hours * 3600000L) + (mins * 60000L) + (secs * 1000L) + millis
            val newTotalMs = (totalMs + delayMs).coerceAtLeast(0L)

            val newHours = newTotalMs / 3600000L
            val newMins = (newTotalMs % 3600000L) / 60000L
            val newSecs = (newTotalMs % 60000L) / 1000L
            val newMillis = newTotalMs % 1000L

            return "%02d:%02d:%02d%s%03d".format(newHours, newMins, newSecs, delimiter, newMillis)
        }

        fun shiftAssTime(timeStr: String): String {
            val parts = timeStr.trim().split(":", ".")
            if (parts.size != 4) return timeStr
            val hours = parts[0].toLongOrNull() ?: 0L
            val mins = parts[1].toLongOrNull() ?: 0L
            val secs = parts[2].toLongOrNull() ?: 0L
            val centis = parts[3].padEnd(2, '0').take(2).toLongOrNull() ?: 0L

            val totalMs = (hours * 3600000L) + (mins * 60000L) + (secs * 1000L) + (centis * 10L)
            val newTotalMs = (totalMs + delayMs).coerceAtLeast(0L)

            val newHours = newTotalMs / 3600000L
            val newMins = (newTotalMs % 3600000L) / 60000L
            val newSecs = (newTotalMs % 60000L) / 1000L
            val newCentis = (newTotalMs % 1000L) / 10L

            return "%d:%02d:%02d.%02d".format(newHours, newMins, newSecs, newCentis)
        }

        return when (format.uppercase(Locale.ROOT)) {
            "ASS", "SSA" -> {
                content.lines().joinToString("\n") { line ->
                    val match = assDialogueRegex.find(line.trim())
                    if (match != null) {
                        val prefix = match.groupValues[1]
                        val start = shiftAssTime(match.groupValues[2])
                        val end = shiftAssTime(match.groupValues[3])
                        val suffix = match.groupValues[4]
                        "$prefix$start,$end$suffix"
                    } else line
                }
            }
            else -> {
                content.lines().joinToString("\n") { line ->
                    val trimmed = line.trim()
                    val match = srtVttRegex.find(trimmed)
                    if (match != null) {
                        val start = shiftSrtVttTime(match.groupValues[1])
                        val end = shiftSrtVttTime(match.groupValues[2])
                        val extra = match.groupValues[3]
                        "$start --> $end$extra"
                    } else line
                }
            }
        }
    }

    private fun applySubtitleFileInternal(file: File, lang: String, mimeType: String, isShifted: Boolean) {
        val player = getPlayer() ?: return
        val currentItem = player.currentMediaItem ?: return

        val shiftedTrackId = if (isShifted) "shifted_sub_${System.currentTimeMillis()}" else file.name
        val baseLabel = activeSubtitleDisplayName ?: if (lang.isNotBlank() && lang != "und") lang else "Subtitle"
        val effectiveDelay = subtitleDelayMs - audioDelayMs
        val label = if (isShifted) {
            val sign = if (effectiveDelay >= 0) "+" else ""
            "[Sync] $baseLabel (${sign}${effectiveDelay}ms)"
        } else baseLabel

        val subConfig = MediaItem.SubtitleConfiguration.Builder(Uri.fromFile(file))
            .setMimeType(mimeType)
            .setLanguage(lang.ifBlank { "und" })
            .setLabel(label)
            .setId(shiftedTrackId)
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT or C.SELECTION_FLAG_FORCED)
            .build()

        val existing = currentItem.localConfiguration?.subtitleConfigurations
            ?.filter { it.id != null && !it.id!!.startsWith("shifted_sub_") }
            ?.toMutableList() ?: mutableListOf()

        existing.add(subConfig)

        val pos = player.currentPosition
        val newItem = currentItem.buildUpon().setSubtitleConfigurations(existing).build()
        player.setMediaItem(newItem, pos)
        player.prepare()
        player.play()
    }

    fun applyLocalSubtitleUri(uri: Uri) {
        activity.lifecycleScope.launch(Dispatchers.IO) {
            try {
                val cr = activity.contentResolver
                val bytes = if (uri.scheme == "file") File(uri.path.orEmpty()).readBytes()
                else cr.openInputStream(uri)?.use { it.readBytes() }

                if (bytes == null || bytes.isEmpty()) return@launch

                val content = bytes.toString(Charsets.UTF_8)
                val formatStr = when {
                    content.contains("[Script Info]") -> "ASS"
                    content.contains("WEBVTT") -> "VTT"
                    else -> "SRT"
                }
                val mimeType = when (formatStr) {
                    "ASS" -> MimeTypes.TEXT_SSA
                    "VTT" -> MimeTypes.TEXT_VTT
                    else -> MimeTypes.APPLICATION_SUBRIP
                }
                val ext = formatStr.lowercase()
                val cacheFile = File(activity.cacheDir, "local_sub_${uri.hashCode()}.$ext")
                cacheFile.writeText(content)

                parseCuesFromContent(content)

                currentActiveSubFile = cacheFile
                currentActiveSubRawContent = content
                currentActiveSubFormat = formatStr
                currentActiveSubLang = "und"
                currentActiveSubMimeType = mimeType
                activeSubtitleDisplayName = "[Local] ${uri.lastPathSegment ?: "Subtitle"}"
                activeSubtitleId = cacheFile.name

                withContext(Dispatchers.Main) {
                    applySubtitleFileInternal(cacheFile, "und", mimeType, isShifted = false)
                }
            } catch (e: Exception) {
                Log.e("PlayerSubtitleManager", "Local sub error: ${e.message}")
            }
        }
    }

    fun parseCuesFromContent(content: String) {
        parsedCues.clear()
        val lines = content.lines()
        for (i in lines.indices) {
            val line = lines[i].trim()
            val match = srtVttRegex.find(line)
            if (match != null) {
                val start = parseTimestampToMs(match.groupValues[1])
                val end = parseTimestampToMs(match.groupValues[2])
                val textBuilder = StringBuilder()
                var j = i + 1
                while (j < lines.size && lines[j].trim().isNotEmpty() && !srtVttRegex.containsMatchIn(lines[j])) {
                    if (textBuilder.isNotEmpty()) textBuilder.append("\n")
                    textBuilder.append(lines[j].trim().replace(Regex("<[^>]*>"), ""))
                    j++
                }
                if (textBuilder.isNotEmpty()) {
                    parsedCues.add(SubtitleCue(start, end, textBuilder.toString()))
                }
            }
        }
    }

    private fun parseTimestampToMs(timestamp: String): Long {
        val clean = timestamp.trim().replace(",", ".")
        val parts = clean.split(":", ".")
        if (parts.size == 4) {
            val h = parts[0].toLongOrNull() ?: 0L
            val m = parts[1].toLongOrNull() ?: 0L
            val s = parts[2].toLongOrNull() ?: 0L
            val ms = parts[3].padEnd(3, '0').take(3).toLongOrNull() ?: 0L
            return (h * 3600000L) + (m * 60000L) + (s * 1000L) + ms
        }
        return 0L
    }
}
