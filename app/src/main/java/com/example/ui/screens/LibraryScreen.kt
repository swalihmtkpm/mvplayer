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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TrackItem
import com.example.ui.components.CrescentDividerAccent
import com.example.ui.components.MvBrandMark
import com.example.ui.components.TrackRowCard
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
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.LibraryFilter

@Composable
fun LibraryScreen(
    allTracksCount: Int,
    offlineCount: Int,
    tracks: List<TrackItem>,
    searchQuery: String,
    selectedFilter: LibraryFilter,
    currentTrackId: String?,
    isPlaying: Boolean,
    boostPercent: Int,
    downloadProgress: Map<String, Float>,
    catalogError: String?,
    isWideScreen: Boolean,
    onSearchChange: (String) -> Unit,
    onSelectFilter: (LibraryFilter) -> Unit,
    onPlayTrack: (TrackItem) -> Unit,
    onToggleDownload: (TrackItem) -> Unit,
    onAddToPlaylist: (TrackItem) -> Unit,
    onOpenMixer: () -> Unit,
    onOpenAdmin: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Top Brand Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MidnightSurface,
                border = BorderStroke(1.dp, MvElectricCyan.copy(alpha = 0.35f)),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                    MvBrandMark(size = 34.dp)
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "MV PLAYER",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    ),
                    color = TextPrimary
                )
                Text(
                    text = "Islamic Nasheed & HD Video",
                    style = MaterialTheme.typography.bodySmall,
                    color = MvElectricCyan.copy(alpha = 0.9f)
                )
            }

            // Quick Boost Status Pill (opens Mixer)
            Surface(
                modifier = Modifier
                    .testTag("header_boost_pill")
                    .clickable(onClick = onOpenMixer),
                shape = RoundedCornerShape(14.dp),
                color = if (boostPercent > 200) BoostAmber.copy(alpha = 0.16f) else ElevatedSlate,
                border = BorderStroke(
                    1.dp,
                    if (boostPercent > 200) BoostAmber.copy(alpha = 0.6f)
                    else if (boostPercent > 100) MvElectricCyan.copy(alpha = 0.55f)
                    else CardStroke
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (boostPercent > 100) Icons.Rounded.VolumeUp else Icons.Rounded.GraphicEq,
                        contentDescription = "Open Audio Mixer",
                        tint = if (boostPercent > 200) BoostAmber else MvElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "$boostPercent%",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (boostPercent > 200) BoostAmber else TextPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("library_search_input"),
            placeholder = {
                Text(
                    text = "Search nasheeds, recitations, HD MP4...",
                    color = TextMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = MvElectricCyan
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = TextSecondary
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MidnightSurface,
                unfocusedContainerColor = MidnightSurface,
                focusedBorderColor = MvElectricCyan,
                unfocusedBorderColor = CardStroke,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = MvElectricCyan
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Filter Chips Row + Compact Stats
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(LibraryFilter.entries) { filter ->
                    val selected = filter == selectedFilter
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFilter(filter) },
                        modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
                        label = {
                            val labelText = if (filter == LibraryFilter.OFFLINE && offlineCount > 0) {
                                "${filter.label} ($offlineCount)"
                            } else {
                                filter.label
                            }
                            Text(
                                text = labelText,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        leadingIcon = if (filter == LibraryFilter.OFFLINE) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.OfflinePin,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MidnightSurface,
                            labelColor = TextSecondary,
                            iconColor = OfflineEmerald,
                            selectedContainerColor = MvOceanBlue.copy(alpha = 0.42f),
                            selectedLabelColor = MvIceGlow,
                            selectedLeadingIconColor = OfflineEmerald
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = CardStroke,
                            selectedBorderColor = MvElectricCyan.copy(alpha = 0.7f)
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (catalogError != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = com.example.ui.theme.DangerCoral.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, com.example.ui.theme.DangerCoral.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                Text(
                    text = catalogError,
                    style = MaterialTheme.typography.bodySmall,
                    color = com.example.ui.theme.DangerCoral,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (tracks.isEmpty()) {
            LibraryEmptyState(
                isCatalogEmpty = allTracksCount == 0,
                selectedFilter = selectedFilter,
                searchQuery = searchQuery,
                onOpenAdmin = onOpenAdmin,
                onClearFilters = {
                    onSearchChange("")
                    onSelectFilter(LibraryFilter.ALL)
                }
            )
        } else {
            // Subtle count label
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp, start = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${tracks.size} ${if (tracks.size == 1) "TRACK" else "TRACKS"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                if (offlineCount > 0) {
                    Text(
                        text = "$offlineCount OFFLINE READY",
                        style = MaterialTheme.typography.labelSmall,
                        color = OfflineEmerald.copy(alpha = 0.9f)
                    )
                }
            }

            if (isWideScreen) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 140.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(tracks, key = { it.id }) { track ->
                        TrackRowCard(
                            track = track,
                            isCurrentTrack = track.id == currentTrackId,
                            isPlaying = isPlaying && track.id == currentTrackId,
                            downloadProgress = downloadProgress[track.id],
                            onPlayClick = { onPlayTrack(track) },
                            onDownloadClick = { onToggleDownload(track) },
                            onAddToPlaylistClick = { onAddToPlaylist(track) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 140.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(tracks, key = { it.id }) { track ->
                        TrackRowCard(
                            track = track,
                            isCurrentTrack = track.id == currentTrackId,
                            isPlaying = isPlaying && track.id == currentTrackId,
                            downloadProgress = downloadProgress[track.id],
                            onPlayClick = { onPlayTrack(track) },
                            onDownloadClick = { onToggleDownload(track) },
                            onAddToPlaylistClick = { onAddToPlaylist(track) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryEmptyState(
    isCatalogEmpty: Boolean,
    selectedFilter: LibraryFilter,
    searchQuery: String,
    onOpenAdmin: () -> Unit,
    onClearFilters: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 90.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MidnightSurface,
            border = BorderStroke(1.dp, MvElectricCyan.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(MvOceanBlue.copy(alpha = 0.14f), Color.Transparent)
                        )
                    )
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(MvElectricCyan.copy(alpha = 0.22f), Color.Transparent)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCatalogEmpty) {
                        MvBrandMark(size = 64.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.LibraryMusic,
                            contentDescription = null,
                            tint = MvElectricCyan,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = if (isCatalogEmpty) {
                        "Welcome to MV PLAYER"
                    } else if (searchQuery.isNotBlank()) {
                        "No matching tracks"
                    } else {
                        "No ${selectedFilter.label} tracks yet"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (isCatalogEmpty) {
                        "Your permanent cloud library is empty. Open the Admin Panel to publish nasheed audio or HD MP4 links — everyone sees them with no login and downloads to play offline."
                    } else if (searchQuery.isNotBlank()) {
                        "Try searching with a different keyword or reset your filters."
                    } else {
                        "Download any track from the All tab to save it on your device and listen offline anytime."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                CrescentDividerAccent(modifier = Modifier.padding(vertical = 18.dp))

                if (isCatalogEmpty) {
                    Button(
                        onClick = onOpenAdmin,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("empty_open_admin_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MvElectricCyan,
                            contentColor = ObsidianVoid
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Open Admin Panel",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                } else {
                    Button(
                        onClick = onClearFilters,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("clear_filters_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElevatedSlate,
                            contentColor = MvIceGlow
                        ),
                        border = BorderStroke(1.dp, MvAzure.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "Show All Tracks",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
