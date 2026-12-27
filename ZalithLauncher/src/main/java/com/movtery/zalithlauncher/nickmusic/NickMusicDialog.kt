package com.movtery.zalithlauncher.nickmusic

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import com.movtery.zalithlauncher.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class MusicTab(val label: Int) {
    ONLINE(R.string.nick_music_online),
    SONGS(R.string.nick_music_songs),
    FAVORITES(R.string.nick_music_favorites),
    PLAYLISTS(R.string.nick_music_playlists),
    RECENT(R.string.nick_music_recent),
    RADIO(R.string.nick_music_radio)
}

@Composable
fun NickMusicDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by rememberSaveable { mutableStateOf(MusicTab.ONLINE) }

    LaunchedEffect(Unit) {
        NickLibrary.load(context)
        NickMusic.connect(context)
    }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        scope.launch {
            val added = withContext(Dispatchers.IO) { NickLibrary.read(context, uris) }
            NickLibrary.add(context, added)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
        ) {
            Row(modifier = Modifier.padding(12.dp)) {
                NowPlaying(modifier = Modifier.width(200.dp).fillMaxHeight())

                Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MusicTab.entries.forEach {
                                FilterChip(
                                    selected = tab == it,
                                    onClick = { tab = it },
                                    label = { Text(stringResource(it.label)) }
                                )
                            }
                        }
                        TextButton(onClick = onDismiss) {
                            Text(stringResource(R.string.nick_music_close))
                        }
                    }

                    when (tab) {
                        MusicTab.ONLINE -> Online()
                        MusicTab.RECENT -> TrackList(
                            tracks = remember(NickMusic.currentUri) { NickHistory.songs(context) },
                            empty = R.string.nick_music_no_recent
                        )
                        MusicTab.SONGS -> {
                            var filter by rememberSaveable { mutableStateOf("") }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    modifier = Modifier.weight(1f),
                                    value = filter,
                                    onValueChange = { filter = it },
                                    singleLine = true,
                                    label = { Text(stringResource(R.string.nick_music_search)) }
                                )
                                TextButton(onClick = { picker.launch(arrayOf("audio/*")) }) {
                                    Text(stringResource(R.string.nick_music_add))
                                }
                            }
                            TrackList(
                                tracks = NickLibrary.tracks.filter {
                                    !it.radio && "${it.title} ${it.artist}".contains(filter.trim(), ignoreCase = true)
                                },
                                empty = R.string.nick_music_empty,
                                onRemove = { NickLibrary.remove(context, it.uri) }
                            )
                        }
                        MusicTab.FAVORITES -> TrackList(
                            tracks = NickLibrary.tracks.filter { it.favorite },
                            empty = R.string.nick_music_no_favorites
                        )
                        MusicTab.PLAYLISTS -> Playlists()
                        MusicTab.RADIO -> Radio()
                    }
                }
            }
        }
    }
}

@Composable
private fun NowPlaying(modifier: Modifier) {
    val context = LocalContext.current
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        NickArtwork(96.dp)
        Text(
            text = NickMusic.title.ifEmpty { stringResource(R.string.nick_music_nothing) },
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = NickMusic.artist,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (NickMusic.failed) {
            Text(
                text = stringResource(R.string.nick_music_error),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        Row {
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
        }
        Row {
            NickIconButton(R.drawable.ic_shuffle, R.string.nick_music_shuffle, NickMusic.shuffle) {
                NickMusic.toggleShuffle(context)
            }
            NickIconButton(
                if (NickMusic.repeatMode == Player.REPEAT_MODE_ONE) R.drawable.ic_repeat_one
                else R.drawable.ic_repeat,
                R.string.nick_music_repeat,
                NickMusic.repeatMode != Player.REPEAT_MODE_OFF
            ) {
                NickMusic.cycleRepeat(context)
            }
        }
        NickPlaying.Watch()
        NickLyricLine()
        var showLyrics by remember { mutableStateOf(false) }
        TextButton(onClick = { showLyrics = true }) { Text("Lyrics") }
        if (showLyrics) NickLyricsDialog { showLyrics = false }
        Text(stringResource(R.string.nick_music_volume), style = MaterialTheme.typography.labelSmall)
        Slider(
            value = NickMusic.volume,
            onValueChange = { NickMusic.changeVolume(context, it) }
        )
    }
}

@Composable
private fun TrackList(
    tracks: List<NickTrack>,
    empty: Int,
    onRemove: ((NickTrack) -> Unit)? = null
) {
    if (tracks.isEmpty()) {
        Text(modifier = Modifier.padding(8.dp), text = stringResource(empty))
        return
    }
    val context = LocalContext.current
    LazyColumn(modifier = Modifier.fillMaxWidth()) {
        items(tracks) { track ->
            TrackRow(
                track = track,
                onPlay = { NickMusic.play(context, tracks, tracks.indexOf(track)) },
                onRemove = onRemove?.let { remove -> { remove(track) } }
            )
        }
    }
}

@Composable
private fun TrackRow(track: NickTrack, onPlay: () -> Unit, onRemove: (() -> Unit)?) {
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onPlay),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (track.art.startsWith("http")) {
            AsyncImage(
                modifier = Modifier.padding(end = 8.dp).size(40.dp),
                model = track.art,
                contentDescription = null
            )
        }
        Column(modifier = Modifier.weight(1f).padding(vertical = 6.dp)) {
            Text(
                text = track.title,
                color = if (track.uri == NickMusic.currentUri) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (track.artist.isNotEmpty()) {
                Text(text = track.artist, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }
        TextButton(onClick = { NickLibrary.toggleFavorite(context, track) }) {
            Text(if (NickLibrary.isFavorite(track.uri)) "\u2665" else "\u2661")
        }
        if (NickLibrary.playlists.isNotEmpty() && !track.radio) {
            Box {
                NickIconButton(R.drawable.ic_add, R.string.nick_music_add_to_playlist) { menu = true }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    NickLibrary.playlists.keys.sorted().forEach { name ->
                        DropdownMenuItem(
                            text = { Text(name) },
                            onClick = {
                                NickLibrary.addToPlaylist(context, name, track)
                                menu = false
                            }
                        )
                    }
                }
            }
        }
        if (onRemove != null) {
            NickIconButton(R.drawable.ic_close, R.string.nick_music_remove, onClick = onRemove)
        }
    }
}

@Composable
private fun Playlists() {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var openName by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = openName?.takeIf { it in NickLibrary.playlists }

    if (selected == null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                modifier = Modifier.weight(1f),
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text(stringResource(R.string.nick_music_playlist_name)) }
            )
            TextButton(onClick = {
                NickLibrary.createPlaylist(context, name)
                name = ""
            }) {
                Text(stringResource(R.string.nick_music_create))
            }
        }
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(NickLibrary.playlists.keys.sorted()) { playlist ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { openName = playlist },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        modifier = Modifier.weight(1f).padding(vertical = 12.dp),
                        text = "$playlist (${NickLibrary.playlistTracks(playlist).size})"
                    )
                    NickIconButton(R.drawable.ic_close, R.string.nick_music_remove) {
                        NickLibrary.deletePlaylist(context, playlist)
                    }
                }
            }
        }
    } else {
        TextButton(onClick = { openName = null }) {
            Text("\u2190 $selected")
        }
        TrackList(
            tracks = NickLibrary.playlistTracks(selected),
            empty = R.string.nick_music_playlist_empty,
            onRemove = { NickLibrary.removeFromPlaylist(context, selected, it.uri) }
        )
    }
}

