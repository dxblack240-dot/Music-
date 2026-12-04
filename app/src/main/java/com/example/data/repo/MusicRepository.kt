package com.example.data.repo

import android.content.Context
import android.net.Uri
import com.example.data.audio.AmbientTrackSynth
import com.example.data.audio.AudioMetadataImporter
import com.example.data.audio.OnlineMusicService
import com.example.data.audio.OnlineTrackResult
import com.example.data.audio.SynthRecipe
import com.example.data.local.MusicDao
import com.example.data.model.ConnectionPreference
import com.example.data.model.EqualizerPreset
import com.example.data.model.LibrarySortMode
import com.example.data.model.LyricLine
import com.example.data.model.LyricsCodec
import com.example.data.model.PlaylistEntity
import com.example.data.model.PlaylistTrackCrossRef
import com.example.data.model.PlaylistWithTracks
import com.example.data.model.TrackEntity
import com.example.data.prefs.MusicPreferences
import com.example.data.prefs.MusicSettings
import com.example.ui.theme.MusicAccentPreset
import com.example.ui.theme.MusicThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

class MusicRepository(
    private val context: Context,
    private val dao: MusicDao,
    private val prefs: MusicPreferences
) {
    val allTracks: Flow<List<TrackEntity>> = dao.observeAllTracks()
    val favoriteTracks: Flow<List<TrackEntity>> = dao.observeFavoriteTracks()
    val recentlyPlayed: Flow<List<TrackEntity>> = dao.observeRecentlyPlayed()
    val playlistsWithTracks: Flow<List<PlaylistWithTracks>> = dao.observePlaylistsWithTracks()
    val settings: Flow<MusicSettings> = prefs.settingsFlow

    suspend fun ensureCuratedLibrarySeeded() = withContext(Dispatchers.IO) {
        if (dao.getTrackCount() > 0) return@withContext

        val now = System.currentTimeMillis()
        val specs = listOf(
            CuratedTrackSpec(
                id = "aura_midnight_echoes",
                title = "Midnight Echoes",
                artist = "Nadia Siregar",
                album = "Obsidian Sessions",
                genre = "Electronic",
                bpm = 96,
                artworkRes = "img_album_midnight_1796403661481",
                quality = "24-bit / 48 kHz Lossless",
                primaryColor = 0xFF7B4DFFL,
                secondaryColor = 0xFF1A103CL,
                favorite = true,
                recipe = SynthRecipe(
                    fileName = "midnight_echoes.wav",
                    durationSec = 34,
                    chordRootsHz = listOf(220.0, 196.0, 174.61, 164.81),
                    arpeggioIntervals = listOf(1.0, 1.25, 1.5, 1.875, 1.5, 1.25),
                    tempoBpm = 96,
                    warmth = 0.85
                ),
                lyrics = listOf(
                    LyricLine(0L, "Di balik kaca kota yang redup"),
                    LyricLine(5500L, "Lampu ungu memantul di jalan basah"),
                    LyricLine(11000L, "Detak malam berjalan pelan bersama kita"),
                    LyricLine(17000L, "Biarkan gema melodi menyapu lelahmu"),
                    LyricLine(23000L, "Hanya frekuensi tenang di ruang sunyi"),
                    LyricLine(28500L, "Sampai fajar menyapa perlahan")
                )
            ),
            CuratedTrackSpec(
                id = "aura_velvet_horizon",
                title = "Velvet Horizon",
                artist = "Raka Pratama",
                album = "Crimson Silk",
                genre = "R&B Soul",
                bpm = 84,
                artworkRes = "img_album_velvet_1796403663473",
                quality = "Hi-Res 24-bit / 96 kHz",
                primaryColor = 0xFFFA2D48L,
                secondaryColor = 0xFF3A0E1AL,
                favorite = true,
                recipe = SynthRecipe(
                    fileName = "velvet_horizon.wav",
                    durationSec = 36,
                    chordRootsHz = listOf(174.61, 164.81, 146.83, 196.0),
                    arpeggioIntervals = listOf(1.0, 1.1892, 1.4983, 1.7818),
                    tempoBpm = 84,
                    warmth = 1.0
                ),
                lyrics = listOf(
                    LyricLine(0L, "Tirai beludru menyentuh senja"),
                    LyricLine(6000L, "Nada hangat mengalir tanpa suara bising"),
                    LyricLine(12500L, "Setiap harmoni menyimpan cerita lama"),
                    LyricLine(19000L, "Dalam pelukan merah malam yang dalam"),
                    LyricLine(25500L, "Kita menari di antara bayangan cahaya"),
                    LyricLine(31000L, "Velvet horizon menanti di ujung waktu")
                )
            ),
            CuratedTrackSpec(
                id = "aura_golden_hour",
                title = "Golden Hour Prism",
                artist = "Sora & Kael",
                album = "Amber Coast",
                genre = "Acoustic Chill",
                bpm = 90,
                artworkRes = "img_album_golden_1796403662124",
                quality = "24-bit / 48 kHz Lossless",
                primaryColor = 0xFFFF9F0AL,
                secondaryColor = 0xFF4A2C0AL,
                favorite = false,
                recipe = SynthRecipe(
                    fileName = "golden_hour.wav",
                    durationSec = 34,
                    chordRootsHz = listOf(261.63, 246.94, 220.0, 196.0),
                    arpeggioIntervals = listOf(1.0, 1.25, 1.5, 2.0, 1.5, 1.25),
                    tempoBpm = 90,
                    warmth = 0.72
                ),
                lyrics = listOf(
                    LyricLine(0L, "Cahaya sore menembus kristal kaca"),
                    LyricLine(5500L, "Membias warna jingga di tepi pantai"),
                    LyricLine(11500L, "Angin laut membawa keteduhan hati"),
                    LyricLine(17500L, "Petikan senar yang tenang dan jujur"),
                    LyricLine(23500L, "Menyimpan hangat matahari di ingatan"),
                    LyricLine(29000L, "Tak perlu terburu-buru hari ini")
                )
            ),
            CuratedTrackSpec(
                id = "aura_nordic_mist",
                title = "Nordic Mist",
                artist = "Elinor Vance",
                album = "Fjord Reflections",
                genre = "Ambient",
                bpm = 74,
                artworkRes = "img_album_nordic_1796403662790",
                quality = "Spatial Audio • Lossless",
                primaryColor = 0xFF30D158L,
                secondaryColor = 0xFF0D2E28L,
                favorite = true,
                recipe = SynthRecipe(
                    fileName = "nordic_mist.wav",
                    durationSec = 38,
                    chordRootsHz = listOf(196.0, 220.0, 246.94, 164.81),
                    arpeggioIntervals = listOf(1.0, 1.5, 1.875, 2.25),
                    tempoBpm = 74,
                    warmth = 0.58
                ),
                lyrics = listOf(
                    LyricLine(0L, "Kabut pagi turun di atas danau tenang"),
                    LyricLine(6500L, "Pantulan biru memeluk pegunungan jauh"),
                    LyricLine(13000L, "Hening yang jernih menenangkan pikiran"),
                    LyricLine(19500L, "Setiap napas terasa ringan dan luas"),
                    LyricLine(26000L, "Di bawah langit utara yang lembut"),
                    LyricLine(32000L, "Fokus mengalir bagai air yang damai")
                )
            ),
            CuratedTrackSpec(
                id = "aura_obsidian_pulse",
                title = "Obsidian Pulse",
                artist = "Nadia Siregar",
                album = "Obsidian Sessions",
                genre = "Electronic",
                bpm = 112,
                artworkRes = "img_album_midnight_1796403661481",
                quality = "24-bit / 48 kHz Lossless",
                primaryColor = 0xFF9F5AFDL,
                secondaryColor = 0xFF191235L,
                favorite = false,
                recipe = SynthRecipe(
                    fileName = "obsidian_pulse.wav",
                    durationSec = 32,
                    chordRootsHz = listOf(164.81, 196.0, 220.0, 146.83),
                    arpeggioIntervals = listOf(1.0, 1.1892, 1.5, 2.0),
                    tempoBpm = 112,
                    warmth = 0.9
                ),
                lyrics = listOf(
                    LyricLine(0L, "Denyut ritme di balik sunyi studio"),
                    LyricLine(5500L, "Synth analog berputar dalam ruang gelap"),
                    LyricLine(11000L, "Energi lembut mendorong langkah maju"),
                    LyricLine(17000L, "Gelombang suara mengisi setiap sudut"),
                    LyricLine(23000L, "Fokus penuh tanpa batas waktu")
                )
            ),
            CuratedTrackSpec(
                id = "aura_amber_rain",
                title = "Amber Rain Lo-Fi",
                artist = "Sora & Kael",
                album = "Amber Coast",
                genre = "Lo-Fi Beats",
                bpm = 80,
                artworkRes = "img_album_golden_1796403662124",
                quality = "24-bit / 48 kHz Lossless",
                primaryColor = 0xFFE68A2EL,
                secondaryColor = 0xFF3B2410L,
                favorite = false,
                recipe = SynthRecipe(
                    fileName = "amber_rain.wav",
                    durationSec = 34,
                    chordRootsHz = listOf(246.94, 220.0, 196.0, 174.61),
                    arpeggioIntervals = listOf(1.0, 1.25, 1.5, 1.875),
                    tempoBpm = 80,
                    warmth = 0.95
                ),
                lyrics = listOf(
                    LyricLine(0L, "Rintik hujan sore di jendela kafe"),
                    LyricLine(6000L, "Aroma kopi hangat menemani catatan"),
                    LyricLine(12000L, "Piano elektrik berbisik pelan"),
                    LyricLine(18000L, "Waktu melambat di tengah kota ramai"),
                    LyricLine(24500L, "Ruang nyaman untuk berkarya")
                )
            ),
            CuratedTrackSpec(
                id = "aura_crimson_afterglow",
                title = "Crimson Afterglow",
                artist = "Raka Pratama",
                album = "Crimson Silk",
                genre = "R&B Soul",
                bpm = 88,
                artworkRes = "img_album_velvet_1796403663473",
                quality = "Hi-Res 24-bit / 96 kHz",
                primaryColor = 0xFFE53955L,
                secondaryColor = 0xFF2B0B14L,
                favorite = false,
                recipe = SynthRecipe(
                    fileName = "crimson_afterglow.wav",
                    durationSec = 34,
                    chordRootsHz = listOf(196.0, 174.61, 164.81, 220.0),
                    arpeggioIntervals = listOf(1.0, 1.25, 1.4983, 1.875),
                    tempoBpm = 88,
                    warmth = 0.92
                ),
                lyrics = listOf(
                    LyricLine(0L, "Sisa cahaya merah di cakrawala"),
                    LyricLine(6000L, "Bass dalam menyentuh detak jantung"),
                    LyricLine(12000L, "Malam baru saja dimulai dengan tenang"),
                    LyricLine(18500L, "Suara jernih tanpa distorsi"),
                    LyricLine(25000L, "Terhanyut dalam alunan modern")
                )
            ),
            CuratedTrackSpec(
                id = "aura_emerald_dawn",
                title = "Emerald Dawn",
                artist = "Elinor Vance",
                album = "Fjord Reflections",
                genre = "Ambient",
                bpm = 72,
                artworkRes = "img_album_nordic_1796403662790",
                quality = "Spatial Audio • Lossless",
                primaryColor = 0xFF2CC5B4L,
                secondaryColor = 0xFF0B292CL,
                favorite = false,
                recipe = SynthRecipe(
                    fileName = "emerald_dawn.wav",
                    durationSec = 36,
                    chordRootsHz = listOf(220.0, 246.94, 261.63, 196.0),
                    arpeggioIntervals = listOf(1.0, 1.5, 2.0, 2.25),
                    tempoBpm = 72,
                    warmth = 0.65
                ),
                lyrics = listOf(
                    LyricLine(0L, "Fajar zamrud menyinari permukaan air"),
                    LyricLine(6500L, "Kesegaran pagi membangunkan inspirasi"),
                    LyricLine(13000L, "Harmoni atmosferik yang seimbang"),
                    LyricLine(20000L, "Mulai harimu dengan kejernihan suara")
                )
            )
        )

        val entities = specs.mapIndexed { idx, spec ->
            val uri = AmbientTrackSynth.ensureTrackFile(context, spec.recipe)
            TrackEntity(
                id = spec.id,
                title = spec.title,
                artist = spec.artist,
                album = spec.album,
                genre = spec.genre,
                durationMs = spec.recipe.durationSec * 1000L,
                uriString = uri.toString(),
                artworkResName = spec.artworkRes,
                audioQualityLabel = spec.quality,
                bpm = spec.bpm,
                isFavorite = spec.favorite,
                playCount = if (idx < 3) 4 - idx else 0,
                lastPlayedAtMs = if (idx < 4) now - idx * 3_600_000L else 0L,
                dateAddedMs = now - idx * 60_000L,
                lyricsJson = LyricsCodec.encode(spec.lyrics),
                dominantColorArgb = spec.primaryColor,
                secondaryColorArgb = spec.secondaryColor,
                isCurated = true,
                sourceType = "LOCAL",
                isOfflineAvailable = true
            )
        }

        dao.insertTracks(entities)

        val curatedPlaylists = listOf(
            PlaylistEntity(
                id = "pl_late_night",
                name = "Late Night Focus",
                subtitle = "Elektronik tenang & atmosferik untuk fokus malam",
                coverResName = "img_album_midnight_1796403661481",
                createdAtMs = now,
                isCurated = true
            ),
            PlaylistEntity(
                id = "pl_velvet_rb",
                name = "Velvet R&B Lounge",
                subtitle = "Nuansa hangat, bass dalam, dan vokal lembut",
                coverResName = "img_album_velvet_1796403663473",
                createdAtMs = now - 1000,
                isCurated = true
            ),
            PlaylistEntity(
                id = "pl_golden_chill",
                name = "Golden Hour Chill",
                subtitle = "Akustik senja dan lo-fi untuk bersantai",
                coverResName = "img_album_golden_1796403662124",
                createdAtMs = now - 2000,
                isCurated = true
            ),
            PlaylistEntity(
                id = "pl_nordic_calm",
                name = "Nordic Spatial Calm",
                subtitle = "Audio spasial jernih untuk meditasi & istirahat",
                coverResName = "img_album_nordic_1796403662790",
                createdAtMs = now - 3000,
                isCurated = true
            )
        )
        dao.insertPlaylists(curatedPlaylists)

        val refs = listOf(
            PlaylistTrackCrossRef("pl_late_night", "aura_midnight_echoes"),
            PlaylistTrackCrossRef("pl_late_night", "aura_obsidian_pulse"),
            PlaylistTrackCrossRef("pl_late_night", "aura_nordic_mist"),
            PlaylistTrackCrossRef("pl_velvet_rb", "aura_velvet_horizon"),
            PlaylistTrackCrossRef("pl_velvet_rb", "aura_crimson_afterglow"),
            PlaylistTrackCrossRef("pl_velvet_rb", "aura_midnight_echoes"),
            PlaylistTrackCrossRef("pl_golden_chill", "aura_golden_hour"),
            PlaylistTrackCrossRef("pl_golden_chill", "aura_amber_rain"),
            PlaylistTrackCrossRef("pl_nordic_calm", "aura_nordic_mist"),
            PlaylistTrackCrossRef("pl_nordic_calm", "aura_emerald_dawn")
        )
        dao.insertPlaylistRefs(refs)
    }

    suspend fun importLocalAudioUris(
        uris: List<Uri>,
        takePersistablePermission: Boolean
    ): Result<List<TrackEntity>> = runCatching {
        val imported = AudioMetadataImporter.importAudioUris(context, uris, takePersistablePermission)
        if (imported.isNotEmpty()) {
            dao.insertTracks(imported)
        }
        imported
    }

    suspend fun importFolderTree(treeUri: Uri): Result<List<TrackEntity>> = runCatching {
        val imported = AudioMetadataImporter.importFolderTree(context, treeUri)
        if (imported.isNotEmpty()) {
            dao.insertTracks(imported)
        }
        imported
    }

    suspend fun fetchTrendingOnlineMusic(): List<OnlineTrackResult> =
        OnlineMusicService.fetchTrendingOnlineMusic()

    suspend fun searchOnlineMusic(query: String): List<OnlineTrackResult> =
        OnlineMusicService.searchOnlineMusic(query)

    suspend fun resolveYoutubeAudioStream(videoId: String): String? =
        OnlineMusicService.resolveYoutubeAudioStream(videoId)

    suspend fun downloadOnlineTrackOffline(candidate: OnlineTrackResult): Result<TrackEntity> = runCatching {
        val streamUrl = candidate.directStreamUrl
            ?: candidate.youtubeVideoId?.let { OnlineMusicService.resolveYoutubeAudioStream(it) }
            ?: error("Stream audio langsung belum tersedia untuk lagu ini. Gunakan pemutar YouTube Online.")
        val offlineTrack = OnlineMusicService.downloadTrackForOffline(context, candidate, streamUrl).getOrThrow()
        dao.insertTrack(offlineTrack)
        offlineTrack
    }

    suspend fun toggleFavorite(trackId: String, favorite: Boolean) {
        dao.setFavorite(trackId, favorite)
    }

    suspend fun recordTrackPlay(trackId: String) {
        dao.recordPlay(trackId, System.currentTimeMillis())
    }

    suspend fun deleteTrack(trackId: String) {
        dao.deleteTrack(trackId)
    }

    suspend fun createPlaylist(name: String, subtitle: String = "Playlist Pribadi"): Result<PlaylistEntity> = runCatching {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Nama playlist tidak boleh kosong." }
        val playlist = PlaylistEntity(
            id = "pl_${UUID.randomUUID()}",
            name = trimmed,
            subtitle = subtitle,
            coverResName = "img_album_velvet_1796403663473",
            createdAtMs = System.currentTimeMillis(),
            isCurated = false
        )
        dao.insertPlaylist(playlist)
        playlist
    }

    suspend fun addTrackToPlaylist(playlistId: String, trackId: String) {
        dao.insertPlaylistRefs(listOf(PlaylistTrackCrossRef(playlistId, trackId)))
    }

    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        dao.removeTrackFromPlaylist(playlistId, trackId)
    }

    suspend fun renamePlaylist(playlistId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) dao.renamePlaylist(playlistId, trimmed)
    }

    suspend fun deletePlaylist(playlistId: String) {
        dao.clearPlaylistRefs(playlistId)
        dao.deletePlaylist(playlistId)
    }

    suspend fun setThemeMode(mode: MusicThemeMode) = prefs.setThemeMode(mode)
    suspend fun setDynamicColor(enabled: Boolean) = prefs.setDynamicColor(enabled)
    suspend fun setAccentPreset(preset: MusicAccentPreset) = prefs.setAccentPreset(preset)
    suspend fun setEqPreset(preset: EqualizerPreset) = prefs.setEqPreset(preset)
    suspend fun setCustomEqBands(bandsMb: List<Int>) = prefs.setCustomEqBands(bandsMb)
    suspend fun setBassBoostStrength(strength: Int) = prefs.setBassBoostStrength(strength)
    suspend fun setPlaybackSpeed(speed: Float) = prefs.setPlaybackSpeed(speed)
    suspend fun setSortMode(mode: LibrarySortMode) = prefs.setSortMode(mode)
    suspend fun setConnectionPreference(pref: ConnectionPreference) = prefs.setConnectionPreference(pref)
    suspend fun setShowLosslessBadges(enabled: Boolean) = prefs.setShowLosslessBadges(enabled)
    suspend fun setHapticsEnabled(enabled: Boolean) = prefs.setHapticsEnabled(enabled)

    private data class CuratedTrackSpec(
        val id: String,
        val title: String,
        val artist: String,
        val album: String,
        val genre: String,
        val bpm: Int,
        val artworkRes: String,
        val quality: String,
        val primaryColor: Long,
        val secondaryColor: Long,
        val favorite: Boolean,
        val recipe: SynthRecipe,
        val lyrics: List<LyricLine>
    )
}
