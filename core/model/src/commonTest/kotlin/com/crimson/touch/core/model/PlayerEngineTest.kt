package com.crimson.touch.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlayerEngineTest {
    @Test
    fun fakeTracksLoadingProgressAndErrorState() {
        val engine = FakePlayerEngine()
        engine.load("https://example.test/video.m3u8", mapOf("Referer" to "https://example.test"))
        assertEquals(true, engine.state.value.buffering)
        assertEquals("https://example.test/video.m3u8", engine.currentUrl)
        assertEquals(mapOf("Referer" to "https://example.test"), engine.currentHeaders)

        engine.update(PlayerState(1_500, 8_000, 3_000, buffering = true))
        assertEquals(3_000, engine.state.value.bufferedPositionMillis)
        engine.update(PlayerState(error = "network failure"))
        assertEquals("network failure", engine.state.value.error)
        engine.update(PlayerState(positionMillis = 8_000, durationMillis = 8_000, ended = true))
        assertEquals(true, engine.state.value.ended)
    }

    @Test
    fun controlsUpdateFakeStateAndTrackSelection() {
        val engine = FakePlayerEngine()
        engine.seek(-5)
        engine.volume(2f)
        engine.speed(8f)
        engine.selectAudioTrack("audio-1")
        engine.selectSubtitleTrack("sub-2")
        engine.pause()
        assertEquals(0, engine.state.value.positionMillis)
        assertEquals(1f, engine.currentVolume)
        assertEquals(4f, engine.currentSpeed)
        assertEquals("audio-1", engine.selectedAudio)
        assertEquals("sub-2", engine.selectedSubtitle)
        engine.selectSubtitleTrack(null)
        assertNull(engine.selectedSubtitle)
    }
}