/** Searches Audius while the user types; with nothing typed it shows what is trending. */
@Composable
private fun Online() {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<NickTrack>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    val recent = remember(results) { NickHistory.searches(context) }

    LaunchedEffect(query, attempt) {
        //waits for a pause in typing, and a newer search cancels this one
        delay(500)
        loading = true
        error = null
        try {
            results = NickAudius.search(query)
            NickHistory.addSearch(context, query)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            results = emptyList()
            error = e.message ?: e.javaClass.simpleName
        }
        loading = false
    }

    LazyColumn(modifier = Modifier.fillMaxWidth()) {
        item {
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                label = { Text(stringResource(R.string.nick_music_online_hint)) }
            )
        }
        if (query.isBlank() && recent.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    recent.forEach {
                        FilterChip(selected = false, onClick = { query = it }, label = { Text(it) })
                    }
                }
            }
        }
        if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(8.dp)) }
        error?.let {
            item {
                Text(stringResource(R.string.nick_music_online_failed) + " ($it)")
                TextButton(onClick = { attempt++ }) { Text(stringResource(R.string.nick_music_search)) }
            }
        }
        if (!loading && error == null && results.isEmpty()) {
            item { Text(stringResource(R.string.nick_music_no_results)) }
        }
        items(results) { song ->
            TrackRow(
                track = song,
                onPlay = { NickMusic.play(context, results, results.indexOf(song)) },
                onRemove = null
            )
        }
    }
}

private val radioCountries = listOf(
    "" to "World", "PH" to "Philippines", "US" to "USA", "GB" to "UK", "JP" to "Japan",
    "KR" to "Korea", "ID" to "Indonesia", "IN" to "India", "BR" to "Brazil", "ES" to "Spain"
)
private val radioGenres = listOf("", "pop", "rock", "hiphop", "jazz", "classical", "electronic", "news")

@Composable
private fun Radio() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var country by rememberSaveable { mutableStateOf("PH") }
    var genre by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<NickTrack>>(emptyList()) }
    var status by remember { mutableStateOf<Int?>(R.string.nick_music_radio_hint) }

    //one scrolling list, so results stay reachable on short landscape screens
    LazyColumn(modifier = Modifier.fillMaxWidth()) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    modifier = Modifier.weight(1f),
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.nick_music_station_name)) }
                )
                TextButton(onClick = {
                    status = R.string.nick_music_searching
                    results = emptyList()
                    scope.launch {
                        runCatching { NickRadio.search(name, country, genre) }
                            .onSuccess {
                                results = it
                                status = if (it.isEmpty()) R.string.nick_music_no_results else null
                            }
                            .onFailure { status = R.string.nick_music_radio_failed }
                    }
                }) {
                    Text(stringResource(R.string.nick_music_search))
                }
            }
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                radioCountries.forEach { (code, label) ->
                    FilterChip(selected = country == code, onClick = { country = code }, label = { Text(label) })
                }
            }
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                radioGenres.forEach { tag ->
                    FilterChip(
                        selected = genre == tag,
                        onClick = { genre = tag },
                        label = { Text(tag.ifEmpty { "any" }) }
                    )
                }
            }
        }
        status?.let { item { Text(modifier = Modifier.padding(8.dp), text = stringResource(it)) } }
        items(results) { station ->
            TrackRow(
                track = station,
                onPlay = { NickMusic.play(context, results, results.indexOf(station)) },
                onRemove = null
            )
        }
    }
}
