package com.movtery.zalithlauncher.nickmusic

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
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
    val bytes = NickMusic.artwork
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
    if (!NickMusic.hasMedia) return
    val context = LocalContext.current

    FloatingBall(
        position = GameUiSettings.musicPlayerPos.state,
        onPositionChanged = { GameUiSettings.musicPlayerPos.updateState(it) },
        onSavePos = { GameUiSettings.musicPlayerPos.save() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NickArtwork(32.dp)
            Column(modifier = Modifier.padding(start = 8.dp).width(110.dp)) {
                Text(
                    text = NickMusic.title,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (NickMusic.artist.isNotEmpty()) {
                    Text(
                        text = NickMusic.artist,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            NickIconButton(R.drawable.ic_skip_previous_filled, R.string.nick_music_previous) {
                NickMusic.previous(context)
            }
            NickIconButton(
                if (NickMusic.isPlaying) R.drawable.ic_pause_filled else R.drawable.ic_play_arrow_filled,
                R.string.nick_music_play_pause
            ) {
                NickMusic.toggle(context)
            }
            NickIconButton(R.drawable.ic_skip_next_filled, R.string.nick_music_next) {
                NickMusic.next(context)
            }
            NickIconButton(R.drawable.ic_close, R.string.nick_music_close) {
                NickMusic.stop(context)
            }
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
