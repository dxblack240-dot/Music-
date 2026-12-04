package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.audio.AuraPlayerController
import com.example.data.audio.NetworkMonitor
import com.example.data.audio.OnlineTrackResult
import com.example.data.model.ConnectionPreference
import com.example.data.model.EqualizerPreset
import com.example.data.model.LibrarySortMode
import com.example.data.model.PlaylistWithTracks
import com.example.data.model.RepeatMode
import com.example.data.model.TrackEntity
import com.example.data.prefs.MusicSettings
import com.example.data.repo.MusicRepository
import com.example.ui.theme.MusicAccentPreset
import com.example.ui.theme.MusicThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MusicViewModel(
    private val repository: MusicRepository,
    private val player: AuraPlayerController,
    private val networkMonitor: NetworkMonitor,
    private val externalPlaybackErrors: SharedFlow<String>? = null
) : ViewModel() {

    val allTracks: StateFlow<List<TrackEntity>> = repository.allTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteTracks: StateFlow<List<TrackEntity>> = repository.favoriteTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyPlayed: StateFlow<List<TrackEntity>> = repository.recentlyPlayed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<PlaylistWithTracks>> = repository.playlistsWithTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<MusicSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MusicSettings())

    val isNetworkConnected: StateFlow<Boolean> = networkMonitor.isConnected

    val isOnlineMode: StateFlow<Boolean> = combine(isNetworkConnected, settings) { netOk, prefs ->
        when (prefs.connectionPreference) {
            ConnectionPreference.AUTO -> netOk
            ConnectionPreference.ONLINE -> netOk
            ConnectionPreference.OFFLINE -> false
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val sortedTracks: StateFlow<List<TrackEntity>> = combine(allTracks, settings) { tracks, prefs ->
        when (prefs.sortMode) {
            LibrarySortMode.RECENT -> tracks.sortedByDescending { it.dateAddedMs }
            LibrarySortMode.TITLE -> tracks.sortedBy { it.title.lowercase() }
            LibrarySortMode.ARTIST -> tracks.sortedBy { it.artist.lowercase() }
            LibrarySortMode.MOST_PLAYED -> tracks.sortedByDescending { it.playCount }
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedGenreFilter = MutableStateFlow<String?>(null)
    val selectedGenreFilter: StateFlow<String?> = _selectedGenreFilter.asStateFlow()

    val searchResults: StateFlow<List<TrackEntity>> = combine(
        allTracks,
        searchQuery,
        selectedGenreFilter
    ) { tracks, query, genre ->
        val q = query.trim().lowercase()
        tracks.filter { track ->
            val matchesGenre = genre == null || track.genre.equals(genre, ignoreCase = true)
            val matchesQuery = q.isEmpty() ||
                track.title.lowercase().contains(q) ||
                track.artist.lowercase().contains(q) ||
                track.album.lowercase().contains(q) ||
                track.genre.lowercase().contains(q)
            matchesGenre && matchesQuery
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Online YouTube & Streaming state
    private val _onlineTrending = MutableStateFlow<List<OnlineTrackResult>>(emptyList())
    val onlineTrending: StateFlow<List<OnlineTrackResult>> = _onlineTrending.asStateFlow()

    private val _onlineSearchResults = MutableStateFlow<List<OnlineTrackResult>>(emptyList())
    val onlineSearchResults: StateFlow<List<OnlineTrackResult>> = _onlineSearchResults.asStateFlow()

    private val _isLoadingOnlineTrending = MutableStateFlow(false)
    val isLoadingOnlineTrending: StateFlow<Boolean> = _isLoadingOnlineTrending.asStateFlow()

    private val _isSearchingOnline = MutableStateFlow(false)
    val isSearchingOnline: StateFlow<Boolean> = _isSearchingOnline.asStateFlow()

    private val _resolvingOnlineId = MutableStateFlow<String?>(null)
    val resolvingOnlineId: StateFlow<String?> = _resolvingOnlineId.asStateFlow()

    private val _downloadingOnlineId = MutableStateFlow<String?>(null)
    val downloadingOnlineId: StateFlow<String?> = _downloadingOnlineId.asStateFlow()

    private val _youtubeEmbedPlayerCandidate = MutableStateFlow<OnlineTrackResult?>(null)
    val youtubeEmbedPlayerCandidate: StateFlow<OnlineTrackResult?> = _youtubeEmbedPlayerCandidate.asStateFlow()

    // Playback state from controller
    val currentTrack: StateFlow<TrackEntity?> = player.currentTrack
    val isPlaying: StateFlow<Boolean> = player.isPlaying
    val positionMs: StateFlow<Long> = player.positionMs
    val durationMs: StateFlow<Long> = player.durationMs
    val queue: StateFlow<List<TrackEntity>> = player.queue
    val currentQueueIndex: StateFlow<Int> = player.currentIndex
    val shuffleEnabled: StateFlow<Boolean> = player.shuffleEnabled
    val repeatMode: StateFlow<RepeatMode> = player.repeatMode
    val playbackSpeed: StateFlow<Float> = player.playbackSpeed
    val sleepTimerRemainingSec: StateFlow<Int?> = player.sleepTimerRemainingSec
    val sleepAfterCurrentTrack: StateFlow<Boolean> = player.sleepAfterCurrentTrack
    val spectrumBars: StateFlow<List<Float>> = player.spectrumBars

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var onlineSearchJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureCuratedLibrarySeeded()
        }
        viewModelScope.launch {
            allTracks.collect { tracks ->
                if (tracks.isNotEmpty()) {
                    player.seedInitialQueueIfIdle(tracks)
                    val cur = player.currentTrack.value
                    if (cur != null) {
                        tracks.firstOrNull { it.id == cur.id }?.let { updated ->
                            player.refreshTrackMetadataInQueue(updated)
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            settings.collect { prefs ->
                player.applyEqualizerSettings(prefs.eqBandsMb, prefs.bassBoostStrength)
                player.setPlaybackSpeed(prefs.playbackSpeed)
            }
        }
        viewModelScope.launch {
            isOnlineMode.collect { online ->
                if (online && _onlineTrending.value.isEmpty()) {
                    loadOnlineTrending()
                }
            }
        }
        externalPlaybackErrors?.let { errFlow ->
            viewModelScope.launch {
                errFlow.collect { msg -> _messages.tryEmit(msg) }
            }
        }
    }

    fun loadOnlineTrending(force: Boolean = false) {
        if (!isOnlineMode.value) return
        if (!force && _onlineTrending.value.isNotEmpty()) return
        if (_isLoadingOnlineTrending.value) return
        viewModelScope.launch {
            _isLoadingOnlineTrending.value = true
            val results = repository.fetchTrendingOnlineMusic()
            _onlineTrending.value = results
            _isLoadingOnlineTrending.value = false
        }
    }

    fun playTrack(track: TrackEntity, list: List<TrackEntity> = sortedTracks.value) {
        if (!track.isOfflineAvailable && !isOnlineMode.value) {
            _messages.tryEmit("Sedang offline. Putar lagu lokal atau unduh lagu ini saat terhubung internet.")
            return
        }
        val targetList = if (list.any { it.id == track.id }) list else listOf(track)
        val startIdx = targetList.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        player.setQueueAndPlay(targetList, startIdx, autoPlay = true)
    }

    fun playOnlineResult(candidate: OnlineTrackResult) {
        if (!isOnlineMode.value) {
            _messages.tryEmit("Mode Offline aktif. Aktifkan internet atau pindah ke Mode Online untuk memutar YouTube/Streaming.")
            return
        }
        viewModelScope.launch {
            _resolvingOnlineId.value = candidate.id
            val directUrl = candidate.directStreamUrl
                ?: candidate.youtubeVideoId?.let { repository.resolveYoutubeAudioStream(it) }

            _resolvingOnlineId.value = null

            if (!directUrl.isNullOrBlank()) {
                val track = candidate.toPlayableTrackEntity(directUrl)
                player.setQueueAndPlay(listOf(track) + sortedTracks.value.take(10), 0, autoPlay = true)
            } else if (candidate.youtubeVideoId != null) {
                // Fallback gracefully to integrated YouTube In-App Embed Player
                player.pause()
                _youtubeEmbedPlayerCandidate.value = candidate
            } else {
                _messages.tryEmit("Stream audio untuk \"${candidate.title}\" sedang tidak tersedia.")
            }
        }
    }

    fun dismissYoutubeEmbedPlayer() {
        _youtubeEmbedPlayerCandidate.value = null
    }

    fun downloadOnlineTrackOffline(candidate: OnlineTrackResult) {
        if (!isOnlineMode.value) {
            _messages.tryEmit("Butuh koneksi internet untuk mengunduh lagu ke penyimpanan offline.")
            return
        }
        if (_downloadingOnlineId.value != null) return
        viewModelScope.launch {
            _downloadingOnlineId.value = candidate.id
            repository.downloadOnlineTrackOffline(candidate)
                .onSuccess { savedTrack ->
                    _messages.tryEmit("\"${savedTrack.title}\" tersimpan untuk diputar offline")
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Gagal menyimpan lagu untuk offline")
                }
            _downloadingOnlineId.value = null
        }
    }

    fun playList(tracks: List<TrackEntity>, shuffle: Boolean = false) {
        val playable = if (isOnlineMode.value) tracks else tracks.filter { it.isOfflineAvailable }
        if (playable.isEmpty()) {
            _messages.tryEmit("Tidak ada lagu offline yang tersedia di daftar ini.")
            return
        }
        val finalQueue = if (shuffle) playable.shuffled() else playable
        player.setQueueAndPlay(finalQueue, 0, autoPlay = true)
    }

    fun togglePlayPause() = player.playOrPause()
    fun skipNext() = player.skipNext()
    fun skipPrevious() = player.skipPrevious()
    fun seekTo(ms: Long) = player.seekTo(ms)
    fun toggleShuffle() = player.toggleShuffle()
    fun cycleRepeatMode() = player.cycleRepeatMode()
    fun jumpToQueueIndex(index: Int) = player.jumpToQueueIndex(index)
    fun removeFromQueue(index: Int) = player.removeFromQueue(index)

    fun playNext(track: TrackEntity) {
        player.addToQueueNext(track)
        _messages.tryEmit("\"${track.title}\" akan diputar berikutnya")
    }

    fun setSleepTimer(minutes: Int) {
        player.setSleepTimer(minutes)
        val msg = when {
            minutes == 0 -> "Timer tidur dinonaktifkan"
            minutes < 0 -> "Musik akan berhenti setelah lagu ini selesai"
            else -> "Timer tidur diatur ke $minutes menit"
        }
        _messages.tryEmit(msg)
    }

    fun toggleFavorite(track: TrackEntity) {
        viewModelScope.launch {
            val next = !track.isFavorite
            repository.toggleFavorite(track.id, next)
            _messages.tryEmit(
                if (next) "Ditambahkan ke Lagu Favorit" else "Dihapus dari Lagu Favorit"
            )
        }
    }

    fun importLocalAudio(uris: List<Uri>, takePersistablePermission: Boolean) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            repository.importLocalAudioUris(uris, takePersistablePermission)
                .onSuccess { imported ->
                    if (imported.isNotEmpty()) {
                        _messages.tryEmit("${imported.size} lagu lokal berhasil diimpor (Offline siap)")
                        player.setQueueAndPlay(imported + sortedTracks.value, 0, autoPlay = true)
                    }
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Gagal mengimpor file audio")
                }
        }
    }

    fun importLocalFolderTree(treeUri: Uri) {
        viewModelScope.launch {
            _messages.tryEmit("Memindai folder audio lokal...")
            repository.importFolderTree(treeUri)
                .onSuccess { imported ->
                    if (imported.isNotEmpty()) {
                        _messages.tryEmit("${imported.size} lagu dari folder berhasil ditambahkan ke Pustaka")
                    } else {
                        _messages.tryEmit("Tidak ditemukan file audio (MP3/FLAC/M4A/WAV) di folder tersebut.")
                    }
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Gagal memindai folder audio")
                }
        }
    }

    fun deleteTrack(track: TrackEntity) {
        viewModelScope.launch {
            player.removeTrackByIdFromQueue(track.id)
            repository.deleteTrack(track.id)
            _messages.tryEmit("\"${track.title}\" dihapus dari pustaka")
        }
    }

    fun createPlaylist(name: String, initialTrackId: String? = null) {
        viewModelScope.launch {
            repository.createPlaylist(name)
                .onSuccess { playlist ->
                    if (initialTrackId != null) {
                        repository.addTrackToPlaylist(playlist.id, initialTrackId)
                    }
                    _messages.tryEmit("Playlist \"${playlist.name}\" dibuat")
                }
                .onFailure {
                    _messages.tryEmit(it.localizedMessage ?: "Gagal membuat playlist")
                }
        }
    }

    fun addTrackToPlaylist(playlistId: String, playlistName: String, trackId: String) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, trackId)
            _messages.tryEmit("Ditambahkan ke $playlistName")
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
            _messages.tryEmit("Lagu dihapus dari playlist")
        }
    }

    fun renamePlaylist(playlistId: String, newName: String) {
        viewModelScope.launch {
            repository.renamePlaylist(playlistId, newName)
            _messages.tryEmit("Nama playlist diperbarui")
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            _messages.tryEmit("Playlist dihapus")
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        onlineSearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2 || !isOnlineMode.value) {
            if (trimmed.isEmpty()) _onlineSearchResults.value = emptyList()
            _isSearchingOnline.value = false
            return
        }
        onlineSearchJob = viewModelScope.launch {
            delay(450L)
            _isSearchingOnline.value = true
            _onlineSearchResults.value = repository.searchOnlineMusic(trimmed)
            _isSearchingOnline.value = false
        }
    }

    fun searchOnlineNow(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        if (!isOnlineMode.value) {
            _messages.tryEmit("Anda sedang Offline. Hubungkan internet untuk mencari musik YouTube & Streaming.")
            return
        }
        onlineSearchJob?.cancel()
        onlineSearchJob = viewModelScope.launch {
            _isSearchingOnline.value = true
            _onlineSearchResults.value = repository.searchOnlineMusic(trimmed)
            _isSearchingOnline.value = false
        }
    }

    fun selectGenreFilter(genre: String?) {
        _selectedGenreFilter.value = genre
    }

    fun toggleConnectionModeQuick() {
        val current = settings.value.connectionPreference
        val next = when {
            !isNetworkConnected.value -> {
                _messages.tryEmit("Perangkat tidak terhubung ke internet (Mode Offline Lokal aktif).")
                ConnectionPreference.AUTO
            }
            current == ConnectionPreference.OFFLINE -> ConnectionPreference.AUTO
            else -> ConnectionPreference.OFFLINE
        }
        setConnectionPreference(next)
    }

    // Settings
    fun setThemeMode(mode: MusicThemeMode) = viewModelScope.launch { repository.setThemeMode(mode) }
    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch { repository.setDynamicColor(enabled) }
    fun setAccentPreset(preset: MusicAccentPreset) = viewModelScope.launch { repository.setAccentPreset(preset) }
    fun setEqPreset(preset: EqualizerPreset) = viewModelScope.launch { repository.setEqPreset(preset) }
    fun setCustomEqBands(bandsMb: List<Int>) = viewModelScope.launch { repository.setCustomEqBands(bandsMb) }
    fun setBassBoostStrength(strength: Int) = viewModelScope.launch { repository.setBassBoostStrength(strength) }
    fun setPlaybackSpeed(speed: Float) = viewModelScope.launch { repository.setPlaybackSpeed(speed) }
    fun setSortMode(mode: LibrarySortMode) = viewModelScope.launch { repository.setSortMode(mode) }
    fun setConnectionPreference(pref: ConnectionPreference) = viewModelScope.launch { repository.setConnectionPreference(pref) }
    fun setShowLosslessBadges(enabled: Boolean) = viewModelScope.launch { repository.setShowLosslessBadges(enabled) }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { repository.setHapticsEnabled(enabled) }

    companion object {
        fun factory(
            repository: MusicRepository,
            player: AuraPlayerController,
            networkMonitor: NetworkMonitor,
            playbackErrors: SharedFlow<String>
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MusicViewModel(repository, player, networkMonitor, playbackErrors) as T
            }
        }
    }
}
