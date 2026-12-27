package com.movtery.zalithlauncher.nickmusic

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.setting.GameUiSettings
import com.movtery.zalithlauncher.setting.unit.BooleanSettingUnit
import com.movtery.zalithlauncher.setting.unit.IntSettingUnit
import kotlin.math.roundToInt

/** Lyrics for the current song, and how they look in game. */
@Composable
fun NickLyricsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var pasted by remember { mutableStateOf("") }
    var note by remember { mutableStateOf<String?>(null) }
    NickPlaying.Watch()
    val uri = NickPlaying.key
    val revision = NickLyrics.revision
    val count = remember(uri, revision) { NickLyrics.load(context, uri).size }

    fun keep(text: String) {
        note = if (NickLyrics.save(context, uri, text)) "Lyrics saved."
        else "Not saved: play a song first, and use LRC text with [mm:ss] times."
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) {
            runCatching {
                context.contentResolver.openInputStream(picked)!!.use { input ->
                    val bytes = input.readBytes()
                    check(bytes.size < 512 * 1024)
                    String(bytes).removePrefix("\uFEFF")
                }
            }.onSuccess { keep(it) }.onFailure { note = "Could not read that file." }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Lyrics") },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                item { Toggle("Show lyrics in game", GameUiSettings.lyricsOn) }
                item { Toggle("Find lyrics automatically (LRCLIB)", GameUiSettings.lyricsOnline) }
                item {
                    Text(
                        "LRCLIB lyrics are added by its users, not licensed by music publishers. " +
                            "Songs need a proper title and artist."
                    )
                }
                item {
                    val allowed = NickPlaying.hasAccess(context)
                    TextButton(onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }.onFailure { note = "Open Android Settings and search for Notification access." }
                    }) {
                        Text(if (allowed) "Spotify / HiMelody connected \u2713" else "Connect Spotify / HiMelody")
                    }
                    if (!allowed) {
                        Text("Turn on \"Nick Launcher music\". If it is greyed out: App info \u2192 \u22ee \u2192 Allow restricted settings.")
                    }
                }
                item {
                    Text(
                        when {
                            uri.isEmpty() -> "Play a song to add its lyrics."
                            count > 0 -> "${NickPlaying.title}: $count synced lines"
                            else -> "${NickPlaying.title}: no lyrics yet."
                        }
                    )
                }
                if (uri.isNotEmpty()) {
                    item {
                        Row {
                            TextButton(onClick = { picker.launch(arrayOf("*/*")) }) { Text("Choose .lrc file") }
                            if (count > 0) TextButton(onClick = { NickLyrics.remove(context, uri) }) { Text("Remove") }
                        }
                    }
                    item {
                        OutlinedTextField(
                            modifier = Modifier.fillMaxWidth(),
                            value = pasted,
                            onValueChange = { pasted = it },
                            maxLines = 3,
                            label = { Text("Or paste LRC text") }
                        )
                        TextButton(enabled = pasted.isNotBlank(), onClick = { keep(pasted); pasted = "" }) {
                            Text("Save pasted lyrics")
                        }
                    }
                }
                note?.let { item { Text(it) } }
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val current = GameUiSettings.lyricsStyle.state
                        LyricStyle.entries.forEach {
                            FilterChip(
                                selected = current == it.name,
                                onClick = { GameUiSettings.lyricsStyle.save(it.name) },
                                label = { Text(it.label) }
                            )
                        }
                    }
                }
                item { Toggle("Wave", GameUiSettings.lyricsWave) }
                item { Toggle("Worm motion", GameUiSettings.lyricsWorm) }
                item { Toggle("Glow", GameUiSettings.lyricsGlow) }
                item { Toggle("Floating particles", GameUiSettings.lyricsParticles) }
                item { Toggle("Rain", GameUiSettings.lyricsRain) }
                item { Toggle("Lightning", GameUiSettings.lyricsLightning) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Left" to (22 to 45), "Right" to (78 to 45), "Top" to (50 to 16), "Bottom" to (50 to 68))
                            .forEach { (label, at) ->
                                TextButton(onClick = {
                                    GameUiSettings.lyricsX.save(at.first)
                                    GameUiSettings.lyricsY.save(at.second)
                                }) { Text(label) }
                            }
                    }
                }
                item { Amount("Left \u2194 right", GameUiSettings.lyricsX, 0..100) }
                item { Amount("Up \u2195 down", GameUiSettings.lyricsY, 5..90) }
                item { Amount("Font size", GameUiSettings.lyricsSize, 10..36) }
                item { Amount("Opacity %", GameUiSettings.lyricsOpacity, 20..100) }
                item { Amount("Animation speed %", GameUiSettings.lyricsSpeed, 0..300) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun Toggle(label: String, setting: BooleanSettingUnit) {
    val on = setting.state
    Row(
        modifier = Modifier.fillMaxWidth().clickable { setting.save(!on) }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = on, onCheckedChange = null)
        Text("  $label")
    }
}

@Composable
private fun Amount(label: String, setting: IntSettingUnit, range: IntRange) {
    val value = setting.state
    Text("$label: $value")
    Slider(
        value = value.toFloat(),
        onValueChange = { setting.updateState(it.roundToInt()) },
        onValueChangeFinished = { setting.save() },
        valueRange = range.first.toFloat()..range.last.toFloat()
    )
}
