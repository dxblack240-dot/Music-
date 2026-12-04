package com.example.data.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class LyricLine(
    val timeMs: Long,
    val text: String
)

object LyricsCodec {
    private val json = Json { ignoreUnknownKeys = true }

    fun encode(lines: List<LyricLine>): String = json.encodeToString(lines)

    fun decode(raw: String): List<LyricLine> {
        if (raw.isBlank() || raw == "[]") return emptyList()
        return runCatching { json.decodeFromString<List<LyricLine>>(raw) }.getOrDefault(emptyList())
    }
}

enum class RepeatMode {
    OFF, ALL, ONE
}

enum class ConnectionPreference(val label: String) {
    AUTO("Otomatis"),
    ONLINE("Online"),
    OFFLINE("Offline")
}

enum class LibrarySortMode(val label: String) {
    RECENT("Terbaru"),
    TITLE("Judul A-Z"),
    ARTIST("Artis A-Z"),
    MOST_PLAYED("Sering Diputar")
}

enum class EqualizerPreset(
    val label: String,
    val bandsMb: List<Int>
) {
    FLAT("Datar", listOf(0, 0, 0, 0, 0)),
    BASS_BOOST("Bass Dalam", listOf(550, 350, 50, -50, 100)),
    VOCAL("Vokal Jernih", listOf(-150, 100, 420, 350, 120)),
    ACOUSTIC("Akustik", listOf(220, 150, 120, 280, 300)),
    ELECTRONIC("Elektronik", listOf(450, 220, -100, 260, 420)),
    LATE_NIGHT("Malam Tenang", listOf(200, 100, -120, 80, 160)),
    CUSTOM("Kustom", listOf(0, 0, 0, 0, 0))
}

data class SleepTimerOption(
    val label: String,
    val minutes: Int // -1 = end of track, 0 = off
)

val DEFAULT_SLEEP_OPTIONS = listOf(
    SleepTimerOption("Nonaktif", 0),
    SleepTimerOption("15 Menit", 15),
    SleepTimerOption("30 Menit", 30),
    SleepTimerOption("45 Menit", 45),
    SleepTimerOption("60 Menit", 60),
    SleepTimerOption("Akhir Lagu Ini", -1)
)
