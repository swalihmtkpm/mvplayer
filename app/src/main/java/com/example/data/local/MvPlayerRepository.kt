package com.example.data.local

import com.example.data.model.LocalPlaylistEntity
import com.example.data.model.LocalPlaylistTrackCrossRef
import com.example.data.model.MixerSettings
import com.example.data.model.OfflineDownloadEntity
import com.example.data.model.TrackItem
import kotlinx.coroutines.flow.Flow

class MvPlayerRepository(
    private val dao: MvPlayerDao,
    private val storage: MediaFileStorage,
    private val mixerPreferences: MixerPreferences
) {
    val offlineDownloads: Flow<List<OfflineDownloadEntity>> = dao.observeOfflineDownloads()
    val localPlaylists: Flow<List<LocalPlaylistEntity>> = dao.observeLocalPlaylists()
    val playlistTrackRefs: Flow<List<LocalPlaylistTrackCrossRef>> = dao.observeAllPlaylistTrackRefs()
    val mixerSettings: Flow<MixerSettings> = mixerPreferences.mixerSettingsFlow

    suspend fun downloadTrackOffline(track: TrackItem, onProgress: (Float) -> Unit): TrackItem {
        val result = storage.downloadStreamForOffline(
            streamUrl = track.streamUrl,
            isVideo = track.isVideo,
            onProgress = onProgress
        )
        dao.saveOfflineDownload(
            OfflineDownloadEntity(
                trackId = track.id,
                localFilePath = result.localFilePath,
                fileSizeBytes = result.fileSizeBytes,
                durationMs = result.durationMs
            )
        )
        return track.copy(
            localFilePath = result.localFilePath,
            fileSizeBytes = result.fileSizeBytes,
            durationMs = result.durationMs,
            isDownloaded = true
        )
    }

    suspend fun removeOfflineDownload(trackId: String) {
        val existing = dao.getOfflineDownload(trackId)
        storage.deleteFileSafely(existing?.localFilePath)
        dao.deleteOfflineDownload(trackId)
    }

    fun hasOfflineFile(path: String?): Boolean = storage.fileExists(path)

    suspend fun verifyMediaLink(rawUrl: String): Result<MediaLinkCheckResult> =
        storage.verifyMediaLink(rawUrl)

    // Device-local playlists (zero login required)
    suspend fun createPlaylist(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        dao.insertPlaylist(LocalPlaylistEntity(name = clean.take(80)))
    }

    suspend fun renamePlaylist(playlistId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        dao.renamePlaylist(playlistId, clean.take(80))
    }

    suspend fun deletePlaylist(playlistId: String) {
        dao.deletePlaylistRefs(playlistId)
        dao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: String, trackId: String) {
        dao.addTrackToPlaylist(LocalPlaylistTrackCrossRef(playlistId = playlistId, trackId = trackId))
    }

    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        dao.removeTrackFromPlaylist(playlistId, trackId)
    }

    suspend fun removeTrackFromAllPlaylists(trackId: String) {
        dao.removeTrackFromAllPlaylists(trackId)
    }

    suspend fun saveMixerSettings(settings: MixerSettings) {
        mixerPreferences.save(settings)
    }

    suspend fun resetMixerSettings() {
        mixerPreferences.reset()
    }
}
