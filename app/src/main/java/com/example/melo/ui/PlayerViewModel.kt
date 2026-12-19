package com.example.melo.ui

import android.app.Application
import android.content.ComponentName
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.melo.data.Album
import com.example.melo.data.AppTab
import com.example.melo.data.Artist
import com.example.melo.data.BuiltInEqPresets
import com.example.melo.data.EqPreset
import com.example.melo.data.EqState
import com.example.melo.data.LibraryFilter
import com.example.melo.data.MeloPreferencesStore
import com.example.melo.data.MixPlaylist
import com.example.melo.data.MusicRepository
import com.example.melo.data.RepeatMode
import com.example.melo.data.Song
import com.example.melo.data.ThemeMode
import com.example.melo.data.TrackTagOverride
import com.example.melo.playback.AudioFx
import com.example.melo.playback.PlaybackService
import com.example.melo.playback.PlaybackSessionBridge
import com.example.melo.ui.theme.ExtractedPalette
import com.example.melo.ui.theme.PaletteEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PlayerUiState(
    val songs: List<Song> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val recentlyAdded: List<Song> = emptyList(),
    val jumpBackIn: List<Song> = emptyList(),
    val mixes: List<MixPlaylist> = emptyList(),
    val favoriteIds: Set<Long> = emptySet(),
    val queue: List<Song> = emptyList(),
    val currentSong: Song? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val isScanning: Boolean = false,
    val hasPermission: Boolean = false,
    val activeTab: AppTab = AppTab.HOME,
    val libraryFilter: LibraryFilter = LibraryFilter.SONGS,
    val selectedAlbum: Album? = null,
    val searchExpanded: Boolean = false,
    val searchQuery: String = "",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicArtworkColor: Boolean = true,
    val eqState: EqState = EqState(),
    val extractedPalette: ExtractedPalette = PaletteEngine.fallbackPalette(),
    val tagOverrides: Map<Long, TrackTagOverride> = emptyMap(),
    val editingSong: Song? = null,
    val isNowPlayingOpen: Boolean = false
)

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    val repository = MusicRepository(application)
    private val prefs = MeloPreferencesStore(application)
    private val audioFx = AudioFx()

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private var rawSongs: List<Song> = emptyList()
    private var mediaController: MediaController? = null
    private var positionJob: Job? = null
    private var paletteJob: Job? = null

    init {
        observePreferences()
        observeAudioSession()
        connectController()
    }

    private fun observePreferences() {
        viewModelScope.launch {
            combine(
                prefs.themeMode,
                prefs.dynamicArtworkColor,
                prefs.favoriteIds,
                prefs.recentSongIds,
                prefs.tagOverrides
            ) { themeMode, dynamicColor, favorites, recents, overrides ->
                PrefsSnapshot(themeMode, dynamicColor, favorites, recents, overrides)
            }.collect { snap ->
                val updatedSongs = repository.applyOverrides(rawSongs, snap.overrides)
                val currentUpdated = _uiState.value.currentSong?.let { cur ->
                    updatedSongs.firstOrNull { it.id == cur.id } ?: cur
                }
                _uiState.update { state ->
                    state.copy(
                        themeMode = snap.themeMode,
                        dynamicArtworkColor = snap.dynamicColor,
                        favoriteIds = snap.favorites,
                        tagOverrides = snap.overrides,
                        songs = updatedSongs,
                        albums = repository.groupAlbums(updatedSongs),
                        artists = repository.groupArtists(updatedSongs),
                        recentlyAdded = updatedSongs.take(12),
                        jumpBackIn = buildJumpBackIn(updatedSongs, snap.recents),
                        mixes = buildMixes(updatedSongs, snap.favorites),
                        currentSong = currentUpdated,
                        selectedAlbum = state.selectedAlbum?.let { sel ->
                            repository.groupAlbums(updatedSongs).firstOrNull { it.id == sel.id && it.name == sel.name }
                        },
                        extractedPalette = if (snap.dynamicColor) state.extractedPalette else PaletteEngine.fallbackPalette()
                    )
                }
                if (snap.dynamicColor && currentUpdated != null) {
                    updateSeedForSong(currentUpdated)
                }
            }
        }

        viewModelScope.launch {
            prefs.eqState.collect { persistedEq ->
                val merged = persistedEq.copy(
                    hardwareAttached = audioFx.isAttached,
                    deviceBands = audioFx.getDeviceBands()
                )
                audioFx.apply(merged)
                _uiState.update { it.copy(eqState = merged) }
            }
        }
    }

    private fun observeAudioSession() {
        viewModelScope.launch {
            PlaybackSessionBridge.audioSessionId.collect { sessionId ->
                if (sessionId > 0) {
                    val bands = audioFx.attach(sessionId, _uiState.value.eqState)
                    _uiState.update { state ->
                        state.copy(
                            eqState = state.eqState.copy(
                                hardwareAttached = audioFx.isAttached,
                                deviceBands = bands
                            )
                        )
                    }
                }
            }
        }
    }

    private fun connectController() {
        viewModelScope.launch {
            runCatching {
                val token = SessionToken(
                    getApplication(),
                    ComponentName(getApplication(), PlaybackService::class.java)
                )
                val controller = MediaController.Builder(getApplication(), token).buildAsync().await()
                mediaController = controller
                controller.addListener(playerListener)
                syncFromController(controller)
            }
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startPositionPolling() else stopPositionPolling()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val id = mediaItem?.mediaId?.toLongOrNull() ?: return
            val song = _uiState.value.songs.firstOrNull { it.id == id } ?: return
            _uiState.update {
                it.copy(
                    currentSong = song,
                    durationMs = song.durationMs,
                    positionMs = mediaController?.currentPosition?.coerceAtLeast(0L) ?: 0L
                )
            }
            viewModelScope.launch { prefs.recordRecentPlay(song.id) }
            updateSeedForSong(song)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val controller = mediaController ?: return
            val dur = controller.duration.takeIf { it > 0 } ?: _uiState.value.currentSong?.durationMs ?: 0L
            _uiState.update { it.copy(durationMs = dur) }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _uiState.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            val mapped = when (repeatMode) {
                Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                else -> RepeatMode.OFF
            }
            _uiState.update { it.copy(repeatMode = mapped) }
        }
    }

    private fun syncFromController(controller: MediaController) {
        val currentId = controller.currentMediaItem?.mediaId?.toLongOrNull()
        val song = _uiState.value.songs.firstOrNull { it.id == currentId }
        _uiState.update {
            it.copy(
                currentSong = song ?: it.currentSong,
                isPlaying = controller.isPlaying,
                positionMs = controller.currentPosition.coerceAtLeast(0L),
                durationMs = controller.duration.takeIf { d -> d > 0 } ?: song?.durationMs ?: 0L,
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = when (controller.repeatMode) {
                    Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                    Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                    else -> RepeatMode.OFF
                }
            )
        }
        if (controller.isPlaying) startPositionPolling()
    }

    private fun startPositionPolling() {
        positionJob?.cancel()
        positionJob = viewModelScope.launch {
            while (true) {
                val ctrl = mediaController
                if (ctrl != null) {
                    val pos = ctrl.currentPosition.coerceAtLeast(0L)
                    val dur = ctrl.duration.takeIf { it > 0 } ?: _uiState.value.currentSong?.durationMs ?: 0L
                    _uiState.update { it.copy(positionMs = pos, durationMs = dur) }
                }
                delay(250L)
            }
        }
    }

    private fun stopPositionPolling() {
        positionJob?.cancel()
        positionJob = null
    }

    fun onPermissionUpdated(granted: Boolean) {
        _uiState.update { it.copy(hasPermission = granted) }
        if (granted) {
            scanLibrary()
        }
    }

    fun scanLibrary() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true) }
            val overrides = _uiState.value.tagOverrides
            rawSongs = repository.scanDeviceMusic(overrides)
            val songs = repository.applyOverrides(rawSongs, overrides)
            val albums = repository.groupAlbums(songs)
            val artists = repository.groupArtists(songs)
            val favs = _uiState.value.favoriteIds
            val currentId = mediaController?.currentMediaItem?.mediaId?.toLongOrNull()
            val activeSong = songs.firstOrNull { it.id == currentId } ?: _uiState.value.currentSong
            _uiState.update {
                it.copy(
                    songs = songs,
                    albums = albums,
                    artists = artists,
                    recentlyAdded = songs.take(12),
                    jumpBackIn = buildJumpBackIn(songs, emptyList()),
                    mixes = buildMixes(songs, favs),
                    isScanning = false,
                    currentSong = activeSong
                )
            }
            if (activeSong != null) updateSeedForSong(activeSong)
        }
    }

    fun playSong(song: Song, queue: List<Song> = _uiState.value.songs) {
        val safeQueue = if (queue.any { it.id == song.id }) queue else listOf(song) + queue
        val startIndex = safeQueue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        _uiState.update {
            it.copy(
                currentSong = song,
                queue = safeQueue,
                durationMs = song.durationMs,
                positionMs = 0L
            )
        }
        viewModelScope.launch { prefs.recordRecentPlay(song.id) }
        updateSeedForSong(song)

        val ctrl = mediaController ?: return
        val items = safeQueue.map { it.toMediaItem() }
        ctrl.setMediaItems(items, startIndex, 0L)
        ctrl.prepare()
        ctrl.play()
    }

    fun playNextInQueue(song: Song) {
        val ctrl = mediaController
        val currentQueue = _uiState.value.queue.toMutableList()
        if (ctrl == null || currentQueue.isEmpty()) {
            playSong(song)
            return
        }
        val insertIndex = (ctrl.currentMediaItemIndex + 1).coerceIn(0, ctrl.mediaItemCount)
        ctrl.addMediaItem(insertIndex, song.toMediaItem())
        currentQueue.add(insertIndex.coerceIn(0, currentQueue.size), song)
        _uiState.update { it.copy(queue = currentQueue) }
    }

    fun shuffleAndPlay(songs: List<Song>) {
        if (songs.isEmpty()) return
        val shuffled = songs.shuffled()
        _uiState.update { it.copy(shuffleEnabled = true) }
        mediaController?.shuffleModeEnabled = true
        playSong(shuffled.first(), shuffled)
    }

    fun togglePlayPause() {
        val ctrl = mediaController ?: return
        if (ctrl.isPlaying) {
            ctrl.pause()
        } else {
            if (ctrl.mediaItemCount == 0 && _uiState.value.songs.isNotEmpty()) {
                playSong(_uiState.value.songs.first(), _uiState.value.songs)
            } else {
                ctrl.play()
            }
        }
    }

    fun skipNext() {
        mediaController?.let {
            if (it.hasNextMediaItem()) it.seekToNextMediaItem()
            else if (it.mediaItemCount > 0) it.seekTo(0, 0L)
        }
    }

    fun skipPrevious() {
        mediaController?.let {
            if (it.currentPosition > 3000L) {
                it.seekTo(0L)
            } else if (it.hasPreviousMediaItem()) {
                it.seekToPreviousMediaItem()
            } else if (it.mediaItemCount > 0) {
                it.seekTo(0L)
            }
        }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, _uiState.value.durationMs.coerceAtLeast(1L))
        _uiState.update { it.copy(positionMs = clamped) }
        mediaController?.seekTo(clamped)
    }

    fun toggleShuffle() {
        val next = !_uiState.value.shuffleEnabled
        _uiState.update { it.copy(shuffleEnabled = next) }
        mediaController?.shuffleModeEnabled = next
    }

    fun cycleRepeatMode() {
        val next = when (_uiState.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _uiState.update { it.copy(repeatMode = next) }
        mediaController?.repeatMode = when (next) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
    }

    fun toggleFavorite(songId: Long) {
        viewModelScope.launch { prefs.toggleFavorite(songId) }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update {
            it.copy(
                activeTab = tab,
                selectedAlbum = if (tab != AppTab.LIBRARY) null else it.selectedAlbum,
                searchExpanded = false
            )
        }
    }

    fun selectLibraryFilter(filter: LibraryFilter) {
        _uiState.update { it.copy(libraryFilter = filter, selectedAlbum = null) }
    }

    fun openAlbum(album: Album) {
        _uiState.update { it.copy(activeTab = AppTab.LIBRARY, selectedAlbum = album) }
    }

    fun closeAlbum() {
        _uiState.update { it.copy(selectedAlbum = null) }
    }

    fun toggleSearch(expanded: Boolean) {
        _uiState.update {
            it.copy(
                searchExpanded = expanded,
                searchQuery = if (!expanded) "" else it.searchQuery
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setNowPlayingOpen(open: Boolean) {
        _uiState.update { it.copy(isNowPlayingOpen = open) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun setDynamicArtworkColor(enabled: Boolean) {
        viewModelScope.launch { prefs.setDynamicArtworkColor(enabled) }
        if (!enabled) {
            _uiState.update { it.copy(extractedPalette = PaletteEngine.fallbackPalette()) }
        } else {
            _uiState.value.currentSong?.let { updateSeedForSong(it) }
        }
    }

    fun openTagEditor(song: Song) {
        _uiState.update { it.copy(editingSong = song) }
    }

    fun dismissTagEditor() {
        _uiState.update { it.copy(editingSong = null) }
    }

    fun saveTagEdit(
        songId: Long,
        title: String,
        artist: String,
        album: String,
        genre: String,
        pickedCoverUri: Uri?,
        removeCustomCover: Boolean
    ) {
        viewModelScope.launch {
            val existing = _uiState.value.tagOverrides[songId]
            val coverPath = when {
                pickedCoverUri != null -> prefs.copyCoverToInternalStorage(songId, pickedCoverUri)
                removeCustomCover -> null
                else -> existing?.customCoverPath
            }
            val override = TrackTagOverride(
                title = title.trim().ifBlank { null },
                artist = artist.trim().ifBlank { null },
                album = album.trim().ifBlank { null },
                genre = genre.trim().ifBlank { null },
                customCoverPath = coverPath
            )
            prefs.saveTagOverride(songId, override)
            repository.invalidateArtworkCache()
            _uiState.update { it.copy(editingSong = null) }
            if (_uiState.value.currentSong?.id == songId) {
                delay(120)
                _uiState.value.currentSong?.let { updateSeedForSong(it) }
            }
        }
    }

    fun setEqEnabled(enabled: Boolean) {
        val updated = _uiState.value.eqState.copy(enabled = enabled)
        audioFx.apply(updated)
        _uiState.update { it.copy(eqState = updated) }
        viewModelScope.launch { prefs.saveEqState(updated) }
    }

    fun applyEqPreset(preset: EqPreset) {
        val updated = _uiState.value.eqState.copy(
            enabled = true,
            activePreset = preset.name,
            tenBandDb = preset.tenBandDb
        )
        audioFx.apply(updated)
        _uiState.update { it.copy(eqState = updated) }
        viewModelScope.launch { prefs.saveEqState(updated) }
    }

    fun updateEqBand(index: Int, db: Float) {
        val bands = _uiState.value.eqState.tenBandDb.toMutableList()
        if (index !in bands.indices) return
        bands[index] = db.coerceIn(-12f, 12f)
        val updated = _uiState.value.eqState.copy(
            enabled = true,
            activePreset = "Custom",
            tenBandDb = bands
        )
        audioFx.apply(updated)
        _uiState.update { it.copy(eqState = updated) }
        viewModelScope.launch { prefs.saveEqState(updated) }
    }

    fun updateBassBoost(strength: Int) {
        val updated = _uiState.value.eqState.copy(
            enabled = true,
            bassBoostStrength = strength.coerceIn(0, 1000)
        )
        audioFx.apply(updated)
        _uiState.update { it.copy(eqState = updated) }
        viewModelScope.launch { prefs.saveEqState(updated) }
    }

    fun updateLoudness(gainMb: Int) {
        val updated = _uiState.value.eqState.copy(
            enabled = true,
            loudnessGainMb = gainMb.coerceIn(0, 1500)
        )
        audioFx.apply(updated)
        _uiState.update { it.copy(eqState = updated) }
        viewModelScope.launch { prefs.saveEqState(updated) }
    }

    fun resetEq() {
        applyEqPreset(BuiltInEqPresets.first())
        updateBassBoost(0)
        updateLoudness(0)
    }

    fun updateSeedForSong(song: Song) {
        if (!_uiState.value.dynamicArtworkColor) return
        paletteJob?.cancel()
        paletteJob = viewModelScope.launch {
            val bitmap: Bitmap? = repository.loadArtwork(
                albumArtUri = song.albumArtUri,
                songUri = song.contentUri,
                customCoverPath = song.customCoverPath,
                sizePx = 128
            )
            val palette = withContext(Dispatchers.Default) {
                val seed = PaletteEngine.extractSeedFromBitmap(bitmap)
                PaletteEngine.buildPalette(seed)
            }
            _uiState.update { it.copy(extractedPalette = palette) }
        }
    }

    private fun buildJumpBackIn(songs: List<Song>, recents: List<Long>): List<Song> {
        if (songs.isEmpty()) return emptyList()
        val byId = songs.associateBy { it.id }
        val orderedRecents = recents.mapNotNull { byId[it] }
        return if (orderedRecents.isNotEmpty()) {
            orderedRecents.take(10)
        } else {
            songs.drop(3).take(10).ifEmpty { songs.take(10) }
        }
    }

    private fun buildMixes(songs: List<Song>, favorites: Set<Long>): List<MixPlaylist> {
        if (songs.isEmpty()) return emptyList()
        val mixes = mutableListOf<MixPlaylist>()
        val favSongs = songs.filter { it.id in favorites }
        if (favSongs.isNotEmpty()) {
            mixes.add(
                MixPlaylist(
                    id = "favorites",
                    title = "Favorites Mix",
                    subtitle = "${favSongs.size} loved tracks",
                    songs = favSongs,
                    accentHex = 0xFFFF5E7E
                )
            )
        }
        mixes.add(
            MixPlaylist(
                id = "heavy_rotation",
                title = "Heavy Rotation",
                subtitle = "Freshly queued picks",
                songs = songs.take(15),
                accentHex = 0xFF7B61FF
            )
        )
        val byGenre = songs.groupBy { it.genre }.entries.maxByOrNull { it.value.size }
        if (byGenre != null && byGenre.key != "Music" && byGenre.value.size >= 2) {
            mixes.add(
                MixPlaylist(
                    id = "genre_${byGenre.key}",
                    title = "${byGenre.key} Focus",
                    subtitle = "${byGenre.value.size} tracks in your library",
                    songs = byGenre.value,
                    accentHex = 0xFF28B8A6
                )
            )
        }
        mixes.add(
            MixPlaylist(
                id = "late_night",
                title = "Late Night Drift",
                subtitle = "Long-form listening",
                songs = songs.sortedByDescending { it.durationMs }.take(12),
                accentHex = 0xFF4F8CFF
            )
        )
        return mixes
    }

    private fun Song.toMediaItem(): MediaItem {
        val artworkUri = customCoverPath?.let { Uri.parse("file://$it") } ?: albumArtUri
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setGenre(genre)
            .setArtworkUri(artworkUri)
            .build()
        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(contentUri)
            .setMediaMetadata(metadata)
            .build()
    }

    override fun onCleared() {
        stopPositionPolling()
        audioFx.release()
        mediaController?.release()
        super.onCleared()
    }

    private data class PrefsSnapshot(
        val themeMode: ThemeMode,
        val dynamicColor: Boolean,
        val favorites: Set<Long>,
        val recents: List<Long>,
        val overrides: Map<Long, TrackTagOverride>
    )
}
