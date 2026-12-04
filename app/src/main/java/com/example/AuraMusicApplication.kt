package com.example

import android.app.Application
import com.example.data.audio.AuraPlayerController
import com.example.data.local.MusicDatabase
import com.example.data.prefs.MusicPreferences
import com.example.data.repo.MusicRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AuraMusicApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: MusicDatabase
        private set
    lateinit var preferences: MusicPreferences
        private set
    lateinit var repository: MusicRepository
        private set
    lateinit var playerController: AuraPlayerController
        private set

    override fun onCreate() {
        super.onCreate()
        database = MusicDatabase.getInstance(this)
        preferences = MusicPreferences(this)
        repository = MusicRepository(this, database.musicDao(), preferences)
        playerController = AuraPlayerController(this) { track ->
            appScope.launch {
                repository.recordTrackPlay(track.id)
            }
        }
    }

    override fun onTerminate() {
        super.onTerminate()
        playerController.release()
    }
}
