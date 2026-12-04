package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.model.TrackEntity
import com.example.ui.MusicViewModel
import com.example.ui.components.AuraNavItem
import com.example.ui.components.FloatingGlassMiniPlayer
import com.example.ui.components.IosGlassBottomBar
import com.example.ui.navigation.MusicRoute
import com.example.ui.screens.AddToPlaylistDialog
import com.example.ui.screens.ExploreTabScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeTabScreen
import com.example.ui.screens.LibraryTabScreen
import com.example.ui.screens.MusicSettingsScreen
import com.example.ui.screens.NowPlayingSheet
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.SearchTabScreen
import com.example.ui.screens.YouTubeEmbedPlayerSheet
import com.example.ui.theme.AuraMusicTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as AuraMusicApplication
        val incomingAudioUri = if (intent?.action == Intent.ACTION_VIEW) intent.data else null

        setContent {
            val viewModel: MusicViewModel = viewModel(
                factory = MusicViewModel.factory(
                    app.repository,
                    app.playerController,
                    app.networkMonitor,
                    app.playbackErrors
                )
            )
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            AuraMusicTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor,
                accentPreset = settings.accentPreset
            ) {
                AuraMusicApp(
                    viewModel = viewModel,
                    incomingAudioUri = incomingAudioUri
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuraMusicApp(
    viewModel: MusicViewModel,
    incomingAudioUri: Uri?
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val sortedTracks by viewModel.sortedTracks.collectAsStateWithLifecycle()
    val favoriteTracks by viewModel.favoriteTracks.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    val isNetworkConnected by viewModel.isNetworkConnected.collectAsStateWithLifecycle()
    val isOnlineMode by viewModel.isOnlineMode.collectAsStateWithLifecycle()
    val onlineTrending by viewModel.onlineTrending.collectAsStateWithLifecycle()
    val isLoadingOnlineTrending by viewModel.isLoadingOnlineTrending.collectAsStateWithLifecycle()
    val onlineSearchResults by viewModel.onlineSearchResults.collectAsStateWithLifecycle()
    val isSearchingOnline by viewModel.isSearchingOnline.collectAsStateWithLifecycle()
    val resolvingOnlineId by viewModel.resolvingOnlineId.collectAsStateWithLifecycle()
    val downloadingOnlineId by viewModel.downloadingOnlineId.collectAsStateWithLifecycle()
    val youtubeEmbedCandidate by viewModel.youtubeEmbedPlayerCandidate.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedGenre by viewModel.selectedGenreFilter.collectAsStateWithLifecycle()
    val localSearchResults by viewModel.searchResults.collectAsStateWithLifecycle()

    val currentTrack by viewModel.currentTrack.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val positionMs by viewModel.positionMs.collectAsStateWithLifecycle()
    val durationMs by viewModel.durationMs.collectAsStateWithLifecycle()
    val queue by viewModel.queue.collectAsStateWithLifecycle()
    val currentQueueIndex by viewModel.currentQueueIndex.collectAsStateWithLifecycle()
    val shuffleEnabled by viewModel.shuffleEnabled.collectAsStateWithLifecycle()
    val repeatMode by viewModel.repeatMode.collectAsStateWithLifecycle()
    val playbackSpeed by viewModel.playbackSpeed.collectAsStateWithLifecycle()
    val sleepTimerRemainingSec by viewModel.sleepTimerRemainingSec.collectAsStateWithLifecycle()
    val sleepAfterCurrentTrack by viewModel.sleepAfterCurrentTrack.collectAsStateWithLifecycle()
    val spectrumBars by viewModel.spectrumBars.collectAsStateWithLifecycle()

    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var showNowPlaying by rememberSaveable { mutableStateOf(false) }
    var playlistDialogTrack by remember { mutableStateOf<TrackEntity?>(null) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importLocalAudio(uris, takePersistablePermission = true)
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            viewModel.importLocalFolderTree(treeUri)
        }
    }

    val launchAudioImport: () -> Unit = {
        audioPickerLauncher.launch(arrayOf("audio/*"))
    }

    val launchFolderImport: () -> Unit = {
        folderPickerLauncher.launch(null)
    }

    LaunchedEffect(incomingAudioUri) {
        if (incomingAudioUri != null) {
            viewModel.importLocalAudio(listOf(incomingAudioUri), takePersistablePermission = false)
            showNowPlaying = true
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navItems = remember {
        listOf(
            AuraNavItem("Beranda", Icons.Filled.Home, Icons.Outlined.Home, "tab_home"),
            AuraNavItem("Jelajah", Icons.Filled.Explore, Icons.Outlined.Explore, "tab_explore"),
            AuraNavItem("Pustaka", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic, "tab_library"),
            AuraNavItem("Cari", Icons.Filled.Search, Icons.Outlined.Search, "tab_search")
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail && !showNowPlaying) {
                        IosGlassBottomBar(
                            items = navItems,
                            selectedIndex = selectedTabIndex,
                            onSelectIndex = { idx ->
                                selectedTabIndex = idx
                                navController.popBackStack(MusicRoute.Main, inclusive = false)
                            }
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            navItems.forEachIndexed { index, item ->
                                val selected = index == selectedTabIndex
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        selectedTabIndex = index
                                        navController.popBackStack(MusicRoute.Main, inclusive = false)
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) }
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = MusicRoute.Main
                        ) {
                            composable<MusicRoute.Main> {
                                AnimatedContent(
                                    targetState = selectedTabIndex,
                                    transitionSpec = {
                                        fadeIn(tween(220, easing = FastOutSlowInEasing)) togetherWith
                                            fadeOut(tween(160, easing = FastOutSlowInEasing))
                                    },
                                    label = "main_tab_switch"
                                ) { tabIdx ->
                                    when (tabIdx) {
                                        0 -> HomeTabScreen(
                                            allTracks = allTracks,
                                            recentlyPlayed = recentlyPlayed,
                                            playlists = playlists,
                                            currentTrack = currentTrack,
                                            isPlaying = isPlaying,
                                            isOnlineMode = isOnlineMode,
                                            showLosslessBadges = settings.showLosslessBadges,
                                            hasMiniPlayer = currentTrack != null,
                                            onToggleConnectionMode = viewModel::toggleConnectionModeQuick,
                                            onPlayTrack = { track, list -> viewModel.playTrack(track, list) },
                                            onPlayList = { list, shuffle -> viewModel.playList(list, shuffle) },
                                            onOpenPlaylist = { pid ->
                                                navController.navigate(MusicRoute.PlaylistDetail(pid))
                                            },
                                            onToggleFavorite = viewModel::toggleFavorite,
                                            onPlayNext = viewModel::playNext,
                                            onAddToPlaylist = { playlistDialogTrack = it },
                                            onImportAudio = launchAudioImport,
                                            onOpenSettings = { navController.navigate(MusicRoute.Settings) }
                                        )

                                        1 -> ExploreTabScreen(
                                            allTracks = allTracks,
                                            onlineTrending = onlineTrending,
                                            isLoadingTrending = isLoadingOnlineTrending,
                                            isOnlineMode = isOnlineMode,
                                            resolvingOnlineId = resolvingOnlineId,
                                            downloadingOnlineId = downloadingOnlineId,
                                            currentTrack = currentTrack,
                                            isPlaying = isPlaying,
                                            showLosslessBadges = settings.showLosslessBadges,
                                            hasMiniPlayer = currentTrack != null,
                                            onRefreshOnline = { viewModel.loadOnlineTrending(force = true) },
                                            onPlayOnlineTrack = viewModel::playOnlineResult,
                                            onDownloadOnlineTrack = viewModel::downloadOnlineTrackOffline,
                                            onPlayTrack = { track, list -> viewModel.playTrack(track, list) },
                                            onExploreGenre = { genre ->
                                                viewModel.selectGenreFilter(genre)
                                                selectedTabIndex = 3
                                            },
                                            onToggleFavorite = viewModel::toggleFavorite,
                                            onPlayNext = viewModel::playNext,
                                            onAddToPlaylist = { playlistDialogTrack = it }
                                        )

                                        2 -> LibraryTabScreen(
                                            tracks = sortedTracks,
                                            favoriteCount = favoriteTracks.size,
                                            playlists = playlists,
                                            currentTrack = currentTrack,
                                            isPlaying = isPlaying,
                                            settings = settings,
                                            hasMiniPlayer = currentTrack != null,
                                            onPlayTrack = { track, list -> viewModel.playTrack(track, list) },
                                            onPlayAll = { shuffle -> viewModel.playList(sortedTracks, shuffle) },
                                            onOpenFavorites = { navController.navigate(MusicRoute.Favorites) },
                                            onOpenPlaylist = { pid ->
                                                navController.navigate(MusicRoute.PlaylistDetail(pid))
                                            },
                                            onCreatePlaylist = { name -> viewModel.createPlaylist(name) },
                                            onImportAudioFiles = launchAudioImport,
                                            onImportAudioFolder = launchFolderImport,
                                            onOpenSettings = { navController.navigate(MusicRoute.Settings) },
                                            onSelectSortMode = viewModel::setSortMode,
                                            onToggleFavorite = viewModel::toggleFavorite,
                                            onPlayNext = viewModel::playNext,
                                            onAddToPlaylist = { playlistDialogTrack = it },
                                            onDeleteTrack = viewModel::deleteTrack,
                                            onSelectEqPreset = viewModel::setEqPreset,
                                            onUpdateEqBands = viewModel::setCustomEqBands,
                                            onUpdateBassBoost = viewModel::setBassBoostStrength
                                        )

                                        else -> SearchTabScreen(
                                            allTracks = allTracks,
                                            localSearchResults = localSearchResults,
                                            onlineSearchResults = onlineSearchResults,
                                            isSearchingOnline = isSearchingOnline,
                                            isOnlineMode = isOnlineMode,
                                            resolvingOnlineId = resolvingOnlineId,
                                            downloadingOnlineId = downloadingOnlineId,
                                            query = searchQuery,
                                            selectedGenre = selectedGenre,
                                            currentTrack = currentTrack,
                                            isPlaying = isPlaying,
                                            showLosslessBadges = settings.showLosslessBadges,
                                            hasMiniPlayer = currentTrack != null,
                                            onQueryChange = viewModel::updateSearchQuery,
                                            onSearchOnlineNow = viewModel::searchOnlineNow,
                                            onSelectGenre = viewModel::selectGenreFilter,
                                            onPlayLocalTrack = { track, list -> viewModel.playTrack(track, list) },
                                            onPlayOnlineTrack = viewModel::playOnlineResult,
                                            onDownloadOnlineTrack = viewModel::downloadOnlineTrackOffline,
                                            onToggleFavorite = viewModel::toggleFavorite,
                                            onPlayNext = viewModel::playNext,
                                            onAddToPlaylist = { playlistDialogTrack = it }
                                        )
                                    }
                                }
                            }

                            composable<MusicRoute.PlaylistDetail> { entry ->
                                val route = entry.toRoute<MusicRoute.PlaylistDetail>()
                                val pw = playlists.firstOrNull { it.playlist.id == route.playlistId }
                                if (pw != null) {
                                    PlaylistDetailScreen(
                                        playlistWithTracks = pw,
                                        currentTrack = currentTrack,
                                        isPlaying = isPlaying,
                                        showLosslessBadges = settings.showLosslessBadges,
                                        hasMiniPlayer = currentTrack != null,
                                        onBack = { navController.popBackStack() },
                                        onPlayTrack = { track, list -> viewModel.playTrack(track, list) },
                                        onPlayAll = { shuffle -> viewModel.playList(pw.tracks, shuffle) },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onPlayNext = viewModel::playNext,
                                        onAddToPlaylist = { playlistDialogTrack = it },
                                        onRemoveFromPlaylist = { tid ->
                                            viewModel.removeTrackFromPlaylist(pw.playlist.id, tid)
                                        },
                                        onDeletePlaylist = { viewModel.deletePlaylist(pw.playlist.id) }
                                    )
                                } else {
                                    LaunchedEffect(Unit) { navController.popBackStack() }
                                }
                            }

                            composable<MusicRoute.Favorites> {
                                FavoritesScreen(
                                    favorites = favoriteTracks,
                                    currentTrack = currentTrack,
                                    isPlaying = isPlaying,
                                    showLosslessBadges = settings.showLosslessBadges,
                                    hasMiniPlayer = currentTrack != null,
                                    onBack = { navController.popBackStack() },
                                    onPlayTrack = { track, list -> viewModel.playTrack(track, list) },
                                    onPlayAll = { shuffle -> viewModel.playList(favoriteTracks, shuffle) },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onPlayNext = viewModel::playNext,
                                    onAddToPlaylist = { playlistDialogTrack = it }
                                )
                            }

                            composable<MusicRoute.Settings> {
                                MusicSettingsScreen(
                                    settings = settings,
                                    isNetworkConnected = isNetworkConnected,
                                    onBack = { navController.popBackStack() },
                                    onSelectTheme = viewModel::setThemeMode,
                                    onToggleDynamicColor = viewModel::setDynamicColor,
                                    onSelectAccent = viewModel::setAccentPreset,
                                    onSelectConnectionPref = viewModel::setConnectionPreference,
                                    onToggleLosslessBadges = viewModel::setShowLosslessBadges,
                                    onToggleHaptics = viewModel::setHapticsEnabled
                                )
                            }
                        }

                        // Floating Glass Mini-Player pinned cleanly above Bottom Bar inside scaffold content area
                        currentTrack?.let { activeTrack ->
                            androidx.compose.animation.AnimatedVisibility(
                                visible = !showNowPlaying,
                                enter = fadeIn() + slideInVertically { it / 2 },
                                exit = fadeOut() + slideOutVertically { it / 2 },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                FloatingGlassMiniPlayer(
                                    track = activeTrack,
                                    isPlaying = isPlaying,
                                    positionMs = positionMs,
                                    durationMs = durationMs,
                                    onExpand = { showNowPlaying = true },
                                    onTogglePlayPause = viewModel::togglePlayPause,
                                    onSkipNext = viewModel::skipNext,
                                    onSkipPrevious = viewModel::skipPrevious
                                )
                            }
                        }
                    }
                }
            }

            // Full-Screen iOS-Inspired Now Playing Overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = showNowPlaying && currentTrack != null,
                enter = slideInVertically(
                    animationSpec = tween(320, easing = FastOutSlowInEasing),
                    initialOffsetY = { it }
                ) + fadeIn(tween(220)),
                exit = slideOutVertically(
                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                    targetOffsetY = { it }
                ) + fadeOut(tween(180))
            ) {
                currentTrack?.let { active ->
                    NowPlayingSheet(
                        track = active,
                        isPlaying = isPlaying,
                        positionMs = positionMs,
                        durationMs = durationMs,
                        queue = queue,
                        currentQueueIndex = currentQueueIndex,
                        shuffleEnabled = shuffleEnabled,
                        repeatMode = repeatMode,
                        playbackSpeed = playbackSpeed,
                        sleepTimerRemainingSec = sleepTimerRemainingSec,
                        sleepAfterCurrentTrack = sleepAfterCurrentTrack,
                        spectrumBars = spectrumBars,
                        settings = settings,
                        onDismiss = { showNowPlaying = false },
                        onTogglePlayPause = viewModel::togglePlayPause,
                        onSkipNext = viewModel::skipNext,
                        onSkipPrevious = viewModel::skipPrevious,
                        onSeekTo = viewModel::seekTo,
                        onToggleShuffle = viewModel::toggleShuffle,
                        onCycleRepeat = viewModel::cycleRepeatMode,
                        onToggleFavorite = { viewModel.toggleFavorite(active) },
                        onJumpToQueueIndex = viewModel::jumpToQueueIndex,
                        onRemoveFromQueue = viewModel::removeFromQueue,
                        onAddToPlaylist = { playlistDialogTrack = active },
                        onSelectEqPreset = viewModel::setEqPreset,
                        onUpdateEqBands = viewModel::setCustomEqBands,
                        onUpdateBassBoost = viewModel::setBassBoostStrength,
                        onSetSleepTimer = viewModel::setSleepTimer,
                        onSetPlaybackSpeed = viewModel::setPlaybackSpeed
                    )
                }
            }
        }
    }

    // Integrated YouTube Player Fallback Sheet
    youtubeEmbedCandidate?.let { candidate ->
        ModalBottomSheet(
            onDismissRequest = viewModel::dismissYoutubeEmbedPlayer,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            YouTubeEmbedPlayerSheet(
                candidate = candidate,
                onDismiss = viewModel::dismissYoutubeEmbedPlayer,
                onOpenInYoutubeApp = {
                    val vid = candidate.youtubeVideoId ?: return@YouTubeEmbedPlayerSheet
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://music.youtube.com/watch?v=$vid"))
                    runCatching { context.startActivity(intent) }
                }
            )
        }
    }

    playlistDialogTrack?.let { target ->
        AddToPlaylistDialog(
            track = target,
            playlists = playlists,
            onDismiss = { playlistDialogTrack = null },
            onSelectPlaylist = { pid, pname ->
                viewModel.addTrackToPlaylist(pid, pname, target.id)
            },
            onCreateNewPlaylist = { name ->
                viewModel.createPlaylist(name, initialTrackId = target.id)
            }
        )
    }
}
