package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.VerifiedUser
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
import com.example.data.model.TrackItem
import com.example.ui.components.MvBrandMark
import com.example.ui.components.NasheedArtTile
import com.example.ui.theme.BoostAmber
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
import com.example.viewmodel.AdminUiState
import com.example.viewmodel.MainViewModel

@Composable
fun AdminScreen(
    adminState: AdminUiState,
    userEmail: String?,
    isCloudAdminAccount: Boolean,
    isSigningIn: Boolean,
    tracks: List<TrackItem>,
    onUnlock: (String) -> Boolean,
    onClearError: () -> Unit,
    onLock: () -> Unit,
    onAdminSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onAddCloudTrack: (title: String, streamUrl: String, isVideo: Boolean, onDone: () -> Unit) -> Unit,
    onDeleteCloudTrack: (TrackItem) -> Unit,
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
            isSaving = adminState.isSaving,
            userEmail = userEmail,
            isCloudAdminAccount = isCloudAdminAccount,
            isSigningIn = isSigningIn,
            tracks = tracks,
            onLock = onLock,
            onAdminSignIn = onAdminSignIn,
            onSignOut = onSignOut,
            onAddCloudTrack = onAddCloudTrack,
            onDeleteCloudTrack = onDeleteCloudTrack,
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

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MvElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Cloud Admin Panel",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Enter the admin passcode to publish permanent nasheed audio or HD MP4 links to the cloud. Every listener sees them immediately and downloads to play offline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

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
                            if (passcode.isNotBlank() && onUnlock(passcode)) passcode = ""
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

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        if (onUnlock(passcode)) passcode = ""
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

                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun AdminDashboardView(
    isSaving: Boolean,
    userEmail: String?,
    isCloudAdminAccount: Boolean,
    isSigningIn: Boolean,
    tracks: List<TrackItem>,
    onLock: () -> Unit,
    onAdminSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onAddCloudTrack: (title: String, streamUrl: String, isVideo: Boolean, onDone: () -> Unit) -> Unit,
    onDeleteCloudTrack: (TrackItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var isVideoMode by remember { mutableStateOf(false) }
    var trackName by remember { mutableStateOf("") }
    var streamUrl by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<TrackItem?>(null) }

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
                        text = "Cloud Admin",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Saved in Firestore • Downloaded only on demand",
                        style = MaterialTheme.typography.bodySmall,
                        color = MvElectricCyan
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onLock,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_lock_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CardStroke)
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Lock", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                    }
                    if (userEmail != null) {
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("admin_sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "Sign out admin account",
                                tint = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Account verification status banner
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isCloudAdminAccount) OfflineEmerald.copy(alpha = 0.12f) else BoostAmber.copy(alpha = 0.12f),
                border = BorderStroke(
                    1.dp,
                    if (isCloudAdminAccount) OfflineEmerald.copy(alpha = 0.45f) else BoostAmber.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isCloudAdminAccount) Icons.Rounded.VerifiedUser else Icons.Rounded.CloudDone,
                            contentDescription = null,
                            tint = if (isCloudAdminAccount) OfflineEmerald else BoostAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isCloudAdminAccount) "Verified Cloud Admin" else "Admin Verification Required to Publish",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isCloudAdminAccount) OfflineEmerald else BoostAmber
                            )
                            Text(
                                text = if (isCloudAdminAccount) {
                                    "${userEmail ?: ""} • Can publish & remove permanent catalog tracks"
                                } else {
                                    "Listeners need no login. Connect ${MainViewModel.ADMIN_EMAIL} below only when you want to publish or delete cloud tracks."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    if (!isCloudAdminAccount) {
                        Button(
                            onClick = onAdminSignIn,
                            enabled = !isSigningIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_google_sign_in_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MvElectricCyan,
                                contentColor = ObsidianVoid
                            )
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = ObsidianVoid,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Connecting...")
                            } else {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sign in as Admin (Google)", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // Metrics
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminStatChip("Cloud", tracks.size.toString(), MvElectricCyan, Modifier.weight(1f))
                AdminStatChip("Audio", audioCount.toString(), MvAzure, Modifier.weight(1f))
                AdminStatChip("HD MP4", videoCount.toString(), MvIceGlow, Modifier.weight(1f))
                AdminStatChip("Offline", offlineCount.toString(), OfflineEmerald, Modifier.weight(1f))
            }
        }

        // Publish to Cloud Card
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.CloudUpload,
                            contentDescription = null,
                            tint = MvElectricCyan,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Publish to Cloud",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ModeSelectPill(
                            label = "Audio",
                            icon = Icons.Rounded.AudioFile,
                            selected = !isVideoMode,
                            onClick = { isVideoMode = false },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_mode_audio")
                        )
                        ModeSelectPill(
                            label = "HD MP4 Video",
                            icon = Icons.Rounded.VideoFile,
                            selected = isVideoMode,
                            onClick = { isVideoMode = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_mode_video")
                        )
                    }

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

                    OutlinedTextField(
                        value = streamUrl,
                        onValueChange = { streamUrl = it },
                        label = { Text("HTTPS Media URL") },
                        placeholder = {
                            Text(
                                if (isVideoMode) "https://archive.org/.../nasheed.mp4"
                                else "https://archive.org/.../nasheed.mp3",
                                color = TextMuted
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Link, contentDescription = null, tint = MvElectricCyan)
                        },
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

                    Text(
                        text = "Tip: Upload large MP3 / HD MP4 files free on Archive.org or Cloudflare R2, then paste the direct https:// link above. Nothing saves on users' phones until they tap Download.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    val canSubmit = trackName.isNotBlank() &&
                        streamUrl.trim().startsWith("https://", ignoreCase = true) &&
                        isCloudAdminAccount &&
                        !isSaving

                    Button(
                        onClick = {
                            onAddCloudTrack(trackName, streamUrl, isVideoMode) {
                                trackName = ""
                                streamUrl = ""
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
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = ObsidianVoid,
                                strokeWidth = 2.5.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Publishing...", style = MaterialTheme.typography.labelLarge)
                        } else {
                            Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isVideoMode) "Publish HD MP4 to Cloud" else "Publish Audio to Cloud",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // Catalog list header
        item {
            Text(
                text = "CLOUD CATALOG (${tracks.size})",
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
                        text = "Published cloud tracks will appear here and sync automatically across every signed-in device.",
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
                                    text = "CLOUD",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                                if (track.isDownloaded) {
                                    Icon(
                                        imageVector = Icons.Rounded.OfflinePin,
                                        contentDescription = "Offline copy saved on this device",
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
                                contentDescription = "Delete cloud track",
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
            title = { Text("Delete from cloud?") },
            text = { Text("Remove \"${target.title}\" from Cloud Firestore for all devices?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCloudTrack(target)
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
