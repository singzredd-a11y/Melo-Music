package com.example.melo.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.melo.R
import com.example.melo.data.Album
import com.example.melo.data.LibraryFilter
import com.example.melo.data.MusicRepository
import com.example.melo.data.Song
import com.example.melo.data.ThemeMode
import com.example.melo.ui.PlayerUiState
import com.example.melo.ui.components.AlbumGridCard
import com.example.melo.ui.components.ArtistRow
import com.example.melo.ui.components.ArtworkImage
import com.example.melo.ui.components.GlassSurface
import com.example.melo.ui.components.MixCard
import com.example.melo.ui.components.SongRow
import com.example.melo.ui.components.SquareArtworkCard
import com.example.melo.ui.theme.LocalMeloGlass

@Composable
fun HomeScreen(
    state: PlayerUiState,
    repository: MusicRepository,
    bottomPadding: PaddingValues,
    onPlaySong: (Song, List<Song>) -> Unit,
    onFavorite: (Long) -> Unit,
    onPlayNext: (Song) -> Unit,
    onEditTags: (Song) -> Unit,
    onShuffleAll: () -> Unit,
    onRescan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalMeloGlass.current

    if (state.songs.isEmpty()) {
        EmptyLibraryCard(
            isScanning = state.isScanning,
            onRescan = onRescan,
            bottomPadding = bottomPadding,
            modifier = modifier
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.home_greeting),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(
                            R.string.settings_tracks_count,
                            state.songs.size,
                            state.albums.size
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.subtleText
                    )
                }
                GlassSurface(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onShuffleAll)
                        .testTag("home_shuffle_button"),
                    shape = CircleShape,
                    elevation = 6.dp
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = stringResource(R.string.library_shuffle),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // Recently Added carousel
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.home_recently_added),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(state.recentlyAdded, key = { "recent_${it.id}" }) { song ->
                        SquareArtworkCard(
                            song = song,
                            repository = repository,
                            isFavorite = song.id in state.favoriteIds,
                            onClick = { onPlaySong(song, state.songs) },
                            onFavorite = { onFavorite(song.id) },
                            onPlayNext = { onPlayNext(song) },
                            onEditTags = { onEditTags(song) }
                        )
                    }
                }
            }
        }

        // Made for You mixes
        if (state.mixes.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.home_made_for_you),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(state.mixes, key = { it.id }) { mix ->
                            MixCard(
                                mix = mix,
                                repository = repository,
                                onClick = {
                                    mix.songs.firstOrNull()?.let { first ->
                                        onPlaySong(first, mix.songs)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Jump Back In
        if (state.jumpBackIn.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.home_jump_back_in),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
            items(state.jumpBackIn.take(8), key = { "jump_${it.id}" }) { song ->
                SongRow(
                    song = song,
                    repository = repository,
                    isCurrent = state.currentSong?.id == song.id,
                    isFavorite = song.id in state.favoriteIds,
                    onClick = { onPlaySong(song, state.songs) },
                    onFavorite = { onFavorite(song.id) },
                    onPlayNext = { onPlayNext(song) },
                    onEditTags = { onEditTags(song) },
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }
}

@Composable
fun LibraryScreen(
    state: PlayerUiState,
    repository: MusicRepository,
    bottomPadding: PaddingValues,
    onFilterSelected: (LibraryFilter) -> Unit,
    onOpenAlbum: (Album) -> Unit,
    onCloseAlbum: () -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onShuffleSongs: (List<Song>) -> Unit,
    onFavorite: (Long) -> Unit,
    onPlayNext: (Song) -> Unit,
    onEditTags: (Song) -> Unit,
    onRescan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedAlbum = state.selectedAlbum
    if (selectedAlbum != null) {
        BackHandler(onBack = onCloseAlbum)
        AlbumDetailView(
            album = selectedAlbum,
            currentSongId = state.currentSong?.id,
            favoriteIds = state.favoriteIds,
            repository = repository,
            bottomPadding = bottomPadding,
            onBack = onCloseAlbum,
            onPlaySong = { song -> onPlaySong(song, selectedAlbum.songs) },
            onShuffle = { onShuffleSongs(selectedAlbum.songs) },
            onFavorite = onFavorite,
            onPlayNext = onPlayNext,
            onEditTags = onEditTags,
            modifier = modifier
        )
        return
    }

    if (state.songs.isEmpty()) {
        EmptyLibraryCard(
            isScanning = state.isScanning,
            onRescan = onRescan,
            bottomPadding = bottomPadding,
            modifier = modifier
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.tab_library),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = onRescan,
                        modifier = Modifier.testTag("library_rescan_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.library_rescan),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LibraryFilter.entries.forEach { filter ->
                        val selected = state.libraryFilter == filter
                        val label = when (filter) {
                            LibraryFilter.SONGS -> R.string.library_songs
                            LibraryFilter.ALBUMS -> R.string.library_albums
                            LibraryFilter.ARTISTS -> R.string.library_artists
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { onFilterSelected(filter) },
                            label = {
                                Text(
                                    text = stringResource(label),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("library_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        when (state.libraryFilter) {
            LibraryFilter.SONGS -> {
                items(state.songs, key = { "lib_song_${it.id}" }) { song ->
                    SongRow(
                        song = song,
                        repository = repository,
                        isCurrent = state.currentSong?.id == song.id,
                        isFavorite = song.id in state.favoriteIds,
                        onClick = { onPlaySong(song, state.songs) },
                        onFavorite = { onFavorite(song.id) },
                        onPlayNext = { onPlayNext(song) },
                        onEditTags = { onEditTags(song) },
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
            LibraryFilter.ALBUMS -> {
                val rows = state.albums.chunked(2)
                items(rows.size, key = { "album_row_$it" }) { rowIndex ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        rows[rowIndex].forEach { album ->
                            AlbumGridCard(
                                album = album,
                                repository = repository,
                                onClick = { onOpenAlbum(album) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rows[rowIndex].size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            LibraryFilter.ARTISTS -> {
                items(state.artists, key = { "artist_${it.name}" }) { artist ->
                    ArtistRow(
                        artist = artist,
                        repository = repository,
                        onClick = {
                            artist.songs.firstOrNull()?.let { onPlaySong(it, artist.songs) }
                        },
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumDetailView(
    album: Album,
    currentSongId: Long?,
    favoriteIds: Set<Long>,
    repository: MusicRepository,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onShuffle: () -> Unit,
    onFavorite: (Long) -> Unit,
    onPlayNext: (Song) -> Unit,
    onEditTags: (Song) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 8.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp
        )
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("album_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ArtworkImage(
                    repository = repository,
                    albumArtUri = album.albumArtUri,
                    songUri = album.songs.firstOrNull()?.contentUri,
                    customCoverPath = album.customCoverPath,
                    contentDescription = album.name,
                    modifier = Modifier
                        .widthIn(max = 240.dp)
                        .fillMaxWidth(0.68f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(26.dp)),
                    sizePx = 640
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = album.name,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${album.artist} · ${album.songs.size} tracks",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalMeloGlass.current.subtleText
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { album.songs.firstOrNull()?.let(onPlaySong) },
                        shape = CircleShape,
                        modifier = Modifier.testTag("album_play_all_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.library_play_all))
                    }
                    OutlinedButton(
                        onClick = onShuffle,
                        shape = CircleShape,
                        modifier = Modifier.testTag("album_shuffle_button")
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.library_shuffle))
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }

        items(album.songs, key = { "alb_song_${it.id}" }) { song ->
            SongRow(
                song = song,
                repository = repository,
                isCurrent = currentSongId == song.id,
                isFavorite = song.id in favoriteIds,
                onClick = { onPlaySong(song) },
                onFavorite = { onFavorite(song.id) },
                onPlayNext = { onPlayNext(song) },
                onEditTags = { onEditTags(song) },
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}

@Composable
fun SettingsScreen(
    state: PlayerUiState,
    bottomPadding: PaddingValues,
    onThemeModeChanged: (ThemeMode) -> Unit,
    onDynamicColorChanged: (Boolean) -> Unit,
    onRescan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalMeloGlass.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        item {
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_appearance),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = state.themeMode == mode,
                                onClick = { onThemeModeChanged(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                                modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                            ) {
                                Text(mode.label)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.settings_dynamic_color),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.settings_dynamic_color_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.subtleText
                            )
                        }
                        Switch(
                            checked = state.dynamicArtworkColor,
                            onCheckedChange = onDynamicColorChanged,
                            modifier = Modifier.testTag("dynamic_color_switch")
                        )
                    }
                }
            }
        }

        item {
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onRescan)
                    .testTag("settings_rescan_card"),
                shape = RoundedCornerShape(24.dp),
                elevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.library_rescan),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.settings_rescan_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.subtleText
                        )
                    }
                }
            }
        }

        item {
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_about),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.settings_about_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.subtleText
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PermissionGateScreen(
    onGrantClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalMeloGlass.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.melo_default_cover_1797668480583),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(164.dp)
                .clip(RoundedCornerShape(36.dp))
        )
        Spacer(Modifier.height(28.dp))
        Text(
            text = stringResource(R.string.permission_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.permission_body),
            style = MaterialTheme.typography.bodyLarge,
            color = tokens.subtleText,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onGrantClick,
            shape = CircleShape,
            modifier = Modifier
                .height(54.dp)
                .padding(horizontal = 8.dp)
                .testTag("grant_permission_button")
        ) {
            Text(
                text = stringResource(R.string.permission_grant),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

@Composable
private fun EmptyLibraryCard(
    isScanning: Boolean,
    onRescan: () -> Unit,
    bottomPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val tokens = LocalMeloGlass.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp)
            .padding(bottom = bottomPadding.calculateBottomPadding()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        GlassSurface(
            modifier = Modifier.size(92.dp),
            shape = RoundedCornerShape(28.dp),
            elevation = 10.dp
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.LibraryMusic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(42.dp)
                )
            }
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = if (isScanning) "Scanning device music…" else stringResource(R.string.empty_library_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.empty_library_body),
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.subtleText,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onRescan,
            enabled = !isScanning,
            shape = CircleShape,
            modifier = Modifier.testTag("empty_rescan_button")
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.library_rescan))
        }
    }
}
