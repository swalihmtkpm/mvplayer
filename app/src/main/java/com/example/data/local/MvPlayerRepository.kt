package com.example.data.local

import android.net.Uri
import com.example.data.model.MediaType
import com.example.data.model.MixerSettings
import com.example.data.model.PlaylistEntity
import com.example.data.model.PlaylistTrackCrossRef
import com.example.data.model.PlaylistWithTracks
import com.example.data.model.TrackEntity
import kotlinx.coroutines.flow.Flow
import kotlin.math.abs

class MvPlayerRepository(
    private val dao: MvPlayerDao,
    private val storage: MediaFileStorage,
    private val mixerPreferences: MixerPreferences
) {
    val allTracks: Flow<List<TrackEntity>> = dao.observeAllTracks()
    val playlists: Flow<List<PlaylistWithTracks>> = dao.observePlaylistsWithTracks()
    val mixerSettings: Flow<MixerSettings> = mixerPreferences.mixerSettingsFlow

    suspend fun importLocalTrack(title: String, uri: Uri, isVideo: Boolean): TrackEntity {
        val imported = storage.importFromUri(uri, isVideo)
        val trimmedTitle = title.trim().ifEmpty {
            imported.displayFileName.substringBeforeLast('.').ifBlank { "Untitled Nasheed" }
        }
        val entity = TrackEntity(
            title = trimmedTitle,
            mediaType = if (isVideo) MediaType.VIDEO else MediaType.AUDIO,
            sourceUri = "file://${imported.filePath}",
            localFilePath = null,
            fileSizeBytes = imported.fileSizeBytes,
            durationMs = imported.durationMs,
            isDownloaded = false,
            isRemoteStream = false,
            accentIndex = abs(trimmedTitle.hashCode()) % 6
        )
        val newId = dao.insertTrack(entity)
        return entity.copy(id = newId)
    }

    suspend fun addRemoteStreamTrack(title: String, url: String, isVideo: Boolean): TrackEntity {
        val cleanUrl = url.trim()
        require(cleanUrl.startsWith("https://", ignoreCase = true)) {
            "Stream URL must start with https://"
        }
        val trimmedTitle = title.trim()
        require(trimmedTitle.isNotEmpty()) {
            "Please enter a track name."
        }
        val entity = TrackEntity(
            title = trimmedTitle,
            mediaType = if (isVideo) MediaType.VIDEO else MediaType.AUDIO,
            sourceUri = cleanUrl,
            localFilePath = null,
            fileSizeBytes = 0L,
            durationMs = 0L,
            isDownloaded = false,
            isRemoteStream = true,
            accentIndex = abs(trimmedTitle.hashCode()) % 6
        )
        val newId = dao.insertTrack(entity)
        return entity.copy(id = newId)
    }

    suspend fun downloadTrackOffline(track: TrackEntity, onProgress: (Float) -> Unit): TrackEntity {
        val (offlinePath, bytes) = storage.downloadForOffline(
            sourceUri = track.sourceUri,
            isRemoteStream = track.isRemoteStream,
            isVideo = track.isVideo,
            onProgress = onProgress
        )
        dao.updateDownloadState(
            trackId = track.id,
            isDownloaded = true,
            localPath = offlinePath,
            fileSizeBytes = bytes
        )
        return track.copy(
            isDownloaded = true,
            localFilePath = offlinePath,
            fileSizeBytes = if (bytes > 0L) bytes else track.fileSizeBytes
        )
    }

    suspend fun removeOfflineDownload(track: TrackEntity) {
        storage.deleteFileSafely(track.localFilePath)
        dao.updateDownloadState(
            trackId = track.id,
            isDownloaded = false,
            localPath = null,
            fileSizeBytes = 0L
        )
    }

    suspend fun deleteTrack(track: TrackEntity) {
        storage.deleteFileSafely(track.localFilePath)
        if (!track.isRemoteStream) {
            storage.deleteFileSafely(Uri.parse(track.sourceUri).path)
        }
        dao.deleteTrackById(track.id)
    }

    suspend fun createPlaylist(name: String): Long {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Playlist name cannot be empty." }
        return dao.insertPlaylist(PlaylistEntity(name = trimmed))
    }

    suspend fun renamePlaylist(playlistId: Long, name: String) {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty()) {
            dao.renamePlaylist(playlistId, trimmed)
        }
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.deletePlaylistById(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
        dao.addTrackToPlaylist(PlaylistTrackCrossRef(playlistId = playlistId, trackId = trackId))
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        dao.removeTrackFromPlaylist(playlistId = playlistId, trackId = trackId)
    }

    suspend fun saveMixerSettings(settings: MixerSettings) {
        mixerPreferences.save(settings)
    }

    suspend fun resetMixerSettings() {
        mixerPreferences.reset()
    }

    fun getFileDisplayName(uri: Uri): String? = storage.queryDisplayName(uri)
    fun getFileSize(uri: Uri): Long = storage.queryFileSize(uri)
}
