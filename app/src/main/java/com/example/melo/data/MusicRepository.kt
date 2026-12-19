package com.example.melo.data

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MusicRepository(private val context: Context) {

    private val artworkCache = object : LruCache<String, Bitmap>(24 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    suspend fun scanDeviceMusic(
        tagOverrides: Map<Long, TrackTagOverride> = emptyMap()
    ): List<Song> = withContext(Dispatchers.IO) {
        val songs = mutableListOf<Song>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.TRACK)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.GENRE)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 5000"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
        val albumArtBase = Uri.parse("content://media/external/audio/albumart")

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val albumId = cursor.getLong(albumIdCol)
                    val override = tagOverrides[id]

                    val rawTitle = cursor.getString(titleCol).orEmpty().ifBlank { "Untitled Track" }
                    val rawArtist = cursor.getString(artistCol).orEmpty()
                        .takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Unknown Artist"
                    val rawAlbum = cursor.getString(albumCol).orEmpty()
                        .takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Single"
                    val rawGenre = if (genreCol >= 0) {
                        cursor.getString(genreCol).orEmpty().ifBlank { "Music" }
                    } else "Music"

                    val contentUri = ContentUris.withAppendedId(collection, id)
                    val albumArtUri = ContentUris.withAppendedId(albumArtBase, albumId)

                    songs.add(
                        Song(
                            id = id,
                            title = override?.title ?: rawTitle,
                            artist = override?.artist ?: rawArtist,
                            album = override?.album ?: rawAlbum,
                            albumId = albumId,
                            genre = override?.genre ?: rawGenre,
                            durationMs = cursor.getLong(durationCol).coerceAtLeast(0L),
                            contentUri = contentUri,
                            albumArtUri = albumArtUri,
                            customCoverPath = override?.customCoverPath?.takeIf { File(it).exists() },
                            dateAddedSec = cursor.getLong(dateCol),
                            trackNumber = cursor.getInt(trackCol) % 1000
                        )
                    )
                }
            }
        }
        songs
    }

    fun applyOverrides(songs: List<Song>, overrides: Map<Long, TrackTagOverride>): List<Song> {
        if (overrides.isEmpty()) return songs
        return songs.map { song ->
            val ov = overrides[song.id] ?: return@map song
            song.copy(
                title = ov.title ?: song.title,
                artist = ov.artist ?: song.artist,
                album = ov.album ?: song.album,
                genre = ov.genre ?: song.genre,
                customCoverPath = ov.customCoverPath?.takeIf { File(it).exists() } ?: song.customCoverPath
            )
        }
    }

    fun groupAlbums(songs: List<Song>): List<Album> {
        return songs.groupBy { it.albumId to it.album }
            .map { (_, albumSongs) ->
                val sorted = albumSongs.sortedWith(compareBy({ it.trackNumber }, { it.title }))
                val first = sorted.first()
                Album(
                    id = first.albumId,
                    name = first.album,
                    artist = first.artist,
                    albumArtUri = first.albumArtUri,
                    customCoverPath = sorted.firstOrNull { it.customCoverPath != null }?.customCoverPath,
                    songs = sorted,
                    latestDateAddedSec = sorted.maxOf { it.dateAddedSec }
                )
            }
            .sortedByDescending { it.latestDateAddedSec }
    }

    fun groupArtists(songs: List<Song>): List<Artist> {
        return songs.groupBy { it.artist }
            .map { (artistName, artistSongs) ->
                val sorted = artistSongs.sortedBy { it.title }
                Artist(
                    name = artistName,
                    songs = sorted,
                    albumCount = sorted.map { it.album }.distinct().size,
                    sampleAlbumArtUri = sorted.firstOrNull()?.albumArtUri,
                    sampleCustomCoverPath = sorted.firstOrNull { it.customCoverPath != null }?.customCoverPath
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    suspend fun loadArtwork(
        albumArtUri: Uri?,
        songUri: Uri? = null,
        customCoverPath: String? = null,
        sizePx: Int = 512
    ): Bitmap? = withContext(Dispatchers.IO) {
        val cacheKey = "${customCoverPath ?: ""}|${albumArtUri ?: ""}|${songUri ?: ""}|$sizePx"
        artworkCache.get(cacheKey)?.let { return@withContext it }

        val bitmap: Bitmap? = runCatching {
            when {
                !customCoverPath.isNullOrBlank() && File(customCoverPath).exists() -> {
                    decodeSampledFile(customCoverPath, sizePx)
                }
                albumArtUri != null -> {
                    val thumb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        runCatching {
                            context.contentResolver.loadThumbnail(albumArtUri, Size(sizePx, sizePx), null)
                        }.getOrNull()
                    } else null
                    thumb ?: context.contentResolver.openInputStream(albumArtUri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }
                else -> null
            } ?: if (songUri != null) {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, songUri)
                    val bytes = retriever.embeddedPicture
                    if (bytes != null) BitmapFactory.decodeByteArray(bytes, 0, bytes.size) else null
                } finally {
                    runCatching { retriever.release() }
                }
            } else null
        }.getOrNull()

        if (bitmap != null) {
            artworkCache.put(cacheKey, bitmap)
        }
        bitmap
    }

    fun invalidateArtworkCache() {
        artworkCache.evictAll()
    }

    private fun decodeSampledFile(path: String, reqSize: Int): Bitmap? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, options)
        var inSampleSize = 1
        while ((options.outHeight / inSampleSize) > reqSize * 2 &&
            (options.outWidth / inSampleSize) > reqSize * 2
        ) {
            inSampleSize *= 2
        }
        val loadOpts = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
        return BitmapFactory.decodeFile(path, loadOpts)
    }
}
