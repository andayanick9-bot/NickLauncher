package com.movtery.zalithlauncher.nickmusic

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Recently played songs and searches, kept apart from the library. Songs are written only by
 * the music service, so the game process cannot overwrite them with an old copy.
 */
object NickHistory {
    private fun prefs(context: Context, name: String) =
        context.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE)

    fun songs(context: Context): List<NickTrack> = runCatching {
        val list = JSONArray(prefs(context, "nick_recent").getString("songs", "[]"))
        (0 until list.length()).map { list.getJSONObject(it) }.map {
            NickTrack(
                it.getString("uri"), it.getString("title"), it.optString("artist"),
                radio = it.optBoolean("radio"), art = it.optString("art")
            )
        }
    }.getOrDefault(emptyList())

    fun addSong(context: Context, track: NickTrack) {
        val list = (listOf(track) + songs(context).filter { it.uri != track.uri }).take(40)
        val json = JSONArray()
        list.forEach {
            json.put(
                JSONObject().put("uri", it.uri).put("title", it.title).put("artist", it.artist)
                    .put("radio", it.radio).put("art", it.art)
            )
        }
        prefs(context, "nick_recent").edit().putString("songs", json.toString()).apply()
    }

    fun searches(context: Context): List<String> =
        prefs(context, "nick_searches").getString("list", "").orEmpty().lines().filter { it.isNotBlank() }

    fun addSearch(context: Context, query: String) {
        val clean = query.trim().replace("\n", " ")
        if (clean.length < 2) return
        val list = (listOf(clean) + searches(context).filter { !it.equals(clean, true) }).take(8)
        prefs(context, "nick_searches").edit().putString("list", list.joinToString("\n")).apply()
    }
}
