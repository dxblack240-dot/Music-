package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.audio.OnlineTrackResult
import com.example.data.model.ConnectionPreference
import com.example.data.model.EqualizerPreset
import com.example.data.model.LibrarySortMode
import com.example.data.model.PlaylistWithTracks
import com.example.data.model.TrackEntity
import com.example.data.prefs.MusicSettings
import com.example.ui.components.OnlineTrackRow
import com.example.ui.components.PlaylistArtwork
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackListRow
import com.example.ui.theme.MusicAccentPreset
import com.example.ui.theme.MusicThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryTabScreen(
    tracks: List<TrackEntity>,
    favoriteCount: Int,
    playlists: List<PlaylistWithTracks>,
    currentTrack: TrackEntity?,
    isPlaying: Boolean,
    settings: MusicSettings,
    hasMiniPlayer: Boolean,
    onPlayTrack: (TrackEntity, List<TrackEntity>) -> Unit,
    onPlayAll: (Boolean) -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onImportAudioFiles: () -> Unit,
    onImportAudioFolder: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectSortMode: (LibrarySortMode) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onPlayNext: (TrackEntity) -> Unit,
    onAddToPlaylist: (TrackEntity) -> Unit,
    onDeleteTrack: (TrackEntity) -> Unit,
    onSelectEqPreset: (EqualizerPreset) -> Unit,
    onUpdateEqBands: (List<Int>) -> Unit,
    onUpdateBassBoost: (Int) -> Unit
) {
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 14.dp,
            bottom = if (hasMiniPlayer) 104.dp else 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "PENYIMPANAN OFFLINE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Pustaka",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = onImportAudioFiles,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("library_import_btn")
                    ) {
                        Icon(Icons.Filled.AudioFile, contentDescription = "Impor File Musik")
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Pengaturan")
                    }
                }
            }
        }

        // iOS-Style Grouped List Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column {
                    LibraryGroupRow(
                        icon = Icons.Filled.Favorite,
                        iconTint = MaterialTheme.colorScheme.primary,
                        title = "Lagu Favorit",
                        badge = "$favoriteCount",
                        onClick = onOpenFavorites,
                        testTag = "lib_row_favorites"
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(start = 56.dp)
                    )
                    LibraryGroupRow(
                        icon = Icons.AutoMirrored.Outlined.QueueMusic,
                        iconTint = MaterialTheme.colorScheme.secondary,
                        title = "Buat Playlist Baru",
                        badge = "${playlists.size}",
                        onClick = { showCreatePlaylist = true },
                        testTag = "lib_row_create_playlist"
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(start = 56.dp)
                    )
                    LibraryGroupRow(
                        icon = Icons.Filled.AudioFile,
                        iconTint = MaterialTheme.colorScheme.tertiary,
                        title = "Impor File Audio (MP3/FLAC/M4A)",
                        badge = "Pilih File",
                        onClick = onImportAudioFiles,
                        testTag = "lib_row_import"
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(start = 56.dp)
                    )
                    LibraryGroupRow(
                        icon = Icons.Filled.FolderOpen,
                        iconTint = Color(0xFF30D158),
                        title = "Pindai Folder Musik Lokal",
                        badge = "Folder",
                        onClick = onImportAudioFolder,
                        testTag = "lib_row_import_folder"
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(start = 56.dp)
                    )
                    LibraryGroupRow(
                        icon = Icons.Filled.Equalizer,
                        iconTint = MaterialTheme.colorScheme.primary,
                        title = "Equalizer Studio",
                        badge = settings.eqPreset.label,
                        onClick = { showEqualizer = true },
                        testTag = "lib_row_eq"
                    )
                }
            }
        }

        // Playlists Horizontal Shelf
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Playlist Anda", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = { showCreatePlaylist = true }) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Baru")
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(playlists, key = { "lib_pl_${it.playlist.id}" }) { pw ->
                        Column(
                            modifier = Modifier
                                .width(136.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenPlaylist(pw.playlist.id) }
                        ) {
                            PlaylistArtwork(
                                coverResName = pw.playlist.coverResName,
                                coverUriString = pw.playlist.coverUriString,
                                title = pw.playlist.name,
                                cornerRadius = 16.dp,
                                modifier = Modifier.size(136.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = pw.playlist.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${pw.tracks.size} lagu",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // All Songs Header + Play/Shuffle + Sort Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Semua Lagu Lokal (${tracks.size})", style = MaterialTheme.typography.titleLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onPlayAll(false) },
                        enabled = tracks.isNotEmpty(),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("lib_play_all_btn")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Putar Semua")
                    }
                    FilledTonalButton(
                        onClick = { onPlayAll(true) },
                        enabled = tracks.isNotEmpty(),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("lib_shuffle_all_btn")
                    ) {
                        Icon(Icons.Filled.Shuffle, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Acak")
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LibrarySortMode.entries) { mode ->
                        FilterChip(
                            selected = settings.sortMode == mode,
                            onClick = { onSelectSortMode(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
            }
        }

        if (tracks.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Filled.LibraryMusic,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Pustaka masih kosong", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(onClick = onImportAudioFiles) { Text("Impor Musik") }
                    }
                }
            }
        } else {
            items(tracks, key = { "lib_track_${it.id}" }) { track ->
                TrackListRow(
                    track = track,
                    isCurrent = currentTrack?.id == track.id,
                    isPlaying = isPlaying,
                    showLosslessBadge = settings.showLosslessBadges,
                    onPlay = { onPlayTrack(track, tracks) },
                    onToggleFavorite = { onToggleFavorite(track) },
                    onPlayNext = { onPlayNext(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) },
                    onDeleteTrack = { onDeleteTrack(track) },
                    allowDeleteAction = !track.isCurated
                )
            }
        }
    }

    if (showCreatePlaylist) {
        CreatePlaylistDialog(
            onDismiss = { showCreatePlaylist = false },
            onCreate = { name ->
                onCreatePlaylist(name)
                showCreatePlaylist = false
            }
        )
    }

    if (showEqualizer) {
        ModalBottomSheet(
            onDismissRequest = { showEqualizer = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            EqualizerBottomSheetContent(
                settings = settings,
                onSelectPreset = onSelectEqPreset,
                onUpdateBands = onUpdateEqBands,
                onUpdateBassBoost = onUpdateBassBoost
            )
        }
    }
}

@Composable
private fun LibraryGroupRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    badge: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = badge,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun SearchTabScreen(
    allTracks: List<TrackEntity>,
    localSearchResults: List<TrackEntity>,
    onlineSearchResults: List<OnlineTrackResult>,
    isSearchingOnline: Boolean,
    isOnlineMode: Boolean,
    resolvingOnlineId: String?,
    downloadingOnlineId: String?,
    query: String,
    selectedGenre: String?,
    currentTrack: TrackEntity?,
    isPlaying: Boolean,
    showLosslessBadges: Boolean,
    hasMiniPlayer: Boolean,
    onQueryChange: (String) -> Unit,
    onSearchOnlineNow: (String) -> Unit,
    onSelectGenre: (String?) -> Unit,
    onPlayLocalTrack: (TrackEntity, List<TrackEntity>) -> Unit,
    onPlayOnlineTrack: (OnlineTrackResult) -> Unit,
    onDownloadOnlineTrack: (OnlineTrackResult) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onPlayNext: (TrackEntity) -> Unit,
    onAddToPlaylist: (TrackEntity) -> Unit
) {
    val genreCards = remember(allTracks) {
        allTracks.groupBy { it.genre }.entries.map { (genre, list) ->
            Triple(genre, list.size, list.first())
        }
    }

    val offlineIds = remember(allTracks) {
        allTracks.map { it.id }.toSet()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = if (isOnlineMode) "YOUTUBE & PUSTAKA LOKAL" else "CARI OFFLINE LOKAL",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Cari",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = {
                Text(
                    if (isOnlineMode) "Cari lagu, artis, atau tempel link YouTube"
                    else "Cari lagu, artis, atau album lokal"
                )
            },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty() || selectedGenre != null) {
                    IconButton(onClick = {
                        onQueryChange("")
                        onSelectGenre(null)
                    }) {
                        Icon(Icons.Filled.Close, contentDescription = "Bersihkan pencarian")
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearchOnlineNow(query) }),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_input")
        )

        if (selectedGenre != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = true,
                    onClick = { onSelectGenre(null) },
                    label = { Text("Genre: $selectedGenre") },
                    trailingIcon = { Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (query.isBlank() && selectedGenre == null) {
            Text(
                text = "Jelajahi Kategori",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(bottom = if (hasMiniPlayer) 104.dp else 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(genreCards, key = { it.first }) { (genre, count, sample) ->
                    val cardColor = Color(sample.dominantColorArgb)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = cardColor.copy(alpha = 0.88f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onSelectGenre(genre) }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(cardColor, Color(sample.secondaryColorArgb))
                                    )
                                )
                                .padding(14.dp)
                        ) {
                            Column(modifier = Modifier.align(Alignment.TopStart)) {
                                Text(
                                    text = genre,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$count lagu",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.82f)
                                )
                            }
                            TrackArtwork(
                                track = sample,
                                cornerRadius = 12.dp,
                                modifier = Modifier
                                    .size(62.dp)
                                    .align(Alignment.BottomEnd)
                                    .offset(x = 12.dp, y = 12.dp)
                                    .rotate(16f)
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = if (hasMiniPlayer) 104.dp else 24.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (isOnlineMode && selectedGenre == null && query.trim().length >= 2) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Hasil YouTube & Streaming", style = MaterialTheme.typography.titleMedium)
                            if (isSearchingOnline) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    if (!isSearchingOnline && onlineSearchResults.isEmpty()) {
                        item {
                            Text(
                                text = "Tidak ditemukan hasil online untuk \"$query\".",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                    } else {
                        items(onlineSearchResults, key = { "on_sr_${it.id}" }) { candidate ->
                            val offlineId = "offline_${candidate.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")}"
                            OnlineTrackRow(
                                track = candidate,
                                isResolving = resolvingOnlineId == candidate.id,
                                isDownloading = downloadingOnlineId == candidate.id,
                                isAlreadyOffline = offlineId in offlineIds,
                                onPlay = { onPlayOnlineTrack(candidate) },
                                onDownloadOffline = { onDownloadOnlineTrack(candidate) }
                            )
                        }
                    }
                }

                if (localSearchResults.isNotEmpty()) {
                    item {
                        Text(
                            text = "Pustaka Lokal (${localSearchResults.size})",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                        )
                    }
                    items(localSearchResults, key = { "sr_${it.id}" }) { track ->
                        TrackListRow(
                            track = track,
                            isCurrent = currentTrack?.id == track.id,
                            isPlaying = isPlaying,
                            showLosslessBadge = showLosslessBadges,
                            onPlay = { onPlayLocalTrack(track, localSearchResults) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onPlayNext = { onPlayNext(track) },
                            onAddToPlaylist = { onAddToPlaylist(track) }
                        )
                    }
                } else if (!isOnlineMode || selectedGenre != null) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Tidak ada lagu lokal yang cocok.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    playlistWithTracks: PlaylistWithTracks,
    currentTrack: TrackEntity?,
    isPlaying: Boolean,
    showLosslessBadges: Boolean,
    hasMiniPlayer: Boolean,
    onBack: () -> Unit,
    onPlayTrack: (TrackEntity, List<TrackEntity>) -> Unit,
    onPlayAll: (Boolean) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onPlayNext: (TrackEntity) -> Unit,
    onAddToPlaylist: (TrackEntity) -> Unit,
    onRemoveFromPlaylist: (String) -> Unit,
    onDeletePlaylist: () -> Unit
) {
    BackHandler { onBack() }

    val tracks = playlistWithTracks.tracks
    val playlist = playlistWithTracks.playlist

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(playlist.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    if (!playlist.isCurated) {
                        IconButton(onClick = {
                            onDeletePlaylist()
                            onBack()
                        }) {
                            Icon(
                                Icons.Filled.DeleteOutline,
                                contentDescription = "Hapus Playlist",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 8.dp,
                bottom = if (hasMiniPlayer) 104.dp else 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PlaylistArtwork(
                        coverResName = playlist.coverResName,
                        coverUriString = playlist.coverUriString,
                        title = playlist.name,
                        cornerRadius = 24.dp,
                        modifier = Modifier.size(196.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(playlist.name, style = MaterialTheme.typography.headlineMedium)
                    if (playlist.subtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = playlist.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onPlayAll(false) },
                            enabled = tracks.isNotEmpty(),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Putar")
                        }
                        FilledTonalButton(
                            onClick = { onPlayAll(true) },
                            enabled = tracks.isNotEmpty(),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.Shuffle, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Acak")
                        }
                    }
                }
            }

            if (tracks.isEmpty()) {
                item {
                    Text(
                        text = "Playlist ini belum memiliki lagu. Tambahkan dari tab Pustaka atau Beranda.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 18.dp)
                    )
                }
            } else {
                items(tracks, key = { "pld_${it.id}" }) { track ->
                    TrackListRow(
                        track = track,
                        isCurrent = currentTrack?.id == track.id,
                        isPlaying = isPlaying,
                        showLosslessBadge = showLosslessBadges,
                        onPlay = { onPlayTrack(track, tracks) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onPlayNext = { onPlayNext(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onDeleteTrack = { onRemoveFromPlaylist(track.id) },
                        allowDeleteAction = true,
                        deleteActionLabel = "Hapus dari Playlist"
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    favorites: List<TrackEntity>,
    currentTrack: TrackEntity?,
    isPlaying: Boolean,
    showLosslessBadges: Boolean,
    hasMiniPlayer: Boolean,
    onBack: () -> Unit,
    onPlayTrack: (TrackEntity, List<TrackEntity>) -> Unit,
    onPlayAll: (Boolean) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onPlayNext: (TrackEntity) -> Unit,
    onAddToPlaylist: (TrackEntity) -> Unit
) {
    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lagu Favorit") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 8.dp,
                bottom = if (hasMiniPlayer) 104.dp else 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (favorites.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onPlayAll(false) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Putar Semua")
                        }
                        FilledTonalButton(
                            onClick = { onPlayAll(true) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.Shuffle, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Acak")
                        }
                    }
                }
            }

            if (favorites.isEmpty()) {
                item {
                    Text(
                        text = "Belum ada lagu favorit. Ketuk ikon hati pada lagu mana pun untuk menyimpannya di sini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 24.dp)
                    )
                }
            } else {
                items(favorites, key = { "fav_${it.id}" }) { track ->
                    TrackListRow(
                        track = track,
                        isCurrent = currentTrack?.id == track.id,
                        isPlaying = isPlaying,
                        showLosslessBadge = showLosslessBadges,
                        onPlay = { onPlayTrack(track, favorites) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onPlayNext = { onPlayNext(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicSettingsScreen(
    settings: MusicSettings,
    isNetworkConnected: Boolean,
    onBack: () -> Unit,
    onSelectTheme: (MusicThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectAccent: (MusicAccentPreset) -> Unit,
    onSelectConnectionPref: (ConnectionPreference) -> Unit,
    onToggleLosslessBadges: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit
) {
    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pengaturan Aura Music") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Mode Koneksi (Online & Offline)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (isNetworkConnected) "Status jaringan: Terhubung ke Internet"
                            else "Status jaringan: Tidak ada koneksi internet",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ConnectionPreference.entries.forEachIndexed { idx, pref ->
                                SegmentedButton(
                                    selected = settings.connectionPreference == pref,
                                    onClick = { onSelectConnectionPref(pref) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, ConnectionPreference.entries.size)
                                ) {
                                    Text(pref.label)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Tema Antarmuka", style = MaterialTheme.typography.titleMedium)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            MusicThemeMode.entries.forEachIndexed { idx, mode ->
                                SegmentedButton(
                                    selected = settings.themeMode == mode,
                                    onClick = { onSelectTheme(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, MusicThemeMode.entries.size)
                                ) {
                                    Text(mode.label)
                                }
                            }
                        }

                        Text("Warna Aksen", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(MusicAccentPreset.entries) { preset ->
                                FilterChip(
                                    selected = settings.accentPreset == preset,
                                    onClick = { onSelectAccent(preset) },
                                    label = { Text(preset.label) }
                                )
                            }
                        }

                        SettingsToggleRow(
                            title = "Material You (Android 12+)",
                            subtitle = "Adaptasi warna aksen dari wallpaper perangkat Anda",
                            checked = settings.dynamicColor,
                            onCheckedChange = onToggleDynamicColor
                        )
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Audio & Interaksi", style = MaterialTheme.typography.titleMedium)
                        SettingsToggleRow(
                            title = "Tampilkan Lencana Lossless & Hi-Res",
                            subtitle = "Perlihatkan info kualitas bit & sample rate di daftar lagu",
                            checked = settings.showLosslessBadges,
                            onCheckedChange = onToggleLosslessBadges
                        )
                        SettingsToggleRow(
                            title = "Umpan Balik Haptik",
                            subtitle = "Getaran halus saat menekan tombol kontrol dan favorit",
                            checked = settings.hapticsEnabled,
                            onCheckedChange = onToggleHaptics
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Playlist Baru") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nama playlist") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name) },
                enabled = name.trim().isNotEmpty()
            ) { Text("Buat") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun AddToPlaylistDialog(
    track: TrackEntity,
    playlists: List<PlaylistWithTracks>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (String, String) -> Unit,
    onCreateNewPlaylist: (String) -> Unit
) {
    var newName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah ke Playlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                playlists.forEach { pw ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectPlaylist(pw.playlist.id, pw.playlist.name)
                                onDismiss()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlaylistArtwork(
                                coverResName = pw.playlist.coverResName,
                                coverUriString = pw.playlist.coverUriString,
                                title = pw.playlist.name,
                                cornerRadius = 8.dp,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(pw.playlist.name, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Atau buat playlist baru") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            if (newName.trim().isNotEmpty()) {
                Button(onClick = {
                    onCreateNewPlaylist(newName.trim())
                    onDismiss()
                }) { Text("Buat & Simpan") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}
