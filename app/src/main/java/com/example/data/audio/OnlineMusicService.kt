package com.example.data.audio

import android.content.Context
import android.net.Uri
import com.example.data.model.LyricLine
import com.example.data.model.LyricsCodec
import com.example.data.model.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class OnlineTrackResult(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val durationMs: Long,
    val artworkUrl: String?,
    val directStreamUrl: String?,
    val youtubeVideoId: String?,
    val sourceLabel: String, // "YouTube Music", "Streaming HD", "Preview AAC"
    val qualityLabel: String,
    val canDownloadOffline: Boolean
) {
    fun toPlayableTrackEntity(resolvedStreamUrl: String? = directStreamUrl): TrackEntity {
        val uri = resolvedStreamUrl
            ?: youtubeVideoId?.let { "https://www.youtube.com/watch?v=$it" }
            ?: ""
        val sourceType = if (youtubeVideoId != null) "YOUTUBE" else "STREAMING"
        val paletteColor = when (sourceType) {
            "YOUTUBE" -> 0xFFFF2D55L
            else -> 0xFF5E5CE6L
        }
        val lyrics = LyricsCodec.encode(
            listOf(
                LyricLine(0L, "♫ $title"),
                LyricLine((durationMs * 0.2).toLong().coerceAtLeast(3000L), "$artist • $album"),
                LyricLine((durationMs * 0.55).toLong().coerceAtLeast(8000L), "Streaming Online ($sourceLabel)")
            )
        )
        return TrackEntity(
            id = id,
            title = title,
            artist = artist,
            album = album,
            genre = genre,
            durationMs = durationMs.coerceAtLeast(30_000L),
            uriString = uri,
            artworkResName = "img_album_midnight_1796403661481",
            artworkUriString = artworkUrl,
            audioQualityLabel = qualityLabel,
            bpm = 100,
            isFavorite = false,
            dateAddedMs = System.currentTimeMillis(),
            lyricsJson = lyrics,
            dominantColorArgb = paletteColor,
            secondaryColorArgb = 0xFF1A1229L,
            isCurated = false,
            sourceType = sourceType,
            externalVideoId = youtubeVideoId,
            isOfflineAvailable = false
        )
    }
}

