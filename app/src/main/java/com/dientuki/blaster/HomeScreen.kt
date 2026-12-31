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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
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
    playlistOrder: List<String>?,
    refreshes: Int,
    onRefresh: () -> Unit,
    navigate: (Route, String) -> Unit,
    play: PlayQueue,
    playAlbum: (List<Song>, Song) -> Unit,
    shuffleAlbum: (List<Song>) -> Unit,
    playPlaylist: (PlaylistRef, List<Song>, Song) -> Unit,
    shufflePlaylist: (PlaylistRef, List<Song>) -> Unit,
) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val loaded by app.library.collectAsStateWithLifecycle()
    val heard by app.history.paths.collectAsStateWithLifecycle()
    val chosen by app.homeChoice.current.collectAsStateWithLifecycle()
    val notices = remember { SnackbarHostState() }
    val pickFolder = rememberFolderPicker(app, notices)
    val favorites by app.favorites.paths.collectAsStateWithLifecycle()
    val playlists by app.playlists.all.collectAsStateWithLifecycle()
    val smart by app.smartPlaylists.all.collectAsStateWithLifecycle()
    // Spec 042, NFR-7
    val withPlaylists = chosen?.shown?.contains(HomeSection.Playlists) == true
    val found = if (withPlaylists) app.smartPlaylists.songs.collectAsStateWithLifecycle().value else null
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
            DeleteUnusedPictures(app, library, favorites, playlists, smart, found, mixes, cards)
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
                                Section(section.title) {
                                    Tiles(played, navigate) { songs, from -> play(songs, from, QueueName.History) }
                                }
                            }
                            // Spec 016, REQ-1 REQ-3
                            // Spec 039, NFR-2
                            HomeSection.ForYou -> if (cards.isNotEmpty()) {
                                Section(section.title) {
                                    key(mixes?.madeAt) {
                                        MixRow(cards, CARD, EDGE, { play(it.songs, it.songs.first(), it.name) }, showMixOptions)
                                    }
                                }
                            }
                            HomeSection.RecentlyAdded -> if (added.isNotEmpty()) {
                                Section(section.title) { Albums(added, navigate, showAlbumOptions) }
                            }
                            HomeSection.Random -> if (random.isNotEmpty()) {
                                Section(section.title) { key(refreshes) { Albums(random, navigate, showAlbumOptions) } }
                            }
                            // Spec 042, REQ-18 REQ-19
                            HomeSection.Playlists -> HomePlaylistRow(
                                library,
                                playlistOrder,
                                favorites,
                                playlists,
                                smart,
                                found,
                                navigate,
                                playPlaylist,
                                shufflePlaylist,
                            )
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
    smart: List<SmartPlaylist>?,
    found: Map<Long, List<Song>?>?,
    mixes: MixSet?,
    cards: List<MixCard>,
) {
    LaunchedEffect(library, favorites, playlists, smart, found, mixes) {
        if (favorites == null || playlists == null || smart == null || mixes == null) return@LaunchedEffect
        // Spec 042, REQ-8
        val worked = smart.map { found?.get(it.id) }
        if (worked.any { it == null }) return@LaunchedEffect
        val used = withContext(Dispatchers.Default) {
            val lists = listOf(favorites) + playlists.map { it.paths } + worked.map { songs -> songs!!.map { it.path } }
            lists.map { paths -> firstCovers(paths.asSequence().map { library.songAt(it) }) } + cards.map { it.covers }
        }
        app.savedCovers.deleteUnused(used)
    }
}

// Spec 002, REQ-58
// Spec 042, REQ-18 REQ-19 REQ-21 REQ-23 REQ-24 REQ-25 REQ-27
@Composable
private fun HomePlaylistRow(
    library: Library,
    order: List<String>?,
    favorites: List<String>?,
    playlists: List<Playlist>?,
    smart: List<SmartPlaylist>?,
    found: Map<Long, List<Song>?>?,
    navigate: (Route, String) -> Unit,
    play: (PlaylistRef, List<Song>, Song) -> Unit,
    shuffle: (PlaylistRef, List<Song>) -> Unit,
) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    var renaming by rememberSaveable { mutableStateOf<String?>(null) }
    val options = rememberPlaylistOptions(
        play = play,
        shuffle = shuffle,
        loaded = true,
        rename = { renaming = it.ref.saved() },
        editRules = { navigate(Route.SmartRules, RulesFor.edit(it.ref.id)) },
    )
    if (order == null || favorites == null || playlists == null || smart == null) return
    if (smart.isNotEmpty() && found == null) return
    val favoritesName = stringResource(R.string.playlist_favorites)
    val rows = remember(playlists, smart, found, favorites) {
        listOf(PlaylistRow(PlaylistRef.favorites, favoritesName, favorites)) + playlistRows(playlists, smart, found)
    }
    val byRef = remember(rows) { rows.associateBy { it.ref } }
    val shown = remember(order, byRef) {
        onHome(order.map(PlaylistRef::from), byRef.mapValues { it.value.paths?.size }).map(byRef::getValue)
    }
    if (shown.isEmpty()) return
    val covers = remember(shown, library) {
        shown.map { row -> firstCovers(row.paths.orEmpty().asSequence().map { library.songAt(it) }) }
    }
    Section(R.string.nav_playlists) {
        val list = rememberLazyListState()
        SavePictures(list, covers) { covers }
        LazyRow(
            state = list,
            contentPadding = PaddingValues(horizontal = EDGE),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            itemsIndexed(shown, key = { _, row -> row.ref.saved() }) { at, row ->
                val count = row.paths?.size
                val open = { options(ChosenPlaylist(row.ref, row.name, row.paths)) }
                Box(Modifier.width(CARD)) {
                    CoverEntry(
                        cover = null,
                        covers = covers[at],
                        heart = 48.dp.takeIf { row.ref.kind == PlaylistKind.Favorites },
                        mark = markOf(row.ref.kind),
                        title = row.name,
                        subtitle = count?.let { pluralStringResource(R.plurals.song_count, it, it) }.orEmpty(),
                        asGrid = true,
                        onOptions = open,
                    ) {
                        when (row.ref.kind) {
                            PlaylistKind.Favorites -> navigate(Route.Favorites, "")
                            PlaylistKind.Manual -> navigate(Route.Playlist, row.ref.id.toString())
                            PlaylistKind.Smart -> navigate(Route.SmartPlaylist, row.ref.id.toString())
                        }
                    }
                }
            }
        }
    }
    byRef[renaming?.let(PlaylistRef::from)]?.let { row ->
        RenamePlaylistDialog(
            ref = row.ref,
            name = row.name,
            onRename = {
                renaming = null
                if (row.ref.kind == PlaylistKind.Smart) {
                    app.smartPlaylists.rename(row.ref.id, it)
                } else {
                    app.playlists.rename(row.ref.id, it)
                }
            },
            onDismiss = { renaming = null },
        )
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
                    missing = R.drawable.cover_missing_album,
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
