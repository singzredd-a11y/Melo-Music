package com.example.melo.data

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private val Context.meloDataStore by preferencesDataStore(name = "melo_prefs")

class MeloPreferencesStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val FAVORITES = stringSetPreferencesKey("favorites")
        val RECENTS = stringPreferencesKey("recent_song_ids")
        val TAG_OVERRIDES = stringPreferencesKey("tag_overrides_json")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_TEN_BANDS = stringPreferencesKey("eq_ten_bands")
        val EQ_BASS_BOOST = intPreferencesKey("eq_bass_boost")
        val EQ_LOUDNESS = intPreferencesKey("eq_loudness")
    }

    val themeMode: Flow<ThemeMode> = context.meloDataStore.data.map { prefs ->
        when (prefs[Keys.THEME_MODE]) {
            ThemeMode.LIGHT.name -> ThemeMode.LIGHT
            ThemeMode.DARK.name -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
    }

    val dynamicArtworkColor: Flow<Boolean> = context.meloDataStore.data.map { prefs ->
        prefs[Keys.DYNAMIC_COLOR] ?: true
    }

    val favoriteIds: Flow<Set<Long>> = context.meloDataStore.data.map { prefs ->
        prefs[Keys.FAVORITES].orEmpty().mapNotNull { it.toLongOrNull() }.toSet()
    }

    val recentSongIds: Flow<List<Long>> = context.meloDataStore.data.map { prefs ->
        val raw = prefs[Keys.RECENTS].orEmpty()
        if (raw.isBlank()) emptyList()
        else raw.split(",").mapNotNull { it.toLongOrNull() }
    }

    val tagOverrides: Flow<Map<Long, TrackTagOverride>> = context.meloDataStore.data.map { prefs ->
        parseTagOverrides(prefs[Keys.TAG_OVERRIDES].orEmpty())
    }

    val eqState: Flow<EqState> = context.meloDataStore.data.map { prefs ->
        val tenBandsRaw = prefs[Keys.EQ_TEN_BANDS].orEmpty()
        val parsedBands = if (tenBandsRaw.isBlank()) {
            List(10) { 0f }
        } else {
            val values = tenBandsRaw.split(",").mapNotNull { it.toFloatOrNull() }
            if (values.size == 10) values else List(10) { 0f }
        }
        EqState(
            enabled = prefs[Keys.EQ_ENABLED] ?: false,
            activePreset = prefs[Keys.EQ_PRESET] ?: "Flat",
            tenBandDb = parsedBands,
            bassBoostStrength = prefs[Keys.EQ_BASS_BOOST] ?: 0,
            loudnessGainMb = prefs[Keys.EQ_LOUDNESS] ?: 0
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.meloDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicArtworkColor(enabled: Boolean) {
        context.meloDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun toggleFavorite(songId: Long) {
        context.meloDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITES].orEmpty().toMutableSet()
            val key = songId.toString()
            if (!current.add(key)) current.remove(key)
            prefs[Keys.FAVORITES] = current
        }
    }

    suspend fun recordRecentPlay(songId: Long) {
        context.meloDataStore.edit { prefs ->
            val current = prefs[Keys.RECENTS].orEmpty()
                .split(",")
                .mapNotNull { it.toLongOrNull() }
                .toMutableList()
            current.remove(songId)
            current.add(0, songId)
            prefs[Keys.RECENTS] = current.take(40).joinToString(",")
        }
    }

    suspend fun saveTagOverride(songId: Long, override: TrackTagOverride) {
        context.meloDataStore.edit { prefs ->
            val map = parseTagOverrides(prefs[Keys.TAG_OVERRIDES].orEmpty()).toMutableMap()
            val hasValues = !override.title.isNullOrBlank() ||
                !override.artist.isNullOrBlank() ||
                !override.album.isNullOrBlank() ||
                !override.genre.isNullOrBlank() ||
                !override.customCoverPath.isNullOrBlank()
            if (hasValues) {
                map[songId] = override
            } else {
                map.remove(songId)
            }
            prefs[Keys.TAG_OVERRIDES] = serializeTagOverrides(map)
        }
    }

    suspend fun copyCoverToInternalStorage(songId: Long, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val coversDir = File(context.filesDir, "covers").apply { mkdirs() }
                val target = File(coversDir, "cover_${songId}_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    target.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@runCatching null
                // Clean up older cover files for this song
                coversDir.listFiles()?.forEach { file ->
                    if (file.name.startsWith("cover_${songId}_") && file != target) {
                        file.delete()
                    }
                }
                target.absolutePath
            }.getOrNull()
        }

    suspend fun saveEqState(state: EqState) {
        context.meloDataStore.edit { prefs ->
            prefs[Keys.EQ_ENABLED] = state.enabled
            prefs[Keys.EQ_PRESET] = state.activePreset
            prefs[Keys.EQ_TEN_BANDS] = state.tenBandDb.joinToString(",") { "%.1f".format(it) }
            prefs[Keys.EQ_BASS_BOOST] = state.bassBoostStrength.coerceIn(0, 1000)
            prefs[Keys.EQ_LOUDNESS] = state.loudnessGainMb.coerceIn(0, 1500)
        }
    }

    private fun parseTagOverrides(json: String): Map<Long, TrackTagOverride> {
        if (json.isBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(json)
            val result = mutableMapOf<Long, TrackTagOverride>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val id = k.toLongOrNull() ?: continue
                val obj = root.getJSONObject(k)
                result[id] = TrackTagOverride(
                    title = obj.optString("title").takeIf { it.isNotBlank() },
                    artist = obj.optString("artist").takeIf { it.isNotBlank() },
                    album = obj.optString("album").takeIf { it.isNotBlank() },
                    genre = obj.optString("genre").takeIf { it.isNotBlank() },
                    customCoverPath = obj.optString("cover").takeIf { it.isNotBlank() }
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun serializeTagOverrides(map: Map<Long, TrackTagOverride>): String {
        val root = JSONObject()
        map.forEach { (id, override) ->
            val obj = JSONObject()
            override.title?.let { obj.put("title", it) }
            override.artist?.let { obj.put("artist", it) }
            override.album?.let { obj.put("album", it) }
            override.genre?.let { obj.put("genre", it) }
            override.customCoverPath?.let { obj.put("cover", it) }
            root.put(id.toString(), obj)
        }
        return root.toString()
    }
}
