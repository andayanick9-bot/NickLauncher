package com.movtery.zalithlauncher.nickmusic

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import kotlin.math.sin
import kotlin.math.abs
import kotlinx.coroutines.delay
import coil3.compose.AsyncImage
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.TextButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.setting.GameUiSettings
import com.movtery.zalithlauncher.ui.components.FloatingBall

/** Album art of the current song, or a note icon when the file has none. */
@Composable
fun NickArtwork(size: Dp) {
    val other = NickPlaying.externalArt
    if (NickPlaying.isExternal && other != null) {
        Image(
            modifier = Modifier.size(size).clip(MaterialTheme.shapes.small),
            bitmap = remember(other) { other.asImageBitmap() },
            contentDescription = null,
            contentScale = ContentScale.Crop
        )
        return
    }
    val bytes = NickMusic.artwork
    val url = NickMusic.artworkUrl
    if (bytes == null && url.startsWith("http")) {
        AsyncImage(
            modifier = Modifier.size(size).clip(MaterialTheme.shapes.small),
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop
        )
        return
    }
    val image = remember(bytes) {
        bytes?.let {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(it, 0, it.size, bounds)
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= 256) sample *= 2
            BitmapFactory.decodeByteArray(it, 0, it.size, BitmapFactory.Options().apply { inSampleSize = sample })
        }?.asImageBitmap()
    }
    if (image != null) {
        Image(
            modifier = Modifier.size(size).clip(MaterialTheme.shapes.small),
            bitmap = image,
            contentDescription = null,
            contentScale = ContentScale.Crop
        )
    } else {
        Icon(
            modifier = Modifier.size(size),
            painter = painterResource(R.drawable.ic_music_note),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

/** Draggable player shown over the launcher and the game while something is queued. */
@Composable
fun NickMiniPlayer() {
    NickPlaying.Watch()
    if (!NickPlaying.active) return
    val context = LocalContext.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }

    FloatingBall(
        position = GameUiSettings.musicPlayerPos.state,
        onPositionChanged = { GameUiSettings.musicPlayerPos.updateState(it) },
        onSavePos = { GameUiSettings.musicPlayerPos.save() },
        color = Color.Black.copy(alpha = GameUiSettings.hudOpacity.state / 100f)
    ) {
        Column(modifier = Modifier.width(230.dp).padding(horizontal = 8.dp, vertical = 4.dp)) {
            Row(
                modifier = Modifier.clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                NickArtwork(34.dp)
                Column(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                    Text(
                        text = NickPlaying.title,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = NickPlaying.artist,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Bars()
            }
            Progress()
            if (expanded) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    NickIconButton(R.drawable.ic_skip_previous_filled, R.string.nick_music_previous) {
                        NickPlaying.previous(context)
                    }
                    NickIconButton(
                        if (NickPlaying.isPlaying) R.drawable.ic_pause_filled else R.drawable.ic_play_arrow_filled,
                        R.string.nick_music_play_pause
                    ) {
                        NickPlaying.toggle(context)
                    }
                    NickIconButton(R.drawable.ic_skip_next_filled, R.string.nick_music_next) {
                        NickPlaying.next(context)
                    }
                    TextButton(onClick = { showLyrics = true }) { Text("Lyrics") }
                    if (!NickPlaying.isExternal) {
                        NickIconButton(R.drawable.ic_close, R.string.nick_music_close) {
                            NickMusic.stop(context)
                        }
                    }
                }
            }
        }
    }

    if (showLyrics) NickLyricsDialog { showLyrics = false }
}

@Composable
private fun Progress() {
    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(NickPlaying.isPlaying, NickPlaying.key) {
        do {
            val length = NickPlaying.duration()
            progress = if (length > 0) NickPlaying.position().toFloat() / length else 0f
            delay(500)
        } while (NickPlaying.isPlaying)
    }
    LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(2.dp)
    )
}

/** Moving bars while music plays. Decoration only: reading the real sound needs the microphone permission. */
@Composable
private fun Bars() {
    var step by remember { mutableIntStateOf(0) }
    val playing = NickPlaying.isPlaying
    LaunchedEffect(playing) {
        while (playing) {
            delay(120)
            step++
        }
    }
    val color = MaterialTheme.colorScheme.primary
    Canvas(modifier = Modifier.size(20.dp)) {
        repeat(4) { i ->
            val level = if (playing) 0.25f + 0.75f * abs(sin(step * 0.7f + i * 1.9f)) else 0.2f
            drawRect(
                color = color,
                topLeft = Offset(i * size.width / 4f, size.height * (1f - level)),
                size = Size(size.width / 6f, size.height * level)
            )
        }
    }
}

@Composable
fun NickIconButton(icon: Int, label: Int, active: Boolean = false, onClick: () -> Unit) {
    IconButton(modifier = Modifier.size(36.dp), onClick = onClick) {
        Icon(
            modifier = Modifier.size(20.dp),
            painter = painterResource(icon),
            contentDescription = stringResource(label),
            tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}
