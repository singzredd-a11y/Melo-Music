package com.example.melo.data

import android.net.Uri
import androidx.compose.runtime.Immutable

@Immutable
data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val genre: String,
    val durationMs: Long,
    val contentUri: Uri,
    val albumArtUri: Uri,
    val customCoverPath: String? = null,
    val dateAddedSec: Long = 0L,
    val trackNumber: Int = 0
)

@Immutable
data class Album(
    val id: Long,
    val name: String,
    val artist: String,
    val albumArtUri: Uri,
    val customCoverPath: String? = null,
    val songs: List<Song>,
    val latestDateAddedSec: Long = 0L
)

@Immutable
data class Artist(
    val name: String,
    val songs: List<Song>,
    val albumCount: Int,
    val sampleAlbumArtUri: Uri?,
    val sampleCustomCoverPath: String?
)

@Immutable
data class MixPlaylist(
    val id: String,
    val title: String,
    val subtitle: String,
    val songs: List<Song>,
    val accentHex: Long
)

@Immutable
data class TrackTagOverride(
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val genre: String? = null,
    val customCoverPath: String? = null
)

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

enum class AppTab {
    HOME,
    LIBRARY,
    EQ,
    SETTINGS
}

enum class LibraryFilter {
    SONGS,
    ALBUMS,
    ARTISTS
}

@Immutable
data class EqPreset(
    val name: String,
    val tenBandDb: List<Float> // 31, 62, 125, 250, 500, 1k, 2k, 4k, 8k, 16k Hz
)

val BuiltInEqPresets: List<EqPreset> = listOf(
    EqPreset("Flat", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
    EqPreset("Studio", listOf(1.5f, 1f, 0f, -0.5f, 0f, 0.5f, 1.5f, 2f, 2f, 1.5f)),
    EqPreset("Bass Boost", listOf(6f, 5.5f, 4f, 2f, 0.5f, 0f, 0f, 0.5f, 1f, 1f)),
    EqPreset("Acoustic", listOf(3f, 2.5f, 1.5f, 1f, 2f, 1.5f, 2.5f, 3f, 2.5f, 1.5f)),
    EqPreset("Electronic", listOf(5f, 4f, 1.5f, 0f, -1.5f, 0.5f, 2f, 3.5f, 4.5f, 4f)),
    EqPreset("Vocal", listOf(-2f, -1.5f, -0.5f, 1.5f, 4f, 4.5f, 3.5f, 1.5f, 0f, -1f)),
    EqPreset("Rock", listOf(4f, 3f, 1f, -1f, -1.5f, 0.5f, 2.5f, 3.5f, 4f, 3.5f)),
    EqPreset("Late Night", listOf(3.5f, 2.5f, 1f, 0f, 1f, 1.5f, 0f, -1f, -2f, -2.5f)),
    EqPreset("Classical", listOf(3.5f, 3f, 2f, 1.5f, -1f, -1f, 0f, 2f, 3f, 3.5f)),
    EqPreset("Pop", listOf(-1f, 1.5f, 3.5f, 4f, 2.5f, 0f, -1f, -1f, 1.5f, 2.5f))
)

@Immutable
data class EqBandInfo(
    val index: Int,
    val centerFreqHz: Int,
    val label: String
)

@Immutable
data class EqState(
    val enabled: Boolean = false,
    val activePreset: String = "Flat",
    val tenBandDb: List<Float> = List(10) { 0f },
    val bassBoostStrength: Int = 0, // 0..1000
    val loudnessGainMb: Int = 0,    // 0..1500
    val hardwareAttached: Boolean = false,
    val deviceBands: List<EqBandInfo> = emptyList()
)
