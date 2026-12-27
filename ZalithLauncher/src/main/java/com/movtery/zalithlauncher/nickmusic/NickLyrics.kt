package com.movtery.zalithlauncher.nickmusic

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.security.MessageDigest

data class LyricLine(val timeMs: Long, val text: String)

/** Time synced lyrics that the user supplies as LRC files, stored one per song. */
object NickLyrics {
    var revision by mutableIntStateOf(0)
        private set

    private val stamp = Regex("\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?]")
    private val offsetTag = Regex("\\[offset:\\s*([+-]?\\d+)]", RegexOption.IGNORE_CASE)

    private fun file(context: Context, uri: String): File {
        val name = MessageDigest.getInstance("SHA-1").digest(uri.toByteArray())
            .joinToString("") { "%02x".format(it) }
        return File(File(context.filesDir, "nick_lyrics"), "$name.lrc")
    }

    /** Lines with timestamps only; text without timing is ignored. */
    fun parse(text: String): List<LyricLine> {
        //a positive offset shows the lines earlier
        val offset = offsetTag.find(text)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        return text.lineSequence().flatMap { line ->
            val times = stamp.findAll(line).toList()
            val words = stamp.replace(line, "").replace(Regex("<[^>]*>"), "").trim()
            times.asSequence().map { match ->
                val (minutes, seconds, fraction) = match.destructured
                val millis = if (fraction.isEmpty()) 0L else fraction.padEnd(3, '0').toLong()
                LyricLine((minutes.toLong() * 60 + seconds.toLong()) * 1000 + millis - offset, words)
            }
        }.sortedBy { it.timeMs }.toList()
    }

    fun load(context: Context, uri: String): List<LyricLine> = runCatching {
        parse(file(context, uri).takeIf { it.isFile }?.readText() ?: return emptyList())
    }.getOrDefault(emptyList())

    /** Returns false when the text has no timestamps. */
    fun save(context: Context, uri: String, text: String): Boolean {
        if (uri.isEmpty() || parse(text).isEmpty()) return false
        val file = file(context, uri)
        file.parentFile?.mkdirs()
        file.writeText(text)
        revision++
        return true
    }

    fun remove(context: Context, uri: String) {
        file(context, uri).delete()
        revision++
    }

    /** The line being sung at [positionMs], or -1 before the first one. */
    fun indexAt(lines: List<LyricLine>, positionMs: Long): Int {
        var low = 0
        var high = lines.size - 1
        var found = -1
        while (low <= high) {
            val middle = (low + high) / 2
            if (lines[middle].timeMs <= positionMs) {
                found = middle
                low = middle + 1
            } else high = middle - 1
        }
        return found
    }
}
