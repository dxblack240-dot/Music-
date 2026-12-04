package com.example

import com.example.data.audio.OnlineMusicService
import com.example.data.model.EqualizerPreset
import com.example.data.model.LyricLine
import com.example.data.model.LyricsCodec
import com.example.ui.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun formatters_formatDurationsAndCountdowns() {
        assertEquals("00:05", Formatters.formatDuration(5_000L))
        assertEquals("01:05", Formatters.formatDuration(65_000L))
        assertEquals("1:01:05", Formatters.formatDuration(3_665_000L))
        assertEquals("-01:30", Formatters.formatRemainingDuration(30_000L, 120_000L))
        assertEquals("15:00", Formatters.formatSleepCountdown(900))
    }

    @Test
    fun lyricsCodec_roundTripsSyncedLyricLines() {
        val sample = listOf(
            LyricLine(0L, "Baris pertama"),
            LyricLine(6200L, "Baris kedua")
        )
        val encoded = LyricsCodec.encode(sample)
        val decoded = LyricsCodec.decode(encoded)
        assertEquals(2, decoded.size)
        assertEquals("Baris kedua", decoded[1].text)
        assertEquals(6200L, decoded[1].timeMs)
    }

    @Test
    fun equalizerPresets_allProvideFiveBands() {
        EqualizerPreset.entries.forEach { preset ->
            assertTrue("${preset.name} must have 5 bands", preset.bandsMb.size == 5)
        }
    }

    @Test
    fun onlineMusicService_extractsYoutubeVideoIdsAccurately() {
        assertEquals(
            "dQw4w9WgXcQ",
            OnlineMusicService.extractYoutubeVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=12s")
        )
        assertEquals(
            "dQw4w9WgXcQ",
            OnlineMusicService.extractYoutubeVideoId("https://music.youtube.com/watch?v=dQw4w9WgXcQ&si=abc")
        )
        assertEquals(
            "dQw4w9WgXcQ",
            OnlineMusicService.extractYoutubeVideoId("https://youtu.be/dQw4w9WgXcQ?si=xyz")
        )
        assertEquals(
            "dQw4w9WgXcQ",
            OnlineMusicService.extractYoutubeVideoId("https://www.youtube.com/shorts/dQw4w9WgXcQ")
        )
        assertNull(OnlineMusicService.extractYoutubeVideoId("Lagu Pop Indonesia Terbaik"))
    }
}
