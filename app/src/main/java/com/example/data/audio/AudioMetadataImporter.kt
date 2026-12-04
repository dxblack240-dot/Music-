package com.example.data.audio

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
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

    suspend fun importFolderTree(
        context: Context,
        treeUri: Uri
    ): List<TrackEntity> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val audioUris = mutableListOf<Uri>()
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        collectAudioUrisRecursive(context, treeUri, rootDocId, audioUris, maxDepth = 2, currentDepth = 0)
        importAudioUris(context, audioUris.take(60), takePersistablePermission = false)
    }

    private fun collectAudioUrisRecursive(
        context: Context,
        treeUri: Uri,
        parentDocId: String,
        out: MutableList<Uri>,
        maxDepth: Int,
        currentDepth: Int
    ) {
        if (currentDepth > maxDepth || out.size >= 60) return
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                while (cursor.moveToNext() && out.size < 60) {
                    val docId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) ?: "" else ""
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: "" else ""

                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        collectAudioUrisRecursive(context, treeUri, docId, out, maxDepth, currentDepth + 1)
                    } else if (
                        mime.startsWith("audio/") ||
                        name.endsWith(".mp3", true) ||
                        name.endsWith(".flac", true) ||
                        name.endsWith(".wav", true) ||
                        name.endsWith(".m4a", true) ||
                        name.endsWith(".ogg", true) ||
                        name.endsWith(".aac", true)
                    ) {
                        out.add(DocumentsContract.buildDocumentUriUsingTree(treeUri, docId))
                    }
                }
            }
        }
    }

    suspend fun importAudioUris(
        context: Context,
        uris: List<Uri>,
        takePersistablePermission: Boolean
    ): List<TrackEntity> = withContext(Dispatchers.IO) {
        val artDir = File(context.filesDir, "track_artworks").apply { mkdirs() }
        val localAudioDir = File(context.filesDir, "imported_audio").apply { mkdirs() }
        val result = mutableListOf<TrackEntity>()

        for (uri in uris) {
            var persistedOk = false
            if (takePersistablePermission) {
                persistedOk = runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                    true
                }.getOrDefault(false)
            }

            val id = UUID.randomUUID().toString()
            val fileName = resolveFileName(context, uri)
            val ext = fileName.substringAfterLast('.', "mp3").lowercase()

            // If URI permission isn't persistable (e.g. ACTION_VIEW or transient provider), copy locally so offline playback never breaks
            val playableUri: Uri = if (!persistedOk && uri.scheme == "content") {
                val destFile = File(localAudioDir, "local_${id}.$ext")
                val copied = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { ins ->
                        FileOutputStream(destFile).use { fos -> ins.copyTo(fos, 32 * 1024) }
                    }
                    destFile.exists() && destFile.length() > 0L
                }.getOrDefault(false)
                if (copied) Uri.fromFile(destFile) else uri
            } else {
                uri
            }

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
                retriever.setDataSource(context, playableUri)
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
                val upperExt = ext.uppercase()
                qualityLabel = when {
                    upperExt in listOf("FLAC", "WAV", "ALAC", "AIFF") -> "Hi-Res Lossless • $upperExt"
                    bitrateKbps != null && bitrateKbps > 0 -> "$upperExt • $bitrateKbps kbps"
                    else -> upperExt.ifBlank { "Audio Lokal" }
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
                    LyricLine((durationMs * 0.25).toLong(), "Memutar offline dari penyimpanan lokal"),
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
                    uriString = playableUri.toString(),
                    artworkResName = if (artworkUriString == null) "img_album_midnight_1796403661481" else null,
                    artworkUriString = artworkUriString,
                    audioQualityLabel = qualityLabel,
                    bpm = 100,
                    isFavorite = false,
                    dateAddedMs = System.currentTimeMillis(),
                    lyricsJson = defaultLyrics,
                    dominantColorArgb = dominantColor,
                    secondaryColorArgb = secondaryColor,
                    isCurated = false,
                    sourceType = "LOCAL",
                    isOfflineAvailable = true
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
