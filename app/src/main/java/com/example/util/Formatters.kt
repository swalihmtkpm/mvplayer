package com.example.util

import java.util.Locale

object Formatters {
    fun formatDuration(ms: Long): String {
        if (ms <= 0L) return "0:00"
        val totalSeconds = ms / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "Stream"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            else -> String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
        }
    }

    fun formatDb(millibels: Int): String {
        val db = millibels / 100f
        return when {
            db > 0f -> String.format(Locale.US, "+%.1f dB", db)
            db < 0f -> String.format(Locale.US, "%.1f dB", db)
            else -> "0.0 dB"
        }
    }

    fun boostDbApprox(volumePercent: Int): String {
        if (volumePercent <= 100) return "0 dB"
        val boostDb = ((volumePercent - 100) / 200f) * 20f
        return String.format(Locale.US, "+%.1f dB", boostDb)
    }
}
