package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.LocalPlaylistEntity
import com.example.data.model.LocalPlaylistTrackCrossRef
import com.example.data.model.OfflineDownloadEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MvPlayerDao {

    // Offline downloads
    @Query("SELECT * FROM offline_downloads ORDER BY downloadedAtMs DESC")
    fun observeOfflineDownloads(): Flow<List<OfflineDownloadEntity>>

    @Query("SELECT * FROM offline_downloads WHERE trackId = :trackId LIMIT 1")
    suspend fun getOfflineDownload(trackId: String): OfflineDownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveOfflineDownload(download: OfflineDownloadEntity)

    @Query("DELETE FROM offline_downloads WHERE trackId = :trackId")
    suspend fun deleteOfflineDownload(trackId: String)

    // Device-local playlists (zero login required)
    @Query("SELECT * FROM local_playlists ORDER BY createdAtMs DESC")
    fun observeLocalPlaylists(): Flow<List<LocalPlaylistEntity>>

    @Query("SELECT * FROM local_playlist_tracks ORDER BY addedAtMs ASC")
    fun observeAllPlaylistTrackRefs(): Flow<List<LocalPlaylistTrackCrossRef>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: LocalPlaylistEntity)

    @Query("UPDATE local_playlists SET name = :newName WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: String, newName: String)

    @Query("DELETE FROM local_playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: String)

    @Query("DELETE FROM local_playlist_tracks WHERE playlistId = :playlistId")
    suspend fun deletePlaylistRefs(playlistId: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTrackToPlaylist(ref: LocalPlaylistTrackCrossRef)

    @Query("DELETE FROM local_playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String)

    @Query("DELETE FROM local_playlist_tracks WHERE trackId = :trackId")
    suspend fun removeTrackFromAllPlaylists(trackId: String)
}
