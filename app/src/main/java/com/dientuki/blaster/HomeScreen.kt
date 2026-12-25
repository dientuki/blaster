package com.dientuki.blaster

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private val EDGE = 20.dp
private val CARD = 150.dp
private val TILE_HEIGHT = 52.dp
private val TILE_GAP = 8.dp
private const val TILE_ROWS = 2

// Spec 002, REQ-58
// Spec 019, REQ-13 NFR-2 NFR-3
@Composable
fun HomeScreen(
    randomAlbums: List<String>,
    navigate: (Route, String) -> Unit,
    play: (List<Song>, Song) -> Unit,
    playAlbum: (List<Song>, Song) -> Unit,
) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val loaded by app.library.collectAsStateWithLifecycle()
    val heard by app.history.paths.collectAsStateWithLifecycle()
    val notices = remember { SnackbarHostState() }
    val pickFolder = rememberFolderPicker(app, notices)
    val scroll = rememberScrollState()
    val library = loaded

    Box(Modifier.fillMaxSize()) {
        if (library == null || library.tracks.isEmpty()) {
            Column(Modifier.fillMaxSize()) {
                AppTitle()
                if (library != null) EmptyLibrary(app, onAdd = { pickFolder(null) })
            }
        } else {
            val played = remember(library, heard) { library.recentlyPlayed(heard.orEmpty()) }
            val added = remember(library) { library.recentlyAdded() }
            val random = remember(library, randomAlbums) { randomAlbums.mapNotNull(library::album) }
            val showAlbumOptions = rememberAlbumOptions(navigate, playAlbum)

            Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                AppTitle()
                // Spec 019, REQ-1 REQ-12
                if (played.isNotEmpty()) {
                    Section(R.string.home_recently_played) { Tiles(played, navigate, play) }
                }
                // Spec 019, REQ-14
                Section(R.string.home_for_you) { Mixes() }
                if (added.isNotEmpty()) {
                    Section(R.string.home_recently_added) { Albums(added, navigate, showAlbumOptions) }
                }
                if (random.isNotEmpty()) {
                    Section(R.string.home_random) { Albums(random, navigate, showAlbumOptions) }
                }
            }
        }
        SnackbarHost(notices, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun AppTitle() {
    Text(
        stringResource(R.string.app_name),
        modifier = Modifier.padding(start = EDGE, top = 16.dp, bottom = 8.dp),
        style = MaterialTheme.typography.headlineSmall,
    )
}

@Composable
private fun Section(title: Int, content: @Composable () -> Unit) {
    Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            stringResource(title),
            modifier = Modifier.padding(horizontal = EDGE),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
        )
        content()
    }
}

// Spec 019, REQ-3 REQ-11 NFR-1
@Composable
private fun Tiles(songs: List<Song>, navigate: (Route, String) -> Unit, play: (List<Song>, Song) -> Unit) {
    var chosen by remember { mutableStateOf<Pair<Song, List<Song>>?>(null) }
    chosen?.let { (song, row) -> SongSheet(song, { play(row, song) }, navigate, { chosen = null }) }

    val rows = songs.size.coerceAtMost(TILE_ROWS)
    LazyHorizontalGrid(
        rows = GridCells.Fixed(rows),
        modifier = Modifier.fillMaxWidth().height(TILE_HEIGHT * rows + TILE_GAP * (rows - 1)),
        contentPadding = PaddingValues(horizontal = EDGE),
        horizontalArrangement = Arrangement.spacedBy(TILE_GAP),
        verticalArrangement = Arrangement.spacedBy(TILE_GAP),
    ) {
        items(songs) { song ->
            val greyed = !song.available
            Row(
                modifier = Modifier
                    .width(200.dp)
                    .height(TILE_HEIGHT)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .greyedWhen(greyed)
                        .then(if (greyed) Modifier else Modifier.clickable { play(songs, song) })
                        .spokenAsUnavailable(greyed),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Cover(song.cover, Modifier.size(TILE_HEIGHT), radius = 0.dp, greyed = greyed)
                    TwoLines(song.title, joinedArtists(song), Modifier.weight(1f))
                }
                SongOptionsButton(song, size = 36.dp) {
                    if (song.available) chosen = song to songs
                }
            }
        }
    }
}

// Spec 019, REQ-10
@Composable
private fun Albums(albums: List<Album>, navigate: (Route, String) -> Unit, onOptions: (Album) -> Unit) {
    val separator = stringResource(R.string.detail_separator)
    LazyRow(contentPadding = PaddingValues(horizontal = EDGE), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        items(albums) { album ->
            Box(Modifier.width(CARD)) {
                CoverEntry(
                    cover = album.cover,
                    title = album.title,
                    subtitle = album.artists.joinToString(separator),
                    asGrid = true,
                    greyed = !album.available,
                    onOptions = { onOptions(album) },
                ) {
                    navigate(Route.AlbumDetail, album.id)
                }
            }
        }
    }
}

@Composable
private fun Mixes() {
    val resources = LocalResources.current
    var chosen by remember { mutableStateOf<MockEntry?>(null) }
    chosen?.let { entry -> MockOptions(entry) { chosen = null } }

    LazyRow(contentPadding = PaddingValues(horizontal = EDGE), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        items(mockMixes(resources)) { entry ->
            Column(Modifier.width(CARD), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(8.dp)).background(entry.color),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.ic_album), null, Modifier.size(56.dp), Color.White.copy(alpha = 0.7f))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TwoLines(entry.title, null, Modifier.weight(1f), titleLines = 2)
                    IconAction(
                        icon = R.drawable.ic_options,
                        description = stringResource(R.string.action_collection_options, entry.title),
                        size = 36.dp,
                        iconSize = 20.dp,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = { chosen = entry },
                    )
                }
            }
        }
    }
}

// Spec 002, REQ-21 REQ-58
@Composable
private fun MockOptions(entry: MockEntry, onDismiss: () -> Unit) {
    OptionsSheet(cover = null, title = entry.title, subtitle = "", onDismiss = onDismiss) {
        Option(R.drawable.ic_play, stringResource(R.string.option_play))
        Option(R.drawable.ic_play_next, stringResource(R.string.option_play_next))
        Option(R.drawable.ic_add_to_queue, stringResource(R.string.option_add_to_queue))
        Option(R.drawable.ic_add_to_playlist, stringResource(R.string.option_add_to_playlist))
    }
}
