package com.example.data.audio

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.LyricLine
import com.example.data.model.LyricsCodec
import com.example.data.model.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object AudioMetadataImporter {

    suspend fun importAudioUris(
        context: Context,
        uris: List<Uri>,
        takePersistablePermission: Boolean
    ): List<TrackEntity> = withContext(Dispatchers.IO) {
        val artDir = File(context.filesDir, "track_artworks").apply { mkdirs() }
        val result = mutableListOf<TrackEntity>()

        for (uri in uris) {
            if (takePersistablePermission) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }

            val id = UUID.randomUUID().toString()
            val fileName = resolveFileName(context, uri)
            val retriever = MediaMetadataRetriever()
            var title = fileName.substringBeforeLast('.').ifBlank { "Lagu Lokal" }
            var artist = "Artis Tidak Diketahui"
            var album = "Pustaka Perangkat"
            var genre = "Lokal"
            var durationMs = 180_000L
            var qualityLabel = "Audio Lokal"
            var artworkUriString: String? = null
            var dominantColor = 0xFFFA2D48L
            var secondaryColor = 0xFF282046L

            runCatching {
                retriever.setDataSource(context, uri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    ?.takeIf { it.isNotBlank() }?.let { title = it.trim() }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?.takeIf { it.isNotBlank() }?.let { artist = it.trim() }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                    ?.takeIf { it.isNotBlank() }?.let { album = it.trim() }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                    ?.takeIf { it.isNotBlank() }?.let { genre = it.trim() }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()?.takeIf { it > 0L }?.let { durationMs = it }

                val bitrateKbps = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                    ?.toIntOrNull()?.div(1000)
                val ext = fileName.substringAfterLast('.', "").uppercase()
                qualityLabel = when {
                    ext in listOf("FLAC", "WAV", "ALAC", "AIFF") -> "Hi-Res Lossless • $ext"
                    bitrateKbps != null && bitrateKbps > 0 -> "${ext.ifBlank { "Audio" }} • $bitrateKbps kbps"
                    else -> ext.ifBlank { "Audio Lokal" }
                }

                val embedded = retriever.embeddedPicture
                if (embedded != null && embedded.isNotEmpty()) {
                    val bmp = BitmapFactory.decodeByteArray(embedded, 0, embedded.size)
                    if (bmp != null) {
                        val artFile = File(artDir, "art_$id.jpg")
                        FileOutputStream(artFile).use { fos ->
                            bmp.compress(Bitmap.CompressFormat.JPEG, 88, fos)
                        }
                        artworkUriString = Uri.fromFile(artFile).toString()
                        val palette = extractDominantColors(bmp)
                        dominantColor = palette.first
                        secondaryColor = palette.second
                        bmp.recycle()
                    }
                }
            }
            runCatching { retriever.release() }

            val defaultLyrics = LyricsCodec.encode(
                listOf(
                    LyricLine(0L, "♫ $title — $artist"),
                    LyricLine((durationMs * 0.25).toLong(), "Menikmati audio dari pustaka lokal Anda"),
                    LyricLine((durationMs * 0.6).toLong(), "$album • $qualityLabel")
                )
            )

            result.add(
                TrackEntity(
                    id = id,
                    title = title,
                    artist = artist,
                    album = album,
                    genre = genre,
                    durationMs = durationMs,
                    uriString = uri.toString(),
                    artworkResName = if (artworkUriString == null) "img_album_midnight_1796403661481" else null,
                    artworkUriString = artworkUriString,
                    audioQualityLabel = qualityLabel,
                    bpm = 100,
                    isFavorite = false,
                    dateAddedMs = System.currentTimeMillis(),
                    lyricsJson = defaultLyrics,
                    dominantColorArgb = dominantColor,
                    secondaryColorArgb = secondaryColor,
                    isCurated = false
                )
            )
        }
        result
    }

    private fun resolveFileName(context: Context, uri: Uri): String {
        if (uri.scheme == "content") {
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (idx >= 0) return cursor.getString(idx) ?: "audio.mp3"
                        }
                    }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "audio.mp3"
    }

    private fun extractDominantColors(bitmap: Bitmap): Pair<Long, Long> {
        val scaled = Bitmap.createScaledBitmap(bitmap, 16, 16, true)
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0
        for (y in 0 until 16) {
            for (x in 0 until 16) {
                val px = scaled.getPixel(x, y)
                rSum += Color.red(px)
                gSum += Color.green(px)
                bSum += Color.blue(px)
                count++
            }
        }
        scaled.recycle()
        val r = (rSum / count).toInt().coerceIn(24, 235)
        val g = (gSum / count).toInt().coerceIn(24, 235)
        val b = (bSum / count).toInt().coerceIn(24, 235)
        val primary = (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
        val sr = (r * 0.45f).toInt().coerceIn(14, 140)
        val sg = (g * 0.45f).toInt().coerceIn(14, 140)
        val sb = (b * 0.55f).toInt().coerceIn(18, 160)
        val secondary = (0xFFL shl 24) or (sr.toLong() shl 16) or (sg.toLong() shl 8) or sb.toLong()
        return primary to secondary
    }
}
