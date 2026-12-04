package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DEFAULT_SLEEP_OPTIONS
import com.example.data.model.EqualizerPreset
import com.example.data.model.LyricsCodec
import com.example.data.model.RepeatMode as AuraRepeatMode
import com.example.data.model.TrackEntity
import com.example.data.prefs.MusicSettings
import com.example.ui.components.AnimatedMiniEqualizer
import com.example.ui.components.TrackArtwork
import com.example.ui.util.Formatters

private enum class NowPlayingTab(val label: String) {
    ARTWORK("Sampul"),
    LYRICS("Lirik"),
    QUEUE("Antrean")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingSheet(
    track: TrackEntity,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    queue: List<TrackEntity>,
    currentQueueIndex: Int,
    shuffleEnabled: Boolean,
    repeatMode: AuraRepeatMode,
    playbackSpeed: Float,
    sleepTimerRemainingSec: Int?,
    sleepAfterCurrentTrack: Boolean,
    spectrumBars: List<Float>,
    settings: MusicSettings,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onAddToPlaylist: () -> Unit,
    onSelectEqPreset: (EqualizerPreset) -> Unit,
    onUpdateEqBands: (List<Int>) -> Unit,
    onUpdateBassBoost: (Int) -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit
) {
    BackHandler { onDismiss() }

    var activeTab by remember { mutableStateOf(NowPlayingTab.ARTWORK) }
    var showEqSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubValueMs by remember { mutableFloatStateOf(positionMs.toFloat()) }
    var verticalDragDelta by remember { mutableFloatStateOf(0f) }

    val haptics = LocalHapticFeedback.current

    val primaryColor by animateColorAsState(
        targetValue = Color(track.dominantColorArgb),
        animationSpec = tween(700),
        label = "mesh_primary"
    )
    val secondaryColor by animateColorAsState(
        targetValue = Color(track.secondaryColorArgb),
        animationSpec = tween(700),
        label = "mesh_secondary"
    )

    val meshAnim = rememberInfiniteTransition(label = "mesh_breathe")
    val driftX by meshAnim.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(tween(9000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "driftX"
    )
    val driftY by meshAnim.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.48f,
        animationSpec = infiniteRepeatable(tween(11000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "driftY"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0B10))
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { verticalDragDelta = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        if (dragAmount > 0f) verticalDragDelta += dragAmount
                    },
                    onDragEnd = {
                        if (verticalDragDelta > 160f) onDismiss()
                        verticalDragDelta = 0f
                    }
                )
            }
    ) {
        // Dynamic Animated iOS-Style Radial Color Mesh Background
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        secondaryColor.copy(alpha = 0.92f),
                        Color(0xFF101018),
                        Color(0xFF08080C)
                    )
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primaryColor.copy(alpha = 0.56f), Color.Transparent),
                    center = Offset(size.width * driftX, size.height * driftY),
                    radius = size.maxDimension * 0.65f
                ),
                radius = size.maxDimension * 0.65f,
                center = Offset(size.width * driftX, size.height * driftY)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primaryColor.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(size.width * (1f - driftX), size.height * 0.78f),
                    radius = size.maxDimension * 0.55f
                ),
                radius = size.maxDimension * 0.55f,
                center = Offset(size.width * (1f - driftX), size.height * 0.78f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Drag Indicator Pill
            Box(
                modifier = Modifier
                    .padding(top = 4.dp, bottom = 10.dp)
                    .width(42.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.36f))
                    .clickable { onDismiss() }
            )

            // Top Chrome Row: Collapse button + Segmented Pill (Sampul | Lirik | Antrean) + Add to Playlist
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("now_playing_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Tutup Pemutar",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f))
                ) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        NowPlayingTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            Surface(
                                shape = CircleShape,
                                color = if (selected) Color.White.copy(alpha = 0.24f) else Color.Transparent,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { activeTab = tab }
                                    .testTag("np_tab_${tab.name.lowercase()}")
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.68f),
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onAddToPlaylist,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlaylistAdd,
                        contentDescription = "Tambah ke Playlist",
                        tint = Color.White
                    )
                }
            }

            // Center Dynamic Content Area (Artwork / Synced Lyrics / Queue)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                    label = "np_center_content"
                ) { tab ->
                    when (tab) {
                        NowPlayingTab.ARTWORK -> {
                            NowPlayingArtworkPane(
                                track = track,
                                isPlaying = isPlaying,
                                primaryColor = primaryColor,
                                spectrumBars = spectrumBars,
                                showLosslessBadge = settings.showLosslessBadges
                            )
                        }

                        NowPlayingTab.LYRICS -> {
                            SyncedLyricsPane(
                                track = track,
                                positionMs = positionMs,
                                onSeekToLine = onSeekTo
                            )
                        }

                        NowPlayingTab.QUEUE -> {
                            QueueManagementPane(
                                queue = queue,
                                currentIndex = currentQueueIndex,
                                isPlaying = isPlaying,
                                onJumpToIndex = onJumpToQueueIndex,
                                onRemoveFromQueue = onRemoveFromQueue
                            )
                        }
                    }
                }
            }

            // Track Info + Favorite Heart
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${track.artist} — ${track.album}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    val favScale by animateFloatAsState(
                        targetValue = if (track.isFavorite) 1.15f else 1.0f,
                        animationSpec = spring(dampingRatio = 0.45f),
                        label = "fav_bounce"
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier
                            .size(48.dp)
                            .scale(favScale)
                            .clip(CircleShape)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleFavorite()
                            }
                            .testTag("np_favorite_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (track.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = "Favorit",
                                tint = if (track.isFavorite) Color(0xFFFA2D48) else Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Scrubber Slider
                val displayPosMs = if (isScrubbing) scrubValueMs.toLong() else positionMs
                val maxDur = durationMs.coerceAtLeast(1L).toFloat()

                Slider(
                    value = displayPosMs.toFloat().coerceIn(0f, maxDur),
                    onValueChange = {
                        isScrubbing = true
                        scrubValueMs = it
                    },
                    onValueChangeFinished = {
                        isScrubbing = false
                        onSeekTo(scrubValueMs.toLong())
                    },
                    valueRange = 0f..maxDur,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("np_seek_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = Formatters.formatDuration(displayPosMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    Text(
                        text = Formatters.formatRemainingDuration(displayPosMs, durationMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Main Transport Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onToggleShuffle,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("np_shuffle_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shuffle,
                            contentDescription = "Acak",
                            tint = if (shuffleEnabled) Color(0xFFFA2D48) else Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSkipPrevious()
                        },
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("np_prev_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = "Sebelumnya",
                            tint = Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        modifier = Modifier
                            .size(72.dp)
                            .shadow(16.dp, CircleShape)
                            .clip(CircleShape)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTogglePlayPause()
                            }
                            .testTag("np_play_pause_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Jeda" else "Putar",
                                tint = Color(0xFF0E0E14),
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSkipNext()
                        },
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("np_next_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "Berikutnya",
                            tint = Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    IconButton(
                        onClick = onCycleRepeat,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("np_repeat_btn")
                    ) {
                        Icon(
                            imageVector = if (repeatMode == AuraRepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                            contentDescription = "Ulangi",
                            tint = if (repeatMode != AuraRepeatMode.OFF) Color(0xFFFA2D48) else Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bottom Utility Pills: Equalizer, Lyrics shortcut, Sleep Timer, Playback Speed
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UtilityActionPill(
                        icon = Icons.Filled.Equalizer,
                        label = settings.eqPreset.label,
                        active = settings.eqPreset != EqualizerPreset.FLAT || settings.bassBoostStrength > 0,
                        onClick = { showEqSheet = true },
                        testTag = "np_eq_btn"
                    )

                    UtilityActionPill(
                        icon = Icons.Filled.Lyrics,
                        label = "Lirik",
                        active = activeTab == NowPlayingTab.LYRICS,
                        onClick = {
                            activeTab = if (activeTab == NowPlayingTab.LYRICS) NowPlayingTab.ARTWORK else NowPlayingTab.LYRICS
                        },
                        testTag = "np_lyrics_shortcut_btn"
                    )

                    val timerLabel = when {
                        sleepAfterCurrentTrack -> "Akhir Lagu"
                        sleepTimerRemainingSec != null -> Formatters.formatSleepCountdown(sleepTimerRemainingSec)
                        else -> "Timer"
                    }
                    UtilityActionPill(
                        icon = Icons.Outlined.Bedtime,
                        label = timerLabel,
                        active = sleepAfterCurrentTrack || sleepTimerRemainingSec != null,
                        onClick = { showSleepSheet = true },
                        testTag = "np_sleep_btn"
                    )

                    UtilityActionPill(
                        icon = Icons.Filled.Speed,
                        label = "${playbackSpeed}x",
                        active = playbackSpeed != 1.0f,
                        onClick = { showSpeedSheet = true },
                        testTag = "np_speed_btn"
                    )
                }
            }
        }
    }

    if (showEqSheet) {
        ModalBottomSheet(
            onDismissRequest = { showEqSheet = false },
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

    if (showSleepSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSleepSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text("Timer Tidur", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Hentikan pemutaran musik secara otomatis agar tidur lebih nyenyak.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                DEFAULT_SLEEP_OPTIONS.chunked(2).forEach { rowOptions ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowOptions.forEach { opt ->
                            val isSelected = when {
                                opt.minutes == 0 -> !sleepAfterCurrentTrack && sleepTimerRemainingSec == null
                                opt.minutes < 0 -> sleepAfterCurrentTrack
                                else -> sleepTimerRemainingSec != null &&
                                    ((sleepTimerRemainingSec + 59) / 60) == opt.minutes
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        onSetSleepTimer(opt.minutes)
                                        showSleepSheet = false
                                    }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = opt.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showSpeedSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSpeedSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text("Kecepatan Pemutaran", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(14.dp))
                val speeds = listOf(0.75f, 0.9f, 1.0f, 1.15f, 1.25f, 1.5f)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(speeds) { speed ->
                        FilterChip(
                            selected = playbackSpeed == speed,
                            onClick = {
                                onSetPlaybackSpeed(speed)
                                showSpeedSheet = false
                            },
                            label = { Text("${speed}x") }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun NowPlayingArtworkPane(
    track: TrackEntity,
    isPlaying: Boolean,
    primaryColor: Color,
    spectrumBars: List<Float>,
    showLosslessBadge: Boolean
) {
    val artworkScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.87f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 260f),
        label = "artwork_play_scale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize()
    ) {
        TrackArtwork(
            track = track,
            cornerRadius = 26.dp,
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .aspectRatio(1f)
                .scale(artworkScale)
                .shadow(
                    elevation = if (isPlaying) 32.dp else 12.dp,
                    shape = RoundedCornerShape(26.dp),
                    ambientColor = primaryColor,
                    spotColor = primaryColor
                )
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Live Audio Spectrum + Lossless Audio Format Pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.height(20.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                spectrumBars.take(12).forEach { level ->
                    val animH by animateFloatAsState(
                        targetValue = level,
                        animationSpec = tween(110),
                        label = "spec_bar"
                    )
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height((20.dp * animH).coerceAtLeast(4.dp))
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.72f))
                    )
                }
            }

            if (showLosslessBadge) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.13f),
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = track.audioQualityLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncedLyricsPane(
    track: TrackEntity,
    positionMs: Long,
    onSeekToLine: (Long) -> Unit
) {
    val lines = remember(track.id, track.lyricsJson) {
        LyricsCodec.decode(track.lyricsJson)
    }
    val activeIdx = remember(lines, positionMs) {
        val idx = lines.indexOfLast { it.timeMs <= positionMs + 350L }
        idx.coerceAtLeast(0)
    }
    val listState = rememberLazyListState()

    LaunchedEffect(activeIdx) {
        if (lines.isNotEmpty() && activeIdx in lines.indices) {
            listState.animateScrollToItem((activeIdx - 1).coerceAtLeast(0))
        }
    }

    if (lines.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "Lirik belum tersedia untuk lagu ini.",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.65f)
            )
        }
    } else {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            itemsIndexed(lines) { index, line ->
                val isCurrent = index == activeIdx
                val scale by animateFloatAsState(
                    targetValue = if (isCurrent) 1.04f else 0.96f,
                    animationSpec = spring(dampingRatio = 0.8f),
                    label = "lyric_scale"
                )
                val alpha by animateFloatAsState(
                    targetValue = if (isCurrent) 1.0f else if (index < activeIdx) 0.38f else 0.55f,
                    animationSpec = tween(250),
                    label = "lyric_alpha"
                )

                Text(
                    text = line.text,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = if (isCurrent) 24.sp else 20.sp,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                        lineHeight = 30.sp
                    ),
                    color = Color.White.copy(alpha = alpha),
                    modifier = Modifier
                        .fillMaxWidth()
                        .scale(scale)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSeekToLine(line.timeMs) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun QueueManagementPane(
    queue: List<TrackEntity>,
    currentIndex: Int,
    isPlaying: Boolean,
    onJumpToIndex: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(vertical = 8.dp)) {
        Text(
            text = "Antrean Putar (${queue.size} Lagu)",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            modifier = Modifier.padding(bottom = 10.dp)
        )
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            itemsIndexed(queue, key = { idx, item -> "${idx}_${item.id}" }) { index, item ->
                val isCurrent = index == currentIndex
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isCurrent) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onJumpToIndex(index) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TrackArtwork(
                            track = item,
                            cornerRadius = 10.dp,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isCurrent) Color(0xFFFA2D48) else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.68f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isCurrent) {
                            AnimatedMiniEqualizer(isPlaying = isPlaying, tint = Color(0xFFFA2D48))
                            Spacer(modifier = Modifier.width(8.dp))
                        } else if (queue.size > 1) {
                            IconButton(
                                onClick = { onRemoveFromQueue(index) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Hapus dari Antrean",
                                    tint = Color.White.copy(alpha = 0.6f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UtilityActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = CircleShape,
        color = if (active) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.10f),
        border = BorderStroke(0.6.dp, if (active) Color.White.copy(alpha = 0.4f) else Color.Transparent),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
fun EqualizerBottomSheetContent(
    settings: MusicSettings,
    onSelectPreset: (EqualizerPreset) -> Unit,
    onUpdateBands: (List<Int>) -> Unit,
    onUpdateBassBoost: (Int) -> Unit
) {
    val freqLabels = listOf("60Hz", "230Hz", "910Hz", "3.6k", "14k")
    var localBands by remember(settings.eqBandsMb) { mutableStateOf(settings.eqBandsMb) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Text("Equalizer Studio 5-Band", style = MaterialTheme.typography.titleLarge)
        Text(
            "Sesuaikan karakter suara untuk earphone atau speaker Android Anda",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Live EQ Curve Preview Canvas
        val accent = MaterialTheme.colorScheme.primary
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier
                .fillMaxWidth()
                .height(90.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp)) {
                val midY = size.height / 2f
                drawLine(
                    color = accent.copy(alpha = 0.25f),
                    start = Offset(0f, midY),
                    end = Offset(size.width, midY),
                    strokeWidth = 2f
                )
                val stepX = size.width / (localBands.size - 1).coerceAtLeast(1)
                val path = Path()
                localBands.forEachIndexed { idx, mb ->
                    val x = idx * stepX
                    val norm = (mb.toFloat() / 800f).coerceIn(-1f, 1f)
                    val y = midY - norm * (size.height * 0.42f)
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    drawCircle(color = accent, radius = 7f, center = Offset(x, y))
                }
                drawPath(
                    path = path,
                    color = accent,
                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(EqualizerPreset.entries.filter { it != EqualizerPreset.CUSTOM }) { preset ->
                FilterChip(
                    selected = settings.eqPreset == preset,
                    onClick = { onSelectPreset(preset) },
                    label = { Text(preset.label) }
                )
            }
            if (settings.eqPreset == EqualizerPreset.CUSTOM) {
                item {
                    FilterChip(
                        selected = true,
                        onClick = {},
                        label = { Text("Kustom") }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        localBands.forEachIndexed { idx, levelMb ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = freqLabels.getOrElse(idx) { "" },
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.width(46.dp)
                )
                Slider(
                    value = levelMb.toFloat(),
                    onValueChange = { v ->
                        val updated = localBands.toMutableList()
                        updated[idx] = v.toInt()
                        localBands = updated
                    },
                    onValueChangeFinished = {
                        onUpdateBands(localBands)
                    },
                    valueRange = -800f..800f,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${if (levelMb >= 0) "+" else ""}${levelMb / 100} dB",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(48.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Bass Boost",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.width(90.dp)
            )
            Slider(
                value = settings.bassBoostStrength.toFloat(),
                onValueChange = { onUpdateBassBoost(it.toInt()) },
                valueRange = 0f..1000f,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${(settings.bassBoostStrength / 10)}%",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.width(42.dp)
            )
        }
        Spacer(modifier = Modifier.height(22.dp))
    }
}

@Composable
fun YouTubeEmbedPlayerSheet(
    candidate: com.example.data.audio.OnlineTrackResult,
    onDismiss: () -> Unit,
    onOpenInYoutubeApp: () -> Unit
) {
    val videoId = candidate.youtubeVideoId ?: return
    val embedHtml = remember(videoId) {
        """
        <!DOCTYPE html>
        <html>
        <body style="margin:0;background:#0A0A0F;display:flex;align-items:center;justify-content:center;height:100vh;">
        <iframe width="100%" height="100%"
            src="https://www.youtube.com/embed/$videoId?autoplay=1&playsinline=1&rel=0"
            frameborder="0"
            allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
            allowfullscreen>
        </iframe>
        </body>
        </html>
        """.trimIndent()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = candidate.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${candidate.artist} • YouTube Player",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = "Tutup")
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0A0A0F),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(18.dp))
        ) {
            androidx.compose.ui.viewinterop.AndroidView(
                factory = { ctx ->
                    android.webkit.WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        webChromeClient = android.webkit.WebChromeClient()
                        loadDataWithBaseURL("https://www.youtube.com", embedHtml, "text/html", "utf-8", null)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenInYoutubeApp)
        ) {
            Box(
                modifier = Modifier.padding(vertical = 13.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Buka di YouTube / YouTube Music",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
    }
}
