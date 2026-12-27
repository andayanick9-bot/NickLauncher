package com.movtery.zalithlauncher.nickmusic

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture

/**
 * Remote control for [NickMusicService], usable from the launcher and from the game process.
 * Call it on the main thread. Nothing is started until the first [connect].
 */
object NickMusic {
    var title by mutableStateOf("")
        private set
    var artist by mutableStateOf("")
        private set
    var artwork by mutableStateOf<ByteArray?>(null)
        private set
    var currentUri by mutableStateOf("")
        private set
    var hasMedia by mutableStateOf(false)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var shuffle by mutableStateOf(false)
        private set
    var repeatMode by mutableIntStateOf(Player.REPEAT_MODE_OFF)
        private set
    var volume by mutableFloatStateOf(1f)
        private set
    var failed by mutableStateOf(false)
        private set

    var artworkUrl by mutableStateOf("")
        private set

    private var future: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    /** Playback position of the current song, in milliseconds. */
    fun position(): Long = controller?.currentPosition ?: 0L

    /** Length of the current song, 0 when unknown (radio). */
    fun duration(): Long = controller?.duration?.takeIf { it > 0 } ?: 0L

    fun seekTo(context: Context, positionMs: Long) = connect(context) { it.seekTo(positionMs) }

    fun connect(context: Context, then: (MediaController) -> Unit = {}) {
        val app = context.applicationContext
        val pending = future ?: MediaController.Builder(
            app, SessionToken(app, ComponentName(app, NickMusicService::class.java))
        ).setListener(object : MediaController.Listener {
            override fun onDisconnected(controller: MediaController) {
                future = null
                this@NickMusic.controller = null
                hasMedia = false
                isPlaying = false
            }
        }).buildAsync().also { created ->
            future = created
            created.addListener({
                val controller = runCatching { created.get() }.getOrNull()
                if (controller == null) {
                    future = null
                    failed = true
                } else {
                    this.controller = controller
                    controller.addListener(object : Player.Listener {
                        override fun onEvents(player: Player, events: Player.Events) = sync(player)
                    })
                    sync(controller)
                }
            }, ContextCompat.getMainExecutor(app))
        }
        pending.addListener({
            runCatching { pending.get() }.getOrNull()?.let(then)
        }, ContextCompat.getMainExecutor(app))
    }

    private fun sync(player: Player) {
        val metadata = player.mediaMetadata
        title = metadata.title?.toString().orEmpty()
        artist = metadata.artist?.toString().orEmpty()
        artwork = metadata.artworkData
        artworkUrl = metadata.artworkUri?.toString().orEmpty()
        currentUri = player.currentMediaItem?.mediaId.orEmpty()
        hasMedia = player.mediaItemCount > 0
        isPlaying = player.isPlaying
        shuffle = player.shuffleModeEnabled
        repeatMode = player.repeatMode
        volume = player.volume
        failed = player.playerError != null
    }

    private fun item(track: NickTrack): MediaItem {
        val uri = Uri.parse(track.uri)
        return MediaItem.Builder()
            .setMediaId(track.uri)
            .setUri(uri)
            .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(uri).build())
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.artist.ifEmpty { null })
                    .setArtworkUri(track.art.takeIf { it.startsWith("http") }?.let(Uri::parse))
                    .setIsBrowsable(track.radio)
                    .build()
            )
            .build()
    }

    /** Plays [queue] starting at [index]. */
    fun play(context: Context, queue: List<NickTrack>, index: Int = 0) {
        if (index !in queue.indices) return
        connect(context) {
            it.setMediaItems(queue.map(::item), index, 0L)
            it.prepare()
            it.play()
        }
    }

    fun toggle(context: Context) = connect(context) {
        when {
            it.mediaItemCount == 0 -> {
                NickLibrary.load(context)
                play(context, NickLibrary.tracks.filter { track -> !track.radio })
            }
            it.isPlaying -> it.pause()
            else -> {
                it.prepare()
                it.play()
            }
        }
    }

    fun next(context: Context) = connect(context) { it.seekToNextMediaItem() }

    fun previous(context: Context) = connect(context) { it.seekToPreviousMediaItem() }

    /** Stops playback and empties the queue, which also hides the mini player. */
    fun stop(context: Context) = connect(context) {
        it.stop()
        it.clearMediaItems()
    }

    fun toggleShuffle(context: Context) = connect(context) { it.shuffleModeEnabled = !it.shuffleModeEnabled }

    fun cycleRepeat(context: Context) = connect(context) {
        it.repeatMode = when (it.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun changeVolume(context: Context, value: Float) {
        volume = value
        connect(context) { it.volume = value }
    }
}
