package com.crimson.touch.media.player

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.effect.LanczosResample
import androidx.media3.effect.Presentation
import com.crimson.touch.AndroidDownloadRuntime
import com.crimson.touch.media.anime.MediaDataSourceFactory
import com.crimson.touch.media.parsers.Subtitle
import com.crimson.touch.media.parsers.ExternalAudioTrack
import eu.kanade.tachiyomi.network.NetworkHelper
import java.io.File

@OptIn(UnstableApi::class)
class CrimsonPlayerManager(private val context: Context) {
    private val extensionNetworkClient by lazy { NetworkHelper(context.applicationContext).client }

    var exoPlayer: ExoPlayer? = null
        private set

    val isInitialized: Boolean get() = exoPlayer != null

    fun initPlayer(
        videoUrl: String,
        headers: Map<String, String> = emptyMap(),
        startPositionMs: Long = 0L,
        listener: Player.Listener? = null,
        subtitles: List<Subtitle> = emptyList(),
        extractorsFactory: androidx.media3.extractor.ExtractorsFactory? = null,
        offlineOnly: Boolean = false,
        offlineCacheKey: String? = null,
        offlineCacheDirectory: String? = null,
        externalAudioTracks: List<ExternalAudioTrack> = emptyList(),
        audioMode: String? = null,
        enableVideoEffects: Boolean = true,
        mimeType: String? = null
    ): ExoPlayer {
        release()
        val localUri = Uri.parse(videoUrl).scheme?.lowercase() in setOf("content", "file", "android.resource")
        val dataSourceFactory = when {
            offlineOnly -> AndroidDownloadRuntime.cacheDataSourceFactory(
                context,
                headers,
                offlineOnly = true,
                directory = offlineCacheDirectory?.let(::File) ?: AndroidDownloadRuntime.legacyCacheDirectory(context),
            )
            localUri -> DefaultDataSource.Factory(context)
            else -> MediaDataSourceFactory.resolveHttpFactory(
                context = context,
                headers = headers,
                okHttpClient = extensionNetworkClient,
            )
        }
        val subtitleConfigurations = subtitles.mapIndexed { idx, sub ->
            val cleanUrl = sub.url.substringBefore('?').substringBefore('#')
            val format = sub.format.lowercase().ifBlank { cleanUrl.substringAfterLast('.', "vtt") }
            val mimeType = subtitleMimeType(format, cleanUrl)
            val label = sub.lang.ifBlank { "Subtitle ${idx + 1}" }
            val isDefault = idx == 0 || isEnglishLanguage(sub.lang)
            MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url))
                .setId("extension-subtitle-$idx")
                .setMimeType(mimeType)
                .setLanguage(normalizeLanguage(sub.lang))
                .setLabel(label)
                .setSelectionFlags(if (isDefault) C.SELECTION_FLAG_DEFAULT else 0)
                .setRoleFlags(C.ROLE_FLAG_SUBTITLE)
                .build()
        }
        if (com.crimson.touch.BuildConfig.DEBUG) {
            subtitleConfigurations.forEachIndexed { index, config ->
                Log.i(
                    "SubtitleTrace",
                    "Configured track index=$index id=${config.id} mime=${config.mimeType} " +
                        "language=${config.language} url=${safeSubtitleUrl(subtitles[index].url)}"
                )
            }
        }
        val mediaItem = MediaItem.Builder()
            .setUri(videoUrl)
            .apply { mimeType?.takeIf(String::isNotBlank)?.let(::setMimeType) }
            .apply { offlineCacheKey?.let(::setCustomCacheKey) }
            .setSubtitleConfigurations(subtitleConfigurations)
            .build()

        val mediaSourceFactory = if (extractorsFactory != null) {
            androidx.media3.exoplayer.source.DefaultMediaSourceFactory(dataSourceFactory, extractorsFactory)
        } else {
            androidx.media3.exoplayer.source.DefaultMediaSourceFactory(dataSourceFactory)
        }
        val primarySource = mediaSourceFactory.createMediaSource(mediaItem)
        val externalAudioSources = externalAudioTracks
            .filter { it.url.isNotBlank() && it.url != videoUrl }
            .distinctBy { it.url }
            .map { track ->
                val audioItem = MediaItem.Builder()
                    .setUri(track.url)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(track.label.ifBlank { track.language })
                            .build()
                    )
                    .apply {
                        when {
                            track.url.contains(".m3u8", ignoreCase = true) -> setMimeType(MimeTypes.APPLICATION_M3U8)
                            track.url.contains(".mpd", ignoreCase = true) -> setMimeType(MimeTypes.APPLICATION_MPD)
                        }
                    }
                    .build()
                mediaSourceFactory.createMediaSource(audioItem)
            }
        val playbackSource: MediaSource = if (externalAudioSources.isEmpty()) {
            primarySource
        } else {
            MergingMediaSource(primarySource, *externalAudioSources.toTypedArray())
        }
        if (com.crimson.touch.BuildConfig.DEBUG && externalAudioTracks.isNotEmpty()) {
            Log.i("AudioTrace", "Added ${externalAudioSources.size} external audio track(s); mode=${audioMode ?: "AUTO"}")
        }

        // Media3 does not select text tracks by default unless a default flag or
        // language preference matches. Extensions frequently report `und`,
        // `eng`, or omit language metadata, so explicitly allow a text track as
        // the fallback after preferring English.
        val prefer4k = context.getSharedPreferences("crimson_touch_ui", Context.MODE_PRIVATE)
            .getBoolean("player_prefer_4k", false)
        val trackSelector = DefaultTrackSelector(context).apply {
            val preferredAudioLanguages = preferredAudioLanguages(audioMode, externalAudioTracks)
            parameters = buildUponParameters()
                .setMaxVideoSize(
                    if (prefer4k) 3840 else 1920,
                    if (prefer4k) 2160 else 1080
                )
                .setPreferredAudioLanguages(*preferredAudioLanguages)
                .setPreferredTextLanguages("en", "eng")
                .setSelectUndeterminedTextLanguage(true)
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .build()
        }
        val player = ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .setMediaSourceFactory(mediaSourceFactory)
            .build()
        if (enableVideoEffects) {
            player.setVideoEffects(upscaleEffects(context))
        }

        // Do not set a preferred language here. Providers commonly return "eng" or
        // "English" instead of the ISO-639-1 "en" value, and a preferred language can
        // otherwise make Media3 leave every text track disabled.
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setPreferredTextLanguages("en", "eng")
            .setSelectUndeterminedTextLanguage(true)
            .build()

        listener?.let { player.addListener(it) }
        // Store the instance before prepare(). Track callbacks can be delivered
        // during preparation; the activity needs to see this player in order to
        // enable/select the subtitle renderer from onTracksChanged().
        exoPlayer = player
        player.setMediaSource(playbackSource)
        player.prepare()
        if (startPositionMs > 0) {
            player.seekTo(startPositionMs)
        }
        player.playWhenReady = true
        return player
    }

    private fun preferredAudioLanguages(mode: String?, tracks: List<ExternalAudioTrack>): Array<String> {
        val candidates = when (mode?.uppercase()) {
            "DUB" -> tracks.filter { isEnglishLanguage(it.language) }
            "SUB" -> tracks.filterNot { isEnglishLanguage(it.language) }
            else -> emptyList()
        }
        return candidates.flatMap { track ->
            val language = track.language.trim().lowercase()
            when (language) {
                "english", "eng", "en-us", "en-gb" -> listOf("en", "eng")
                "japanese", "jpn" -> listOf("ja", "jpn")
                "spanish", "spa" -> listOf("es", "spa")
                "french", "fra", "fre" -> listOf("fr", "fra", "fre")
                "german", "deu", "ger" -> listOf("de", "deu", "ger")
                else -> listOf(language.takeIf { it.matches(Regex("[a-z]{2,3}")) } ?: "")
            }
        }.filter(String::isNotBlank).distinct().toTypedArray()
    }

    private fun subtitleMimeType(format: String, cleanUrl: String): String {
        val normalizedFormat = format.substringAfterLast('/').substringAfterLast('.').lowercase()
        val pathExtension = runCatching {
            Uri.parse(cleanUrl).lastPathSegment?.substringAfterLast('.', "")?.lowercase().orEmpty()
        }.getOrDefault("")
        val value = normalizedFormat.takeIf { it in setOf("ass", "ssa", "ttml", "dfxp", "srt", "subrip", "vtt") }
            ?: pathExtension
        return when {
            value == "ass" || value == "ssa" -> MimeTypes.TEXT_SSA
            value == "ttml" || value == "dfxp" -> MimeTypes.APPLICATION_TTML
            value == "srt" || value == "subrip" -> MimeTypes.APPLICATION_SUBRIP
            else -> MimeTypes.TEXT_VTT
        }
    }

    private fun normalizeLanguage(language: String): String {
        val value = language.trim().lowercase()
        return when (value) {
            "english", "eng", "en-us", "en_gb", "en-gb" -> "en"
            "japanese", "jpn" -> "ja"
            "spanish", "spa" -> "es"
            "french", "fra", "fre" -> "fr"
            "german", "deu", "ger" -> "de"
            else -> value.takeIf { it.matches(Regex("[a-z]{2,3}")) } ?: "und"
        }
    }

    private fun isEnglishLanguage(language: String): Boolean = normalizeLanguage(language) == "en"

    private fun safeSubtitleUrl(value: String): String = runCatching {
        val uri = Uri.parse(value)
        val extension = uri.lastPathSegment?.substringAfterLast('.', "endpoint") ?: "endpoint"
        "${uri.scheme}://${uri.host}/….$extension"
    }.getOrDefault("<invalid-url>")

    fun play() {
        exoPlayer?.play()
    }

    fun pause() {
        exoPlayer?.pause()
    }

    fun seekTo(positionMs: Long) {
        exoPlayer?.seekTo(positionMs)
    }

    fun release() {
        exoPlayer?.release()
        exoPlayer = null
    }

    fun setUpscaleEnabled(enabled: Boolean) {
        exoPlayer?.setVideoEffects(upscaleEffects(enabled))
    }

    private fun upscaleEffects(enabled: Boolean): List<androidx.media3.common.Effect> = if (enabled) {
        listOf(Presentation.createForHeight(2160), LanczosResample.scaleToFit(3840, 2160))
    } else emptyList()

    private fun upscaleEffects(context: Context): List<androidx.media3.common.Effect> = upscaleEffects(
        context.getSharedPreferences("crimson_touch_ui", Context.MODE_PRIVATE)
            .getBoolean("player_4k_shader_enabled", false)
    )
}
