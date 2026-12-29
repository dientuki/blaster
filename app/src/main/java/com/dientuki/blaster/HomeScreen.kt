package com.dientuki.blaster

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val EDGE = 12.dp
private val TILE_HEIGHT = 52.dp
private val TILE_GAP = 8.dp
private const val TILE_ROWS = 2

// Spec 002, REQ-58
// Spec 019, REQ-13 NFR-2 NFR-3
@Composable
fun HomeScreen(
    randomAlbums: List<String>,
    mixes: MixSet?,
    refreshes: Int,
    onRefresh: () -> Unit,
    navigate: (Route, String) -> Unit,
    play: (List<Song>, Song) -> Unit,
    playAlbum: (List<Song>, Song) -> Unit,
    shuffleAlbum: (List<Song>) -> Unit,
) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val loaded by app.library.collectAsStateWithLifecycle()
    val heard by app.history.paths.collectAsStateWithLifecycle()
    val chosen by app.homeChoice.current.collectAsStateWithLifecycle()
    val notices = remember { SnackbarHostState() }
    val pickFolder = rememberFolderPicker(app, notices)
    val favorites by app.favorites.paths.collectAsStateWithLifecycle()
    val playlists by app.playlists.all.collectAsStateWithLifecycle()
    val scroll = rememberScrollState()
    val library = loaded
    val sections = chosen
    var titleHeight by remember { mutableStateOf(0) }
    // Spec 023, NFR-2
    val bare = library == null || library.tracks.isEmpty() || sections == null
    val title: @Composable () -> Unit = {
        Box(Modifier.onSizeChanged { titleHeight = it.height }) { TitleBar(stringResource(R.string.nav_home)) }
    }

    // Spec 002, REQ-78
    RefreshBox(onRefresh, Modifier.fillMaxSize()) {
        if (bare) {
            val pulled = rememberScrollableState { 0f }
            Column(Modifier.fillMaxSize().scrollable(pulled, Orientation.Vertical)) {
                title()
                if (library != null && library.tracks.isEmpty()) EmptyLibrary(app, onAdd = { pickFolder(null) })
            }
        } else {
            val played = remember(library, heard) { library.recentlyPlayed(heard.orEmpty()) }
            val added = remember(library) { library.recentlyAdded() }
            val random = remember(library, randomAlbums) { randomAlbums.mapNotNull(library::album) }
            val resources = LocalResources.current
            val cards = remember(library, mixes, resources) { library.mixCards(mixes, resources) }
            DeleteUnusedPictures(app, library, favorites, playlists, mixes, cards)
            val showAlbumOptions = rememberAlbumOptions(navigate, playAlbum, shuffleAlbum)
            val showMixOptions = rememberMixOptions(play)

            Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                title()
                // Spec 023, REQ-1 REQ-2 REQ-5
                sections.shown.forEach { section ->
                    key(section) {
                        when (section) {
                            // Spec 019, REQ-1 REQ-12
                            HomeSection.RecentlyPlayed -> if (played.isNotEmpty()) {
                                Section(section.title) { Tiles(played, navigate, play) }
                            }
                            // Spec 016, REQ-1 REQ-3
                            // Spec 039, NFR-2
                            HomeSection.ForYou -> if (cards.isNotEmpty()) {
                                Section(section.title) {
                                    key(mixes?.madeAt) {
                                        MixRow(cards, CARD, EDGE, { play(it.songs, it.songs.first()) }, showMixOptions)
                                    }
                                }
                            }
                            HomeSection.RecentlyAdded -> if (added.isNotEmpty()) {
                                Section(section.title) { Albums(added, navigate, showAlbumOptions) }
                            }
                            HomeSection.Random -> if (random.isNotEmpty()) {
                                Section(section.title) { key(refreshes) { Albums(random, navigate, showAlbumOptions) } }
                            }
                        }
                    }
                }
            }
        }
        // Spec 039, REQ-8 NFR-2
        val underTitle = Modifier.offset { IntOffset(0, (titleHeight - if (bare) 0 else scroll.value).coerceAtLeast(0)) }
        ScanBar(app.scanner, underTitle)
        SnackbarHost(notices, Modifier.align(Alignment.BottomCenter))
    }
}

// Spec 036, NFR-6
@Composable
private fun DeleteUnusedPictures(
    app: BlasterApplication,
    library: Library,
    favorites: List<String>?,
    playlists: List<Playlist>?,
    mixes: MixSet?,
    cards: List<MixCard>,
) {
    LaunchedEffect(library, favorites, playlists, mixes) {
        if (favorites == null || playlists == null || mixes == null) return@LaunchedEffect
        val used = withContext(Dispatchers.Default) {
            val lists = listOf(favorites) + playlists.map { it.paths }
            lists.map { paths -> firstCovers(paths.asSequence().map { library.songAt(it) }) } + cards.map { it.covers }
        }
        app.savedCovers.deleteUnused(used)
    }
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
