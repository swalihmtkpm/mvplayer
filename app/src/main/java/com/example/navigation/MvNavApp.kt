package com.example.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.auth.onGoogleSignInClicked
import com.example.data.auth.signOutWithCleanup
import com.example.data.model.PlaylistUiItem
import com.example.data.model.TrackItem
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.MvBrandMark
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MixerScreen
import com.example.ui.screens.NowPlayingSheet
import com.example.ui.screens.PlaylistNameDialog
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.theme.CardStroke
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MvElectricCyan
import com.example.ui.theme.MvIceGlow
import com.example.ui.theme.MvOceanBlue
import com.example.ui.theme.MvVerticalBgGradient
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.MainViewModel

enum class MvDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    Library("library", "Library", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic),
    Playlists("playlists", "Playlists", Icons.AutoMirrored.Rounded.QueueMusic, Icons.AutoMirrored.Outlined.QueueMusic),
    Mixer("mixer", "Mixer", Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq),
    Admin("admin", "Admin", Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings)
}

@Composable
fun MvNavApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: MvDestination.Library.route

    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val filteredTracks by viewModel.filteredTracks.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val mixerSettings by viewModel.mixerSettings.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val adminState by viewModel.adminState.collectAsStateWithLifecycle()
    val adminUser by viewModel.adminUser.collectAsStateWithLifecycle()
    val catalogError by viewModel.catalogError.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showNowPlaying by remember { mutableStateOf(false) }
    var trackForPlaylistSheet by remember { mutableStateOf<TrackItem?>(null) }
    var showQuickCreatePlaylist by remember { mutableStateOf(false) }
    var isAdminSigningIn by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Playback continues gracefully even if notification permission is denied. */ }

    val ensureNotificationPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navigateTo: (MvDestination) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val handlePlayAttempt: (TrackItem, List<TrackItem>) -> Unit = { track, queue ->
        if (!track.isDownloaded) {
            viewModel.downloadTrack(track)
            viewModel.notifyMessage("Downloading \"${track.title}\" for offline playback...")
        } else {
            ensureNotificationPermission()
            val started = viewModel.playTrack(track, queue)
            if (started && track.isVideo) {
                showNowPlaying = true
            }
        }
    }

    val handleToggleDownload: (TrackItem) -> Unit = { track ->
        if (track.isDownloaded) {
            viewModel.removeOfflineDownload(track)
        } else {
            viewModel.downloadTrack(track)
        }
    }

    val handleAdminSignIn: () -> Unit = {
        isAdminSigningIn = true
        viewModel.setAdminAuthError(null)
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = { user ->
                isAdminSigningIn = false
                viewModel.refreshAdminUser()
                val email = viewModel.resolveAdminEmail(user)
                when {
                    viewModel.isVerifiedCloudAdmin(user) -> {
                        viewModel.setAdminAuthError(null)
                        viewModel.notifyMessage("Verified admin connected: ${email ?: ""}")
                    }
                    email != null && !viewModel.isAuthorizedAdminEmail(user) -> {
                        val msg = "Signed in as $email, which is not in the admin list (${MainViewModel.ADMIN_EMAILS_LABEL}). Switch account below."
                        viewModel.setAdminAuthError(msg)
                        viewModel.notifyMessage(msg)
                    }
                    email != null && user?.isEmailVerified != true -> {
                        val msg = "Signed in as $email, but Firebase reports email_verified = false. Tap Re-check or verify this email in Google/Firebase."
                        viewModel.setAdminAuthError(msg)
                        viewModel.notifyMessage(msg)
                    }
                    else -> {
                        val msg = "Google Sign-In completed, but no verified email was returned. Please try again."
                        viewModel.setAdminAuthError(msg)
                        viewModel.notifyMessage(msg)
                    }
                }
            },
            onAuthError = { msg ->
                isAdminSigningIn = false
                viewModel.setAdminAuthError("Sign-in error: $msg")
                viewModel.notifyMessage(msg)
            },
            onAuthCancelled = { detail ->
                isAdminSigningIn = false
                val sha1 = com.example.data.auth.readApkSigningSha1(context)
                val hint = if (sha1 != null) {
                    "Sign-in cancelled${detail?.let { " ($it)" } ?: ""}. Register this APK SHA-1 in Firebase Console: $sha1"
                } else {
                    "Sign-in cancelled${detail?.let { " ($it)" } ?: ""}. Add this APK's SHA-1 fingerprint in Firebase Console."
                }
                viewModel.setAdminAuthError(hint)
                viewModel.notifyMessage(hint)
            }
        )
    }

    val handleAdminSignOut: () -> Unit = {
        viewModel.setAdminAuthError(null)
        signOutWithCleanup(context = context, credentialManager = credentialManager, scope = scope)
        viewModel.notifyMessage("Admin account signed out")
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MvVerticalBgGradient)
    ) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!isWideScreen) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        playbackState.currentTrack?.let { current ->
                            MiniPlayerBar(
                                track = current,
                                isPlaying = playbackState.isPlaying,
                                positionMs = playbackState.positionMs,
                                durationMs = playbackState.durationMs,
                                boostPercent = mixerSettings.volumeBoostPercent,
                                onOpenPlayer = { showNowPlaying = true },
                                onTogglePlayPause = {
                                    ensureNotificationPermission()
                                    viewModel.togglePlayPause()
                                },
                                onSkipNext = viewModel::skipNext,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        NavigationBar(
                            containerColor = MidnightSurface.copy(alpha = 0.96f),
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            MvDestination.entries.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest) },
                                    modifier = Modifier.testTag("nav_tab_${dest.route}"),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MvIceGlow,
                                        selectedTextColor = MvElectricCyan,
                                        indicatorColor = MvOceanBlue.copy(alpha = 0.45f),
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding())
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        containerColor = MidnightSurface.copy(alpha = 0.95f),
                        header = {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                MvBrandMark(size = 38.dp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "MV",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MvElectricCyan
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))
                        MvDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                modifier = Modifier.testTag("rail_tab_${dest.route}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = {
                                    Text(dest.label, style = MaterialTheme.typography.labelSmall)
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MvIceGlow,
                                    selectedTextColor = MvElectricCyan,
                                    indicatorColor = MvOceanBlue.copy(alpha = 0.45f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = MvDestination.Library.route,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 1000.dp)
                            .align(Alignment.TopCenter)
                    ) {
                        composable(MvDestination.Library.route) {
                            LibraryScreen(
                                allTracksCount = allTracks.size,
                                offlineCount = allTracks.count { it.isDownloaded },
                                tracks = filteredTracks,
                                searchQuery = searchQuery,
                                selectedFilter = selectedFilter,
                                currentTrackId = playbackState.currentTrack?.id,
                                isPlaying = playbackState.isPlaying,
                                boostPercent = mixerSettings.volumeBoostPercent,
                                downloadProgress = downloadProgress,
                                catalogError = catalogError,
                                isWideScreen = isWideScreen,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectFilter = viewModel::selectFilter,
                                onPlayTrack = { track -> handlePlayAttempt(track, filteredTracks) },
                                onToggleDownload = handleToggleDownload,
                                onAddToPlaylist = { trackForPlaylistSheet = it },
                                onOpenMixer = { navigateTo(MvDestination.Mixer) },
                                onOpenAdmin = { navigateTo(MvDestination.Admin) }
                            )
                        }

                        composable(MvDestination.Playlists.route) {
                            PlaylistsScreen(
                                playlists = playlists,
                                currentTrackId = playbackState.currentTrack?.id,
                                isPlaying = playbackState.isPlaying,
                                onCreatePlaylist = viewModel::createPlaylist,
                                onRenamePlaylist = viewModel::renamePlaylist,
                                onDeletePlaylist = viewModel::deletePlaylist,
                                onPlayTrack = { track, queue -> handlePlayAttempt(track, queue) },
                                onRemoveTrackFromPlaylist = viewModel::removeTrackFromPlaylist,
                                onDownloadAllOffline = viewModel::downloadAllInPlaylist
                            )
                        }

                        composable(MvDestination.Mixer.route) {
                            MixerScreen(
                                settings = mixerSettings,
                                onVolumeBoostChange = viewModel::setVolumeBoost,
                                onBandLevelChange = viewModel::setBandLevel,
                                onBassBoostChange = viewModel::setBassBoost,
                                onVirtualizerChange = viewModel::setVirtualizer,
                                onToggleEnabled = viewModel::toggleMixerEnabled,
                                onSelectPreset = viewModel::applyMixerPreset,
                                onResetMixer = viewModel::resetMixer
                            )
                        }

                        composable(MvDestination.Admin.route) {
                            AdminScreen(
                                adminState = adminState,
                                isCloudConfigured = viewModel.isCloudConfigured,
                                userEmail = viewModel.resolveAdminEmail(adminUser),
                                isUserEmailVerified = adminUser?.isEmailVerified == true,
                                isAuthorizedAdminEmail = viewModel.isAuthorizedAdminEmail(adminUser),
                                isCloudAdminAccount = viewModel.isVerifiedCloudAdmin(adminUser),
                                isSigningIn = isAdminSigningIn,
                                tracks = allTracks,
                                onUnlock = viewModel::unlockAdmin,
                                onClearError = viewModel::clearAdminError,
                                onLock = viewModel::lockAdmin,
                                onAdminSignIn = handleAdminSignIn,
                                onRecheckVerification = { viewModel.refreshAdminUser(reloadFromServer = true) },
                                onSignOut = handleAdminSignOut,
                                onVerifyLink = viewModel::verifyAdminMediaLink,
                                onClearLinkCheck = viewModel::clearLinkCheck,
                                onAddCloudTrack = viewModel::addCloudTrackFromAdmin,
                                onUpdateCloudTrack = viewModel::updateCloudTrackFromAdmin,
                                onDeleteCloudTrack = viewModel::deleteCloudTrackFromAdmin
                            )
                        }
                    }

                    if (isWideScreen) {
                        playbackState.currentTrack?.let { current ->
                            MiniPlayerBar(
                                track = current,
                                isPlaying = playbackState.isPlaying,
                                positionMs = playbackState.positionMs,
                                durationMs = playbackState.durationMs,
                                boostPercent = mixerSettings.volumeBoostPercent,
                                onOpenPlayer = { showNowPlaying = true },
                                onTogglePlayPause = {
                                    ensureNotificationPermission()
                                    viewModel.togglePlayPause()
                                },
                                onSkipNext = viewModel::skipNext,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .widthIn(max = 720.dp)
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                    .padding(horizontal = 20.dp, vertical = 14.dp)
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showNowPlaying && playbackState.currentTrack != null,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it })
        ) {
            NowPlayingSheet(
                exoPlayer = viewModel.playbackEngine.exoPlayer,
                playbackState = playbackState,
                volumeBoostPercent = mixerSettings.volumeBoostPercent,
                downloadProgress = playbackState.currentTrack?.let { downloadProgress[it.id] },
                onDismiss = { showNowPlaying = false },
                onTogglePlayPause = {
                    ensureNotificationPermission()
                    viewModel.togglePlayPause()
                },
                onSeek = viewModel::seekTo,
                onPrevious = viewModel::skipPrevious,
                onNext = viewModel::skipNext,
                onToggleShuffle = viewModel::toggleShuffle,
                onCycleRepeat = viewModel::cycleRepeatMode,
                onVolumeBoostChange = viewModel::setVolumeBoost,
                onToggleDownload = handleToggleDownload,
                onAddToPlaylist = { trackForPlaylistSheet = it },
                onOpenMixer = { navigateTo(MvDestination.Mixer) }
            )
        }
    }

    trackForPlaylistSheet?.let { track ->
        AddToPlaylistDialog(
            track = track,
            playlists = playlists,
            onDismiss = { trackForPlaylistSheet = null },
            onSelectPlaylist = { pl ->
                viewModel.addTrackToPlaylist(pl, track.id)
                trackForPlaylistSheet = null
            },
            onCreateNewPlaylist = {
                showQuickCreatePlaylist = true
            }
        )
    }

    if (showQuickCreatePlaylist) {
        PlaylistNameDialog(
            title = "New Playlist",
            initialName = "",
            confirmLabel = "Create",
            onDismiss = { showQuickCreatePlaylist = false },
            onConfirm = { name ->
                viewModel.createPlaylist(name)
                showQuickCreatePlaylist = false
            }
        )
    }
}

@Composable
private fun AddToPlaylistDialog(
    track: TrackItem,
    playlists: List<PlaylistUiItem>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (PlaylistUiItem) -> Unit,
    onCreateNewPlaylist: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedSlate,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text("Add to Playlist", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MvElectricCyan
                )
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onCreateNewPlaylist),
                    shape = RoundedCornerShape(12.dp),
                    color = MvOceanBlue.copy(alpha = 0.28f),
                    border = BorderStroke(1.dp, MvElectricCyan.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = MvIceGlow, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Create New Playlist", style = MaterialTheme.typography.labelLarge, color = MvIceGlow)
                    }
                }
                playlists.forEach { pl ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectPlaylist(pl) },
                        shape = RoundedCornerShape(12.dp),
                        color = MidnightSurface,
                        border = BorderStroke(1.dp, CardStroke)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(pl.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("${pl.tracks.size}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TextSecondary)
            }
        }
    )
}
