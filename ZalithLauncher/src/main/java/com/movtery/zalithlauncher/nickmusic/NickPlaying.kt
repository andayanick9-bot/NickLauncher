package com.movtery.zalithlauncher.nickmusic

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

/**
 * The song to show: the launcher's own player, or another app such as Spotify or HiMelody
 * when that is the one playing.
 */
object NickPlaying {
    private var external by mutableStateOf<MediaController?>(null)
    private var externalTitle by mutableStateOf("")
    private var externalArtist by mutableStateOf("")
    private var externalPlaying by mutableStateOf(false)
    var externalArt by mutableStateOf<Bitmap?>(null)
        private set

    val isExternal get() = external != null && !NickMusic.isPlaying && (externalPlaying || !NickMusic.hasMedia)
    val active get() = isExternal || NickMusic.hasMedia
    val title get() = if (isExternal) externalTitle else NickMusic.title
    val artist get() = if (isExternal) externalArtist else NickMusic.artist
    val isPlaying get() = if (isExternal) externalPlaying else NickMusic.isPlaying

    /** Identifies the song, for storing its lyrics. */
    val key: String
        get() = when {
            !isExternal -> NickMusic.currentUri
            externalTitle.isEmpty() -> ""
            else -> "ext:$externalArtist|$externalTitle"
        }

    fun position(): Long {
        if (!isExternal) return NickMusic.position()
        val state = external?.playbackState ?: return 0L
        if (state.state != PlaybackState.STATE_PLAYING) return state.position
        val passed = SystemClock.elapsedRealtime() - state.lastPositionUpdateTime
        return state.position + (passed * state.playbackSpeed).toLong()
    }

    fun duration(): Long =
        if (!isExternal) NickMusic.duration()
        else external?.metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.takeIf { it > 0 } ?: 0L

    fun toggle(context: Context) {
        if (!isExternal) return NickMusic.toggle(context)
        val controls = external?.transportControls ?: return
        if (externalPlaying) controls.pause() else controls.play()
    }

    fun next(context: Context) {
        if (!isExternal) return NickMusic.next(context)
        external?.transportControls?.skipToNext()
    }

    fun previous(context: Context) {
        if (!isExternal) return NickMusic.previous(context)
        external?.transportControls?.skipToPrevious()
    }

    fun hasAccess(context: Context): Boolean =
        Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            .orEmpty().split(':')
            .any { ComponentName.unflattenFromString(it)?.packageName == context.packageName }

    private fun refresh(context: Context) {
        val found = runCatching {
            if (!hasAccess(context)) return@runCatching null
            val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val sessions = manager
                .getActiveSessions(ComponentName(context, NickNotificationListener::class.java))
                .filter { it.packageName != context.packageName }
            sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
                ?: sessions.firstOrNull()
        }.getOrNull()

        external = found
        val data = found?.metadata
        externalTitle = data?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        externalArtist = data?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: data?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty()
        externalArt = data?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: data?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        externalPlaying = found?.playbackState?.state == PlaybackState.STATE_PLAYING
    }

    /** Checks the other players once a second while something on screen needs it. */
    @Composable
    fun Watch() {
        val context = LocalContext.current
        LaunchedEffect(Unit) {
            while (true) {
                refresh(context)
                delay(1000)
            }
        }
    }
}
