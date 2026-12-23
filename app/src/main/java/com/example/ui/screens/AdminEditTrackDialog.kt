package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.TrackItem
import com.example.ui.theme.CardStroke
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.MvElectricCyan
import com.example.ui.theme.MvIceGlow
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OfflineEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.MediaLinkSource
import com.example.util.MediaUrlResolution
import com.example.util.MediaUrlResolver

@Composable
fun ResolvedLinkStatusBadge(
    resolution: MediaUrlResolution,
    modifier: Modifier = Modifier
) {
    when (resolution) {
        is MediaUrlResolution.Valid -> {
            val resolved = resolution.resolved
            val tint = when (resolved.source) {
                MediaLinkSource.GOOGLE_DRIVE -> OfflineEmerald
                MediaLinkSource.DROPBOX -> MvElectricCyan
                MediaLinkSource.DIRECT_HTTPS -> MvIceGlow
            }
            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = tint.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, tint.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (resolved.wasConverted) {
                                "${resolved.source.label} link ready • Auto-converted for direct download"
                            } else {
                                "${resolved.source.label} link ready"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = tint
                        )
                    }
                    if (resolved.wasConverted) {
                        Text(
                            text = resolved.directUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        is MediaUrlResolution.Invalid -> {
            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = DangerCoral.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = DangerCoral,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = resolution.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = DangerCoral
                    )
                }
            }
        }
    }
}

@Composable
fun DriveUploadGuideCard(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = ElevatedSlate.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, CardStroke)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudDone,
                    contentDescription = null,
                    tint = MvElectricCyan,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "How to upload using Google Drive",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
            }
            Text(
                text = "1. Upload your MP3 / HD MP4 to Google Drive.\n2. Tap Share → change access to \"Anyone with the link\" (Viewer).\n3. Copy the Drive link, paste it below, tap Verify, then Post.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
fun EditCloudTrackDialog(
    track: TrackItem,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (trackId: String, title: String, streamUrl: String, isVideo: Boolean) -> Unit
) {
    var title by remember(track.id) { mutableStateOf(track.title) }
    var streamUrl by remember(track.id) { mutableStateOf(track.streamUrl) }
    var isVideo by remember(track.id) { mutableStateOf(track.isVideo) }

    val resolution = remember(streamUrl) {
        if (streamUrl.isBlank()) null else MediaUrlResolver.resolve(streamUrl)
    }
    val canSave = title.isNotBlank() && resolution is MediaUrlResolution.Valid && !isSaving

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = ElevatedSlate,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text("Edit Cloud Track", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModeSelectPill(
                        label = "Audio",
                        icon = Icons.Rounded.AudioFile,
                        selected = !isVideo,
                        onClick = { isVideo = false },
                        modifier = Modifier.weight(1f)
                    )
                    ModeSelectPill(
                        label = "HD MP4",
                        icon = Icons.Rounded.VideoFile,
                        selected = isVideo,
                        onClick = { isVideo = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Track Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_edit_title_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MvElectricCyan,
                        unfocusedBorderColor = CardStroke,
                        focusedLabelColor = MvElectricCyan,
                        unfocusedLabelColor = TextSecondary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = MvElectricCyan
                    )
                )

                OutlinedTextField(
                    value = streamUrl,
                    onValueChange = { streamUrl = it },
                    label = { Text("Google Drive / HTTPS Link") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = MvElectricCyan)
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_edit_url_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MvElectricCyan,
                        unfocusedBorderColor = CardStroke,
                        focusedLabelColor = MvElectricCyan,
                        unfocusedLabelColor = TextSecondary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = MvElectricCyan
                    )
                )

                if (resolution != null) {
                    ResolvedLinkStatusBadge(resolution = resolution)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(track.id, title, streamUrl, isVideo) },
                enabled = canSave,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("admin_edit_save_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MvElectricCyan,
                    contentColor = ObsidianVoid,
                    disabledContainerColor = CardStroke,
                    disabledContentColor = TextMuted
                )
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = ObsidianVoid,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Saving...")
                } else {
                    Text("Save Changes")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving,
                modifier = Modifier.height(48.dp)
            ) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
