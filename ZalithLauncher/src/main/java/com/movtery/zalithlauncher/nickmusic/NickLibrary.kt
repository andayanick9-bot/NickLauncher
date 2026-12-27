package com.movtery.zalithlauncher.nickmusic

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import org.json.JSONArray
import org.json.JSONObject

data class NickTrack(
    val uri: String,
    val title: String,
    val artist: String = "",
    val favorite: Boolean = false,
    val radio: Boolean = false,
    /** Web address of the cover picture, empty for files */
    val art: String = ""
)

/** The user's songs, saved stations and playlists. Stored as JSON in the app's preferences. */
object NickLibrary {
    private const val PREFS = "nick_music"
    private const val KEY = "library"

    val tracks = mutableStateListOf<NickTrack>()
    val playlists = mutableStateMapOf<String, List<String>>()
    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY, null)
        if (json == null) {
            //songs saved by the first version of the player
            prefs.getString("tracks", "").orEmpty().lines().filter { it.isNotBlank() }.forEach {
                val uri = it.substringBefore('\t')
                tracks.add(NickTrack(uri, it.substringAfter('\t', uri)))
            }
            return
        }
        runCatching {
            val root = JSONObject(json)
            val list = root.getJSONArray("tracks")
            for (i in 0 until list.length()) {
                val o = list.getJSONObject(i)
                tracks.add(
                    NickTrack(
                        o.getString("uri"), o.getString("title"), o.optString("artist"),
                        o.optBoolean("favorite"), o.optBoolean("radio"), o.optString("art")
                    )
                )
            }
            val saved = root.getJSONObject("playlists")
            saved.keys().forEach { name ->
                val uris = saved.getJSONArray(name)
                playlists[name] = List(uris.length()) { uris.getString(it) }
            }
        }
    }

    private fun save(context: Context) {
        val list = JSONArray()
        tracks.forEach {
            list.put(
                JSONObject().put("uri", it.uri).put("title", it.title).put("artist", it.artist)
                    .put("favorite", it.favorite).put("radio", it.radio).put("art", it.art)
            )
        }
        val saved = JSONObject()
        playlists.forEach { (name, uris) -> saved.put(name, JSONArray(uris)) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, JSONObject().put("tracks", list).put("playlists", saved).toString())
            .apply()
    }

    /** Reads title and artist from the picked files. Slow, call it off the main thread. */
    fun read(context: Context, uris: List<Uri>): List<NickTrack> = uris.map { uri ->
        //keeps access to the file after the app restarts
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        var title: String? = null
        var artist: String? = null
        val retriever = MediaMetadataRetriever()
        runCatching {
            retriever.setDataSource(context, uri)
            title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
        }
        runCatching { retriever.release() }
        NickTrack(uri.toString(), title?.ifBlank { null } ?: fileName(context, uri), artist.orEmpty())
    }

    private fun fileName(context: Context, uri: Uri): String {
        val name = runCatching {
            context.contentResolver
                .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { if (it.moveToFirst()) it.getString(0) else null }
        }.getOrNull()
        return (name ?: uri.lastPathSegment ?: "Audio").substringBeforeLast('.')
    }

    fun add(context: Context, added: List<NickTrack>) {
        added.filter { new -> tracks.none { it.uri == new.uri } }.forEach { tracks.add(it) }
        save(context)
    }

    fun remove(context: Context, uri: String) {
        tracks.removeAll { it.uri == uri }
        playlists.keys.toList().forEach { name -> playlists[name] = playlists[name].orEmpty() - uri }
        save(context)
    }

    fun isFavorite(uri: String) = tracks.any { it.uri == uri && it.favorite }

    /** Also saves a radio station that was not in the library yet. */
    fun toggleFavorite(context: Context, track: NickTrack) {
        val index = tracks.indexOfFirst { it.uri == track.uri }
        when {
            index < 0 -> tracks.add(track.copy(favorite = true))
            tracks[index].radio && tracks[index].favorite -> tracks.removeAt(index)
            else -> tracks[index] = tracks[index].copy(favorite = !tracks[index].favorite)
        }
        save(context)
    }

    fun createPlaylist(context: Context, name: String) {
        val clean = name.trim()
        if (clean.isEmpty() || clean in playlists) return
        playlists[clean] = emptyList()
        save(context)
    }

    fun deletePlaylist(context: Context, name: String) {
        playlists.remove(name)
        save(context)
    }

    /** Songs found online are saved to the library when they join a playlist. */
    fun addToPlaylist(context: Context, name: String, track: NickTrack) {
        val uri = track.uri
        val current = playlists[name] ?: return
        if (tracks.none { it.uri == uri }) tracks.add(track)
        if (uri !in current) playlists[name] = current + uri
        save(context)
    }

    fun removeFromPlaylist(context: Context, name: String, uri: String) {
        playlists[name] = playlists[name].orEmpty() - uri
        save(context)
    }

    fun playlistTracks(name: String): List<NickTrack> =
        playlists[name].orEmpty().mapNotNull { uri -> tracks.firstOrNull { it.uri == uri } }
}
