package com.movtery.zalithlauncher.ui.screens.content.nick

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.movtery.zalithlauncher.R

@Composable
fun NickMusicDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { NickMusic.load(context) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> NickMusic.add(context, uris) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.nick_nav_music)) },
        text = {
            Column {
                if (NickMusic.tracks.isEmpty()) {
                    Text(stringResource(R.string.nick_music_empty))
                }
                if (NickMusic.failed) {
                    Text(
                        text = stringResource(R.string.nick_music_error),
                        color = MaterialTheme.colorScheme.error
                    )
                }
                //weight keeps the player buttons visible on short landscape screens
                LazyColumn(modifier = Modifier.weight(1f, fill = false).heightIn(max = 240.dp)) {
                    itemsIndexed(NickMusic.tracks) { index, track ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { NickMusic.play(context, index) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                                text = track.title,
                                color = if (index == NickMusic.currentIndex) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(onClick = { NickMusic.remove(context, index) }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_close),
                                    contentDescription = stringResource(R.string.nick_music_remove)
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MusicButton(R.drawable.ic_shuffle, R.string.nick_music_shuffle, NickMusic.shuffle) {
                        NickMusic.toggleShuffle()
                    }
                    MusicButton(R.drawable.ic_skip_previous_filled, R.string.nick_music_previous) {
                        NickMusic.previous()
                    }
                    MusicButton(
                        if (NickMusic.isPlaying) R.drawable.ic_pause_filled else R.drawable.ic_play_arrow_filled,
                        R.string.nick_music_play_pause
                    ) {
                        NickMusic.toggle(context)
                    }
                    MusicButton(R.drawable.ic_skip_next_filled, R.string.nick_music_next) {
                        NickMusic.next()
                    }
                    MusicButton(
                        if (NickMusic.repeatMode == Player.REPEAT_MODE_ONE) R.drawable.ic_repeat_one
                        else R.drawable.ic_repeat,
                        R.string.nick_music_repeat,
                        NickMusic.repeatMode != Player.REPEAT_MODE_OFF
                    ) {
                        NickMusic.cycleRepeat()
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { picker.launch(arrayOf("audio/*")) }) {
                Text(stringResource(R.string.nick_music_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.nick_music_close))
            }
        }
    )
}

@Composable
private fun MusicButton(icon: Int, label: Int, active: Boolean = false, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(icon),
            contentDescription = stringResource(label),
            tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}
