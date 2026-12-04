package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.EqualizerPreset
import com.example.data.prefs.MusicPreferences
import com.example.ui.theme.MusicThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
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
    fun `music preferences persist theme and equalizer preset`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = MusicPreferences(context)
        prefs.setThemeMode(MusicThemeMode.LIGHT)
        prefs.setEqPreset(EqualizerPreset.BASS_BOOST)
        val settings = prefs.settingsFlow.first()
        assertEquals(MusicThemeMode.LIGHT, settings.themeMode)
        assertEquals(EqualizerPreset.BASS_BOOST, settings.eqPreset)
        assertEquals(EqualizerPreset.BASS_BOOST.bandsMb, settings.eqBandsMb)
    }
}
