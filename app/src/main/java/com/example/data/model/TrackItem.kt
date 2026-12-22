package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

object MediaType {
    const val AUDIO = "AUDIO"
    const val VIDEO = "VIDEO"
}

/**
 * Local-only Room entity storing ONLY media files explicitly downloaded by the user for offline playback.
 * Cloud catalog metadata lives permanently in Firebase Firestore and takes zero device storage until downloaded.
 */
@Entity(tableName = "offline_downloads")
data class OfflineDownloadEntity(
    @PrimaryKey val trackId: String,
    val localFilePath: String,
    val fileSizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val downloadedAtMs: Long = System.currentTimeMillis()
)

/**
 * Device-local playlist so listeners can organize downloaded nasheeds without needing Google Sign-In.
 */
@Entity(tableName = "local_playlists")
data class LocalPlaylistEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "local_playlist_tracks",
    primaryKeys = ["playlistId", "trackId"]
)
data class LocalPlaylistTrackCrossRef(
    val playlistId: String,
    val trackId: String,
    val addedAtMs: Long = System.currentTimeMillis()
)

/**
 * Unified UI and playback track model combining a Firestore CloudTrack with its optional local offline copy.
 * Playback is strictly allowed only when [isDownloaded] is true and [localFilePath] exists on disk.
 */
data class TrackItem(
    val id: String,
    val title: String,
    val mediaType: String = MediaType.AUDIO,
    val streamUrl: String,
    val accentIndex: Int = 0,
    val localFilePath: String? = null,
    val fileSizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val isDownloaded: Boolean = false
) {
    val isVideo: Boolean
        get() = mediaType == MediaType.VIDEO

    fun offlineUriOrNull(): String? {
        val local = localFilePath
        return if (isDownloaded && !local.isNullOrBlank()) {
            "file://$local"
        } else {
            null
        }
    }
}

data class PlaylistUiItem(
    val id: String,
    val name: String,
    val trackIds: List<String>,
    val tracks: List<TrackItem>
)
