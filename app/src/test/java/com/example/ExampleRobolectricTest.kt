package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.audio.NetworkMonitor
import com.example.data.model.ConnectionPreference
import com.example.data.model.EqualizerPreset
import com.example.data.prefs.MusicPreferences
import com.example.ui.theme.MusicThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Aura Music`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Aura Music", appName)
    }

    @Test
    fun `music preferences persist theme, connection mode, and custom equalizer`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = MusicPreferences(context)
        prefs.setThemeMode(MusicThemeMode.LIGHT)
        prefs.setEqPreset(EqualizerPreset.BASS_BOOST)
        prefs.setConnectionPreference(ConnectionPreference.OFFLINE)
        var settings = prefs.settingsFlow.first()
        assertEquals(MusicThemeMode.LIGHT, settings.themeMode)
        assertEquals(EqualizerPreset.BASS_BOOST, settings.eqPreset)
        assertEquals(EqualizerPreset.BASS_BOOST.bandsMb, settings.eqBandsMb)
        assertEquals(ConnectionPreference.OFFLINE, settings.connectionPreference)

        val customBands = listOf(300, 150, 0, 200, 450)
        prefs.setCustomEqBands(customBands)
        settings = prefs.settingsFlow.first()
        assertEquals(EqualizerPreset.CUSTOM, settings.eqPreset)
        assertEquals(customBands, settings.eqBandsMb)
    }

    @Test
    fun `network monitor initializes safely on application context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val monitor = NetworkMonitor(context)
        assertNotNull(monitor.isConnected.value)
        monitor.release()
    }
}
