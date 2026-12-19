package com.example.melo.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.melo.R
import com.example.melo.data.Album
import com.example.melo.data.Artist
import com.example.melo.data.MixPlaylist
import com.example.melo.data.MusicRepository
import com.example.melo.data.Song
import com.example.melo.ui.theme.LocalMeloGlass

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SquareArtworkCard(
    song: Song,
    repository: MusicRepository,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onFavorite: () -> Unit,
    onPlayNext: () -> Unit,
    onEditTags: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var showMenu by remember { mutableStateOf(false) }

    Box(modifier = modifier.width(156.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showMenu = true
                    }
                )
                .padding(bottom = 4.dp)
                .testTag("artwork_card_${song.id}")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                ArtworkImage(
                    repository = repository,
                    albumArtUri = song.albumArtUri,
                    songUri = song.contentUri,
                    customCoverPath = song.customCoverPath,
                    contentDescription = song.title,
                    modifier = Modifier.fillMaxSize(),
                    sizePx = 420
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.48f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodySmall,
                color = LocalMeloGlass.current.subtleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }

        SpringMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            items = listOf(
                SpringMenuItem(
                    label = stringResource(R.string.action_add_to_queue),
                    icon = Icons.Rounded.PlaylistPlay,
                    onClick = onPlayNext
                ),
                SpringMenuItem(
                    label = if (isFavorite) "Remove favorite" else stringResource(R.string.action_favorite),
                    icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else null,
                    onClick = onFavorite
                ),
                SpringMenuItem(
                    label = stringResource(R.string.action_edit_tags),
                    icon = Icons.Rounded.Edit,
                    onClick = onEditTags
                )
            )
        )
    }
}

@Composable
fun MixCard(
    mix: MixPlaylist,
    repository: MusicRepository,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(mix.accentHex)
    val coverSong = mix.songs.firstOrNull()

    Box(
        modifier = modifier
            .width(248.dp)
            .height(148.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.92f),
                        accent.copy(alpha = 0.50f)
                    )
                )
            )
            .clickable(onClick = onClick)
            .testTag("mix_card_${mix.id}")
    ) {
        if (coverSong != null) {
            ArtworkImage(
                repository = repository,
                albumArtUri = coverSong.albumArtUri,
                songUri = coverSong.contentUri,
                customCoverPath = coverSong.customCoverPath,
                contentDescription = mix.title,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(14.dp)
                    .size(92.dp)
                    .clip(RoundedCornerShape(18.dp)),
                sizePx = 300
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to accent.copy(alpha = 0.92f),
                        0.62f to accent.copy(alpha = 0.45f),
                        1f to Color.Transparent
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
                .width(136.dp)
        ) {
            Text(
                text = "MADE FOR YOU",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White.copy(alpha = 0.8f)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = mix.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = mix.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.84f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongRow(
    song: Song,
    repository: MusicRepository,
    isCurrent: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onFavorite: () -> Unit,
    onPlayNext: () -> Unit,
    onEditTags: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var showMenu by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    else Color.Transparent
                )
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showMenu = true
                    }
                )
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("song_row_${song.id}"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArtworkImage(
                repository = repository,
                albumArtUri = song.albumArtUri,
                songUri = song.contentUri,
                customCoverPath = song.customCoverPath,
                contentDescription = song.title,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(13.dp)),
                sizePx = 180
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = if (isCurrent) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${song.artist} · ${formatDuration(song.durationMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalMeloGlass.current.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isFavorite) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = stringResource(R.string.action_favorite),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(end = 2.dp)
                        .size(18.dp)
                )
            }
            IconButton(
                onClick = { showMenu = true },
                modifier = Modifier.testTag("song_more_${song.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.action_more),
                    tint = LocalMeloGlass.current.subtleText
                )
            }
        }

        SpringMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            items = listOf(
                SpringMenuItem(
                    label = stringResource(R.string.action_add_to_queue),
                    icon = Icons.Rounded.PlaylistPlay,
                    onClick = onPlayNext
                ),
                SpringMenuItem(
                    label = if (isFavorite) "Remove favorite" else stringResource(R.string.action_favorite),
                    icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else null,
                    onClick = onFavorite
                ),
                SpringMenuItem(
                    label = stringResource(R.string.action_edit_tags),
                    icon = Icons.Rounded.Edit,
                    onClick = onEditTags
                )
            )
        )
    }
}

@Composable
fun AlbumGridCard(
    album: Album,
    repository: MusicRepository,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val firstSong = album.songs.firstOrNull()
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
            .testTag("album_card_${album.id}")
    ) {
        ArtworkImage(
            repository = repository,
            albumArtUri = album.albumArtUri,
            songUri = firstSong?.contentUri,
            customCoverPath = album.customCoverPath,
            contentDescription = album.name,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(20.dp)),
            sizePx = 420
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = album.name,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${album.artist} · ${album.songs.size} tracks",
            style = MaterialTheme.typography.bodySmall,
            color = LocalMeloGlass.current.subtleText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ArtistRow(
    artist: Artist,
    repository: MusicRepository,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("artist_row_${artist.name}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtworkImage(
            repository = repository,
            albumArtUri = artist.sampleAlbumArtUri,
            songUri = artist.songs.firstOrNull()?.contentUri,
            customCoverPath = artist.sampleCustomCoverPath,
            contentDescription = artist.name,
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape),
            sizePx = 180
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = artist.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${artist.albumCount} albums · ${artist.songs.size} tracks",
                style = MaterialTheme.typography.bodySmall,
                color = LocalMeloGlass.current.subtleText,
                maxLines = 1
            )
        }
    }
}
