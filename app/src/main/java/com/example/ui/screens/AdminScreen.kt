package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.TrackEntity
import com.example.ui.components.MvBrandMark
import com.example.ui.components.NasheedArtTile
import com.example.ui.theme.CardStroke
import com.example.ui.theme.DangerCoral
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
import com.example.viewmodel.AdminUiState

@Composable
fun AdminScreen(
    adminState: AdminUiState,
    tracks: List<TrackEntity>,
    onUnlock: (String) -> Boolean,
    onClearError: () -> Unit,
    onLock: () -> Unit,
    getFileDisplayName: (Uri) -> String?,
    getFileSize: (Uri) -> Long,
    onAddLocalTrack: (title: String, uri: Uri, isVideo: Boolean, onDone: () -> Unit) -> Unit,
    onAddRemoteStream: (title: String, url: String, isVideo: Boolean, onDone: () -> Unit) -> Unit,
    onDeleteTrack: (TrackEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!adminState.isUnlocked) {
        AdminLockView(
            errorMessage = adminState.passcodeError,
            onUnlock = onUnlock,
            onClearError = onClearError,
            modifier = modifier
        )
    } else {
        AdminDashboardView(
            isImporting = adminState.isImporting,
            tracks = tracks,
            onLock = onLock,
            getFileDisplayName = getFileDisplayName,
            getFileSize = getFileSize,
            onAddLocalTrack = onAddLocalTrack,
            onAddRemoteStream = onAddRemoteStream,
            onDeleteTrack = onDeleteTrack,
            modifier = modifier
        )
    }
}

