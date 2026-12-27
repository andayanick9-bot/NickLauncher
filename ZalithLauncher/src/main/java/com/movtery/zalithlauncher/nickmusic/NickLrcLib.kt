package com.movtery.zalithlauncher.nickmusic

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Synced lyrics from LRCLIB (lrclib.net), a free database filled by its users. It is not
 * licensed by music publishers, so it is only used after the user switches it on.
 */
object NickLrcLib {
    private val client by lazy { OkHttpClient() }
    private val missing = ConcurrentHashMap.newKeySet<String>()

    private val noise = Regex(
        "[\\(\\[][^\\)\\]]*(official|video|audio|lyric|visualizer|remaster|hd|mv)[^\\)\\]]*[\\)\\]]",
        RegexOption.IGNORE_CASE
    )

    /** Finds and stores lyrics for a song. Returns true when some were saved. */
    suspend fun fetch(
        context: Context,
        key: String,
        title: String,
        artist: String,
        durationMs: Long
    ): Boolean = withContext(Dispatchers.IO) {
        if (key.isEmpty() || title.isBlank() || key in missing) return@withContext false
        var track = title.replace(noise, "").trim()
        var singer = artist.removeSuffix(" - Topic").trim()
        //files often carry "Artist - Title" as their name
        if (singer.isEmpty() && " - " in track) {
            singer = track.substringBefore(" - ").trim()
            track = track.substringAfter(" - ").trim()
        }
        //without an artist a title alone matches the wrong songs too easily
        if (singer.isEmpty()) return@withContext false

        val url = "https://lrclib.net/api/search".toHttpUrl().newBuilder()
            .addQueryParameter("track_name", track)
            .addQueryParameter("artist_name", singer)
            .build()
        val found = runCatching {
            val request = Request.Builder().url(url).header("User-Agent", "NickLauncher/1.0").build()
            client.newCall(request).execute().use { response ->
                check(response.isSuccessful) { "HTTP ${response.code}" }
                val list = JSONArray(response.body.string())
                val seconds = durationMs / 1000.0
                (0 until list.length()).map { list.getJSONObject(it) }
                    .filter { !it.isNull("syncedLyrics") }
                    //a different length means a different recording, whose timing would be off
                    .filter { seconds <= 0 || abs(it.optDouble("duration") - seconds) <= 4 }
                    .minByOrNull { abs(it.optDouble("duration") - seconds) }
                    ?.getString("syncedLyrics")
                    .orEmpty()
            }
        }.getOrElse { return@withContext false }

        val saved = found.isNotEmpty() && NickLyrics.save(context, key, found)
        if (!saved) missing.add(key)
        saved
    }
}
