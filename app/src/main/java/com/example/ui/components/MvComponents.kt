package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.TrackItem
import com.example.ui.theme.BoostAmber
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Exact user-provided MV PLAYER logo rendered cleanly with subtle dark-mode glow framing.
 */
@Composable
fun MvBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Image(
        painter = painterResource(id = R.drawable.mv_player_logo),
        contentDescription = "MV PLAYER logo",
        modifier = modifier.size(size),
        contentScale = ContentScale.Fit
    )
}

private val NasheedPalettes = listOf(
    Pair(Color(0xFF062C4E), Color(0xFF00D4EE)),
    Pair(Color(0xFF0A2A43), Color(0xFF009FD4)),
    Pair(Color(0xFF072B38), Color(0xFF2EE6A8)),
    Pair(Color(0xFF0B2242), Color(0xFF56CCF2)),
    Pair(Color(0xFF05243A), Color(0xFF00B4DB)),
    Pair(Color(0xFF082038), Color(0xFF6CF0FF))
)

/**
 * Sleek geometric Islamic 8-point star artwork tile derived from the logo's ocean-cyan palette.
 */
@Composable
fun NasheedArtTile(
    accentIndex: Int,
    isVideo: Boolean,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp
) {
    val palette = NasheedPalettes[accentIndex.mod(NasheedPalettes.size)]
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(palette.first, ObsidianVoid)
                )
            )
            .border(
                width = 1.dp,
                color = if (isPlaying) MvElectricCyan else palette.second.copy(alpha = 0.28f),
                shape = RoundedCornerShape(cornerRadius)
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension * 0.42f

            // Ambient radial glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.second.copy(alpha = 0.25f), Color.Transparent),
                    center = center,
                    radius = size.minDimension * 0.72f
                ),
                radius = size.minDimension * 0.72f,
                center = center
            )

            // 8-point geometric Islamic star (rub el hizb motif)
            val squareSize = radius * 1.15f
            val topLeft = Offset(center.x - squareSize / 2f, center.y - squareSize / 2f)
            val stroke = Stroke(width = (size.minDimension * 0.028f).coerceAtLeast(1.2f))
            drawRect(
                color = palette.second.copy(alpha = 0.35f),
                topLeft = topLeft,
                size = Size(squareSize, squareSize),
                style = stroke
            )
            rotate(degrees = 45f, pivot = center) {
                drawRect(
                    color = palette.second.copy(alpha = 0.55f),
                    topLeft = topLeft,
                    size = Size(squareSize, squareSize),
                    style = stroke
                )
            }
        }

        if (isPlaying) {
            AudioWaveformBars(color = MvIceGlow, modifier = Modifier.size(22.dp))
        } else {
            Icon(
                imageVector = if (isVideo) Icons.Rounded.Videocam else Icons.Rounded.MusicNote,
                contentDescription = if (isVideo) "HD MP4 Video" else "Audio Nasheed",
                tint = palette.second,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun AudioWaveformBars(
    color: Color = MvElectricCyan,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "eq_bars")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eq_phase"
    )
    Canvas(modifier = modifier) {
        val barCount = 3
        val gap = size.width * 0.14f
        val barWidth = (size.width - gap * (barCount - 1)) / barCount
        for (i in 0 until barCount) {
            val wave = (sin(phase + i * 1.4f) + 1f) / 2f
            val barHeight = size.height * (0.30f + 0.65f * wave)
            val left = i * (barWidth + gap)
            drawRoundRect(
                color = color,
                topLeft = Offset(left, size.height - barHeight),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun TrackRowCard(
    track: TrackItem,
    isCurrentTrack: Boolean,
    isPlaying: Boolean,
    downloadProgress: Float?,
    onPlayClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isCurrentTrack) MvElectricCyan.copy(alpha = 0.65f) else CardStroke.copy(alpha = 0.7f)
    val bgColor = if (isCurrentTrack) ElevatedSlate else MidnightSurface

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("track_item_card_${track.id}")
            .clickable(onClick = onPlayClick),
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = if (isCurrentTrack) 4.dp else 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NasheedArtTile(
                    accentIndex = track.accentIndex,
                    isVideo = track.isVideo,
                    isPlaying = isCurrentTrack && isPlaying,
                    modifier = Modifier.size(54.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isCurrentTrack) MvIceGlow else TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Format pill
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (track.isVideo) MvOceanBlue.copy(alpha = 0.35f) else MvAzure.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (track.isVideo) {
                                    Icon(
                                        imageVector = Icons.Rounded.Hd,
                                        contentDescription = null,
                                        tint = MvElectricCyan,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = if (track.isVideo) "HD MP4" else "AUDIO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (track.isVideo) MvIceGlow else MvElectricCyan
                                )
                            }
                        }

                        if (track.isDownloaded) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OfflinePin,
                                    contentDescription = "Available offline",
                                    tint = OfflineEmerald,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "OFFLINE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OfflineEmerald
                                )
                            }
                        }

                        if (track.durationMs > 0L) {
                            Text(
                                text = Formatters.formatDuration(track.durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        } else if (track.isDownloaded && track.fileSizeBytes > 0L) {
                            Text(
                                text = Formatters.formatFileSize(track.fileSizeBytes),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        } else if (!track.isDownloaded) {
                            Text(
                                text = "DOWNLOAD TO PLAY",
                                style = MaterialTheme.typography.labelSmall,
                                color = MvElectricCyan.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                // Download / Offline Action (48dp touch target)
                IconButton(
                    onClick = onDownloadClick,
                    modifier = Modifier.testTag("download_track_button_${track.id}")
                ) {
                    when {
                        downloadProgress != null -> {
                            CircularProgressIndicator(
                                progress = { downloadProgress.coerceIn(0f, 1f) },
                                modifier = Modifier.size(20.dp),
                                color = MvElectricCyan,
                                strokeWidth = 2.5.dp,
                                trackColor = CardStroke
                            )
                        }
                        track.isDownloaded -> {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Downloaded for offline playback. Tap to remove offline copy.",
                                tint = OfflineEmerald,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = "Download for offline playback",
                                tint = MvElectricCyan,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Add to Playlist Action (48dp touch target)
                IconButton(
                    onClick = onAddToPlaylistClick,
                    modifier = Modifier.testTag("playlist_add_button_${track.id}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        contentDescription = "Add to playlist",
                        tint = TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            if (downloadProgress != null) {
                LinearProgressIndicator(
                    progress = { downloadProgress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp),
                    color = MvElectricCyan,
                    trackColor = CardStroke
                )
            }
        }
    }
}

@Composable
fun MiniPlayerBar(
    track: TrackItem,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    boostPercent: Int,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("mini_player_bar")
            .clickable(onClick = onOpenPlayer),
        shape = RoundedCornerShape(18.dp),
        color = ElevatedSlate.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, MvElectricCyan.copy(alpha = 0.35f)),
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NasheedArtTile(
                    accentIndex = track.accentIndex,
                    isVideo = track.isVideo,
                    isPlaying = isPlaying,
                    modifier = Modifier.size(44.dp),
                    cornerRadius = 11.dp
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (track.isVideo) "HD MP4 • Offline" else "Offline Playback",
                            style = MaterialTheme.typography.labelSmall,
                            color = OfflineEmerald
                        )
                        if (boostPercent > 100) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = (if (boostPercent > 200) BoostAmber else MvElectricCyan).copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "$boostPercent%",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (boostPercent > 200) BoostAmber else MvIceGlow,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("mini_player_play_pause")
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(MvOceanBlue, MvElectricCyan))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = ObsidianVoid,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier.testTag("mini_player_next")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = TextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = MvElectricCyan,
                trackColor = CardStroke.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
fun CrescentDividerAccent(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.height(20.dp).fillMaxWidth()) {
        val midY = size.height / 2f
        val lineEnd = size.width * 0.42f
        drawLine(
            brush = Brush.horizontalGradient(listOf(Color.Transparent, MvElectricCyan.copy(alpha = 0.45f))),
            start = Offset(0f, midY),
            end = Offset(lineEnd, midY),
            strokeWidth = 1.5f
        )
        drawLine(
            brush = Brush.horizontalGradient(listOf(MvElectricCyan.copy(alpha = 0.45f), Color.Transparent)),
            start = Offset(size.width - lineEnd, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.5f
        )
        val cx = size.width / 2f
        val diamond = Path().apply {
            moveTo(cx, midY - 6f)
            lineTo(cx + 6f, midY)
            lineTo(cx, midY + 6f)
            lineTo(cx - 6f, midY)
            close()
        }
        drawPath(diamond, color = MvElectricCyan.copy(alpha = 0.8f))
    }
}
