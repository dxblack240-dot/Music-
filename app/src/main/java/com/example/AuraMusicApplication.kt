package com.example

import android.app.Application
import com.example.data.audio.AuraPlayerController
import com.example.data.audio.NetworkMonitor
import com.example.data.local.MusicDatabase
import com.example.data.prefs.MusicPreferences
import com.example.data.repo.MusicRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

class AuraMusicApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: MusicDatabase
        private set
    lateinit var preferences: MusicPreferences
        private set
    lateinit var repository: MusicRepository
        private set
    lateinit var networkMonitor: NetworkMonitor
        private set
    lateinit var playerController: AuraPlayerController
        private set

    private val _playbackErrors = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val playbackErrors = _playbackErrors.asSharedFlow()

    override fun onCreate() {
        super.onCreate()
        database = MusicDatabase.getInstance(this)
        preferences = MusicPreferences(this)
        repository = MusicRepository(this, database.musicDao(), preferences)
        networkMonitor = NetworkMonitor(this)
        playerController = AuraPlayerController(
            context = this,
            onTrackStarted = { track ->
                appScope.launch {
                    repository.recordTrackPlay(track.id)
                }
            },
            onPlaybackError = { track, msg ->
                val title = track?.title ?: "Lagu"
                _playbackErrors.tryEmit("Gagal memutar \"$title\": $msg")
            }
        )
    }

    override fun onTerminate() {
        super.onTerminate()
        networkMonitor.release()
        playerController.release()
    }
}
