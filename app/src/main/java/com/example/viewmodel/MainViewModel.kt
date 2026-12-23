package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.PlaybackEngine
import com.example.audio.PlaybackEngineHolder
import com.example.audio.PlaybackUiState
import com.example.data.auth.authStateFlow
import com.example.data.auth.resolveUserEmail
import com.example.data.local.MvPlayerRepository
import com.example.data.model.MixerSettings
import com.example.data.model.PlaylistUiItem
import com.example.data.model.TrackItem
import com.example.data.remote.CloudCatalogRepository
import com.example.data.remote.CloudTrack
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.security.MessageDigest

enum class LibraryFilter(val label: String) {
    ALL("All"),
    AUDIO("Audio"),
    VIDEO("HD MP4"),
    OFFLINE("Downloaded")
}

data class AdminUiState(
    val isUnlocked: Boolean = false,
    val passcodeError: String? = null,
    val authErrorMessage: String? = null,
    val isSaving: Boolean = false,
    val isCheckingLink: Boolean = false,
    val linkCheckMessage: String? = null,
    val linkCheckSuccess: Boolean? = null
)

class MainViewModel(
    appContext: Context,
    private val auth: FirebaseAuth?,
    private val cloudRepository: CloudCatalogRepository?,
    private val localRepository: MvPlayerRepository
) : ViewModel() {

    val isCloudConfigured: Boolean = auth != null && cloudRepository != null

    val playbackEngine: PlaybackEngine = PlaybackEngineHolder.get(appContext)

    private val _adminUser = MutableStateFlow(auth?.currentUser)
    val adminUser: StateFlow<FirebaseUser?> = _adminUser.asStateFlow()

    fun resolveAdminEmail(user: FirebaseUser?): String? = resolveUserEmail(user)

    fun isVerifiedCloudAdmin(user: FirebaseUser?): Boolean {
        val email = resolveUserEmail(user) ?: return false
        return ADMIN_EMAILS.any { it.equals(email, ignoreCase = true) } && user?.isEmailVerified == true
    }

    fun isAuthorizedAdminEmail(user: FirebaseUser?): Boolean {
        val email = resolveUserEmail(user) ?: return false
        return ADMIN_EMAILS.any { it.equals(email, ignoreCase = true) }
    }

    fun refreshAdminUser(reloadFromServer: Boolean = false) {
        val firebaseAuth = auth ?: return
        val current = firebaseAuth.currentUser
        _adminUser.value = current
        if (reloadFromServer && current != null) {
            viewModelScope.launch {
                runCatching { current.reload() }
                    .onSuccess { task ->
                        task.addOnCompleteListener {
                            _adminUser.value = firebaseAuth.currentUser
                        }
                    }
            }
        }
    }

    fun setAdminAuthError(message: String?) {
        _adminState.update { it.copy(authErrorMessage = message) }
    }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(LibraryFilter.ALL)
    val selectedFilter: StateFlow<LibraryFilter> = _selectedFilter.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress.asStateFlow()

    private val _adminState = MutableStateFlow(AdminUiState())
    val adminState: StateFlow<AdminUiState> = _adminState.asStateFlow()

    private val _catalogError = MutableStateFlow<String?>(null)
    val catalogError: StateFlow<String?> = _catalogError.asStateFlow()

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val cloudTracksFlow = if (cloudRepository != null) {
        cloudRepository.observeCatalogTracks()
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing public cloud catalog", root)
                _catalogError.value = root.message ?: "Unable to sync catalog right now"
                emit(emptyList<CloudTrack>())
            }
    } else {
        _catalogError.value = "Cloud config missing in this APK. Add GOOGLE_SERVICES_JSON secret in GitHub and rebuild to sync your cloud library."
        flowOf(emptyList<CloudTrack>())
    }

    val allTracks: StateFlow<List<TrackItem>> = combine(
        cloudTracksFlow,
        localRepository.offlineDownloads
    ) { cloudTracks, downloads ->
        if (cloudRepository != null) {
            _catalogError.value = null
        }
        val downloadMap = downloads.associateBy { it.trackId }
        cloudTracks.map { cloud ->
            val dl = downloadMap[cloud.id]
            val fileReady = dl != null && localRepository.hasOfflineFile(dl.localFilePath)
            TrackItem(
                id = cloud.id,
                title = cloud.title,
                mediaType = cloud.mediaType,
                streamUrl = cloud.streamUrl,
                accentIndex = cloud.accentIndex.toInt().coerceIn(0, 5),
                localFilePath = if (fileReady) dl.localFilePath else null,
                fileSizeBytes = if (fileReady) dl.fileSizeBytes else 0L,
                durationMs = if (fileReady) dl.durationMs else 0L,
                isDownloaded = fileReady
            )
        }
    }
        .onEach { tracks -> playbackEngine.syncOfflineQueue(tracks) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredTracks: StateFlow<List<TrackItem>> = combine(
        allTracks,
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

    // Device-local playlists (zero login required)
    val playlists: StateFlow<List<PlaylistUiItem>> = combine(
        localRepository.localPlaylists,
        localRepository.playlistTrackRefs,
        allTracks
    ) { playlistEntities, refs, tracks ->
        val trackMap = tracks.associateBy { it.id }
        val refsByPlaylist = refs.groupBy { it.playlistId }
        playlistEntities.map { pl ->
            val ids = refsByPlaylist[pl.id].orEmpty().map { it.trackId }
            PlaylistUiItem(
                id = pl.id,
                name = pl.name,
                trackIds = ids,
                tracks = ids.mapNotNull { trackMap[it] }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val mixerSettings: StateFlow<MixerSettings> = localRepository.mixerSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MixerSettings())

    val playbackState: StateFlow<PlaybackUiState> = playbackEngine.state

    init {
        if (auth != null) {
            viewModelScope.launch {
                auth.authStateFlow().collect { user ->
                    _adminUser.value = user
                }
            }
        }
        viewModelScope.launch {
            localRepository.mixerSettings.collect { settings ->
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

    /**
     * Offline-only playback: returns true only when the track is already downloaded on device.
     * If not downloaded, triggers no streaming and returns false so the UI prompts/starts download.
     */
    fun playTrack(track: TrackItem, queue: List<TrackItem> = filteredTracks.value): Boolean {
        if (!track.isDownloaded || track.offlineUriOrNull() == null) {
            emitMessage("Download \"${track.title}\" first to listen offline.")
            return false
        }
        val activeQueue = if (queue.isEmpty()) listOf(track) else queue
        return playbackEngine.playTrack(track, activeQueue)
    }

    fun togglePlayPause() = playbackEngine.togglePlayPause()
    fun seekTo(positionMs: Long) = playbackEngine.seekTo(positionMs)
    fun skipNext() = playbackEngine.skipToNext()
    fun skipPrevious() = playbackEngine.skipToPrevious()
    fun toggleShuffle() = playbackEngine.toggleShuffle()
    fun cycleRepeatMode() = playbackEngine.cycleRepeatMode()
    fun stopPlayback() = playbackEngine.stopPlayback()

    // On-demand offline downloads (saved permanently to device until user removes it)
    fun downloadTrack(track: TrackItem) {
        if (track.isDownloaded) return
        if (_downloadProgress.value.containsKey(track.id)) return
        viewModelScope.launch {
            _downloadProgress.update { it + (track.id to 0.05f) }
            try {
                val updated = localRepository.downloadTrackOffline(track) { progress ->
                    _downloadProgress.update { map -> map + (track.id to progress) }
                }
                playbackEngine.updateTrackReference(updated)
                emitMessage("Downloaded! Tap to play offline: ${track.title}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitMessage("Download failed: ${e.message ?: "Check the HTTPS link"}")
            } finally {
                _downloadProgress.update { it - track.id }
            }
        }
    }

    fun downloadAllInPlaylist(tracks: List<TrackItem>) {
        val pending = tracks.filter { !it.isDownloaded }
        if (pending.isEmpty()) {
            emitMessage("All tracks in this playlist are already downloaded.")
            return
        }
        pending.forEach { downloadTrack(it) }
    }

    fun removeOfflineDownload(track: TrackItem) {
        viewModelScope.launch {
            localRepository.removeOfflineDownload(track.id)
            playbackEngine.updateTrackReference(
                track.copy(isDownloaded = false, localFilePath = null, fileSizeBytes = 0L)
            )
            emitMessage("Removed from device (kept in cloud catalog): ${track.title}")
        }
    }

    // Device-local playlists (zero login required)
    fun createPlaylist(name: String) {
        viewModelScope.launch {
            localRepository.createPlaylist(name)
            emitMessage("Playlist created: ${name.trim()}")
        }
    }

    fun renamePlaylist(playlistId: String, newName: String) {
        viewModelScope.launch {
            localRepository.renamePlaylist(playlistId, newName)
            emitMessage("Playlist renamed")
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            localRepository.deletePlaylist(playlistId)
            emitMessage("Playlist deleted")
        }
    }

    fun addTrackToPlaylist(playlist: PlaylistUiItem, trackId: String) {
        if (playlist.trackIds.contains(trackId)) {
            emitMessage("Already in ${playlist.name}")
            return
        }
        viewModelScope.launch {
            localRepository.addTrackToPlaylist(playlist.id, trackId)
            emitMessage("Added to ${playlist.name}")
        }
    }

    fun removeTrackFromPlaylist(playlist: PlaylistUiItem, trackId: String) {
        viewModelScope.launch {
            localRepository.removeTrackFromPlaylist(playlist.id, trackId)
            emitMessage("Removed from playlist")
        }
    }

    // Mixer & 300% boost controls (device-local audio preferences)
    fun setVolumeBoost(percent: Int) {
        val clamped = percent.coerceIn(MixerSettings.MIN_VOLUME_PERCENT, MixerSettings.MAX_VOLUME_PERCENT)
        val updated = mixerSettings.value.copy(volumeBoostPercent = clamped)
        playbackEngine.applyMixerSettings(updated)
        viewModelScope.launch { localRepository.saveMixerSettings(updated) }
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
        viewModelScope.launch { localRepository.saveMixerSettings(updated) }
    }

    fun setBassBoost(strength: Int) {
        val updated = mixerSettings.value.copy(
            bassBoostStrength = strength.coerceIn(0, 1000),
            presetName = MixerSettings.PRESET_CUSTOM,
            isMixerEnabled = true
        )
        playbackEngine.applyMixerSettings(updated)
        viewModelScope.launch { localRepository.saveMixerSettings(updated) }
    }

    fun setVirtualizer(strength: Int) {
        val updated = mixerSettings.value.copy(
            virtualizerStrength = strength.coerceIn(0, 1000),
            presetName = MixerSettings.PRESET_CUSTOM,
            isMixerEnabled = true
        )
        playbackEngine.applyMixerSettings(updated)
        viewModelScope.launch { localRepository.saveMixerSettings(updated) }
    }

    fun toggleMixerEnabled(enabled: Boolean) {
        val updated = mixerSettings.value.copy(isMixerEnabled = enabled)
        playbackEngine.applyMixerSettings(updated)
        viewModelScope.launch { localRepository.saveMixerSettings(updated) }
    }

    fun applyMixerPreset(presetName: String) {
        val updated = MixerSettings.forPreset(
            name = presetName,
            currentVolume = mixerSettings.value.volumeBoostPercent
        )
        playbackEngine.applyMixerSettings(updated)
        viewModelScope.launch { localRepository.saveMixerSettings(updated) }
    }

    fun resetMixer() {
        val reset = MixerSettings()
        playbackEngine.applyMixerSettings(reset)
        viewModelScope.launch {
            localRepository.resetMixerSettings()
            emitMessage("Mixer & volume boost reset to 100%")
        }
    }

    // Admin panel (passcode verified + optional admin Google Sign-In strictly for cloud writes)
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

    fun clearLinkCheck() {
        _adminState.update { it.copy(linkCheckMessage = null, linkCheckSuccess = null) }
    }

    fun verifyAdminMediaLink(rawUrl: String) {
        if (!_adminState.value.isUnlocked) return
        val resolution = com.example.util.MediaUrlResolver.resolve(rawUrl)
        if (resolution is com.example.util.MediaUrlResolution.Invalid) {
            _adminState.update {
                it.copy(
                    isCheckingLink = false,
                    linkCheckSuccess = false,
                    linkCheckMessage = resolution.message
                )
            }
            return
        }
        viewModelScope.launch {
            _adminState.update {
                it.copy(isCheckingLink = true, linkCheckSuccess = null, linkCheckMessage = null)
            }
            localRepository.verifyMediaLink(rawUrl)
                .onSuccess { check ->
                    val sizePart = if (check.contentLengthBytes > 0L) {
                        " • ${com.example.util.Formatters.formatFileSize(check.contentLengthBytes)}"
                    } else ""
                    val extPart = check.suggestedExtension?.uppercase()?.let { " • $it" }.orEmpty()
                    val msg = "${check.source.label} link verified & ready to post$extPart$sizePart"
                    _adminState.update {
                        it.copy(isCheckingLink = false, linkCheckSuccess = true, linkCheckMessage = msg)
                    }
                }
                .onFailure { error ->
                    _adminState.update {
                        it.copy(
                            isCheckingLink = false,
                            linkCheckSuccess = false,
                            linkCheckMessage = error.message ?: "Could not reach that link."
                        )
                    }
                }
        }
    }

    fun addCloudTrackFromAdmin(title: String, streamUrl: String, isVideo: Boolean, onSuccess: () -> Unit) {
        if (!_adminState.value.isUnlocked) return
        val repo = cloudRepository
        val firebaseAuth = auth
        if (repo == null || firebaseAuth == null) {
            emitMessage("Cloud is not connected in this APK. Add GOOGLE_SERVICES_JSON secret on GitHub and rebuild.")
            return
        }
        if (!isVerifiedCloudAdmin(firebaseAuth.currentUser)) {
            emitMessage("Sign in as Admin ($ADMIN_EMAILS_LABEL) inside this panel to post tracks.")
            return
        }
        if (title.trim().isEmpty()) {
            emitMessage("Enter a track title before posting.")
            return
        }
        when (val resolution = com.example.util.MediaUrlResolver.resolve(streamUrl)) {
            is com.example.util.MediaUrlResolution.Invalid -> {
                _adminState.update {
                    it.copy(linkCheckSuccess = false, linkCheckMessage = resolution.message)
                }
                emitMessage(resolution.message)
                return
            }
            is com.example.util.MediaUrlResolution.Valid -> {
                viewModelScope.launch {
                    _adminState.update { it.copy(isSaving = true) }
                    repo.addCloudTrack(title, resolution.resolved.directUrl, isVideo)
                        .onSuccess {
                            _adminState.update {
                                it.copy(linkCheckSuccess = null, linkCheckMessage = null)
                            }
                            emitMessage(
                                if (isVideo) "Posted HD MP4 to cloud: ${title.trim()}"
                                else "Posted audio to cloud: ${title.trim()}"
                            )
                            onSuccess()
                        }
                        .onFailure { error ->
                            val message = error.message ?: "Could not post to cloud."
                            emitMessage(
                                if (message.contains("PERMISSION_DENIED", ignoreCase = true)) {
                                    "Only verified admin accounts ($ADMIN_EMAILS_LABEL) can post cloud tracks."
                                } else message
                            )
                        }
                    _adminState.update { it.copy(isSaving = false) }
                }
            }
        }
    }

    fun updateCloudTrackFromAdmin(
        trackId: String,
        title: String,
        streamUrl: String,
        isVideo: Boolean,
        onSuccess: () -> Unit
    ) {
        if (!_adminState.value.isUnlocked) return
        val repo = cloudRepository
        val firebaseAuth = auth
        if (repo == null || firebaseAuth == null) {
            emitMessage("Cloud is not connected in this APK. Add GOOGLE_SERVICES_JSON secret on GitHub and rebuild.")
            return
        }
        if (!isVerifiedCloudAdmin(firebaseAuth.currentUser)) {
            emitMessage("Sign in as Admin ($ADMIN_EMAILS_LABEL) inside this panel to update tracks.")
            return
        }
        if (title.trim().isEmpty()) {
            emitMessage("Enter a track title before saving.")
            return
        }
        when (val resolution = com.example.util.MediaUrlResolver.resolve(streamUrl)) {
            is com.example.util.MediaUrlResolution.Invalid -> {
                emitMessage(resolution.message)
                return
            }
            is com.example.util.MediaUrlResolution.Valid -> {
                viewModelScope.launch {
                    _adminState.update { it.copy(isSaving = true) }
                    repo.updateCloudTrack(trackId, title, resolution.resolved.directUrl, isVideo)
                        .onSuccess {
                            emitMessage("Updated cloud track: ${title.trim()}")
                            onSuccess()
                        }
                        .onFailure { error ->
                            val message = error.message ?: "Could not update track."
                            emitMessage(
                                if (message.contains("PERMISSION_DENIED", ignoreCase = true)) {
                                    "Only verified admin accounts ($ADMIN_EMAILS_LABEL) can update cloud tracks."
                                } else message
                            )
                        }
                    _adminState.update { it.copy(isSaving = false) }
                }
            }
        }
    }

    fun deleteCloudTrackFromAdmin(track: TrackItem) {
        if (!_adminState.value.isUnlocked) return
        val repo = cloudRepository
        val firebaseAuth = auth
        if (repo == null || firebaseAuth == null) {
            emitMessage("Cloud is not connected in this APK. Add GOOGLE_SERVICES_JSON secret on GitHub and rebuild.")
            return
        }
        if (!isVerifiedCloudAdmin(firebaseAuth.currentUser)) {
            emitMessage("Sign in as Admin ($ADMIN_EMAILS_LABEL) inside this panel to delete tracks.")
            return
        }
        viewModelScope.launch {
            repo.deleteCloudTrack(track.id)
                .onSuccess {
                    playbackEngine.handleTrackDeleted(track.id)
                    localRepository.removeOfflineDownload(track.id)
                    localRepository.removeTrackFromAllPlaylists(track.id)
                    emitMessage("Deleted from cloud: ${track.title}")
                }
                .onFailure { error ->
                    val message = error.message ?: "Could not delete track."
                    emitMessage(
                        if (message.contains("PERMISSION_DENIED", ignoreCase = true)) {
                            "Only verified admin accounts ($ADMIN_EMAILS_LABEL) can delete cloud tracks."
                        } else message
                    )
                }
        }
    }

    fun notifyMessage(message: String) = emitMessage(message)

    private fun emitMessage(message: String) {
        viewModelScope.launch { _events.emit(message) }
    }

    companion object {
        private const val TAG = "MainViewModel"
        val ADMIN_EMAILS: Set<String> = setOf(
            "sabithvy10@gmail.com",
            "mswalihkpm@gmail.com"
        )
        const val ADMIN_EMAILS_LABEL = "sabithvy10@gmail.com or mswalihkpm@gmail.com"
        private val ADMIN_PASSCODE_SHA256: ByteArray = sha256("ishq786")

        private fun sha256(input: String): ByteArray {
            return MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        }
    }
}
