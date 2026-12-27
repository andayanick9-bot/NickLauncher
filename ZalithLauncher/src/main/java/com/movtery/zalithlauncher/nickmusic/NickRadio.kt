package com.movtery.zalithlauncher.nickmusic

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray

/**
 * Finds public internet radio stations through Radio Browser (radio-browser.info),
 * a free community directory that needs no account or key.
 */
object NickRadio {
    private val client by lazy { OkHttpClient() }

    suspend fun search(name: String, countryCode: String, tag: String): List<NickTrack> =
        withContext(Dispatchers.IO) {
            var failure: Exception? = null
            //the directory runs several mirrors; try the next when one is down
            for (host in listOf("all.api", "de1.api", "de2.api", "fi1.api")) {
                try {
                    return@withContext request(host, name, countryCode, tag)
                } catch (e: Exception) {
                    failure = e
                }
            }
            throw failure ?: IllegalStateException("No radio server")
        }

    private fun request(host: String, name: String, countryCode: String, tag: String): List<NickTrack> {
            val url = "https://$host.radio-browser.info/json/stations/search".toHttpUrl()
                .newBuilder()
                .addQueryParameter("hidebroken", "true")
                .addQueryParameter("order", "clickcount")
                .addQueryParameter("reverse", "true")
                .addQueryParameter("limit", "60")
                .apply {
                    if (name.isNotBlank()) addQueryParameter("name", name.trim())
                    if (countryCode.isNotEmpty()) addQueryParameter("countrycode", countryCode)
                    if (tag.isNotEmpty()) addQueryParameter("tag", tag)
                }
                .build()
            val request = Request.Builder().url(url).header("User-Agent", "NickLauncher/1.0").build()
            return client.newCall(request).execute().use { response ->
                check(response.isSuccessful) { "HTTP ${response.code}" }
                val list = JSONArray(response.body.string())
                (0 until list.length()).map { list.getJSONObject(it) }
                    //HLS streams need an extra player module
                    .filter { it.optInt("hls") == 0 && it.optString("url_resolved").startsWith("http") }
                    .map {
                        NickTrack(
                            uri = it.getString("url_resolved"),
                            title = it.optString("name").trim(),
                            artist = it.optString("country"),
                            radio = true,
                            art = it.optString("favicon")
                        )
                    }
                    .distinctBy { it.uri }
            }
    }
}