@Composable
private fun AdminLockView(
    errorMessage: String?,
    onUnlock: (String) -> Boolean,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var passcode by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(bottom = 110.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = MidnightSurface,
            border = BorderStroke(1.dp, MvElectricCyan.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(MvOceanBlue.copy(alpha = 0.16f), Color.Transparent)
                        )
                    )
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .background(ElevatedSlate),
                    contentAlignment = Alignment.Center
                ) {
                    MvBrandMark(size = 46.dp)
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MvElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Admin Panel",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Enter the admin passcode to upload audio nasheeds, HD MP4 videos, or manage the library.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                OutlinedTextField(
                    value = passcode,
                    onValueChange = {
                        passcode = it
                        if (errorMessage != null) onClearError()
                    },
                    label = { Text("Admin Passcode") },
                    singleLine = true,
                    isError = errorMessage != null,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (passwordVisible) "Hide passcode" else "Show passcode",
                                tint = TextSecondary
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (passcode.isNotBlank() && onUnlock(passcode)) {
                                passcode = ""
                            }
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_passcode_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MvElectricCyan,
                        unfocusedBorderColor = CardStroke,
                        errorBorderColor = DangerCoral,
                        focusedLabelColor = MvElectricCyan,
                        unfocusedLabelColor = TextSecondary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = MvElectricCyan
                    )
                )

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = DangerCoral,
                        modifier = Modifier.testTag("admin_passcode_error")
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        if (onUnlock(passcode)) {
                            passcode = ""
                        }
                    },
                    enabled = passcode.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("admin_unlock_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MvElectricCyan,
                        contentColor = ObsidianVoid,
                        disabledContainerColor = CardStroke,
                        disabledContentColor = TextMuted
                    )
                ) {
                    Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Unlock Admin Panel", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun AdminDashboardView(
    isImporting: Boolean,
    tracks: List<TrackEntity>,
    onLock: () -> Unit,
    getFileDisplayName: (Uri) -> String?,
    getFileSize: (Uri) -> Long,
    onAddLocalTrack: (title: String, uri: Uri, isVideo: Boolean, onDone: () -> Unit) -> Unit,
    onAddRemoteStream: (title: String, url: String, isVideo: Boolean, onDone: () -> Unit) -> Unit,
    onDeleteTrack: (TrackEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var isVideoMode by remember { mutableStateOf(false) }
    var useStreamUrl by remember { mutableStateOf(false) }
    var trackName by remember { mutableStateOf("") }
    var streamUrl by remember { mutableStateOf("") }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var pickedFileName by remember { mutableStateOf<String?>(null) }
    var pickedFileSize by remember { mutableStateOf(0L) }
    var deleteTarget by remember { mutableStateOf<TrackEntity?>(null) }

    // Zero-permission Storage Access Framework picker
    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            pickedUri = uri
            val name = getFileDisplayName(uri)
            pickedFileName = name
            pickedFileSize = getFileSize(uri)
            if (trackName.isBlank() && !name.isNullOrBlank()) {
                trackName = name.substringBeforeLast('.')
            }
        }
    }

    val audioCount = tracks.count { !it.isVideo }
    val videoCount = tracks.count { it.isVideo }
    val offlineCount = tracks.count { it.isDownloaded }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Admin Console",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Upload Audio & HD MP4 files with name only",
                        style = MaterialTheme.typography.bodySmall,
                        color = MvElectricCyan
                    )
                }
                OutlinedButton(
                    onClick = onLock,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("admin_lock_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CardStroke)
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Lock", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Quick Metrics Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminStatChip("Total", tracks.size.toString(), MvElectricCyan, Modifier.weight(1f))
                AdminStatChip("Audio", audioCount.toString(), MvAzure, Modifier.weight(1f))
                AdminStatChip("HD MP4", videoCount.toString(), MvIceGlow, Modifier.weight(1f))
                AdminStatChip("Offline", offlineCount.toString(), OfflineEmerald, Modifier.weight(1f))
            }
        }

        // Upload / Add Media Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MidnightSurface,
                border = BorderStroke(1.dp, MvElectricCyan.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Add New Track",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )

                    // Audio vs HD MP4 selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ModeSelectPill(
                            label = "Audio File",
                            icon = Icons.Rounded.AudioFile,
                            selected = !isVideoMode,
                            onClick = {
                                if (isVideoMode) {
                                    isVideoMode = false
                                    pickedUri = null
                                    pickedFileName = null
                                    pickedFileSize = 0L
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_mode_audio")
                        )
                        ModeSelectPill(
                            label = "HD MP4 Video",
                            icon = Icons.Rounded.VideoFile,
                            selected = isVideoMode,
                            onClick = {
                                if (!isVideoMode) {
                                    isVideoMode = true
                                    pickedUri = null
                                    pickedFileName = null
                                    pickedFileSize = 0L
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_mode_video")
                        )
                    }

                    // Device File vs Optional HTTPS Stream URL
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SourceToggleChip(
                            label = "Device File",
                            icon = Icons.Rounded.UploadFile,
                            selected = !useStreamUrl,
                            onClick = { useStreamUrl = false },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_source_file")
                        )
                        SourceToggleChip(
                            label = "Stream URL",
                            icon = Icons.Rounded.Link,
                            selected = useStreamUrl,
                            onClick = { useStreamUrl = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_source_url")
                        )
                    }

                    // Track Name (Required)
                    OutlinedTextField(
                        value = trackName,
                        onValueChange = { trackName = it },
                        label = { Text(if (isVideoMode) "Video Name" else "Music / Nasheed Name") },
                        placeholder = { Text("Enter display title", color = TextMuted) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_track_name_input"),
                        shape = RoundedCornerShape(14.dp),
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

                    if (!useStreamUrl) {
                        // Pick Media File Button
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_pick_file_button")
                                .clickable {
                                    val mimeTypes = if (isVideoMode) {
                                        arrayOf("video/mp4", "video/*")
                                    } else {
                                        arrayOf("audio/*")
                                    }
                                    mediaPicker.launch(mimeTypes)
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = ElevatedSlate,
                            border = BorderStroke(
                                1.dp,
                                if (pickedUri != null) OfflineEmerald.copy(alpha = 0.6f) else MvAzure.copy(alpha = 0.5f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isVideoMode) Icons.Rounded.Hd else Icons.Rounded.UploadFile,
                                    contentDescription = null,
                                    tint = if (pickedUri != null) OfflineEmerald else MvElectricCyan,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pickedFileName
                                            ?: if (isVideoMode) "Select HD MP4 Video File" else "Select Music / Audio File",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (pickedUri != null) {
                                            "Ready • ${Formatters.formatFileSize(pickedFileSize)}"
                                        } else {
                                            if (isVideoMode) "MP4 / MKV / WebM supported" else "MP3 / M4A / WAV / FLAC / OGG"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (pickedUri != null) OfflineEmerald else TextSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = streamUrl,
                            onValueChange = { streamUrl = it },
                            label = { Text("HTTPS Stream URL") },
                            placeholder = { Text("https://example.com/nasheed.mp3", color = TextMuted) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_stream_url_input"),
                            shape = RoundedCornerShape(14.dp),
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
                    }

                    val canSubmit = if (useStreamUrl) {
                        trackName.isNotBlank() && streamUrl.isNotBlank() && !isImporting
                    } else {
                        pickedUri != null && trackName.isNotBlank() && !isImporting
                    }

                    Button(
                        onClick = {
                            if (useStreamUrl) {
                                onAddRemoteStream(trackName, streamUrl, isVideoMode) {
                                    trackName = ""
                                    streamUrl = ""
                                }
                            } else {
                                val uri = pickedUri ?: return@Button
                                onAddLocalTrack(trackName, uri, isVideoMode) {
                                    trackName = ""
                                    pickedUri = null
                                    pickedFileName = null
                                    pickedFileSize = 0L
                                }
                            }
                        },
                        enabled = canSubmit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_submit_track_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MvElectricCyan,
                            contentColor = ObsidianVoid,
                            disabledContainerColor = CardStroke,
                            disabledContentColor = TextMuted
                        )
                    ) {
                        if (isImporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = ObsidianVoid,
                                strokeWidth = 2.5.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Saving...", style = MaterialTheme.typography.labelLarge)
                        } else {
                            Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isVideoMode) "Add HD MP4 to Library" else "Add Music to Library",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // Catalog Management Header
        item {
            Text(
                text = "MANAGE LIBRARY (${tracks.size})",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                modifier = Modifier.padding(start = 2.dp, top = 4.dp)
            )
        }

        if (tracks.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MidnightSurface,
                    border = BorderStroke(1.dp, CardStroke),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Uploaded tracks will appear here so you can review or remove them anytime.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(tracks, key = { it.id }) { track ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MidnightSurface,
                    border = BorderStroke(1.dp, CardStroke),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NasheedArtTile(
                            accentIndex = track.accentIndex,
                            isVideo = track.isVideo,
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (track.isVideo) "HD MP4" else "AUDIO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MvElectricCyan
                                )
                                Text(
                                    text = Formatters.formatFileSize(track.fileSizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                if (track.isDownloaded) {
                                    Icon(
                                        imageVector = Icons.Rounded.OfflinePin,
                                        contentDescription = "Offline ready",
                                        tint = OfflineEmerald,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { deleteTarget = track },
                            modifier = Modifier.testTag("admin_delete_track_${track.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete track",
                                tint = DangerCoral
                            )
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = ElevatedSlate,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Delete track?") },
            text = { Text("Permanently remove \"${target.title}\" and its offline copy from MV PLAYER?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTrack(target)
                        deleteTarget = null
                    }
                ) {
                    Text("Delete", color = DangerCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun AdminStatChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MidnightSurface,
        border = BorderStroke(1.dp, CardStroke)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun ModeSelectPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(50.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(13.dp),
        color = if (selected) MvOceanBlue.copy(alpha = 0.42f) else ElevatedSlate,
        border = BorderStroke(1.dp, if (selected) MvElectricCyan else CardStroke)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MvIceGlow else TextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MvIceGlow else TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SourceToggleChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(11.dp),
        color = if (selected) MvElectricCyan.copy(alpha = 0.16f) else ObsidianVoid.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, if (selected) MvElectricCyan.copy(alpha = 0.7f) else CardStroke)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MvElectricCyan else TextMuted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MvIceGlow else TextSecondary
            )
        }
    }
}
