package com.movtery.zalithlauncher.ui.theme.nick

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.setting.unit.floatRange
import com.movtery.zalithlauncher.viewmodel.LocalBackgroundViewModel
import kotlinx.coroutines.launch

private val accents = listOf(
    Color(0xFF6EE7B7), Color(0xFF7DD3FC), Color(0xFFC084FC), Color(0xFFF472B6),
    Color(0xFFFF6B6B), Color(0xFFFFA94D), Color(0xFFFFD43B)
)

@Composable
fun NickThemeGallery(onDismiss: () -> Unit) {
    var preview by remember { mutableStateOf<NickTheme?>(null) }

    Dialog(
        onDismissRequest = { if (preview != null) preview = null else onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
        ) {
            val previewing = preview
            if (previewing != null) {
                ThemePreview(
                    theme = previewing,
                    onApply = {
                        NickThemes.apply(previewing)
                        preview = null
                    },
                    onBack = { preview = null }
                )
            } else {
                Row(modifier = Modifier.padding(12.dp)) {
                    ThemeGrid(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onPreview = { preview = it }
                    )
                    ThemeSettings(
                        modifier = Modifier.width(250.dp).fillMaxHeight().padding(start = 12.dp),
                        onDismiss = onDismiss
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeGrid(modifier: Modifier, onPreview: (NickTheme) -> Unit) {
    val active = NickThemes.active
    val saved = NickThemes.saved()

    LazyVerticalGrid(
        modifier = modifier,
        columns = GridCells.Adaptive(150.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(NickTheme.entries) { theme ->
            Surface(
                onClick = { onPreview(theme) },
                shape = MaterialTheme.shapes.large,
                border = if (theme == active) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
            ) {
                Column {
                    val image = rememberThemeImage(theme.background, sample = 4)
                    Box(modifier = Modifier.fillMaxWidth().height(72.dp)) {
                        if (image != null) {
                            Image(
                                modifier = Modifier.fillMaxSize(),
                                bitmap = image,
                                contentDescription = null,
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(theme.primary))
                        Text("${theme.emoji} ${theme.title}", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }
        if (saved.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(stringResource(R.string.nick_theme_saved), style = MaterialTheme.typography.titleSmall)
            }
            items(saved, span = { GridItemSpan(maxLineSpan) }) { custom ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { NickThemes.applySaved(custom) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = "\u2665 ${custom.name}  \u00B7  ${custom.base.title}"
                    )
                    TextButton(onClick = { NickThemes.delete(custom) }) {
                        Text(stringResource(R.string.nick_theme_delete))
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreview(theme: NickTheme, onApply: () -> Unit, onBack: () -> Unit) {
    val scheme = nickScheme(theme, 0)
    //the preview wears the previewed colours without saving anything
    MaterialTheme(colorScheme = scheme) {
        Box(modifier = Modifier.fillMaxSize()) {
            NickThemeBackground(theme, blur = 0)
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                shape = MaterialTheme.shapes.extraLarge,
                color = scheme.surface.copy(alpha = 0.75f),
                contentColor = scheme.onSurface
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("${theme.emoji} ${theme.title}", style = MaterialTheme.typography.headlineSmall)
                    Text(theme.tagline, textAlign = TextAlign.Center)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TextButton(onClick = onBack) { Text(stringResource(R.string.nick_theme_back)) }
                        Button(onClick = onApply) { Text(stringResource(R.string.nick_theme_apply)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(label: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(modifier = Modifier.weight(1f), text = stringResource(label), style = MaterialTheme.typography.labelLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ThemeSettings(modifier: Modifier, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val backgroundViewModel = LocalBackgroundViewModel.current
    var name by remember { mutableStateOf("") }
    var showDates by remember { mutableStateOf(false) }
    val active = NickThemes.active

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { backgroundViewModel?.import(context, uri) }
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Button(modifier = Modifier.fillMaxWidth(), onClick = onDismiss) {
            Text(stringResource(R.string.nick_theme_done))
        }
        SwitchRow(R.string.nick_theme_auto, LauncherSettings.nickAutoSeason.state) {
            LauncherSettings.nickAutoSeason.save(it)
        }
        SwitchRow(R.string.nick_theme_effects, LauncherSettings.launcherFestivalEffects.state) {
            LauncherSettings.launcherFestivalEffects.save(it)
        }

        Text(stringResource(R.string.nick_theme_transparency), style = MaterialTheme.typography.labelMedium)
        Slider(
            value = LauncherSettings.launcherBackgroundOpacity.state.toFloat(),
            valueRange = LauncherSettings.launcherBackgroundOpacity.floatRange,
            onValueChange = { LauncherSettings.launcherBackgroundOpacity.updateState(it.toInt()) },
            onValueChangeFinished = {
                LauncherSettings.launcherBackgroundOpacity.save(LauncherSettings.launcherBackgroundOpacity.getValue())
            }
        )
        Text(stringResource(R.string.nick_theme_blur), style = MaterialTheme.typography.labelMedium)
        Slider(
            value = LauncherSettings.backgroundBlur.state.toFloat(),
            valueRange = LauncherSettings.backgroundBlur.floatRange,
            onValueChange = { LauncherSettings.backgroundBlur.updateState(it.toInt()) },
            onValueChangeFinished = { LauncherSettings.backgroundBlur.save(LauncherSettings.backgroundBlur.getValue()) }
        )

        Text(stringResource(R.string.nick_theme_accent), style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { LauncherSettings.nickAccent.save(0) }) {
                Text(stringResource(R.string.nick_theme_accent_auto))
            }
            accents.forEach { color ->
                Box(
                    modifier = Modifier.size(28.dp).clip(CircleShape).background(color)
                        .clickable { LauncherSettings.nickAccent.save(color.toArgb()) }
                )
            }
        }

        TextButton(onClick = { picker.launch(arrayOf("image/*", "video/*")) }) {
            Text(stringResource(R.string.nick_theme_wallpaper))
        }
        if (backgroundViewModel?.isValid == true) {
            TextButton(onClick = { scope.launch { backgroundViewModel.delete() } }) {
                Text(stringResource(R.string.nick_theme_wallpaper_reset))
            }
        }
        TextButton(onClick = {
            NickThemes.apply(NickTheme.DEFAULT)
            scope.launch { backgroundViewModel?.delete() }
        }) {
            Text(stringResource(R.string.nick_theme_default))
        }

        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = name,
            onValueChange = { name = it },
            singleLine = true,
            label = { Text(stringResource(R.string.nick_theme_name)) }
        )
        TextButton(onClick = {
            NickThemes.saveCurrent(name, active)
            name = ""
        }) {
            Text(stringResource(R.string.nick_theme_save))
        }

        TextButton(onClick = { showDates = !showDates }) {
            Text(stringResource(R.string.nick_theme_dates))
        }
        if (showDates) {
            Text(stringResource(R.string.nick_theme_dates_hint), style = MaterialTheme.typography.labelSmall)
            NickTheme.entries.filter { it != NickTheme.DEFAULT }.forEach { DateRange(it) }
        }
    }
}

@Composable
private fun DateRange(theme: NickTheme) {
    var value by remember { mutableStateOf(NickThemes.range(theme)) }
    OutlinedTextField(
        modifier = Modifier.fillMaxWidth(),
        value = value,
        onValueChange = {
            value = it
            //saved once it reads as a full range, or cleared to go back to the default
            if (it.isBlank() || NickThemes.parse(it) != null) NickThemes.saveRange(theme, it)
        },
        singleLine = true,
        isError = value.isNotBlank() && NickThemes.parse(value) == null,
        label = { Text("${theme.emoji} ${theme.title}") }
    )
}
