package com.crimson.touch.core.model

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FakePlayerEngine : PlayerEngine {
    private val mutableState = MutableStateFlow(PlayerState())
    private val mutableAudio = MutableStateFlow<List<PlayerTrack>>(emptyList())
    private val mutableSubtitles = MutableStateFlow<List<PlayerTrack>>(emptyList())
    override val state: StateFlow<PlayerState> = mutableState
    override val audioTracks: StateFlow<List<PlayerTrack>> = mutableAudio
    override val subtitleTracks: StateFlow<List<PlayerTrack>> = mutableSubtitles
    var currentUrl: String? = null
        private set
    var currentHeaders: Map<String, String> = emptyMap()
        private set
    var currentVolume: Float = 1f
        private set
    var currentSpeed: Float = 1f
        private set
    var selectedAudio: String? = null
        private set
    var selectedSubtitle: String? = null
        private set

    override fun load(url: String, headers: Map<String, String>) {
        currentUrl = url
        currentHeaders = headers.toMap()
        mutableState.value = PlayerState(buffering = true)
    }
    override fun play() { mutableState.value = mutableState.value.copy(buffering = false, playing = true, ended = false, error = null) }
    override fun pause() { mutableState.value = mutableState.value.copy(buffering = false, playing = false) }
    override fun seek(positionMillis: Long) { mutableState.value = mutableState.value.copy(positionMillis = positionMillis.coerceAtLeast(0), ended = false) }
    override fun volume(value: Float) { currentVolume = value.coerceIn(0f, 1f) }
    override fun speed(value: Float) { currentSpeed = value.coerceIn(0.25f, 4f) }
    override fun selectAudioTrack(id: String) { selectedAudio = id }
    override fun selectSubtitleTrack(id: String?) { selectedSubtitle = id }
    override fun release() { currentUrl = null; mutableState.value = PlayerState() }

    fun update(state: PlayerState) { mutableState.value = state }
    fun updateTracks(audio: List<PlayerTrack>, subtitles: List<PlayerTrack>) {
        mutableAudio.value = audio.toList()
        mutableSubtitles.value = subtitles.toList()
    }
}
