package com.movtery.zalithlauncher.nickopt

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.setting.GameUiSettings
import com.movtery.zalithlauncher.setting.LauncherSettings
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val PRESETS = "Presets"

@Composable
fun NickOptimizerDialog(version: Version?, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var section by rememberSaveable { mutableStateOf(PRESETS) }
    var query by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var settingsFor by remember { mutableStateOf<NickModule?>(null) }
    var confirmPreset by remember { mutableStateOf<NickPreset?>(null) }
    var editPreset by remember { mutableStateOf<NickPreset?>(null) }

    val revision = NickOptimizer.revision
    val mods by produceState(InstalledMods(emptySet()), version, revision) {
        value = NickOptimizer.scan(version)
    }

    /** One change at a time, so two downloads never write the same folder. */
    fun run(label: String, work: suspend () -> String?) {
        if (busy != null) return
        busy = label
        scope.launch {
            message = runCatching { work() }.getOrElse { it.message ?: "Failed" }
            busy = null
        }
    }

    fun applyPreset(preset: NickPreset) = run(preset.name) {
        NickOptimizer.apply(context, preset, version) { busy = it }
            .joinToString("\n", prefix = "${preset.name} applied\n")
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Optimizer", style = MaterialTheme.typography.titleLarge)
                        Text(
                            version?.getVersionName()?.let { "Mods go into: $it" + if (version.isIsolation()) "" else " (shared mods folder)" }
                                ?: "No version selected: mod modules are off",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    TextButton(
                        enabled = busy == null,
                        onClick = {
                            run("Restoring") {
                                val problems = NickOptimizer.restoreDefaults(context, version)
                                if (problems.isEmpty()) "Restored. Your game values return at the next launch."
                                else problems.joinToString("\n")
                            }
                        }
                    ) { Text("Restore Default") }
                    TextButton(onClick = onDismiss) { Text("Close") }
                }

                busy?.let { Text("Working: $it\u2026", color = MaterialTheme.colorScheme.primary) }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (listOf(PRESETS, "All") + Category.entries.map { it.label }).forEach {
                        FilterChip(selected = section == it, onClick = { section = it }, label = { Text(it) })
                    }
                }

                if (section == PRESETS) {
                    PresetList(
                        version = version,
                        enabled = busy == null,
                        onApply = {
                            if (LauncherSettings.nickOptConfirm.getValue()) confirmPreset = it else applyPreset(it)
                        },
                        onCustomize = { editPreset = it }
                    )
                } else {
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        label = { Text("Search modules") }
                    )
                    val words = query.trim().lowercase()
                    val list = NickModules.all.filter {
                        (section == "All" || it.category.label == section) &&
                            (words.isEmpty() || "${it.title} ${it.description} ${it.keywords}".lowercase().contains(words))
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (list.isEmpty()) item { Text("No module matches.") }
                        items(list, key = { it.id }) { module ->
                            //reading revision redraws the row after any change
                            val status = remember(revision, mods, version) {
                                NickOptimizer.status(module, version, mods)
                            }
                            ModuleRow(
                                module = module,
                                status = status,
                                enabled = busy == null,
                                onToggle = { on ->
                                    run(module.title) { NickOptimizer.setEnabled(context, module, version, on) }
                                },
                                onSettings = { settingsFor = module }
                            )
                        }
                    }
                }
            }
        }
    }

    settingsFor?.let { ModuleSettings(it) { settingsFor = null } }

    confirmPreset?.let { preset ->
        val lines = remember(preset, mods) { NickOptimizer.preview(preset, version) }
        AlertDialog(
            onDismissRequest = { confirmPreset = null },
            title = { Text("Apply ${preset.name}?") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
                    item { Text("+ turn on   = already on   \u00d7 skipped", style = MaterialTheme.typography.labelSmall) }
                    items(lines) { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                TextButton(onClick = { confirmPreset = null; applyPreset(preset) }) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { confirmPreset = null }) { Text("Cancel") } }
        )
    }

    editPreset?.let { preset -> PresetEditor(preset) { editPreset = null } }

    message?.let { text ->
        AlertDialog(
            onDismissRequest = { message = null },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                    items(text.lines()) { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = { TextButton(onClick = { message = null }) { Text("OK") } }
        )
    }
}

@Composable
private fun ModuleRow(
    module: NickModule,
    status: Status,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onSettings: () -> Unit
) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)) {
        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(module.title, style = MaterialTheme.typography.titleSmall)
                Text(module.description, style = MaterialTheme.typography.bodySmall)
                Text(
                    "Impact: ${module.impact.label}  \u2022  ${status.label}" +
                        (status.blocked?.let { "  \u2022  $it" } ?: ""),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (status.blocked == null) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.error
                )
            }
            TextButton(onClick = onSettings) { Text("Settings") }
            Switch(
                checked = status.on,
                enabled = enabled && (status.on || status.blocked == null),
                onCheckedChange = onToggle
            )
        }
    }
}

