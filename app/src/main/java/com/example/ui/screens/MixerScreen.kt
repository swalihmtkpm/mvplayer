package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MixerSettings
import com.example.ui.theme.BoostAmber
import com.example.ui.theme.BoostHotOrange
import com.example.ui.theme.CardStroke
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MvAzure
import com.example.ui.theme.MvElectricCyan
import com.example.ui.theme.MvIceGlow
import com.example.ui.theme.MvOceanBlue
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.Formatters

@Composable
fun MixerScreen(
    settings: MixerSettings,
    onVolumeBoostChange: (Int) -> Unit,
    onBandLevelChange: (Int, Int) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (String) -> Unit,
    onResetMixer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val isHighBoost = settings.volumeBoostPercent > 200
    val accentColor = when {
        settings.volumeBoostPercent >= 250 -> BoostHotOrange
        settings.volumeBoostPercent > 200 -> BoostAmber
        else -> MvElectricCyan
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp)
            .padding(bottom = 140.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Header + Reset Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Audio Mixer",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Master 300% boost & 5-band equalizer",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            OutlinedButton(
                onClick = onResetMixer,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("mixer_reset_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MvAzure.copy(alpha = 0.6f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    tint = MvElectricCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Reset",
                    style = MaterialTheme.typography.labelLarge,
                    color = MvIceGlow
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 300% Volume Boost Hero Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MidnightSurface,
            border = BorderStroke(1.dp, accentColor.copy(alpha = if (settings.volumeBoostPercent > 100) 0.6f else 0.25f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.14f), Color.Transparent),
                            radius = 520f
                        )
                    )
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "VOLUME BOOSTER",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accentColor.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = when {
                                settings.volumeBoostPercent >= 280 -> "MAX 300% GAIN"
                                settings.volumeBoostPercent > 200 -> "HIGH OUTPUT"
                                settings.volumeBoostPercent > 100 -> "BOOST ACTIVE"
                                else -> "STANDARD"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Arc Gauge Meter
                BoostArcGauge(
                    boostPercent = settings.volumeBoostPercent,
                    accentColor = accentColor,
                    modifier = Modifier.size(width = 220.dp, height = 148.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Precision 0..300% Slider
                Slider(
                    value = settings.volumeBoostPercent.toFloat(),
                    onValueChange = { onVolumeBoostChange(it.toInt()) },
                    valueRange = 0f..300f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("volume_boost_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = CardStroke
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("0%", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text("100%", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text("200%", style = MaterialTheme.typography.labelSmall, color = BoostAmber.copy(alpha = 0.9f))
                    Text("300%", style = MaterialTheme.typography.labelSmall, color = BoostHotOrange)
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Quick Boost Step Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(100, 150, 200, 300).forEach { presetVol ->
                        val active = settings.volumeBoostPercent == presetVol
                        val pillColor = if (presetVol >= 300) BoostAmber else MvElectricCyan
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("boost_preset_$presetVol")
                                .clickable { onVolumeBoostChange(presetVol) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) pillColor.copy(alpha = 0.22f) else ElevatedSlate,
                            border = BorderStroke(1.dp, if (active) pillColor else CardStroke)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$presetVol%",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (active) pillColor else TextPrimary
                                )
                            }
                        }
                    }
                }

                if (isHighBoost) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Tip: High gain above 200% amplifies quiet nasheeds. Protect your ears on headphones.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BoostAmber.copy(alpha = 0.92f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Presets Strip
        Text(
            text = "SOUND PRESETS",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(MixerSettings.PRESETS) { preset ->
                val selected = settings.presetName == preset
                FilterChip(
                    selected = selected,
                    onClick = { onSelectPreset(preset) },
                    modifier = Modifier.testTag("mixer_preset_${preset.lowercase().replace(' ', '_')}"),
                    label = {
                        Text(preset, style = MaterialTheme.typography.labelLarge)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MidnightSurface,
                        labelColor = TextSecondary,
                        selectedContainerColor = MvOceanBlue.copy(alpha = 0.45f),
                        selectedLabelColor = MvIceGlow
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = CardStroke,
                        selectedBorderColor = MvElectricCyan.copy(alpha = 0.7f)
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 5-Band Equalizer Mixer Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MidnightSurface,
            border = BorderStroke(1.dp, CardStroke)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = MvElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "5-Band Equalizer",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }
                    Switch(
                        checked = settings.isMixerEnabled,
                        onCheckedChange = onToggleEnabled,
                        modifier = Modifier.testTag("mixer_enable_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianVoid,
                            checkedTrackColor = MvElectricCyan,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = ElevatedSlate
                        )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                MixerSettings.BAND_LABELS.forEachIndexed { index, freqLabel ->
                    val levelMb = settings.bandLevelsMb.getOrElse(index) { 0 }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = freqLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = Formatters.formatDb(levelMb),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (levelMb == 0) TextMuted else MvElectricCyan
                            )
                        }
                        Slider(
                            value = levelMb.toFloat(),
                            onValueChange = { onBandLevelChange(index, it.toInt()) },
                            valueRange = MixerSettings.MIN_BAND_MB.toFloat()..MixerSettings.MAX_BAND_MB.toFloat(),
                            enabled = settings.isMixerEnabled,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("eq_band_slider_$index"),
                            colors = SliderDefaults.colors(
                                thumbColor = MvIceGlow,
                                activeTrackColor = MvElectricCyan,
                                inactiveTrackColor = ElevatedSlate,
                                disabledThumbColor = TextMuted,
                                disabledActiveTrackColor = CardStroke
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Spatial & Bass Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MidnightSurface,
            border = BorderStroke(1.dp, CardStroke)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.SurroundSound,
                        contentDescription = null,
                        tint = MvElectricCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Bass & Spatial Width",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Deep Bass / Duff", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Text(
                        text = "${settings.bassBoostStrength / 10}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MvElectricCyan
                    )
                }
                Slider(
                    value = settings.bassBoostStrength.toFloat(),
                    onValueChange = { onBassBoostChange(it.toInt()) },
                    valueRange = 0f..1000f,
                    enabled = settings.isMixerEnabled,
                    modifier = Modifier.testTag("bass_boost_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = MvIceGlow,
                        activeTrackColor = MvAzure,
                        inactiveTrackColor = ElevatedSlate
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Masjid Surround", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Text(
                        text = "${settings.virtualizerStrength / 10}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MvElectricCyan
                    )
                }
                Slider(
                    value = settings.virtualizerStrength.toFloat(),
                    onValueChange = { onVirtualizerChange(it.toInt()) },
                    valueRange = 0f..1000f,
                    enabled = settings.isMixerEnabled,
                    modifier = Modifier.testTag("virtualizer_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = MvIceGlow,
                        activeTrackColor = MvElectricCyan,
                        inactiveTrackColor = ElevatedSlate
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onResetMixer,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("mixer_reset_all_footer_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ElevatedSlate,
                contentColor = MvIceGlow
            ),
            border = BorderStroke(1.dp, CardStroke)
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Reset Mixer & Volume to 100%", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun BoostArcGauge(
    boostPercent: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val animatedRatio by animateFloatAsState(
        targetValue = (boostPercent / 300f).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 260f),
        label = "boost_arc"
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 16.dp.toPx()
            val diameter = size.minDimension - strokePx
            val topLeft = Offset(
                (size.width - diameter) / 2f,
                strokePx / 2f + 10.dp.toPx()
            )
            val arcSize = Size(diameter, diameter)

            drawArc(
                color = CardStroke,
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(MvOceanBlue, MvElectricCyan, BoostAmber, BoostHotOrange, MvOceanBlue)
                ),
                startAngle = 150f,
                sweepAngle = 240f * animatedRatio,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 18.dp)
        ) {
            Text(
                text = "$boostPercent%",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = accentColor
            )
            Text(
                text = if (boostPercent > 100) "${Formatters.boostDbApprox(boostPercent)} boost" else "Normal gain",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}
