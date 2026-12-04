package com.example.ui.util

import com.example.R
import java.util.Calendar
import java.util.Locale

object Formatters {
    fun formatDuration(ms: Long): String {
        val totalSeconds = (ms.coerceAtLeast(0L) / 1000L).toInt()
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatRemainingDuration(positionMs: Long, durationMs: Long): String {
        val remaining = (durationMs - positionMs).coerceAtLeast(0L)
        return "-${formatDuration(remaining)}"
    }

    fun formatSleepCountdown(seconds: Int): String {
        val m = seconds / 60
        val s = seconds % 60
        return String.format(Locale.US, "%02d:%02d", m, s)
    }

    fun greetingForHour(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 4..10 -> "Selamat Pagi"
            in 11..14 -> "Selamat Siang"
            in 15..17 -> "Selamat Sore"
            else -> "Selamat Malam"
        }
    }

    fun resolveArtworkDrawable(resName: String?): Int {
        return when (resName) {
            "img_album_midnight_1796403661481" -> R.drawable.img_album_midnight_1796403661481
            "img_album_golden_1796403662124" -> R.drawable.img_album_golden_1796403662124
            "img_album_nordic_1796403662790" -> R.drawable.img_album_nordic_1796403662790
            "img_album_velvet_1796403663473" -> R.drawable.img_album_velvet_1796403663473
            else -> R.drawable.img_album_midnight_1796403661481
        }
    }
}
