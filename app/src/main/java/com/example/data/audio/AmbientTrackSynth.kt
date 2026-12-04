package com.example.data.audio

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

data class SynthRecipe(
    val fileName: String,
    val durationSec: Int,
    val chordRootsHz: List<Double>,
    val arpeggioIntervals: List<Double>,
    val tempoBpm: Int,
    val warmth: Double
)

object AmbientTrackSynth {
    private const val SAMPLE_RATE = 22050

    suspend fun ensureTrackFile(context: Context, recipe: SynthRecipe): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "aura_tracks").apply { mkdirs() }
        val file = File(dir, recipe.fileName)
        if (!file.exists() || file.length() < 44_100L) {
            writeMusicalWav(file, recipe)
        }
        Uri.fromFile(file)
    }

    private fun writeMusicalWav(outFile: File, recipe: SynthRecipe) {
        val totalSamples = SAMPLE_RATE * recipe.durationSec
        val numChannels = 2
        val byteRate = SAMPLE_RATE * numChannels * 2
        val dataBytes = totalSamples * numChannels * 2

        BufferedOutputStream(FileOutputStream(outFile), 32 * 1024).use { bos ->
            // RIFF WAV header (44 bytes)
            bos.write("RIFF".toByteArray(Charsets.US_ASCII))
            writeIntLe(bos, 36 + dataBytes)
            bos.write("WAVE".toByteArray(Charsets.US_ASCII))
            bos.write("fmt ".toByteArray(Charsets.US_ASCII))
            writeIntLe(bos, 16) // PCM chunk size
            writeShortLe(bos, 1) // AudioFormat = 1 (PCM)
            writeShortLe(bos, numChannels)
            writeIntLe(bos, SAMPLE_RATE)
            writeIntLe(bos, byteRate)
            writeShortLe(bos, numChannels * 2)
            writeShortLe(bos, 16) // Bits per sample
            bos.write("data".toByteArray(Charsets.US_ASCII))
            writeIntLe(bos, dataBytes)

            val beatDurSec = 60.0 / recipe.tempoBpm
            val chordDurSec = beatDurSec * 4.0
            val arpStepSec = beatDurSec / 2.0
            val fadeSamples = (SAMPLE_RATE * 1.8).toInt()
            val buffer = ByteArray(4096)
            var bufIdx = 0

            val major7 = doubleArrayOf(1.0, 1.25, 1.5, 1.875)
            val minor9 = doubleArrayOf(1.0, 1.1892, 1.4983, 1.7818, 2.2449)

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val chordIndex = ((t / chordDurSec).toInt()) % recipe.chordRootsHz.size
                val rootHz = recipe.chordRootsHz[chordIndex]
                val chordLocalT = t % chordDurSec

                // Smooth chord envelope
                val chordEnv = (1.0 - exp(-chordLocalT * 4.5)) *
                    exp(-((chordLocalT - chordDurSec * 0.85).coerceAtLeast(0.0)) * 2.2)

                // Warm polyphonic pad + electric piano fundamental & 2nd/3rd harmonics
                val intervals = if (chordIndex % 2 == 0) minor9 else major7
                var padLeft = 0.0
                var padRight = 0.0
                for (k in intervals.indices) {
                    val freq = rootHz * intervals[k]
                    val phase = 2.0 * PI * freq * t
                    val tone = sin(phase) * 0.68 +
                        sin(phase * 2.0) * (0.20 * recipe.warmth) +
                        sin(phase * 3.0) * 0.06
                    val pan = if (k % 2 == 0) 0.58 else 0.42
                    padLeft += tone * pan
                    padRight += tone * (1.0 - pan)
                }
                padLeft = (padLeft / intervals.size) * chordEnv * 0.52
                padRight = (padRight / intervals.size) * chordEnv * 0.52

                // Deep warm sub-bass on root
                val bassFreq = rootHz * 0.5
                val bassEnv = exp(-chordLocalT * 1.1)
                val bass = sin(2.0 * PI * bassFreq * t) * bassEnv * 0.24

                // Delicate bell/rhodes arpeggio
                val arpIdx = ((t / arpStepSec).toInt()) % recipe.arpeggioIntervals.size
                val arpLocalT = t % arpStepSec
                val arpFreq = rootHz * 2.0 * recipe.arpeggioIntervals[arpIdx]
                val arpEnv = exp(-arpLocalT * 5.8) * (1.0 - exp(-arpLocalT * 90.0))
                val arpWave = (sin(2.0 * PI * arpFreq * t) + 0.25 * sin(4.0 * PI * arpFreq * t)) * arpEnv * 0.19

                // Master fade in / fade out
                val masterFade = when {
                    i < fadeSamples -> i.toDouble() / fadeSamples
                    i > totalSamples - fadeSamples -> (totalSamples - i).toDouble() / fadeSamples
                    else -> 1.0
                }.coerceIn(0.0, 1.0)

                val stereoPanShift = sin(2.0 * PI * 0.18 * t) * 0.15
                val leftSample = ((padLeft + bass + arpWave * (0.5 + stereoPanShift)) * masterFade)
                    .coerceIn(-0.95, 0.95)
                val rightSample = ((padRight + bass + arpWave * (0.5 - stereoPanShift)) * masterFade)
                    .coerceIn(-0.95, 0.95)

                val lInt = (leftSample * 32767.0).toInt()
                val rInt = (rightSample * 32767.0).toInt()

                buffer[bufIdx++] = (lInt and 0xFF).toByte()
                buffer[bufIdx++] = ((lInt shr 8) and 0xFF).toByte()
                buffer[bufIdx++] = (rInt and 0xFF).toByte()
                buffer[bufIdx++] = ((rInt shr 8) and 0xFF).toByte()

                if (bufIdx == buffer.size) {
                    bos.write(buffer, 0, bufIdx)
                    bufIdx = 0
                }
            }
            if (bufIdx > 0) {
                bos.write(buffer, 0, bufIdx)
            }
        }
    }

    private fun writeIntLe(bos: BufferedOutputStream, value: Int) {
        bos.write(value and 0xFF)
        bos.write((value shr 8) and 0xFF)
        bos.write((value shr 16) and 0xFF)
        bos.write((value shr 24) and 0xFF)
    }

    private fun writeShortLe(bos: BufferedOutputStream, value: Int) {
        bos.write(value and 0xFF)
        bos.write((value shr 8) and 0xFF)
    }
}
