package com.movtery.zalithlauncher.ui.screens.content.nick

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.R

private data class ClientMod(val id: String, val name: String, val features: String)

private val clientMods = listOf(
    ClientMod("hud-+", "HUD+", "Armor, keystrokes, FPS and a HUD editor"),
    ClientMod("hudfabric", "HudFabric", "Ping, coordinates, biome, potion effects"),
    ClientMod("cameratweaks", "Camera Tweaks", "Zoom, freelook, fullbright"),
    ClientMod("wdLuzzEP", "Gamma Utils", "Fullbright"),
    ClientMod("modmenu", "Mod Menu", "Change mod settings inside the game"),
    ClientMod("lithium", "Lithium", "Game logic optimization")
)

/** A short list of mods that add client features, installed through the normal download page. */
@Composable
fun NickClientDialog(onOpenMod: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.nick_nav_client)) },
        text = {
            LazyColumn {
                item {
                    Text(
                        text = stringResource(R.string.nick_client_hint),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                items(clientMods) { mod ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenMod(mod.id) }
                            .padding(vertical = 8.dp)
                    ) {
                        Text(mod.name, color = MaterialTheme.colorScheme.primary)
                        Text(mod.features, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.nick_client_close)) }
        }
    )
}
