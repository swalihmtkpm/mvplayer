package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MvDarkColorScheme = darkColorScheme(
    primary = MvElectricCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = ColorContainerBlue,
    onPrimaryContainer = MvIceGlow,
    secondary = MvAzure,
    onSecondary = ObsidianVoid,
    secondaryContainer = ElevatedSlate,
    onSecondaryContainer = TextPrimary,
    tertiary = OfflineEmerald,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = MidnightSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedSlate,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = ElevatedSlate,
    surfaceContainerHigh = HigherSlate,
    surfaceContainerHighest = CardStroke,
    outline = CardStroke,
    outlineVariant = SubtleDivider,
    error = DangerCoral,
    onError = ObsidianVoid
)

private val ColorContainerBlue
    get() = MvOceanBlue.copy(alpha = 0.28f)

private val MvShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MvPlayerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MvDarkColorScheme,
        typography = Typography,
        shapes = MvShapes,
        content = content
    )
}
