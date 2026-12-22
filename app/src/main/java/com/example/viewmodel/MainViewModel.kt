package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.PlaybackEngine
import com.example.audio.PlaybackUiState
import com.example.data.local.MediaFileStorage
import com.example.data.local.MixerPreferences
import com.example.data.local.MvPlayerDatabase
import com.example.data.local.MvPlayerRepository
import com.example.data.model.MixerSettings
import com.example.data.model.PlaylistWithTracks
import com.example.data.model.TrackEntity
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.security.MessageDigest

enum class LibraryFilter(val label: String) {
    ALL("All"),
    AUDIO("Audio"),
    VIDEO("HD MP4"),
    OFFLINE("Offline")
}

data class AdminUiState(
    val isUnlocked: Boolean = false,
    val passcodeError: String? = null,
    val isImporting: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = MvPlayerDatabase.getInstance(application)
    private val storage = MediaFileStorage(application)
    private val mixerPreferences = MixerPreferences(application)
    private val repository = MvPlayerRepository(database.mvPlayerDao(), storage, mixerPreferences)
    val playbackEngine = PlaybackEngine(application)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(LibraryFilter.ALL)
    val selectedFilter: StateFlow<LibraryFilter> = _selectedFilter.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Map<Long, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<Long, Float>> = _downloadProgress.asStateFlow()

    private val _adminState = MutableStateFlow(AdminUiState())
    val adminState: StateFlow<AdminUiState> = _adminState.asStateFlow()

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    val allTracks: StateFlow<List<TrackEntity>> = repository.allTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredTracks: StateFlow<List<TrackEntity>> = combine(
        repository.allTracks,
        _searchQuery,
        _selectedFilter
    ) { tracks, query, filter ->
        val trimmed = query.trim().lowercase()
        tracks.filter { track ->
            val matchesFilter = when (filter) {
                LibraryFilter.ALL -> true
                LibraryFilter.AUDIO -> !track.isVideo
                LibraryFilter.VIDEO -> track.isVideo
                LibraryFilter.OFFLINE -> track.isDownloaded
            }
            val matchesQuery = trimmed.isEmpty() || track.title.lowercase().contains(trimmed)
            matchesFilter && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playlists: StateFlow<List<PlaylistWithTracks>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val mixerSettings: StateFlow<MixerSettings> = repository.mixerSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MixerSettings())

    val playbackState: StateFlow<PlaybackUiState> = playbackEngine.state

    init {
        viewModelScope.launch {
            repository.mixerSettings.collect { settings ->
                playbackEngine.applyMixerSettings(settings)
            }
        }
        viewModelScope.launch {
            playbackEngine.state.collect { st ->
                val error = st.playbackError
                if (error != null) {
                    _events.emit(error)
                    playbackEngine.clearError()
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectFilter(filter: LibraryFilter) {
        _selectedFilter.value = filter
    }

    // Playback actions
    fun playTrack(track: TrackEntity, queue: List<TrackEntity> = filteredTracks.value) {
        val activeQueue = if (queue.isEmpty()) listOf(track) else queue
        playbackEngine.playTrack(track, activeQueue)
    }

    fun togglePlayPause() = playbackEngine.togglePlayPause()
    fun seekTo(positionMs: Long) = playbackEngine.seekTo(positionMs)
    fun skipNext() = playbackEngine.skipToNext()
    fun skipPrevious() = playbackEngine.skipToPrevious()
    fun toggleShuffle() = playbackEngine.toggleShuffle()
    fun cycleRepeatMode() = playbackEngine.cycleRepeatMode()

    // Offline downloads
    fun downloadTrack(track: TrackEntity) {
        if (_downloadProgress.value.containsKey(track.id)) return
        viewModelScope.launch {
            _downloadProgress.update { it + (track.id to 0.05f) }
            try {
                val updated = repository.downloadTrackOffline(track) { progress ->
                    _downloadProgress.update { map -> map + (track.id to progress) }
                }
                playbackEngine.updateTrackReference(updated)
                emitMessage("Saved offline: ${track.title}")
            } catch (e: Exception) {
                emitMessage("Download failed: ${e.message ?: "Unknown error"}")
            } finally {
                _downloadProgress.update { it - track.id }
            }
        }
    }

    fun downloadAllInPlaylist(tracks: List<TrackEntity>) {
        val pending = tracks.filter { !it.isDownloaded }
        if (pending.isEmpty()) {
            emitMessage("All tracks in this playlist are already offline.")
            return
        }
        pending.forEach { downloadTrack(it) }
    }

    fun removeOfflineDownload(track: TrackEntity) {
        viewModelScope.launch {
            repository.removeOfflineDownload(track)
            playbackEngine.updateTrackReference(track.copy(isDownloaded = false, localFilePath = null))
            emitMessage("Removed offline copy: ${track.title}")
        }
    }

    // Playlists
    fun createPlaylist(name: String) {
        viewModelScope.launch {
            try {
                repository.createPlaylist(name)
                emitMessage("Playlist created: ${name.trim()}")
            } catch (e: Exception) {
                emitMessage(e.message ?: "Could not create playlist")
            }
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        viewModelScope.launch {
            repository.renamePlaylist(playlistId, newName)
            emitMessage("Playlist renamed")
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            emitMessage("Playlist deleted")
        }
    }

    fun addTrackToPlaylist(playlistId: Long, trackId: Long, playlistName: String) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, trackId)
            emitMessage("Added to $playlistName")
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
            emitMessage("Removed from playlist")
        }
    }

    // Mixer & 300% boost controls
    fun setVolumeBoost(percent: Int) {
        val clamped = percent.coerceIn(MixerSettings.MIN_VOLUME_PERCENT, MixerSettings.MAX_VOLUME_PERCENT)
        val updated = mixerSettings.value.copy(volumeBoostPercent = clamped)
        playbackEngine.applyMixerSettings(updated)
        viewModelScope.launch { repository.saveMixerSettings(updated) }
    }

    fun setBandLevel(bandIndex: Int, levelMb: Int) {
        val current = mixerSettings.value
        val updatedBands = current.bandLevelsMb.toMutableList()
        if (bandIndex in updatedBands.indices) {
            updatedBands[bandIndex] = levelMb.coerceIn(MixerSettings.MIN_BAND_MB, MixerSettings.MAX_BAND_MB)
        }
        val updated = current.copy(
            bandLevelsMb = updatedBands,
            presetName = MixerSettings.PRESET_CUSTOM,
            isMixerEnabled = true
        )
        playbackEngine.applyMixerSettings(updated)
        viewModelScope.launch { repository.saveMixerSettings(updated) }
    }

    fun setBassBoost(strength: Int) {
        val updated = mixerSettings.value.copy(
            bassBoostStrength = strength.coerceIn(0, 1000),
            presetName = MixerSettings.PRESET_CUSTOM,
            isMixerEnabled = true
        )
        playbackEngine.applyMixerSettings(updated)
        viewModelScope.launch { repository.saveMixerSettings(updated) }
    }

    fun setVirtualizer(strength: Int) {
        val updated = mixerSettings.value.copy(
            virtualizerStrength = strength.coerceIn(0, 1000),
            presetName = MixerSettings.PRESET_CUSTOM,
            isMixerEnabled = true
        )
        playbackEngine.applyMixerSettings(updated)
        viewModelScope.launch { repository.saveMixerSettings(updated) }
    }

    fun toggleMixerEnabled(enabled: Boolean) {
        val updated = mixerSettings.value.copy(isMixerEnabled = enabled)
        playbackEngine.applyMixerSettings(updated)
        viewModelScope.launch { repository.saveMixerSettings(updated) }
    }

    fun applyMixerPreset(presetName: String) {
        val updated = MixerSettings.forPreset(
            name = presetName,
            currentVolume = mixerSettings.value.volumeBoostPercent
        )
        playbackEngine.applyMixerSettings(updated)
        viewModelScope.launch { repository.saveMixerSettings(updated) }
    }

    fun resetMixer() {
        val reset = MixerSettings()
        playbackEngine.applyMixerSettings(reset)
        viewModelScope.launch {
            repository.resetMixerSettings()
            emitMessage("Mixer & volume boost reset to 100%")
        }
    }

    // Admin panel (passcode verified via constant-time SHA-256 digest comparison)
    fun unlockAdmin(passcode: String): Boolean {
        val inputHash = sha256(passcode.trim())
        val isValid = MessageDigest.isEqual(inputHash, ADMIN_PASSCODE_SHA256)
        if (isValid) {
            _adminState.update { it.copy(isUnlocked = true, passcodeError = null) }
            emitMessage("Admin Panel unlocked")
        } else {
            _adminState.update { it.copy(passcodeError = "Incorrect passcode. Please try again.") }
        }
        return isValid
    }

    fun clearAdminError() {
        _adminState.update { it.copy(passcodeError = null) }
    }

    fun lockAdmin() {
        _adminState.update { it.copy(isUnlocked = false, passcodeError = null) }
        emitMessage("Admin Panel locked")
    }

    fun getPickedFileDisplayName(uri: Uri): String? = repository.getFileDisplayName(uri)
    fun getPickedFileSize(uri: Uri): Long = repository.getFileSize(uri)

    fun addLocalTrackFromAdmin(title: String, uri: Uri, isVideo: Boolean, onSuccess: () -> Unit) {
        if (!_adminState.value.isUnlocked) return
        viewModelScope.launch {
            _adminState.update { it.copy(isImporting = true) }
            try {
                val track = repository.importLocalTrack(title, uri, isVideo)
                emitMessage(
                    if (isVideo) "Added HD MP4: ${track.title}" else "Added audio: ${track.title}"
                )
                onSuccess()
            } catch (e: Exception) {
                emitMessage("Failed to add file: ${e.message ?: "Unknown error"}")
            } finally {
                _adminState.update { it.copy(isImporting = false) }
            }
        }
    }

    fun addRemoteStreamFromAdmin(title: String, url: String, isVideo: Boolean, onSuccess: () -> Unit) {
        if (!_adminState.value.isUnlocked) return
        viewModelScope.launch {
            _adminState.update { it.copy(isImporting = true) }
            try {
                val track = repository.addRemoteStreamTrack(title, url, isVideo)
                emitMessage("Added stream: ${track.title}")
                onSuccess()
            } catch (e: Exception) {
                emitMessage(e.message ?: "Invalid stream URL")
            } finally {
                _adminState.update { it.copy(isImporting = false) }
            }
        }
    }

    fun deleteTrackFromAdmin(track: TrackEntity) {
        if (!_adminState.value.isUnlocked) return
        viewModelScope.launch {
            playbackEngine.handleTrackDeleted(track.id)
            repository.deleteTrack(track)
            emitMessage("Deleted: ${track.title}")
        }
    }

    private fun emitMessage(message: String) {
        viewModelScope.launch { _events.emit(message) }
    }

    override fun onCleared() {
        super.onCleared()
        playbackEngine.release()
    }

    companion object {
        // SHA-256 digest of the configured admin passcode ("ishq786")
        private val ADMIN_PASSCODE_SHA256: ByteArray = sha256("ishq786")

        private fun sha256(input: String): ByteArray {
            return MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        }
    }
}