@Composable
private fun ModuleSettings(module: NickModule, onDismiss: () -> Unit) {
    val spec = module.level
    var level by remember { mutableStateOf(NickOptimizer.level(module).toFloat()) }
    var ggText by remember { mutableStateOf(GameUiSettings.hudGgText.getValue()) }
    var opacity by remember { mutableStateOf(GameUiSettings.hudOpacity.getValue().toFloat()) }
    var scale by remember { mutableStateOf(GameUiSettings.hudScale.getValue().toFloat()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(module.title) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                item {
                    Column {
                        if (spec != null) {
                            Text("${spec.label}: ${level.roundToInt()}")
                            Slider(
                                value = level,
                                onValueChange = { level = it },
                                valueRange = spec.range.first.toFloat()..spec.range.last.toFloat()
                            )
                        }
                        when (val kind = module.kind) {
                            is Kind.Options -> Text("Changes in options.txt: " + kind.keys.joinToString { it.key })
                            is Kind.Mod -> {
                                Text("Modrinth project: ${kind.main.slug}")
                                kind.warning?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                            }
                            is Kind.Flag -> {
                                Text("Drag it in game to move it.")
                                Text("HUD background: ${opacity.roundToInt()}%")
                                Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0f..90f)
                                Text("HUD size: ${scale.roundToInt()}%")
                                Slider(value = scale, onValueChange = { scale = it }, valueRange = 70f..180f)
                                if (module.id == "auto_gg") {
                                    OutlinedTextField(
                                        value = ggText,
                                        onValueChange = { ggText = it.take(100) },
                                        singleLine = true,
                                        label = { Text("Message") }
                                    )
                                }
                            }
                            is Kind.Unavailable -> Text(kind.reason)
                            is Kind.Tweak -> Text("Your previous value is restored when turned off.")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (spec != null) NickOptimizer.setLevel(module, level.roundToInt())
                if (module.kind is Kind.Flag) {
                    GameUiSettings.hudOpacity.save(opacity.roundToInt())
                    GameUiSettings.hudScale.save(scale.roundToInt())
                    GameUiSettings.hudGgText.save(ggText)
                }
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = {
                if (spec != null) level = spec.default.toFloat()
                ggText = "gg"
                opacity = 45f
                scale = 100f
            }) { Text("Default") }
        }
    )
}

@Composable
private fun PresetList(
    version: Version?,
    enabled: Boolean,
    onApply: (NickPreset) -> Unit,
    onCustomize: (NickPreset) -> Unit
) {
    val context = LocalContext.current
    val revision = NickOptimizer.revision
    val presets = remember(revision) { NickOptimizer.presets() }
    val recommended = remember { NickOptimizer.recommendedPreset(context).id }
    val selected = remember(revision) { LauncherSettings.nickOptPreset.getValue() }
    var confirm by remember { mutableStateOf(LauncherSettings.nickOptConfirm.getValue()) }
    var name by remember { mutableStateOf("") }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(presets, key = { it.id }) { preset ->
            val builtIn = NickPresets.builtIn.any { it.id == preset.id }
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = if (preset.id == selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    Text(
                        preset.name +
                            (if (preset.id == recommended) "  \u2605 Recommended for this phone" else "") +
                            (if (preset.id == selected) "  \u2713 Selected" else ""),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(preset.description, style = MaterialTheme.typography.bodySmall)
                    Text(preset.info, style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(enabled = enabled, onClick = { onApply(preset) }) { Text("Apply") }
                        TextButton(onClick = { onCustomize(preset) }) { Text("Customize") }
                        TextButton(onClick = { NickOptimizer.removePreset(preset.id) }) {
                            Text(if (builtIn) "Reset" else "Delete")
                        }
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    modifier = Modifier.weight(1f),
                    value = name,
                    onValueChange = { name = it.take(30) },
                    singleLine = true,
                    label = { Text("Name for my preset") }
                )
                TextButton(
                    enabled = name.isNotBlank() && NickPresets.builtIn.none { it.id == name.trim() },
                    onClick = {
                        NickOptimizer.savePreset(name.trim(), NickOptimizer.currentSelection(version))
                        name = ""
                    }
                ) { Text("Save current") }
            }
        }
        item {
            Row(
                modifier = Modifier.clickable {
                    confirm = !confirm
                    LauncherSettings.nickOptConfirm.save(confirm)
                },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = confirm, onCheckedChange = null)
                Text("  Show changes and ask before applying")
            }
        }
    }
}

@Composable
private fun PresetEditor(preset: NickPreset, onDismiss: () -> Unit) {
    val chosen = remember(preset.id) {
        mutableStateMapOf<String, Int>().also { it.putAll(preset.modules) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Customize ${preset.name}") },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                items(NickModules.all.filter { it.kind !is Kind.Unavailable }, key = { it.id }) { module ->
                    val on = module.id in chosen
                    fun toggle() {
                        if (on) chosen.remove(module.id)
                        else chosen[module.id] = module.level?.default ?: 0
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { toggle() }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = on, onCheckedChange = null)
                        Text("  ${module.title}")
                    }
                    val spec = module.level
                    if (on && spec != null) {
                        val value = chosen[module.id] ?: spec.default
                        Text("${spec.label}: $value", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = value.toFloat(),
                            onValueChange = { chosen[module.id] = it.roundToInt() },
                            valueRange = spec.range.first.toFloat()..spec.range.last.toFloat()
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                NickOptimizer.savePreset(preset.id, chosen.toMap())
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
