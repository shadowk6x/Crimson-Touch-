package com.crimson.touch.core.model

import kotlinx.coroutines.flow.StateFlow

/** Platform-neutral playback state; times are milliseconds. */
data class PlayerState(
    val positionMillis: Long = 0,
    val durationMillis: Long = 0,
    val bufferedPositionMillis: Long = 0,
    val buffering: Boolean = false,
    val playing: Boolean = false,
    val ended: Boolean = false,
    val error: String? = null
)

data class PlayerTrack(
    val id: String,
    val label: String,
    val language: String? = null,
    val selected: Boolean = false
)

/** Shared player contract. Implementations keep native/media-library types private. */
interface PlayerEngine {
    val state: StateFlow<PlayerState>
    val audioTracks: StateFlow<List<PlayerTrack>>
    val subtitleTracks: StateFlow<List<PlayerTrack>>

    fun load(url: String, headers: Map<String, String> = emptyMap())
    fun play()
    fun pause()
    fun seek(positionMillis: Long)
    fun volume(value: Float)
    fun speed(value: Float)
    fun selectAudioTrack(id: String)
    /** A null ID disables subtitles. */
    fun selectSubtitleTrack(id: String?)
    fun release()
}