object OnlineMusicService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(9, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val pipedInstances = listOf(
        "https://pipedapi.kavin.rocks",
        "https://pipedapi.tokhmi.xyz",
        "https://pipedapi.adminforge.de",
        "https://api.piped.private.coffee"
    )

    private val invidiousInstances = listOf(
        "https://inv.nadeko.net",
        "https://yewtu.be",
        "https://invidious.nerdvpn.de"
    )

    private var cachedAudiusHost: String? = null

    fun extractYoutubeVideoId(input: String): String? {
        val trimmed = input.trim()
        val patterns = listOf(
            Regex("""(?:youtube\.com/watch\?v=|music\.youtube\.com/watch\?v=)([a-zA-Z0-9_-]{11})"""),
            Regex("""youtu\.be/([a-zA-Z0-9_-]{11})"""),
            Regex("""youtube\.com/shorts/([a-zA-Z0-9_-]{11})""")
        )
        for (regex in patterns) {
            val m = regex.find(trimmed)
            if (m != null) return m.groupValues[1]
        }
        return null
    }

    suspend fun fetchTrendingOnlineMusic(): List<OnlineTrackResult> = withContext(Dispatchers.IO) {
        coroutineScope {
            val audiusDeferred = async { fetchAudiusTrending() }
            val ytDeferred = async { searchYoutubeMusic("Top Hits Indonesia Pop Acoustic") }
            val ytList = ytDeferred.await()
            val audiusList = audiusDeferred.await()
            (ytList.take(8) + audiusList.take(8)).distinctBy { it.title.lowercase() + it.artist.lowercase() }
        }
    }

    suspend fun searchOnlineMusic(query: String): List<OnlineTrackResult> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()

        // Direct YouTube link paste support
        extractYoutubeVideoId(trimmed)?.let { videoId ->
            val direct = fetchYoutubeOEmbedTrack(videoId)
            return@withContext listOf(direct)
        }

        coroutineScope {
            val ytDeferred = async { searchYoutubeMusic(trimmed) }
            val audiusDeferred = async { searchAudius(trimmed) }
            val itunesDeferred = async { searchItunes(trimmed) }

            val yt = ytDeferred.await()
            val audius = audiusDeferred.await()
            val itunes = itunesDeferred.await()

            (yt.take(10) + audius.take(8) + itunes.take(8))
                .distinctBy { "${it.title.lowercase()}_${it.artist.lowercase()}_${it.sourceLabel}" }
        }
    }

    suspend fun resolveYoutubeAudioStream(videoId: String): String? = withContext(Dispatchers.IO) {
        // 1. Try Piped instances
        for (base in pipedInstances) {
            val url = "$base/streams/$videoId"
            val body = httpGet(url) ?: continue
            val resolved = runCatching {
                val obj = JSONObject(body)
                val streams = obj.optJSONArray("audioStreams") ?: JSONArray()
                var bestUrl: String? = null
                var bestBitrate = -1
                for (i in 0 until streams.length()) {
                    val s = streams.optJSONObject(i) ?: continue
                    val streamUrl = s.optString("url")
                    val mime = s.optString("mimeType")
                    val bitrate = s.optInt("bitrate", 0)
                    if (streamUrl.startsWith("https://") && (mime.contains("mp4") || mime.contains("m4a") || mime.contains("audio"))) {
                        if (bitrate > bestBitrate) {
                            bestBitrate = bitrate
                            bestUrl = streamUrl
                        }
                    }
                }
                bestUrl
            }.getOrNull()
            if (!resolved.isNullOrBlank()) return@withContext resolved
        }

        // 2. Try Invidious instances
        for (base in invidiousInstances) {
            val url = "$base/api/v1/videos/$videoId"
            val body = httpGet(url) ?: continue
            val resolved = runCatching {
                val obj = JSONObject(body)
                val formats = obj.optJSONArray("adaptiveFormats") ?: JSONArray()
                var bestUrl: String? = null
                var bestBitrate = -1
                for (i in 0 until formats.length()) {
                    val f = formats.optJSONObject(i) ?: continue
                    val type = f.optString("type")
                    val streamUrl = f.optString("url")
                    val bitrate = f.optInt("bitrate", 0)
                    if (type.startsWith("audio/") && streamUrl.startsWith("https://") && bitrate > bestBitrate) {
                        bestBitrate = bitrate
                        bestUrl = streamUrl
                    }
                }
                bestUrl
            }.getOrNull()
            if (!resolved.isNullOrBlank()) return@withContext resolved
        }

        null
    }

    suspend fun downloadTrackForOffline(
        context: Context,
        candidate: OnlineTrackResult,
        resolvedStreamUrl: String
    ): Result<TrackEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val offlineDir = File(context.filesDir, "offline_music").apply { mkdirs() }
            val artDir = File(context.filesDir, "track_artworks").apply { mkdirs() }

            val safeId = candidate.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val audioFile = File(offlineDir, "$safeId.audio")

            val req = Request.Builder()
                .url(resolvedStreamUrl)
                .header("User-Agent", "Mozilla/5.0 (Android 14) AuraMusic/1.0")
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Gagal mengunduh audio (HTTP ${resp.code})")
                val bodyStream = resp.body?.byteStream() ?: error("Stream audio kosong")
                FileOutputStream(audioFile).use { fos ->
                    bodyStream.copyTo(fos, bufferSize = 32 * 1024)
                }
            }
            if (audioFile.length() < 4096L) {
                audioFile.delete()
                error("File unduhan tidak valid.")
            }

            var localArtUri: String? = null
            if (!candidate.artworkUrl.isNullOrBlank()) {
                runCatching {
                    val artReq = Request.Builder().url(candidate.artworkUrl).build()
                    client.newCall(artReq).execute().use { artResp ->
                        if (artResp.isSuccessful) {
                            val artFile = File(artDir, "art_$safeId.jpg")
                            artResp.body?.byteStream()?.use { ins ->
                                FileOutputStream(artFile).use { fos -> ins.copyTo(fos) }
                            }
                            localArtUri = Uri.fromFile(artFile).toString()
                        }
                    }
                }
            }

            candidate.toPlayableTrackEntity(Uri.fromFile(audioFile).toString()).copy(
                id = "offline_$safeId",
                uriString = Uri.fromFile(audioFile).toString(),
                artworkUriString = localArtUri ?: candidate.artworkUrl,
                audioQualityLabel = "Offline • ${candidate.qualityLabel}",
                sourceType = "LOCAL",
                isOfflineAvailable = true,
                dateAddedMs = System.currentTimeMillis()
            )
        }
    }

    private fun fetchYoutubeOEmbedTrack(videoId: String): OnlineTrackResult {
        val oembedUrl = "https://www.youtube.com/oembed?url=https://www.youtube.com/watch?v=$videoId&format=json"
        val jsonStr = httpGet(oembedUrl)
        val obj = jsonStr?.let { runCatching { JSONObject(it) }.getOrNull() }
        val title = obj?.optString("title")?.takeIf { it.isNotBlank() } ?: "YouTube Track ($videoId)"
        val author = obj?.optString("author_name")?.takeIf { it.isNotBlank() } ?: "YouTube Music"
        val thumb = obj?.optString("thumbnail_url")?.takeIf { it.isNotBlank() }
            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        return OnlineTrackResult(
            id = "yt_$videoId",
            title = title,
            artist = author,
            album = "YouTube Music",
            genre = "YouTube",
            durationMs = 210_000L,
            artworkUrl = thumb,
            directStreamUrl = null,
            youtubeVideoId = videoId,
            sourceLabel = "YouTube Music",
            qualityLabel = "YouTube Audio",
            canDownloadOffline = true
        )
    }

    private fun searchYoutubeMusic(query: String): List<OnlineTrackResult> {
        val encoded = URLEncoder.encode(query, "UTF-8")

        // 1. Try Piped music_songs API
        for (base in pipedInstances) {
            val body = httpGet("$base/search?q=$encoded&filter=music_songs") ?: continue
            val parsed = parsePipedSearch(body)
            if (parsed.isNotEmpty()) return parsed
        }

        // 2. Try Invidious API
        for (base in invidiousInstances) {
            val body = httpGet("$base/api/v1/search?q=$encoded&type=video") ?: continue
            val parsed = parseInvidiousSearch(body)
            if (parsed.isNotEmpty()) return parsed
        }

        // 3. Fallback: YouTube public search HTML ytInitialData parser
        return searchYoutubeHtml(encoded)
    }

    private fun parsePipedSearch(jsonBody: String): List<OnlineTrackResult> {
        return runCatching {
            val root = JSONObject(jsonBody)
            val items = root.optJSONArray("items") ?: return emptyList()
            val out = mutableListOf<OnlineTrackResult>()
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val urlPath = item.optString("url")
                val videoId = urlPath.substringAfter("v=").substringBefore("&").takeIf { it.length == 11 }
                    ?: continue
                val title = item.optString("title").takeIf { it.isNotBlank() } ?: continue
                val artist = item.optString("uploaderName").ifBlank { "YouTube Music" }
                val durationSec = item.optLong("duration", 180L).coerceAtLeast(15L)
                val thumb = item.optString("thumbnail").takeIf { it.startsWith("https://") }
                    ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
                out.add(
                    OnlineTrackResult(
                        id = "yt_$videoId",
                        title = title,
                        artist = artist,
                        album = "YouTube Music",
                        genre = "YouTube",
                        durationMs = durationSec * 1000L,
                        artworkUrl = thumb,
                        directStreamUrl = null,
                        youtubeVideoId = videoId,
                        sourceLabel = "YouTube Music",
                        qualityLabel = "YouTube Stream",
                        canDownloadOffline = true
                    )
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun parseInvidiousSearch(jsonBody: String): List<OnlineTrackResult> {
        return runCatching {
            val items = JSONArray(jsonBody)
            val out = mutableListOf<OnlineTrackResult>()
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val videoId = item.optString("videoId").takeIf { it.length == 11 } ?: continue
                val title = item.optString("title").takeIf { it.isNotBlank() } ?: continue
                val author = item.optString("author").ifBlank { "YouTube" }
                val lengthSec = item.optLong("lengthSeconds", 180L).coerceAtLeast(15L)
                out.add(
                    OnlineTrackResult(
                        id = "yt_$videoId",
                        title = title,
                        artist = author,
                        album = "YouTube Music",
                        genre = "YouTube",
                        durationMs = lengthSec * 1000L,
                        artworkUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                        directStreamUrl = null,
                        youtubeVideoId = videoId,
                        sourceLabel = "YouTube Music",
                        qualityLabel = "YouTube Stream",
                        canDownloadOffline = true
                    )
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun searchYoutubeHtml(encodedQuery: String): List<OnlineTrackResult> {
        val html = httpGet("https://www.youtube.com/results?search_query=$encodedQuery") ?: return emptyList()
        return runCatching {
            val marker = "var ytInitialData = "
            val start = html.indexOf(marker)
            if (start < 0) return emptyList()
            val jsonStart = start + marker.length
            val end = html.indexOf(";</script>", jsonStart)
            if (end <= jsonStart) return emptyList()
            val rawJson = html.substring(jsonStart, end)
            val root = JSONObject(rawJson)
            val sectionList = root
                .getJSONObject("contents")
                .getJSONObject("twoColumnSearchResultsRenderer")
                .getJSONObject("primaryContents")
                .getJSONObject("sectionListRenderer")
                .getJSONArray("contents")

            val results = mutableListOf<OnlineTrackResult>()
            for (s in 0 until sectionList.length()) {
                val itemSection = sectionList.optJSONObject(s)?.optJSONObject("itemSectionRenderer") ?: continue
                val contents = itemSection.optJSONArray("contents") ?: continue
                for (i in 0 until contents.length()) {
                    val vr = contents.optJSONObject(i)?.optJSONObject("videoRenderer") ?: continue
                    val videoId = vr.optString("videoId").takeIf { it.length == 11 } ?: continue
                    val title = vr.optJSONObject("title")
                        ?.optJSONArray("runs")
                        ?.optJSONObject(0)
                        ?.optString("text")
                        ?.takeIf { it.isNotBlank() } ?: continue
                    val artist = vr.optJSONObject("ownerText")
                        ?.optJSONArray("runs")
                        ?.optJSONObject(0)
                        ?.optString("text")
                        ?: "YouTube Music"
                    val durText = vr.optJSONObject("lengthText")?.optString("simpleText") ?: "3:15"
                    val durMs = parseColonDurationMs(durText)
                    results.add(
                        OnlineTrackResult(
                            id = "yt_$videoId",
                            title = title,
                            artist = artist,
                            album = "YouTube Music",
                            genre = "YouTube",
                            durationMs = durMs,
                            artworkUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                            directStreamUrl = null,
                            youtubeVideoId = videoId,
                            sourceLabel = "YouTube Music",
                            qualityLabel = "YouTube Video/Audio",
                            canDownloadOffline = true
                        )
                    )
                    if (results.size >= 10) return@runCatching results
                }
            }
            results
        }.getOrDefault(emptyList())
    }

    private fun fetchAudiusHost(): String? {
        cachedAudiusHost?.let { return it }
        val body = httpGet("https://api.audius.co") ?: return null
        return runCatching {
            val arr = JSONObject(body).optJSONArray("data") ?: return null
            val host = arr.optString(0).takeIf { it.startsWith("https://") }
            if (host != null) cachedAudiusHost = host
            host
        }.getOrNull()
    }

    private fun fetchAudiusTrending(): List<OnlineTrackResult> {
        val host = fetchAudiusHost() ?: return emptyList()
        val body = httpGet("$host/v1/tracks/trending?app_name=AuraMusic") ?: return emptyList()
        return parseAudiusTracks(host, body)
    }

    private fun searchAudius(query: String): List<OnlineTrackResult> {
        val host = fetchAudiusHost() ?: return emptyList()
        val encoded = URLEncoder.encode(query, "UTF-8")
        val body = httpGet("$host/v1/tracks/search?query=$encoded&app_name=AuraMusic") ?: return emptyList()
        return parseAudiusTracks(host, body)
    }

    private fun parseAudiusTracks(host: String, jsonBody: String): List<OnlineTrackResult> {
        return runCatching {
            val data = JSONObject(jsonBody).optJSONArray("data") ?: return emptyList()
            val out = mutableListOf<OnlineTrackResult>()
            for (i in 0 until data.length().coerceAtMost(12)) {
                val obj = data.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val title = obj.optString("title").takeIf { it.isNotBlank() } ?: continue
                val artist = obj.optJSONObject("user")?.optString("name")?.ifBlank { "Artist" } ?: "Artist"
                val genre = obj.optString("genre").ifBlank { "Streaming" }
                val durSec = obj.optLong("duration", 180L).coerceAtLeast(15L)
                val artObj = obj.optJSONObject("artwork")
                val artUrl = artObj?.optString("480x480")?.takeIf { it.startsWith("https://") }
                    ?: artObj?.optString("150x150")?.takeIf { it.startsWith("https://") }
                val streamUrl = "$host/v1/tracks/$id/stream?app_name=AuraMusic"

                out.add(
                    OnlineTrackResult(
                        id = "aud_$id",
                        title = title,
                        artist = artist,
                        album = genre,
                        genre = genre,
                        durationMs = durSec * 1000L,
                        artworkUrl = artUrl,
                        directStreamUrl = streamUrl,
                        youtubeVideoId = null,
                        sourceLabel = "Streaming HD",
                        qualityLabel = "320 kbps MP3",
                        canDownloadOffline = true
                    )
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun searchItunes(query: String): List<OnlineTrackResult> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val body = httpGet("https://itunes.apple.com/search?term=$encoded&media=music&limit=10") ?: return emptyList()
        return runCatching {
            val results = JSONObject(body).optJSONArray("results") ?: return emptyList()
            val out = mutableListOf<OnlineTrackResult>()
            for (i in 0 until results.length()) {
                val obj = results.optJSONObject(i) ?: continue
                val trackId = obj.optLong("trackId", 0L).takeIf { it > 0L } ?: continue
                val title = obj.optString("trackName").takeIf { it.isNotBlank() } ?: continue
                val artist = obj.optString("artistName").ifBlank { "Artist" }
                val album = obj.optString("collectionName").ifBlank { "Single" }
                val genre = obj.optString("primaryGenreName").ifBlank { "Pop" }
                val previewUrl = obj.optString("previewUrl").takeIf { it.startsWith("https://") } ?: continue
                val art = obj.optString("artworkUrl100").replace("100x100bb", "500x500bb")
                out.add(
                    OnlineTrackResult(
                        id = "itunes_$trackId",
                        title = title,
                        artist = artist,
                        album = album,
                        genre = genre,
                        durationMs = 30_000L,
                        artworkUrl = art.takeIf { it.startsWith("https://") },
                        directStreamUrl = previewUrl,
                        youtubeVideoId = null,
                        sourceLabel = "Preview AAC",
                        qualityLabel = "256 kbps AAC",
                        canDownloadOffline = true
                    )
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun parseColonDurationMs(text: String): Long {
        val parts = text.trim().split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> (parts[0] * 60 + parts[1]) * 1000L
            3 -> (parts[0] * 3600 + parts[1] * 60 + parts[2]) * 1000L
            else -> 195_000L
        }
    }

    private fun httpGet(url: String): String? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body?.string()
            }
        }.getOrNull()
    }
}
