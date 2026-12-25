package com.dientuki.blaster

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.roundToInt

private enum class Tab(val title: Int) {
    Artists(R.string.tab_artists),
    Albums(R.string.tab_albums),
    Genres(R.string.tab_genres),
    Tracks(R.string.tab_tracks),
}

// Spec 002, REQ-5 REQ-9 REQ-26
@Composable
fun LibraryScreen(
    navigate: (Route, String) -> Unit,
    play: (List<Song>, Song) -> Unit,
    shuffle: (List<Song>) -> Unit,
    playAlbum: (List<Song>, Song) -> Unit,
) {
    val library = LocalLibrary.current
    Browser(
        title = stringResource(R.string.app_name),
        tabs = Tab.entries,
        albums = library.albums,
        tracks = library.tracks,
        navigate = navigate,
        play = play,
        shuffle = shuffle,
        playAlbum = playAlbum,
    )
}

// Spec 002, REQ-27
@Composable
fun GenreScreen(
    genre: Group,
    onBack: () -> Unit,
    navigate: (Route, String) -> Unit,
    play: (List<Song>, Song) -> Unit,
    shuffle: (List<Song>) -> Unit,
    playAlbum: (List<Song>, Song) -> Unit,
) {
    Browser(
        title = genre.name,
        tabs = listOf(Tab.Albums, Tab.Tracks),
        albums = genre.albums,
        tracks = genre.songs,
        navigate = navigate,
        play = play,
        shuffle = shuffle,
        playAlbum = playAlbum,
        onBack = onBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Browser(
    title: String,
    tabs: List<Tab>,
    albums: List<Album>,
    tracks: List<Song>,
    navigate: (Route, String) -> Unit,
    play: (List<Song>, Song) -> Unit,
    shuffle: (List<Song>) -> Unit,
    playAlbum: (List<Song>, Song) -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val library = LocalLibrary.current
    val app = LocalContext.current.applicationContext as BlasterApplication
    val loaded by app.library.collectAsStateWithLifecycle()
    val empty = onBack == null && loaded?.tracks?.isEmpty() == true
    val notices = remember { SnackbarHostState() }
    val pickFolder = rememberFolderPicker(app, notices)
    var tab by rememberSaveable { mutableStateOf(tabs.first()) }
    val (asGrid, toggleGrid) = rememberGrid(if (onBack == null) GridView.Library else GridView.Genre)
    var refreshing by remember { mutableStateOf(false) }
    val refresh = rememberPullToRefreshState()
    LaunchedEffect(refreshing) {
        if (refreshing) {
            delay(1_000)
            refreshing = false
        }
    }
    val artistSections = remember(library) { library.artists.byInitial { it.name } }
    val albumSections = remember(albums) { albums.byInitial { it.title } }
    val genreSections = remember(library) { library.genres.byInitial { it.name } }
    val scroll = Tab.entries.map { rememberLazyGridState() }
    val state = scroll[tab.ordinal]
    val showAlbumOptions = rememberAlbumOptions(navigate, playAlbum)
    val showArtistOptions = rememberArtistOptions(play, shuffle)
    val headerState = rememberTopAppBarState()
    val header = TopAppBarDefaults.enterAlwaysScrollBehavior(
        state = headerState,
        canScroll = { headerState.heightOffset < 0f || state.canScrollForward || state.canScrollBackward },
    )

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().nestedScroll(header.nestedScrollConnection)) {
            Column(Modifier.collapsedBy(headerState)) {
                TitleBar(title, onBack) {
                    IconAction(R.drawable.ic_sort, stringResource(R.string.action_sort))
                    if (tab != Tab.Tracks) ViewToggle(asGrid, toggleGrid)
                    IconAction(R.drawable.ic_folder, stringResource(R.string.folders_title)) { navigate(Route.Folders, "") }
                }
                Tabs(tabs, tab) { tab = it }
            }
            if (onBack == null) ScanBar(app.scanner)
            // Spec 002, REQ-31
            PullToRefreshBox(
                isRefreshing = refreshing,
                onRefresh = {
                    refreshing = true
                    app.scanner.request()
                },
                state = refresh,
                indicator = {
                    PullToRefreshDefaults.Indicator(
                        state = refresh,
                        isRefreshing = refreshing,
                        modifier = Modifier.align(Alignment.TopCenter),
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                },
            ) {
                val separator = stringResource(R.string.detail_separator)
                if (empty) {
                    EmptyLibrary(app, onAdd = { pickFolder(null) })
                } else when (tab) {
                    Tab.Artists -> Catalog(artistSections, asGrid, state, key = { it.name }, name = { it.name }) { group ->
                        CoverEntry(
                            cover = group.cover,
                            title = group.name,
                            subtitle = albumAndSongCounts(group),
                            asGrid = asGrid,
                            greyed = !group.available,
                            onOptions = { showArtistOptions(group) },
                        ) {
                            navigate(Route.ArtistAlbums, group.name)
                        }
                    }
                    Tab.Albums -> Catalog(albumSections, asGrid, state, key = { it.id }, name = { it.title }) { album ->
                        CoverEntry(
                        cover = album.cover,
                        title = album.title,
                        subtitle = album.artists.joinToString(separator),
                        asGrid = asGrid,
                        greyed = !album.available,
                        onOptions = { showAlbumOptions(album) },
                    ) {
                            navigate(Route.AlbumDetail, album.id)
                        }
                    }
                    Tab.Genres -> Catalog(genreSections, asGrid, state, key = { it.name }, name = { it.name }) { group ->
                        CoverEntry(group.cover, group.name, albumAndSongCounts(group), asGrid, greyed = !group.available) {
                            navigate(Route.GenreAlbums, group.name)
                        }
                    }
                    Tab.Tracks -> Catalog(mapOf(null to tracks), false, state, key = { it.id }, name = { it.title }) { song ->
                        ListRow(
                            title = song.title,
                            subtitle = joinedArtists(song),
                            onClick = { play(tracks, song) }.takeIf { song.available },
                            greyed = !song.available,
                        titleLines = SONG_TITLE_LINES,
                            trailing = {
                                Duration(song.seconds)
                                SongOptions(song, onPlay = { play(tracks, song) }, navigate = navigate)
                            },
                        ) {
                            Cover(song.cover, Modifier.size(48.dp), greyed = !song.available)
                        }
                    }
                }
            }
        }
        SnackbarHost(notices, Modifier.align(Alignment.BottomCenter))
    }
}

// Spec 002, REQ-44
@Composable
private fun EmptyLibrary(app: BlasterApplication, onAdd: () -> Unit) {
    val folders by app.libraryFolders.folders.collectAsStateWithLifecycle(initialValue = null)
    val status by app.scanner.status.collectAsStateWithLifecycle()
    val listed = folders ?: return
    val scanning = status == ScanStatus.Searching || status is ScanStatus.Reading
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
    ) {
        EmptyText(
            when {
                listed.isEmpty() -> R.string.folders_empty
                scanning -> R.string.scan_searching
                else -> R.string.library_no_songs
            },
        )
        if (listed.isEmpty()) {
            Button(onClick = onAdd, modifier = Modifier.height(48.dp)) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.folder_add))
            }
        }
    }
}

