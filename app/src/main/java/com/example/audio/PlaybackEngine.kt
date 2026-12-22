package com.example.audio

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.model.MixerSettings
import com.example.data.model.TrackEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

enum class RepeatModeState { OFF, ALL, ONE }

data class PlaybackUiState(
    val currentTrack: TrackEntity? = null,
    val queue: List<TrackEntity> = emptyList(),
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isShuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.OFF,
    val audioEffectsAvailable: Boolean = true,
    val boostActivePercent: Int = 100,
    val playbackError: String? = null
)

@OptIn(UnstableApi::class)
class PlaybackEngine(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private val loadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(
            /* minBufferMs = */ 15_000,
            /* maxBufferMs = */ 60_000,
            /* bufferForPlaybackMs = */ 500,
            /* bufferForPlaybackAfterRebufferMs = */ 1_500
        )
        .setPrioritizeTimeOverSizeThresholds(true)
        .build()

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(appContext)
        .setLoadControl(loadControl)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .setUsage(C.USAGE_MEDIA)
                .build(),
            /* handleAudioFocus = */ true
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var currentMixer: MixerSettings = MixerSettings()
    private var attachedSessionId: Int = C.AUDIO_SESSION_ID_UNSET

    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null

    private val progressRunnable = object : Runnable {
        override fun run() {
            val dur = exoPlayer.duration.takeIf { it > 0L && it != C.TIME_UNSET }
                ?: _state.value.currentTrack?.durationMs
                ?: 0L
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            _state.update { it.copy(positionMs = pos, durationMs = dur) }
            if (exoPlayer.isPlaying) {
                mainHandler.postDelayed(this, 250L)
            }
        }
    }

    init {
        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying, playbackError = if (isPlaying) null else it.playbackError) }
                if (isPlaying) {
                    attachEffectsIfNeeded(exoPlayer.audioSessionId)
                    applyMixerSettings(currentMixer)
                    startProgressTicker()
                } else {
                    stopProgressTicker()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val buffering = playbackState == Player.STATE_BUFFERING
                val dur = exoPlayer.duration.takeIf { it > 0L && it != C.TIME_UNSET }
                    ?: _state.value.currentTrack?.durationMs
                    ?: 0L
                _state.update { it.copy(isBuffering = buffering, durationMs = dur) }
                if (playbackState == Player.STATE_READY) {
                    attachEffectsIfNeeded(exoPlayer.audioSessionId)
                    applyMixerSettings(currentMixer)
                } else if (playbackState == Player.STATE_ENDED) {
                    handleTrackEnded()
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                attachEffectsIfNeeded(audioSessionId)
                applyMixerSettings(currentMixer)
            }

            override fun onPlayerError(error: PlaybackException) {
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        playbackError = error.localizedMessage ?: "Unable to play this media file."
                    )
                }
            }
        })
    }

    fun playTrack(track: TrackEntity, queue: List<TrackEntity> = listOf(track)) {
        val normalizedQueue = if (queue.any { it.id == track.id }) queue else listOf(track) + queue
        _state.update {
            it.copy(
                currentTrack = track,
                queue = normalizedQueue,
                positionMs = 0L,
                durationMs = track.durationMs,
                playbackError = null
            )
        }
        val mediaUri = Uri.parse(track.playableUri())
        val mediaItem = MediaItem.Builder()
            .setMediaId(track.id.toString())
            .setUri(mediaUri)
            .build()
        exoPlayer.setMediaItem(mediaItem)
        exoPlayer.prepare()
        attachEffectsIfNeeded(exoPlayer.audioSessionId)
        applyMixerSettings(currentMixer)
        exoPlayer.playWhenReady = true
    }

    fun togglePlayPause() {
        if (_state.value.currentTrack == null) return
        if (exoPlayer.playbackState == Player.STATE_ENDED) {
            exoPlayer.seekTo(0L)
            exoPlayer.playWhenReady = true
            return
        }
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            exoPlayer.play()
        }
    }

    fun pause() {
        exoPlayer.pause()
    }

    fun seekTo(positionMs: Long) {
        val target = positionMs.coerceAtLeast(0L)
        exoPlayer.seekTo(target)
        _state.update { it.copy(positionMs = target) }
    }

    fun skipToNext() {
        val currentState = _state.value
        val queue = currentState.queue
        if (queue.isEmpty()) return
        val currentIdx = queue.indexOfFirst { it.id == currentState.currentTrack?.id }
        val nextTrack = if (currentState.isShuffleEnabled && queue.size > 1) {
            val candidates = queue.filterNot { it.id == currentState.currentTrack?.id }
            candidates.random()
        } else {
            val nextIdx = if (currentIdx < 0) 0 else (currentIdx + 1) % queue.size
            queue[nextIdx]
        }
        playTrack(nextTrack, queue)
    }

    fun skipToPrevious() {
        val currentState = _state.value
        if (exoPlayer.currentPosition > 3_000L) {
            seekTo(0L)
            return
        }
        val queue = currentState.queue
        if (queue.isEmpty()) return
        val currentIdx = queue.indexOfFirst { it.id == currentState.currentTrack?.id }
        val prevIdx = if (currentIdx <= 0) queue.lastIndex else currentIdx - 1
        playTrack(queue[prevIdx], queue)
    }

    fun toggleShuffle() {
        _state.update { it.copy(isShuffleEnabled = !it.isShuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _state.update {
            val next = when (it.repeatMode) {
                RepeatModeState.OFF -> RepeatModeState.ALL
                RepeatModeState.ALL -> RepeatModeState.ONE
                RepeatModeState.ONE -> RepeatModeState.OFF
            }
            it.copy(repeatMode = next)
        }
    }

    fun updateTrackReference(updatedTrack: TrackEntity) {
        _state.update { st ->
            val updatedQueue = st.queue.map { if (it.id == updatedTrack.id) updatedTrack else it }
            val updatedCurrent = if (st.currentTrack?.id == updatedTrack.id) updatedTrack else st.currentTrack
            st.copy(queue = updatedQueue, currentTrack = updatedCurrent)
        }
    }

    fun handleTrackDeleted(trackId: Long) {
        _state.update { st ->
            val updatedQueue = st.queue.filterNot { it.id == trackId }
            if (st.currentTrack?.id == trackId) {
                exoPlayer.stop()
                exoPlayer.clearMediaItems()
                st.copy(
                    currentTrack = null,
                    queue = updatedQueue,
                    isPlaying = false,
                    positionMs = 0L,
                    durationMs = 0L
                )
            } else {
                st.copy(queue = updatedQueue)
            }
        }
    }

    fun clearError() {
        _state.update { it.copy(playbackError = null) }
    }

    fun applyMixerSettings(settings: MixerSettings) {
        currentMixer = settings
        val clampedBoost = settings.volumeBoostPercent
            .coerceIn(MixerSettings.MIN_VOLUME_PERCENT, MixerSettings.MAX_VOLUME_PERCENT)
        _state.update { it.copy(boostActivePercent = clampedBoost) }

        // 0..100% maps smoothly to ExoPlayer linear gain;
        // 101..300% locks ExoPlayer at 1.0f and drives LoudnessEnhancer up to +20 dB (2000 mB).
        if (clampedBoost <= 100) {
            exoPlayer.volume = clampedBoost / 100f
            runCatching {
                loudnessEnhancer?.setTargetGain(0)
                loudnessEnhancer?.enabled = false
            }
        } else {
            exoPlayer.volume = 1.0f
            val boostRatio = (clampedBoost - 100) / 200f
            val targetGainMb = (boostRatio * 2000f).roundToInt().coerceIn(0, 2000)
            runCatching {
                loudnessEnhancer?.enabled = true
                loudnessEnhancer?.setTargetGain(targetGainMb)
            }
        }

        val eq = equalizer
        if (eq != null) {
            runCatching {
                eq.enabled = settings.isMixerEnabled
                val range = eq.bandLevelRange
                val minLevel = range[0].toInt()
                val maxLevel = range[1].toInt()
                val deviceBands = eq.numberOfBands.toInt()
                for (bandIdx in 0 until deviceBands) {
                    val mappedIndex = ((bandIdx.toFloat() / deviceBands.coerceAtLeast(1)) * settings.bandLevelsMb.size)
                        .toInt()
                        .coerceIn(0, settings.bandLevelsMb.lastIndex)
                    val desiredMb = if (settings.isMixerEnabled) settings.bandLevelsMb[mappedIndex] else 0
                    val clampedMb = desiredMb.coerceIn(minLevel, maxLevel)
                    eq.setBandLevel(bandIdx.toShort(), clampedMb.toShort())
                }
            }
        }

        runCatching {
            bassBoost?.enabled = settings.isMixerEnabled && settings.bassBoostStrength > 0
            if (bassBoost?.strengthSupported == true) {
                bassBoost?.setStrength(settings.bassBoostStrength.coerceIn(0, 1000).toShort())
            }
        }

        runCatching {
            virtualizer?.enabled = settings.isMixerEnabled && settings.virtualizerStrength > 0
            if (virtualizer?.strengthSupported == true) {
                virtualizer?.setStrength(settings.virtualizerStrength.coerceIn(0, 1000).toShort())
            }
        }
    }

    private fun handleTrackEnded() {
        val currentState = _state.value
        val queue = currentState.queue
        if (queue.isEmpty()) {
            _state.update { it.copy(isPlaying = false, positionMs = 0L) }
            return
        }
        when (currentState.repeatMode) {
            RepeatModeState.ONE -> {
                exoPlayer.seekTo(0L)
                exoPlayer.playWhenReady = true
            }
            RepeatModeState.ALL -> {
                skipToNext()
            }
            RepeatModeState.OFF -> {
                val idx = queue.indexOfFirst { it.id == currentState.currentTrack?.id }
                if (currentState.isShuffleEnabled && queue.size > 1) {
                    skipToNext()
                } else if (idx in 0 until queue.lastIndex) {
                    playTrack(queue[idx + 1], queue)
                } else {
                    _state.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
                }
            }
        }
    }

    private fun attachEffectsIfNeeded(sessionId: Int) {
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId == 0) return
        if (sessionId == attachedSessionId && loudnessEnhancer != null) return

        releaseEffects()
        attachedSessionId = sessionId
        var available = false

        runCatching {
            loudnessEnhancer = LoudnessEnhancer(sessionId).apply { enabled = false }
            available = true
        }
        runCatching {
            equalizer = Equalizer(0, sessionId).apply { enabled = currentMixer.isMixerEnabled }
            available = true
        }
        runCatching {
            bassBoost = BassBoost(0, sessionId)
        }
        runCatching {
            virtualizer = Virtualizer(0, sessionId)
        }

        _state.update { it.copy(audioEffectsAvailable = available) }
    }

    private fun startProgressTicker() {
        mainHandler.removeCallbacks(progressRunnable)
        mainHandler.post(progressRunnable)
    }

    private fun stopProgressTicker() {
        mainHandler.removeCallbacks(progressRunnable)
    }

    private fun releaseEffects() {
        runCatching { loudnessEnhancer?.release() }
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        loudnessEnhancer = null
        equalizer = null
        bassBoost = null
        virtualizer = null
    }

    fun release() {
        stopProgressTicker()
        releaseEffects()
        exoPlayer.release()
    }
}
