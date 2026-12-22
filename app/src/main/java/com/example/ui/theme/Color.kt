package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Extracted directly from the MV PLAYER logo (Deep Ocean Blue -> Electric Cyan)
val MvOceanBlue = Color(0xFF0072BB)
val MvAzure = Color(0xFF009FD4)
val MvElectricCyan = Color(0xFF00D4EE)
val MvIceGlow = Color(0xFF6CF0FF)

// Deep Obsidian Dark Mode Surfaces
val ObsidianVoid = Color(0xFF050A12)
val MidnightSurface = Color(0xFF0A1321)
val ElevatedSlate = Color(0xFF101D32)
val HigherSlate = Color(0xFF162742)
val CardStroke = Color(0xFF1B2F4B)
val SubtleDivider = Color(0xFF15253D)

// High-Contrast Text Tokens
val TextPrimary = Color(0xFFEDF6FF)
val TextSecondary = Color(0xFF8BA3C0)
val TextMuted = Color(0xFF5D7694)

// Semantic Accents
val OfflineEmerald = Color(0xFF2EE6A8)
val BoostAmber = Color(0xFFFFB547)
val BoostHotOrange = Color(0xFFFF7A3D)
val DangerCoral = Color(0xFFFF5D73)

val MvBrandGradient = Brush.linearGradient(
    colors = listOf(MvOceanBlue, MvAzure, MvElectricCyan)
)

val MvVerticalBgGradient = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF081426),
        ObsidianVoid,
        Color(0xFF04080F)
    )
)
