package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ConnectionPreference
import com.example.data.model.EqualizerPreset
import com.example.data.model.LibrarySortMode
import com.example.ui.theme.MusicAccentPreset
import com.example.ui.theme.MusicThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.musicDataStore by preferencesDataStore(name = "aura_music_prefs")

data class MusicSettings(
    val themeMode: MusicThemeMode = MusicThemeMode.DARK,
    val dynamicColor: Boolean = false,
    val accentPreset: MusicAccentPreset = MusicAccentPreset.CRIMSON,
    val eqPreset: EqualizerPreset = EqualizerPreset.FLAT,
    val eqBandsMb: List<Int> = EqualizerPreset.FLAT.bandsMb,
    val bassBoostStrength: Int = 220,
    val playbackSpeed: Float = 1.0f,
    val sortMode: LibrarySortMode = LibrarySortMode.RECENT,
    val connectionPreference: ConnectionPreference = ConnectionPreference.AUTO,
    val showLosslessBadges: Boolean = true,
    val hapticsEnabled: Boolean = true
)

class MusicPreferences(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS_CSV = stringPreferencesKey("eq_bands_csv")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val SORT_MODE = stringPreferencesKey("sort_mode")
        val CONNECTION_PREF = stringPreferencesKey("connection_pref")
        val LOSSLESS_BADGES = booleanPreferencesKey("lossless_badges")
        val HAPTICS = booleanPreferencesKey("haptics")
    }

    val settingsFlow: Flow<MusicSettings> = context.musicDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let {
            runCatching { MusicThemeMode.valueOf(it) }.getOrNull()
        } ?: MusicThemeMode.DARK

        val accent = prefs[Keys.ACCENT_PRESET]?.let {
            runCatching { MusicAccentPreset.valueOf(it) }.getOrNull()
        } ?: MusicAccentPreset.CRIMSON

        val eqPreset = prefs[Keys.EQ_PRESET]?.let {
            runCatching { EqualizerPreset.valueOf(it) }.getOrNull()
        } ?: EqualizerPreset.FLAT

        val bands = prefs[Keys.EQ_BANDS_CSV]
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.takeIf { it.size == 5 }
            ?: eqPreset.bandsMb

        val sortMode = prefs[Keys.SORT_MODE]?.let {
            runCatching { LibrarySortMode.valueOf(it) }.getOrNull()
        } ?: LibrarySortMode.RECENT

        val connPref = prefs[Keys.CONNECTION_PREF]?.let {
            runCatching { ConnectionPreference.valueOf(it) }.getOrNull()
        } ?: ConnectionPreference.AUTO

        MusicSettings(
            themeMode = theme,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            accentPreset = accent,
            eqPreset = eqPreset,
            eqBandsMb = bands,
            bassBoostStrength = (prefs[Keys.BASS_BOOST] ?: 220).coerceIn(0, 1000),
            playbackSpeed = (prefs[Keys.PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.75f, 1.5f),
            sortMode = sortMode,
            connectionPreference = connPref,
            showLosslessBadges = prefs[Keys.LOSSLESS_BADGES] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true
        )
    }

    suspend fun setThemeMode(mode: MusicThemeMode) {
        context.musicDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.musicDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setAccentPreset(preset: MusicAccentPreset) {
        context.musicDataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
    }

    suspend fun setEqPreset(preset: EqualizerPreset) {
        context.musicDataStore.edit {
            it[Keys.EQ_PRESET] = preset.name
            it[Keys.EQ_BANDS_CSV] = preset.bandsMb.joinToString(",")
        }
    }

    suspend fun setCustomEqBands(bandsMb: List<Int>) {
        context.musicDataStore.edit {
            it[Keys.EQ_PRESET] = EqualizerPreset.CUSTOM.name
            it[Keys.EQ_BANDS_CSV] = bandsMb.joinToString(",")
        }
    }

    suspend fun setBassBoostStrength(strength: Int) {
        context.musicDataStore.edit { it[Keys.BASS_BOOST] = strength.coerceIn(0, 1000) }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.musicDataStore.edit { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.75f, 1.5f) }
    }

    suspend fun setSortMode(mode: LibrarySortMode) {
        context.musicDataStore.edit { it[Keys.SORT_MODE] = mode.name }
    }

    suspend fun setConnectionPreference(pref: ConnectionPreference) {
        context.musicDataStore.edit { it[Keys.CONNECTION_PREF] = pref.name }
    }

    suspend fun setShowLosslessBadges(enabled: Boolean) {
        context.musicDataStore.edit { it[Keys.LOSSLESS_BADGES] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.musicDataStore.edit { it[Keys.HAPTICS] = enabled }
    }
}