@Composable
fun EmptyText(message: Int, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(message),
        modifier = modifier,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

// Spec 002, REQ-38
@Composable
private fun ScanBar(scanner: LibraryScanner) {
    val status = scanner.status.collectAsStateWithLifecycle()
    val reading by remember { derivedStateOf { status.value is ScanStatus.Reading } }
    if (!reading) return
    val current = status.value as? ScanStatus.Reading ?: return
    val spoken = stringResource(R.string.scan_progress, current.done, current.total)
    LinearProgressIndicator(
        progress = {
            (status.value as? ScanStatus.Reading)?.let { it.done.toFloat() / it.total } ?: 0f
        },
        modifier = Modifier.fillMaxWidth().height(3.dp).semantics { contentDescription = spoken },
        color = MaterialTheme.colorScheme.secondary,
        trackColor = MaterialTheme.colorScheme.outlineVariant,
        strokeCap = StrokeCap.Butt,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

@OptIn(ExperimentalMaterial3Api::class)
private fun Modifier.collapsedBy(header: TopAppBarState): Modifier =
    clipToBounds().layout { measurable, constraints ->
        val content = measurable.measure(constraints)
        header.heightOffsetLimit = -content.height.toFloat()
        val offset = header.heightOffset.roundToInt()
        layout(content.width, (content.height + offset).coerceAtLeast(0)) {
            content.place(0, offset)
        }
    }

// Spec 002, REQ-10
@Composable
fun ArtistAlbumsScreen(
    artist: Group,
    onBack: () -> Unit,
    navigate: (Route, String) -> Unit,
    play: (List<Song>, Song) -> Unit,
) {
    val showAlbumOptions = rememberAlbumOptions(navigate, play)
    val (asGrid, toggleGrid) = rememberGrid(GridView.Artist)
    val separator = stringResource(R.string.detail_separator)

    Column(Modifier.fillMaxSize()) {
        TitleBar(artist.name, onBack) {
            ViewToggle(asGrid, toggleGrid)
        }
        Catalog(mapOf(null to artist.albums), asGrid, rememberLazyGridState(), key = { it.id }, name = { it.title }) { album ->
            val songs = pluralStringResource(R.plurals.song_count, album.songs.size, album.songs.size)
            val subtitle = listOfNotNull(album.year?.toString(), songs).joinToString(separator)
            CoverEntry(
                cover = album.cover,
                title = album.title,
                subtitle = subtitle,
                asGrid = asGrid,
                greyed = !album.available,
                onOptions = { showAlbumOptions(album) },
            ) {
                navigate(Route.AlbumDetail, album.id)
            }
        }
    }
}

@Composable
fun ViewToggle(asGrid: Boolean, onClick: () -> Unit) {
    IconAction(
        icon = if (asGrid) R.drawable.ic_list else R.drawable.ic_grid,
        description = stringResource(if (asGrid) R.string.action_show_list else R.string.action_show_grid),
        onClick = onClick,
    )
}

@Composable
private fun Tabs(tabs: List<Tab>, selected: Tab, onSelect: (Tab) -> Unit) {
    Row(Modifier.fillMaxWidth()) {
        tabs.forEach { tab ->
            val color = if (tab == selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .selectable(tab == selected, role = Role.Tab) { onSelect(tab) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(tab.title),
                    modifier = Modifier.padding(top = 14.dp, bottom = 11.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = color,
                    textAlign = TextAlign.Center,
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .then(if (tab == selected) Modifier.background(color) else Modifier),
                )
            }
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

// Spec 002, REQ-6 REQ-25
@Composable
fun <T> Catalog(
    sections: Map<out String?, List<T>>,
    asGrid: Boolean,
    state: LazyGridState,
    key: (T) -> String,
    name: ((T) -> String)? = null,
    entry: @Composable (T) -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (asGrid) 2 else 1),
            modifier = Modifier.fillMaxSize(),
            state = state,
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(if (asGrid) 14.dp else 4.dp),
        ) {
            sections.forEach { (heading, entries) ->
                if (heading == null) {
                    item(key = "top", span = { GridItemSpan(maxLineSpan) }, contentType = "top") { Spacer(Modifier) }
                } else {
                    stickyHeader(key = "heading:$heading", contentType = "heading") { LetterHeading(heading) }
                }
                items(entries, key = { "entry:${key(it)}" }, contentType = { "entry" }) { entry(it) }
            }
        }
        // Spec 002, REQ-50
        if (name != null) FastScroll(state) { sections.initialAt(it, name) }
    }
}

@Composable
private fun LetterHeading(letter: String) {
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(top = 6.dp)) {
        Text(letter, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
        HorizontalDivider(Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
fun albumAndSongCounts(group: Group): String =
    stringResource(
        R.string.artist_counts,
        pluralStringResource(R.plurals.album_count, group.albums.size, group.albums.size),
        pluralStringResource(R.plurals.song_count, group.songCount, group.songCount),
    )

@Composable
fun CoverEntry(
    cover: File?,
    title: String,
    subtitle: String,
    asGrid: Boolean,
    greyed: Boolean = false,
    titleLines: Int = 1,
    onOptions: (() -> Unit)? = null,
    onClick: (() -> Unit)?,
) {
    val options: @Composable () -> Unit = {
        if (onOptions != null) {
            IconAction(
                icon = R.drawable.ic_options,
                description = stringResource(R.string.action_collection_options, title),
                size = if (asGrid) 36.dp else 44.dp,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = onOptions,
            )
        }
    }
    if (asGrid) {
        Column(
            modifier = Modifier
                .greyedWhen(greyed)
                .then(
                    if (onClick == null) Modifier else Modifier.combinedClickable(onClick = onClick, onLongClick = onOptions),
                )
                .spokenAsUnavailable(greyed),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Cover(cover, Modifier.fillMaxWidth().aspectRatio(1f), radius = 10.dp, greyed = greyed)
            Row(verticalAlignment = Alignment.CenterVertically) {
                TwoLines(title, subtitle, Modifier.weight(1f), titleLines = titleLines)
                options()
            }
        }
    } else {
        ListRow(
            title,
            subtitle,
            onClick = onClick,
            greyed = greyed,
            titleLines = titleLines,
            onLongClick = onOptions,
            trailing = { options() },
        ) {
            Cover(cover, Modifier.size(56.dp), greyed = greyed)
        }
    }
}
