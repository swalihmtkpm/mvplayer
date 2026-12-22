package com.example.data.model

data class MixerSettings(
    val volumeBoostPercent: Int = DEFAULT_VOLUME_PERCENT,
    val bandLevelsMb: List<Int> = List(BAND_COUNT) { 0 },
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0,
    val presetName: String = PRESET_NORMAL,
    val isMixerEnabled: Boolean = true
) {
    companion object {
        const val MIN_VOLUME_PERCENT = 0
        const val DEFAULT_VOLUME_PERCENT = 100
        const val MAX_VOLUME_PERCENT = 300
        const val BAND_COUNT = 5
        const val MIN_BAND_MB = -1500
        const val MAX_BAND_MB = 1500

        const val PRESET_NORMAL = "Normal"
        const val PRESET_VOCAL = "Nasheed Vocal"
        const val PRESET_DUFF = "Deep Duff"
        const val PRESET_MASJID = "Masjid Hall"
        const val PRESET_STUDIO = "Studio HD"
        const val PRESET_MAX_BOOST = "Max Boost"
        const val PRESET_CUSTOM = "Custom"

        val BAND_LABELS = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")

        val PRESETS = listOf(
            PRESET_NORMAL,
            PRESET_VOCAL,
            PRESET_DUFF,
            PRESET_MASJID,
            PRESET_STUDIO,
            PRESET_MAX_BOOST
        )

        fun forPreset(name: String, currentVolume: Int = DEFAULT_VOLUME_PERCENT): MixerSettings {
            return when (name) {
                PRESET_VOCAL -> MixerSettings(
                    volumeBoostPercent = currentVolume.coerceAtLeast(115),
                    bandLevelsMb = listOf(-200, 300, 900, 1000, 400),
                    bassBoostStrength = 120,
                    virtualizerStrength = 350,
                    presetName = name
                )
                PRESET_DUFF -> MixerSettings(
                    volumeBoostPercent = currentVolume.coerceAtLeast(110),
                    bandLevelsMb = listOf(1100, 700, 0, -100, 200),
                    bassBoostStrength = 750,
                    virtualizerStrength = 200,
                    presetName = name
                )
                PRESET_MASJID -> MixerSettings(
                    volumeBoostPercent = currentVolume,
                    bandLevelsMb = listOf(400, 200, 500, 600, 800),
                    bassBoostStrength = 280,
                    virtualizerStrength = 900,
                    presetName = name
                )
                PRESET_STUDIO -> MixerSettings(
                    volumeBoostPercent = currentVolume,
                    bandLevelsMb = listOf(450, 150, 0, 450, 700),
                    bassBoostStrength = 300,
                    virtualizerStrength = 400,
                    presetName = name
                )
                PRESET_MAX_BOOST -> MixerSettings(
                    volumeBoostPercent = MAX_VOLUME_PERCENT,
                    bandLevelsMb = listOf(800, 600, 900, 900, 700),
                    bassBoostStrength = 550,
                    virtualizerStrength = 300,
                    presetName = name
                )
                else -> MixerSettings()
            }
        }
    }
}
