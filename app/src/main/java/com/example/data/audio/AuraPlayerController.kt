package com.example.data.audio

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.model.RepeatMode
import com.example.data.model.TrackEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

class AuraPlayerController(
    context: Context,
    private val onTrackStarted: (TrackEntity) -> Unit,
    private val onPlaybackError: (TrackEntity?, String) -> Unit = { _, _ -> }
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val exoPlayer: ExoPlayer = ExoPlayer.Builder(appContext)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build(),
            true
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null

    private val _queue = MutableStateFlow<List<TrackEntity>>(emptyList())
    val queue: StateFlow<List<TrackEntity>> = _queue.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _currentTrack = MutableStateFlow<TrackEntity?>(null)
    val currentTrack: StateFlow<TrackEntity?> = _currentTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _shuffleEnabled = MutableStateFlow(false)
    val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled.asStateFlow()

    private val _repeatMode = MutableStateFlow(RepeatMode.ALL)
    val repeatMode: StateFlow<RepeatMode> = _repeatMode.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _sleepTimerRemainingSec = MutableStateFlow<Int?>(null)
    val sleepTimerRemainingSec: StateFlow<Int?> = _sleepTimerRemainingSec.asStateFlow()

    private val _sleepAfterCurrentTrack = MutableStateFlow(false)
    val sleepAfterCurrentTrack: StateFlow<Boolean> = _sleepAfterCurrentTrack.asStateFlow()

    private val _spectrumBars = MutableStateFlow(List(16) { 0.12f })
    val spectrumBars: StateFlow<List<Float>> = _spectrumBars.asStateFlow()

    private var currentEqBandsMb: List<Int> = listOf(0, 0, 0, 0, 0)
    private var currentBassStrength: Int = 220

    private var tickerJob: Job? = null
    private var sleepJob: Job? = null

    init {
        exoPlayer.repeatMode = Player.REPEAT_MODE_ALL
        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                _isPlaying.value = playing
                if (playing) startTicker() else stopTicker()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val idx = exoPlayer.currentMediaItemIndex
                val q = _queue.value
                if (idx in q.indices) {
                    _currentIndex.value = idx
                    val track = q[idx]
                    _currentTrack.value = track
                    _durationMs.value = exoPlayer.duration.takeIf { it > 0 } ?: track.durationMs
                    onTrackStarted(track)
                }
                if (
                    _sleepAfterCurrentTrack.value &&
                    (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                        reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT)
                ) {
                    _sleepAfterCurrentTrack.value = false
                    exoPlayer.pause()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    val d = exoPlayer.duration
                    if (d > 0) _durationMs.value = d
                    attachAudioEffects()
                } else if (playbackState == Player.STATE_ENDED) {
                    _isPlaying.value = false
                    stopTicker()
                    if (_sleepAfterCurrentTrack.value) {
                        _sleepAfterCurrentTrack.value = false
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                _isPlaying.value = false
                stopTicker()
                onPlaybackError(_currentTrack.value, error.localizedMessage ?: "Gagal memutar audio")
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                attachAudioEffects()
            }
        })
    }

    fun setQueueAndPlay(tracks: List<TrackEntity>, startIndex: Int = 0, autoPlay: Boolean = true) {
        if (tracks.isEmpty()) return
        val safeIdx = startIndex.coerceIn(0, tracks.lastIndex)
        _queue.value = tracks
        _currentIndex.value = safeIdx
        val target = tracks[safeIdx]
        _currentTrack.value = target
        _durationMs.value = target.durationMs
        _positionMs.value = 0L

        val mediaItems = tracks.map { MediaItem.fromUri(Uri.parse(it.uriString)) }
        exoPlayer.setMediaItems(mediaItems, safeIdx, 0L)
        exoPlayer.prepare()
        if (autoPlay) {
            exoPlayer.play()
            onTrackStarted(target)
        }
    }

    fun seedInitialQueueIfIdle(tracks: List<TrackEntity>) {
        if (_queue.value.isEmpty() && tracks.isNotEmpty()) {
            setQueueAndPlay(tracks, startIndex = 0, autoPlay = false)
        }
    }

    fun playOrPause() {
        if (_queue.value.isEmpty()) return
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            when (exoPlayer.playbackState) {
                Player.STATE_IDLE -> exoPlayer.prepare()
                Player.STATE_ENDED -> exoPlayer.seekTo(0, 0L)
                else -> Unit
            }
            exoPlayer.play()
        }
    }

    fun pause() {
        if (exoPlayer.isPlaying) exoPlayer.pause()
    }

    fun skipNext() {
        if (_queue.value.isEmpty()) return
        if (exoPlayer.hasNextMediaItem()) {
            exoPlayer.seekToNextMediaItem()
        } else {
            exoPlayer.seekTo(0, 0L)
        }
        exoPlayer.prepare()
        exoPlayer.play()
    }

    fun skipPrevious() {
        if (_queue.value.isEmpty()) return
        if (exoPlayer.currentPosition > 3500L) {
            exoPlayer.seekTo(0L)
        } else if (exoPlayer.hasPreviousMediaItem()) {
            exoPlayer.seekToPreviousMediaItem()
        } else {
            exoPlayer.seekTo(_queue.value.lastIndex, 0L)
        }
        exoPlayer.prepare()
        exoPlayer.play()
    }

    fun jumpToQueueIndex(index: Int) {
        val q = _queue.value
        if (index in q.indices) {
            exoPlayer.seekTo(index, 0L)
            exoPlayer.prepare()
            exoPlayer.play()
        }
    }

    fun addToQueueNext(track: TrackEntity) {
        val currentQ = _queue.value.toMutableList()
        if (currentQ.isEmpty()) {
            setQueueAndPlay(listOf(track), 0, autoPlay = true)
            return
        }
        val insertIdx = (_currentIndex.value + 1).coerceAtMost(currentQ.size)
        currentQ.add(insertIdx, track)
        _queue.value = currentQ
        exoPlayer.addMediaItem(insertIdx, MediaItem.fromUri(Uri.parse(track.uriString)))
    }

    fun removeFromQueue(index: Int) {
        val currentQ = _queue.value.toMutableList()
        if (index !in currentQ.indices || currentQ.size <= 1) return
        if (index == _currentIndex.value) return
        currentQ.removeAt(index)
        _queue.value = currentQ
        exoPlayer.removeMediaItem(index)
        if (index < _currentIndex.value) {
            _currentIndex.value = (_currentIndex.value - 1).coerceAtLeast(0)
        }
    }

    fun removeTrackByIdFromQueue(trackId: String) {
        val currentQ = _queue.value.toMutableList()
        val idx = currentQ.indexOfFirst { it.id == trackId }
        if (idx < 0) return
        if (currentQ.size <= 1) {
            exoPlayer.stop()
            _queue.value = emptyList()
            _currentTrack.value = null
            _isPlaying.value = false
            return
        }
        currentQ.removeAt(idx)
        _queue.value = currentQ
        exoPlayer.removeMediaItem(idx)
        val newIdx = exoPlayer.currentMediaItemIndex.coerceIn(0, currentQ.lastIndex)
        _currentIndex.value = newIdx
        _currentTrack.value = currentQ[newIdx]
    }

    fun seekTo(ms: Long) {
        val clamped = ms.coerceIn(0L, _durationMs.value.coerceAtLeast(1L))
        _positionMs.value = clamped
        exoPlayer.seekTo(clamped)
    }

    fun toggleShuffle() {
        val next = !_shuffleEnabled.value
        _shuffleEnabled.value = next
        exoPlayer.shuffleModeEnabled = next
    }

    fun cycleRepeatMode() {
        val next = when (_repeatMode.value) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _repeatMode.value = next
        exoPlayer.repeatMode = when (next) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 1.5f)
        _playbackSpeed.value = clamped
        exoPlayer.playbackParameters = PlaybackParameters(clamped)
    }

    fun applyEqualizerSettings(bandsMb: List<Int>, bassStrength: Int) {
        currentEqBandsMb = bandsMb
        currentBassStrength = bassStrength.coerceIn(0, 1000)
        applyEffectsInternal()
    }

    fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        if (minutes == 0) {
            _sleepTimerRemainingSec.value = null
            _sleepAfterCurrentTrack.value = false
            return
        }
        if (minutes < 0) {
            _sleepTimerRemainingSec.value = null
            _sleepAfterCurrentTrack.value = true
            return
        }
        _sleepAfterCurrentTrack.value = false
        val totalSeconds = minutes * 60
        _sleepTimerRemainingSec.value = totalSeconds
        sleepJob = scope.launch {
            var remaining = totalSeconds
            while (remaining > 0 && isActive) {
                delay(1000L)
                remaining--
                _sleepTimerRemainingSec.value = remaining
            }
            if (isActive && remaining <= 0) {
                _sleepTimerRemainingSec.value = null
                exoPlayer.pause()
            }
        }
    }

    fun refreshTrackMetadataInQueue(updated: TrackEntity) {
        val q = _queue.value.map { if (it.id == updated.id) updated else it }
        _queue.value = q
        if (_currentTrack.value?.id == updated.id) {
            _currentTrack.value = updated
        }
    }

    private fun attachAudioEffects() {
        val sessionId = exoPlayer.audioSessionId
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId == 0) return

        runCatching {
            if (equalizer == null) {
                equalizer = Equalizer(0, sessionId).apply { enabled = true }
            }
            if (bassBoost == null) {
                bassBoost = BassBoost(0, sessionId).apply { enabled = true }
            }
        }
        applyEffectsInternal()
    }

    private fun applyEffectsInternal() {
        runCatching {
            equalizer?.let { eq ->
                val bandCount = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                val minMb = range[0].toInt()
                val maxMb = range[1].toInt()
                for (i in 0 until bandCount) {
                    val target = currentEqBandsMb.getOrElse(i) { 0 }.coerceIn(minMb, maxMb)
                    eq.setBandLevel(i.toShort(), target.toShort())
                }
            }
            bassBoost?.let { bb ->
                if (bb.strengthSupported) {
                    bb.setStrength(currentBassStrength.toShort())
                }
            }
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            var tick = 0
            while (isActive && exoPlayer.isPlaying) {
                _positionMs.value = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration
                if (dur > 0) _durationMs.value = dur

                val trackBpm = (_currentTrack.value?.bpm ?: 96).coerceIn(60, 160)
                val phase = tick * (trackBpm / 60f) * 0.14f
                val bars = List(16) { idx ->
                    val eqIdx = (idx * currentEqBandsMb.size) / 16
                    val eqGain = (currentEqBandsMb.getOrElse(eqIdx) { 0 } + 600f) / 1200f
                    val wave = abs(sin(phase + idx * 0.55f)).toFloat()
                    (0.18f + 0.52f * wave + 0.25f * eqGain).coerceIn(0.12f, 1.0f)
                }
                _spectrumBars.value = bars
                tick++
                delay(120L)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        _spectrumBars.value = List(16) { 0.12f }
    }

    fun release() {
        tickerJob?.cancel()
        sleepJob?.cancel()
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        exoPlayer.release()
    }
}
