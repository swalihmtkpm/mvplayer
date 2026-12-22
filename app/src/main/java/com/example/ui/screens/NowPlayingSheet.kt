package com.example.ui.screens

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.audio.PlaybackUiState
import com.example.audio.RepeatModeState
import com.example.data.model.TrackEntity
import com.example.ui.components.AudioWaveformBars
import com.example.ui.components.MvBrandMark
import com.example.ui.theme.BoostAmber
import com.example.ui.theme.BoostHotOrange
import com.example.ui.theme.CardStroke
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MvAzure
import com.example.ui.theme.MvElectricCyan
import com.example.ui.theme.MvIceGlow
import com.example.ui.theme.MvOceanBlue
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OfflineEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.Formatters

@OptIn(UnstableApi::class)
@Composable
fun NowPlayingSheet(
    exoPlayer: ExoPlayer,
    playbackState: PlaybackUiState,
    volumeBoostPercent: Int,
    downloadProgress: Float?,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onVolumeBoostChange: (Int) -> Unit,
    onToggleDownload: (TrackEntity) -> Unit,
    onAddToPlaylist: (TrackEntity) -> Unit,
    onOpenMixer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = playbackState.currentTrack ?: return
    BackHandler(onBack = onDismiss)

    val boostColor = when {
        volumeBoostPercent >= 250 -> BoostHotOrange
        volumeBoostPercent > 200 -> BoostAmber
        else -> MvElectricCyan
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A1D36), ObsidianVoid, Color(0xFF04080F))
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("now_playing_dismiss")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Minimize player",
                        tint = TextPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (track.isVideo) "HD VIDEO PLAYER" else "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall,
                        color = MvElectricCyan
                    )
                    Text(
                        text = if (track.isDownloaded) "Offline Playback" else "High-Quality Stream",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (track.isDownloaded) OfflineEmerald else TextSecondary
                    )
                }

                IconButton(
                    onClick = {
                        onDismiss()
                        onOpenMixer()
                    },
                    modifier = Modifier.testTag("now_playing_open_mixer")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Open Audio Mixer",
                        tint = MvElectricCyan
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Media Viewport (HD MP4 Video OR Glowing Islamic Audio Visualizer)
            if (track.isVideo) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black,
                    border = BorderStroke(1.dp, MvElectricCyan.copy(alpha = 0.45f)),
                    shadowElevation = 12.dp
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    player = exoPlayer
                                    useController = true
                                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                    layoutParams = FrameLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                }
                            },
                            update = { playerView ->
                                if (playerView.player != exoPlayer) {
                                    playerView.player = exoPlayer
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = ObsidianVoid.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, MvElectricCyan.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Rounded.Hd, contentDescription = null, tint = MvElectricCyan, modifier = Modifier.size(14.dp))
                                Text("HD MP4", style = MaterialTheme.typography.labelSmall, color = MvIceGlow)
                            }
                        }
                    }
                }
            } else {
                AudioOrbVisualizer(
                    isPlaying = playbackState.isPlaying,
                    boostPercent = volumeBoostPercent,
                    modifier = Modifier.size(260.dp)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Track Title & Badges
            Text(
                text = track.title,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MvOceanBlue.copy(alpha = 0.35f)
                ) {
                    Text(
                        text = if (track.isVideo) "HD MP4" else "HQ AUDIO",
                        style = MaterialTheme.typography.labelSmall,
                        color = MvIceGlow,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (track.isDownloaded) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = OfflineEmerald.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.OfflinePin, contentDescription = null, tint = OfflineEmerald, modifier = Modifier.size(13.dp))
                            Text("OFFLINE READY", style = MaterialTheme.typography.labelSmall, color = OfflineEmerald)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Seek Slider
            val safeDuration = playbackState.durationMs.coerceAtLeast(1L)
            val sliderValue = playbackState.positionMs.coerceIn(0L, safeDuration).toFloat()
            Slider(
                value = sliderValue,
                onValueChange = { onSeek(it.toLong()) },
                valueRange = 0f..safeDuration.toFloat(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("now_playing_seek_slider"),
                colors = SliderDefaults.colors(
                    thumbColor = MvIceGlow,
                    activeTrackColor = MvElectricCyan,
                    inactiveTrackColor = CardStroke
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = Formatters.formatDuration(playbackState.positionMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Text(
                    text = Formatters.formatDuration(playbackState.durationMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Transport Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(
                    onClick = onToggleShuffle,
                    modifier = Modifier.testTag("now_playing_shuffle")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playbackState.isShuffleEnabled) MvElectricCyan else TextMuted
                    )
                }

                IconButton(
                    onClick = onPrevious,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("now_playing_previous")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous track",
                        tint = TextPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Surface(
                    modifier = Modifier
                        .size(72.dp)
                        .testTag("now_playing_play_pause")
                        .clickable(onClick = onTogglePlayPause),
                    shape = CircleShape,
                    color = Color.Transparent,
                    shadowElevation = 8.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.linearGradient(listOf(MvOceanBlue, MvElectricCyan))),
                        contentAlignment = Alignment.Center
                    ) {
                        if (playbackState.isBuffering) {
                            CircularProgressIndicator(
                                color = ObsidianVoid,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(28.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                                tint = ObsidianVoid,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onNext,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("now_playing_next")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = TextPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }

                IconButton(
                    onClick = onCycleRepeat,
                    modifier = Modifier.testTag("now_playing_repeat")
                ) {
                    Icon(
                        imageVector = if (playbackState.repeatMode == RepeatModeState.ONE) {
                            Icons.Rounded.RepeatOne
                        } else {
                            Icons.Rounded.Repeat
                        },
                        contentDescription = "Repeat mode",
                        tint = if (playbackState.repeatMode != RepeatModeState.OFF) MvElectricCyan else TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Inline 300% Volume Boost Card right inside Now Playing
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MidnightSurface,
                border = BorderStroke(1.dp, boostColor.copy(alpha = if (volumeBoostPercent > 100) 0.55f else 0.25f))
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = boostColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Volume Boost",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "$volumeBoostPercent% (${Formatters.boostDbApprox(volumeBoostPercent)})",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = boostColor
                        )
                    }
                    Slider(
                        value = volumeBoostPercent.toFloat(),
                        onValueChange = { onVolumeBoostChange(it.toInt()) },
                        valueRange = 0f..300f,
                        modifier = Modifier.testTag("now_playing_boost_slider"),
                        colors = SliderDefaults.colors(
                            thumbColor = boostColor,
                            activeTrackColor = boostColor,
                            inactiveTrackColor = CardStroke
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(100, 200, 300).forEach { level ->
                            val selected = volumeBoostPercent == level
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clickable { onVolumeBoostChange(level) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) boostColor.copy(alpha = 0.2f) else ElevatedSlate,
                                border = BorderStroke(1.dp, if (selected) boostColor else CardStroke)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (level == 300) "300% MAX" else "$level%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) boostColor else TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Actions Row (Offline Download + Add to Playlist)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clickable { onToggleDownload(track) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (track.isDownloaded) OfflineEmerald.copy(alpha = 0.14f) else ElevatedSlate,
                    border = BorderStroke(1.dp, if (track.isDownloaded) OfflineEmerald.copy(alpha = 0.6f) else CardStroke)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (downloadProgress != null) {
                            CircularProgressIndicator(
                                progress = { downloadProgress.coerceIn(0f, 1f) },
                                modifier = Modifier.size(18.dp),
                                color = MvElectricCyan,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = if (track.isDownloaded) Icons.Rounded.CheckCircle else Icons.Rounded.Download,
                                contentDescription = null,
                                tint = if (track.isDownloaded) OfflineEmerald else MvElectricCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (track.isDownloaded) "Saved Offline" else "Download",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (track.isDownloaded) OfflineEmerald else TextPrimary
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clickable { onAddToPlaylist(track) },
                    shape = RoundedCornerShape(14.dp),
                    color = ElevatedSlate,
                    border = BorderStroke(1.dp, CardStroke)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            contentDescription = null,
                            tint = MvAzure,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add to Playlist", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AudioOrbVisualizer(
    isPlaying: Boolean,
    boostPercent: Int,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "orb_rotation")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "star_angle"
    )
    val glowColor = if (boostPercent > 200) BoostAmber else MvElectricCyan

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor.copy(alpha = 0.24f), MvOceanBlue.copy(alpha = 0.08f), Color.Transparent),
                    center = center,
                    radius = maxR
                ),
                radius = maxR,
                center = center
            )

            // Rotating Islamic 8-point geometry ring
            rotate(degrees = if (isPlaying) angle else 0f, pivot = center) {
                val square = maxR * 1.18f
                val topLeft = Offset(center.x - square / 2f, center.y - square / 2f)
                drawRect(
                    color = glowColor.copy(alpha = 0.28f),
                    topLeft = topLeft,
                    size = Size(square, square),
                    style = Stroke(width = 2.dp.toPx())
                )
                rotate(degrees = 45f, pivot = center) {
                    drawRect(
                        color = MvAzure.copy(alpha = 0.35f),
                        topLeft = topLeft,
                        size = Size(square, square),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }

            drawCircle(
                color = CardStroke.copy(alpha = 0.8f),
                radius = maxR * 0.56f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            MvBrandMark(size = 86.dp)
            if (isPlaying) {
                Spacer(modifier = Modifier.height(6.dp))
                AudioWaveformBars(color = glowColor, modifier = Modifier.size(width = 28.dp, height = 18.dp))
            }
        }
    }
}
