package com.example.melo.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.melo.data.AppTab
import com.example.melo.data.ThemeMode
import com.example.melo.ui.components.AmbientMeshBackground
import com.example.melo.ui.components.FloatingDock
import com.example.melo.ui.components.MiniPlayer
import com.example.melo.ui.components.NowPlayingSheet
import com.example.melo.ui.components.SongRow
import com.example.melo.ui.components.TagEditorDialog
import com.example.melo.ui.screens.EqScreen
import com.example.melo.ui.screens.HomeScreen
import com.example.melo.ui.screens.LibraryScreen
import com.example.melo.ui.screens.PermissionGateScreen
import com.example.melo.ui.screens.SettingsScreen
import com.example.melo.ui.theme.LocalMeloGlass
import com.example.melo.ui.theme.MeloTheme

@Composable
fun MeloApp(viewModel: PlayerViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val darkTheme = when (state.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val requiredPermissions = remember {
        buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.READ_MEDIA_AUDIO)
                add(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }.toTypedArray()
    }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[audioPermission] == true ||
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        viewModel.onPermissionUpdated(granted)
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, audioPermission) ==
            PackageManager.PERMISSION_GRANTED
        viewModel.onPermissionUpdated(granted)
    }

    MeloTheme(
        darkTheme = darkTheme,
        palette = state.extractedPalette
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AmbientMeshBackground()

            if (!state.hasPermission) {
                PermissionGateScreen(
                    onGrantClick = { permissionLauncher.launch(requiredPermissions) },
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                )
            } else {
                val hasMiniPlayer = state.currentSong != null
                val contentBottomPadding = PaddingValues(
                    bottom = if (hasMiniPlayer) 164.dp else 94.dp
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    if (state.searchExpanded) {
                        BackHandler { viewModel.toggleSearch(false) }
                        SearchResultsOverlay(
                            state = state,
                            viewModel = viewModel,
                            bottomPadding = contentBottomPadding
                        )
                    } else {
                        AnimatedContent(
                            targetState = state.activeTab,
                            transitionSpec = {
                                fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) togetherWith
                                    fadeOut(spring(stiffness = Spring.StiffnessMediumLow))
                            },
                            label = "tab_content"
                        ) { tab ->
                            when (tab) {
                                AppTab.HOME -> HomeScreen(
                                    state = state,
                                    repository = viewModel.repository,
                                    bottomPadding = contentBottomPadding,
                                    onPlaySong = viewModel::playSong,
                                    onFavorite = viewModel::toggleFavorite,
                                    onPlayNext = viewModel::playNextInQueue,
                                    onEditTags = viewModel::openTagEditor,
                                    onShuffleAll = { viewModel.shuffleAndPlay(state.songs) },
                                    onRescan = viewModel::scanLibrary
                                )
                                AppTab.LIBRARY -> LibraryScreen(
                                    state = state,
                                    repository = viewModel.repository,
                                    bottomPadding = contentBottomPadding,
                                    onFilterSelected = viewModel::selectLibraryFilter,
                                    onOpenAlbum = viewModel::openAlbum,
                                    onCloseAlbum = viewModel::closeAlbum,
                                    onPlaySong = viewModel::playSong,
                                    onShuffleSongs = viewModel::shuffleAndPlay,
                                    onFavorite = viewModel::toggleFavorite,
                                    onPlayNext = viewModel::playNextInQueue,
                                    onEditTags = viewModel::openTagEditor,
                                    onRescan = viewModel::scanLibrary
                                )
                                AppTab.EQ -> EqScreen(
                                    eqState = state.eqState,
                                    bottomPadding = contentBottomPadding,
                                    onToggleEnabled = viewModel::setEqEnabled,
                                    onPresetSelected = viewModel::applyEqPreset,
                                    onBandChanged = viewModel::updateEqBand,
                                    onBassBoostChanged = viewModel::updateBassBoost,
                                    onLoudnessChanged = viewModel::updateLoudness,
                                    onReset = viewModel::resetEq
                                )
                                AppTab.SETTINGS -> SettingsScreen(
                                    state = state,
                                    bottomPadding = contentBottomPadding,
                                    onThemeModeChanged = viewModel::setThemeMode,
                                    onDynamicColorChanged = viewModel::setDynamicArtworkColor,
                                    onRescan = viewModel::scanLibrary
                                )
                            }
                        }
                    }
                }

                // Floating Mini Player + Liquid-Glass Dock anchored above navigation bar
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnimatedVisibility(
                        visible = state.currentSong != null && !state.searchExpanded,
                        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                    ) {
                        state.currentSong?.let { song ->
                            MiniPlayer(
                                song = song,
                                isPlaying = state.isPlaying,
                                positionMs = state.positionMs,
                                durationMs = state.durationMs,
                                repository = viewModel.repository,
                                onExpand = { viewModel.setNowPlayingOpen(true) },
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onNext = viewModel::skipNext,
                                onPrevious = viewModel::skipPrevious
                            )
                        }
                    }

                    FloatingDock(
                        activeTab = state.activeTab,
                        searchExpanded = state.searchExpanded,
                        searchQuery = state.searchQuery,
                        onTabSelected = viewModel::selectTab,
                        onSearchToggle = viewModel::toggleSearch,
                        onSearchQueryChange = viewModel::updateSearchQuery
                    )
                }
            }

            // Full-screen Now Playing sheet
            AnimatedVisibility(
                visible = state.isNowPlayingOpen && state.currentSong != null,
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                ) + fadeOut()
            ) {
                state.currentSong?.let { song ->
                    NowPlayingSheet(
                        song = song,
                        isPlaying = state.isPlaying,
                        isFavorite = song.id in state.favoriteIds,
                        positionMs = state.positionMs,
                        durationMs = state.durationMs,
                        shuffleEnabled = state.shuffleEnabled,
                        repeatMode = state.repeatMode,
                        repository = viewModel.repository,
                        onDismiss = { viewModel.setNowPlayingOpen(false) },
                        onTogglePlayPause = viewModel::togglePlayPause,
                        onNext = viewModel::skipNext,
                        onPrevious = viewModel::skipPrevious,
                        onSeek = viewModel::seekTo,
                        onToggleShuffle = viewModel::toggleShuffle,
                        onCycleRepeat = viewModel::cycleRepeatMode,
                        onToggleFavorite = { viewModel.toggleFavorite(song.id) },
                        onEditTags = { viewModel.openTagEditor(song) },
                        onOpenEq = {
                            viewModel.setNowPlayingOpen(false)
                            viewModel.selectTab(AppTab.EQ)
                        }
                    )
                }
            }

            // In-app Tag Editor + Photo Picker custom cover dialog
            state.editingSong?.let { song ->
                TagEditorDialog(
                    song = song,
                    repository = viewModel.repository,
                    onDismiss = viewModel::dismissTagEditor,
                    onSave = { title, artist, album, genre, coverUri, removeCover ->
                        viewModel.saveTagEdit(
                            songId = song.id,
                            title = title,
                            artist = artist,
                            album = album,
                            genre = genre,
                            pickedCoverUri = coverUri,
                            removeCustomCover = removeCover
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun SearchResultsOverlay(
    state: PlayerUiState,
    viewModel: PlayerViewModel,
    bottomPadding: PaddingValues
) {
    val query = state.searchQuery.trim().lowercase()
    val filtered = remember(state.songs, query) {
        if (query.isEmpty()) state.songs
        else state.songs.filter { song ->
            song.title.lowercase().contains(query) ||
                song.artist.lowercase().contains(query) ||
                song.album.lowercase().contains(query) ||
                song.genre.lowercase().contains(query)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp
        )
    ) {
        item {
            Text(
                text = if (query.isEmpty()) "All Tracks" else "${filtered.size} results",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
        }
        if (filtered.isEmpty()) {
            item {
                Spacer(Modifier.height(48.dp))
                Text(
                    text = "No matches for \"$query\"",
                    style = MaterialTheme.typography.bodyLarge,
                    color = LocalMeloGlass.current.subtleText,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        } else {
            items(filtered, key = { "search_${it.id}" }) { song ->
                SongRow(
                    song = song,
                    repository = viewModel.repository,
                    isCurrent = state.currentSong?.id == song.id,
                    isFavorite = song.id in state.favoriteIds,
                    onClick = {
                        viewModel.playSong(song, filtered)
                        viewModel.toggleSearch(false)
                    },
                    onFavorite = { viewModel.toggleFavorite(song.id) },
                    onPlayNext = { viewModel.playNextInQueue(song) },
                    onEditTags = { viewModel.openTagEditor(song) },
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }
}
