package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.MixerSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.mixerDataStore: DataStore<Preferences> by preferencesDataStore(name = "mv_mixer_prefs")

class MixerPreferences(private val context: Context) {

    private object Keys {
        val VOLUME_BOOST = intPreferencesKey("volume_boost_percent")
        val BASS_BOOST = intPreferencesKey("bass_boost_strength")
        val VIRTUALIZER = intPreferencesKey("virtualizer_strength")
        val PRESET_NAME = stringPreferencesKey("preset_name")
        val MIXER_ENABLED = booleanPreferencesKey("mixer_enabled")
        val BAND_LEVELS = stringPreferencesKey("band_levels_mb")
    }

    val mixerSettingsFlow: Flow<MixerSettings> = context.mixerDataStore.data.map { prefs ->
        val rawBands = prefs[Keys.BAND_LEVELS]
        val parsedBands = rawBands
            ?.split(",")
            ?.mapNotNull { it.toIntOrNull()?.coerceIn(MixerSettings.MIN_BAND_MB, MixerSettings.MAX_BAND_MB) }
            ?.takeIf { it.size == MixerSettings.BAND_COUNT }
            ?: List(MixerSettings.BAND_COUNT) { 0 }

        MixerSettings(
            volumeBoostPercent = (prefs[Keys.VOLUME_BOOST] ?: MixerSettings.DEFAULT_VOLUME_PERCENT)
                .coerceIn(MixerSettings.MIN_VOLUME_PERCENT, MixerSettings.MAX_VOLUME_PERCENT),
            bandLevelsMb = parsedBands,
            bassBoostStrength = (prefs[Keys.BASS_BOOST] ?: 0).coerceIn(0, 1000),
            virtualizerStrength = (prefs[Keys.VIRTUALIZER] ?: 0).coerceIn(0, 1000),
            presetName = prefs[Keys.PRESET_NAME] ?: MixerSettings.PRESET_NORMAL,
            isMixerEnabled = prefs[Keys.MIXER_ENABLED] ?: true
        )
    }

    suspend fun save(settings: MixerSettings) {
        context.mixerDataStore.edit { prefs ->
            prefs[Keys.VOLUME_BOOST] = settings.volumeBoostPercent
                .coerceIn(MixerSettings.MIN_VOLUME_PERCENT, MixerSettings.MAX_VOLUME_PERCENT)
            prefs[Keys.BASS_BOOST] = settings.bassBoostStrength.coerceIn(0, 1000)
            prefs[Keys.VIRTUALIZER] = settings.virtualizerStrength.coerceIn(0, 1000)
            prefs[Keys.PRESET_NAME] = settings.presetName
            prefs[Keys.MIXER_ENABLED] = settings.isMixerEnabled
            prefs[Keys.BAND_LEVELS] = settings.bandLevelsMb
                .take(MixerSettings.BAND_COUNT)
                .joinToString(",")
        }
    }

    suspend fun reset() {
        save(MixerSettings())
    }
}
