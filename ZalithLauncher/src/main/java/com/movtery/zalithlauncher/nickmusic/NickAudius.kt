package com.movtery.zalithlauncher.nickmusic

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/**
 * Full songs from Audius (audius.co), an open music service where artists publish their own
 * tracks. Reading needs no account. Songs from the big labels are mostly not there.
 */
object NickAudius {
    private const val BASE = "https://api.audius.co/v1"
    private const val APP = "NickLauncher"
    private val client by lazy { OkHttpClient() }

    /** Searches by song or artist; a blank query gives the trending list. */
    suspend fun search(query: String): List<NickTrack> = withContext(Dispatchers.IO) {
        val url = "$BASE/tracks/${if (query.isBlank()) "trending" else "search"}".toHttpUrl()
            .newBuilder()
            .addQueryParameter("app_name", APP)
            .apply { if (query.isNotBlank()) addQueryParameter("query", query.trim()) }
            .build()
        val request = Request.Builder().url(url).header("User-Agent", "NickLauncher/1.0").build()
        client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "HTTP ${response.code}" }
            val data = JSONObject(response.body.string()).getJSONArray("data")
            (0 until data.length()).map { data.getJSONObject(it) }
                .filter { it.optBoolean("is_streamable", true) }
                .map {
                    NickTrack(
                        uri = "$BASE/tracks/${it.getString("id")}/stream?app_name=$APP",
                        title = it.optString("title"),
                        artist = it.optJSONObject("user")?.optString("name").orEmpty(),
                        art = it.optJSONObject("artwork")?.optString("480x480").orEmpty()
                    )
                }
        }
    }
}
