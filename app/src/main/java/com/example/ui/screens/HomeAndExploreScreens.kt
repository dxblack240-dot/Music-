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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.audio.OnlineTrackResult
import com.example.data.model.PlaylistWithTracks
import com.example.data.model.TrackEntity
import com.example.ui.components.ConnectionStatusPill
import com.example.ui.components.OnlineTrackRow
import com.example.ui.components.PlaylistArtwork
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackListRow
import com.example.ui.util.Formatters

@Composable
fun HomeTabScreen(
    allTracks: List<TrackEntity>,
    recentlyPlayed: List<TrackEntity>,
    playlists: List<PlaylistWithTracks>,
    currentTrack: TrackEntity?,
    isPlaying: Boolean,
    isOnlineMode: Boolean,
    showLosslessBadges: Boolean,
    hasMiniPlayer: Boolean,
    onToggleConnectionMode: () -> Unit,
    onPlayTrack: (TrackEntity, List<TrackEntity>) -> Unit,
    onPlayList: (List<TrackEntity>, Boolean) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onPlayNext: (TrackEntity) -> Unit,
    onAddToPlaylist: (TrackEntity) -> Unit,
    onImportAudio: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val heroPlaylist = playlists.firstOrNull()
    val recentOrDefault = if (recentlyPlayed.isNotEmpty()) recentlyPlayed else allTracks.take(6)

    LazyColumn(
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 12.dp,
            bottom = if (hasMiniPlayer) 104.dp else 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Editorial iOS Header with Live Online/Offline Status Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Aura Music • ${Formatters.greetingForHour()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Dengarkan",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ConnectionStatusPill(
                        isOnline = isOnlineMode,
                        onClick = onToggleConnectionMode
                    )

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onImportAudio)
                            .testTag("home_import_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Impor Musik",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Impor",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenSettings)
                            .testTag("home_settings_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Pengaturan",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Featured Hero Mix Card
        if (heroPlaylist != null && heroPlaylist.tracks.isNotEmpty()) {
            item {
                val heroLeadTrack = heroPlaylist.tracks.first()
                val heroTint = Color(heroLeadTrack.dominantColorArgb)
                val heroDark = Color(heroLeadTrack.secondaryColorArgb)

                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = heroDark,
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(18.dp, RoundedCornerShape(26.dp), ambientColor = heroTint, spotColor = heroTint)
                        .clip(RoundedCornerShape(26.dp))
                        .clickable { onOpenPlaylist(heroPlaylist.playlist.id) }
                        .testTag("home_hero_card")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(heroTint.copy(alpha = 0.72f), heroDark, Color(0xFF0E0E14))
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                PlaylistArtwork(
                                    coverResName = heroPlaylist.playlist.coverResName,
                                    coverUriString = heroPlaylist.playlist.coverUriString,
                                    title = heroPlaylist.playlist.name,
                                    cornerRadius = 18.dp,
                                    modifier = Modifier.size(104.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "PILIHAN EDITOR • OFFLINE SIAP",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = heroPlaylist.playlist.name,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "${heroPlaylist.tracks.size} Lagu • Lossless Spatial",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onPlayList(heroPlaylist.tracks, false) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = Color(0xFF101016)
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("hero_play_btn")
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Putar", fontWeight = FontWeight.Bold)
                                }

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.White.copy(alpha = 0.16f),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onPlayList(heroPlaylist.tracks, true) }
                                        .testTag("hero_shuffle_btn")
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.Shuffle, contentDescription = null, tint = Color.White)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Acak", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Baru Saja Diputar
        if (recentOrDefault.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Baru Saja Diputar",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(recentOrDefault, key = { "recent_${it.id}" }) { track ->
                            Column(
                                modifier = Modifier
                                    .width(142.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onPlayTrack(track, recentOrDefault) }
                            ) {
                                Box {
                                    TrackArtwork(
                                        track = track,
                                        cornerRadius = 18.dp,
                                        modifier = Modifier
                                            .size(142.dp)
                                            .shadow(8.dp, RoundedCornerShape(18.dp))
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.56f),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(8.dp)
                                            .size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = "Putar ${track.title}",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (currentTrack?.id == track.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Rekomendasi Mix & Playlist
        if (playlists.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Mix Untuk Suasana Anda",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(playlists, key = { "pl_${it.playlist.id}" }) { pw ->
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .width(196.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .clickable { onOpenPlaylist(pw.playlist.id) }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    PlaylistArtwork(
                                        coverResName = pw.playlist.coverResName,
                                        coverUriString = pw.playlist.coverUriString,
                                        title = pw.playlist.name,
                                        cornerRadius = 16.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = pw.playlist.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = pw.playlist.subtitle.ifBlank { "${pw.tracks.size} lagu" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick-Play Songs
        item {
            Text(
                text = "Lagu Pilihan Hari Ini",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        items(allTracks.take(6), key = { "home_track_${it.id}" }) { track ->
            TrackListRow(
                track = track,
                isCurrent = currentTrack?.id == track.id,
                isPlaying = isPlaying,
                showLosslessBadge = showLosslessBadges,
                onPlay = { onPlayTrack(track, allTracks) },
                onToggleFavorite = { onToggleFavorite(track) },
                onPlayNext = { onPlayNext(track) },
                onAddToPlaylist = { onAddToPlaylist(track) }
            )
        }
    }
}

@Composable
fun ExploreTabScreen(
    allTracks: List<TrackEntity>,
    onlineTrending: List<OnlineTrackResult>,
    isLoadingTrending: Boolean,
    isOnlineMode: Boolean,
    resolvingOnlineId: String?,
    downloadingOnlineId: String?,
    currentTrack: TrackEntity?,
    isPlaying: Boolean,
    showLosslessBadges: Boolean,
    hasMiniPlayer: Boolean,
    onRefreshOnline: () -> Unit,
    onPlayOnlineTrack: (OnlineTrackResult) -> Unit,
    onDownloadOnlineTrack: (OnlineTrackResult) -> Unit,
    onPlayTrack: (TrackEntity, List<TrackEntity>) -> Unit,
    onExploreGenre: (String) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onPlayNext: (TrackEntity) -> Unit,
    onAddToPlaylist: (TrackEntity) -> Unit
) {
    val genres = remember(allTracks) {
        allTracks.groupBy { it.genre }.entries.map { (genre, list) ->
            Triple(genre, list.size, list.first())
        }
    }

    val offlineIds = remember(allTracks) {
        allTracks.map { it.id }.toSet()
    }

    val rankedTracks = remember(allTracks) {
        allTracks.sortedByDescending { it.playCount * 10 + if (it.isFavorite) 5 else 0 }
    }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 14.dp,
            bottom = if (hasMiniPlayer) 104.dp else 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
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
                        text = if (isOnlineMode) "YOUTUBE & STREAMING ONLINE" else "KOLEKSI OFFLINE LOKAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Jelajah",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                if (isOnlineMode) {
                    IconButton(
                        onClick = onRefreshOnline,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Muat Ulang Trending Online")
                    }
                }
            }
        }

        // Spatial / Online-Offline Banner
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isOnlineMode) MaterialTheme.colorScheme.primary else Color(0xFFFF9F0A),
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isOnlineMode) Icons.Filled.GraphicEq else Icons.Filled.CloudOff,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isOnlineMode) "Streaming YouTube & Audio HD" else "Mode Offline Aktif",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isOnlineMode) {
                                "Putar lagu online berbasis YouTube & streaming langsung, atau unduh ke penyimpanan offline."
                            } else {
                                "Memutar koleksi lokal, audio impor dari penyimpanan perangkat, dan lagu unduhan Anda tanpa internet."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Online Trending Section (when Online)
        if (isOnlineMode) {
            item {
                Text("Populer di YouTube & Streaming", style = MaterialTheme.typography.titleLarge)
            }

            if (isLoadingTrending && onlineTrending.isEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            "Memuat musik trending online...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (onlineTrending.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Gagal memuat trending. Ketuk segarkan atau cari langsung di tab Cari.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onRefreshOnline) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Muat Ulang")
                            }
                        }
                    }
                }
            } else {
                items(onlineTrending.take(10), key = { "online_trend_${it.id}" }) { candidate ->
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

        // Moods & Genres Cards
        if (genres.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Suasana & Genre Lokal", style = MaterialTheme.typography.titleLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(genres, key = { it.first }) { (genre, count, sampleTrack) ->
                            val tint = Color(sampleTrack.dominantColorArgb)
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = tint.copy(alpha = 0.22f),
                                border = BorderStroke(0.8.dp, tint.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .width(164.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { onExploreGenre(genre) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TrackArtwork(
                                        track = sampleTrack,
                                        cornerRadius = 12.dp,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = genre,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$count lagu",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Tangga Lagu Aura (Local)
        item {
            Text("Tangga Lagu Pustaka Anda", style = MaterialTheme.typography.titleLarge)
        }

        itemsIndexed(rankedTracks, key = { _, t -> "chart_${t.id}" }) { idx, track ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${idx + 1}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    ),
                    color = if (idx < 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(26.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    TrackListRow(
                        track = track,
                        isCurrent = currentTrack?.id == track.id,
                        isPlaying = isPlaying,
                        showLosslessBadge = showLosslessBadges,
                        onPlay = { onPlayTrack(track, rankedTracks) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onPlayNext = { onPlayNext(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) }
                    )
                }
            }
        }
    }
}
