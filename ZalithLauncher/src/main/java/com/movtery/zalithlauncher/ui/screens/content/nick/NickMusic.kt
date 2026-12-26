package com.movtery.zalithlauncher.ui.screens.content.nick

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

data class NickTrack(val uri: String, val title: String)

/**
 * Plays audio files the user picked from their own device. All calls happen on the main thread.
 * The player is only created when a song is played, so it costs nothing until then.
 */
object NickMusic {
    private const val PREFS = "nick_music"
    private const val KEY_TRACKS = "tracks"

    val tracks = mutableStateListOf<NickTrack>()
    var currentIndex by mutableIntStateOf(-1)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var shuffle by mutableStateOf(false)
        private set
    var repeatMode by mutableIntStateOf(Player.REPEAT_MODE_OFF)
        private set
    var failed by mutableStateOf(false)
        private set

    private var player: ExoPlayer? = null
    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_TRACKS, "").orEmpty()
        saved.lines().filter { it.isNotBlank() }.forEach { line ->
            val uri = line.substringBefore('\t')
            tracks.add(NickTrack(uri, line.substringAfter('\t', uri)))
        }
    }

    fun add(context: Context, uris: List<Uri>) {
        uris.forEach { uri ->
            if (tracks.any { it.uri == uri.toString() }) return@forEach
            //keeps access to the file after the app restarts
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val track = NickTrack(uri.toString(), displayName(context, uri))
            tracks.add(track)
            player?.addMediaItem(MediaItem.fromUri(uri))
        }
        save(context)
    }

    fun remove(context: Context, index: Int) {
        if (index !in tracks.indices) return
        tracks.removeAt(index)
        player?.removeMediaItem(index)
        currentIndex = if (tracks.isEmpty()) -1 else player?.currentMediaItemIndex ?: -1
        save(context)
    }

    fun play(context: Context, index: Int) {
        if (index !in tracks.indices) return
        val exo = player ?: create(context.applicationContext)
        failed = false
        exo.seekTo(index, 0L)
        exo.prepare()
        exo.play()
    }

    fun toggle(context: Context) {
        val exo = player
        when {
            exo == null -> play(context, 0)
            exo.isPlaying -> exo.pause()
            else -> {
                exo.prepare()
                exo.play()
            }
        }
    }

    fun pause() {
        player?.pause()
    }

    fun next() {
        player?.seekToNextMediaItem()
    }

    fun previous() {
        player?.seekToPreviousMediaItem()
    }

    fun toggleShuffle() {
        shuffle = !shuffle
        player?.shuffleModeEnabled = shuffle
    }

    fun cycleRepeat() {
        repeatMode = when (repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        player?.repeatMode = repeatMode
    }

    private fun create(context: Context): ExoPlayer {
        val exo = ExoPlayer.Builder(context).build()
        val attributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        exo.setAudioAttributes(attributes, true)
        exo.setMediaItems(tracks.map { MediaItem.fromUri(Uri.parse(it.uri)) })
        exo.shuffleModeEnabled = shuffle
        exo.repeatMode = repeatMode
        exo.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                currentIndex = exo.currentMediaItemIndex
            }

            override fun onPlayerError(error: PlaybackException) {
                failed = true
            }
        })
        player = exo
        return exo
    }

    private fun save(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_TRACKS, tracks.joinToString("\n") { "${it.uri}\t${it.title}" })
            .apply()
    }

    private fun displayName(context: Context, uri: Uri): String {
        val name = runCatching {
            context.contentResolver
                .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { if (it.moveToFirst()) it.getString(0) else null }
        }.getOrNull()
        return (name ?: uri.lastPathSegment ?: "Audio")
            .replace('\t', ' ').replace('\n', ' ')
            .substringBeforeLast('.')
    }
}
