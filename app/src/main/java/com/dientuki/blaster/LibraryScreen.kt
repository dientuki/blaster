package com.dientuki.blaster

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private enum class Tab(val title: Int) {
    Artists(R.string.tab_artists),
    Albums(R.string.tab_albums),
    Genres(R.string.tab_genres),
    Tracks(R.string.tab_tracks),
}

// Spec 002, REQ-5 REQ-9 REQ-26
@Composable
fun LibraryScreen(navigate: (Route, String) -> Unit, play: (List<Song>, Int) -> Unit) {
    val library = LocalLibrary.current
    Browser(
        title = stringResource(R.string.app_name),
        tabs = Tab.entries,
        albums = library.albums,
        tracks = library.tracks,
        navigate = navigate,
        play = play,
    )
}

// Spec 002, REQ-27
@Composable
fun GenreScreen(genre: Group, onBack: () -> Unit, navigate: (Route, String) -> Unit, play: (List<Song>, Int) -> Unit) {
    Browser(
        title = genre.name,
        tabs = listOf(Tab.Albums, Tab.Tracks),
        albums = genre.albums,
        tracks = LocalLibrary.current.tracksOf(genre),
        navigate = navigate,
        play = play,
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
    play: (List<Song>, Int) -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val library = LocalLibrary.current
    val app = LocalContext.current.applicationContext as BlasterApplication
    var tab by rememberSaveable { mutableStateOf(tabs.first()) }
    var asGrid by rememberSaveable { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    val refresh = rememberPullToRefreshState()
    LaunchedEffect(refreshing) {
        if (refreshing) {
            delay(1_000)
            refreshing = false
        }
    }
    val scroll = Tab.entries.map { rememberLazyGridState() }
    val state = scroll[tab.ordinal]
    val headerState = rememberTopAppBarState()
    val header = TopAppBarDefaults.enterAlwaysScrollBehavior(
        state = headerState,
        canScroll = { headerState.heightOffset < 0f || state.canScrollForward || state.canScrollBackward },
    )

    Column(Modifier.fillMaxSize().nestedScroll(header.nestedScrollConnection)) {
        Column(Modifier.collapsedBy(headerState)) {
            TitleBar(title, onBack) {
                IconAction(R.drawable.ic_sort, stringResource(R.string.action_sort))
                if (tab != Tab.Tracks) ViewToggle(asGrid) { asGrid = !asGrid }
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
                    color = MaterialTheme.colorScheme.primary,
                )
            },
        ) {
            when (tab) {
                Tab.Artists -> Catalog(library.artists.byInitial { it.name }, asGrid, state) { group ->
                    CoverEntry(group.cover, group.name, albumAndSongCounts(group), asGrid) {
                        navigate(Route.ArtistAlbums, group.name)
                    }
                }
                Tab.Albums -> Catalog(albums.byInitial { it.title }, asGrid, state) { album ->
                    CoverEntry(album.cover, album.title, album.artist, asGrid) {
                        navigate(Route.AlbumDetail, album.title)
                    }
                }
                Tab.Genres -> Catalog(library.genres.byInitial { it.name }, asGrid, state) { group ->
                    CoverEntry(group.cover, group.name, albumAndSongCounts(group), asGrid) {
                        navigate(Route.GenreAlbums, group.name)
                    }
                }
                Tab.Tracks -> Catalog(mapOf(null to tracks), false, state) { song ->
                    ListRow(
                        title = song.title,
                        subtitle = joinedArtists(song),
                        onClick = { play(tracks, tracks.indexOf(song)) },
                        trailing = {
                            Duration(song.seconds)
                            SongOptions(song)
                        },
                    ) {
                        Cover(library.albumOf(song).cover, Modifier.size(48.dp))
                    }
                }
            }
        }
    }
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
        color = MaterialTheme.colorScheme.primary,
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
fun ArtistAlbumsScreen(artist: Group, onBack: () -> Unit, navigate: (Route, String) -> Unit) {
    var asGrid by rememberSaveable { mutableStateOf(false) }
    val separator = stringResource(R.string.detail_separator)

    Column(Modifier.fillMaxSize()) {
        TitleBar(artist.name, onBack) {
            ViewToggle(asGrid) { asGrid = !asGrid }
        }
        Catalog(mapOf(null to artist.albums), asGrid, rememberLazyGridState()) { album ->
            CoverEntry(album.cover, album.title, album.artist + separator + album.year, asGrid) {
                navigate(Route.AlbumDetail, album.title)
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
    entry: @Composable (T) -> Unit,
) {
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
                item(span = { GridItemSpan(maxLineSpan) }) { Spacer(Modifier) }
            } else {
                stickyHeader { LetterHeading(heading) }
            }
            items(entries) { entry(it) }
        }
    }
}

@Composable
private fun LetterHeading(letter: String) {
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(top = 6.dp)) {
        Text(letter, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        HorizontalDivider(Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun albumAndSongCounts(group: Group): String =
    stringResource(
        R.string.artist_counts,
        pluralStringResource(R.plurals.album_count, group.albums.size, group.albums.size),
        pluralStringResource(R.plurals.song_count, group.songCount, group.songCount),
    )

@Composable
fun CoverEntry(
    @DrawableRes cover: Int,
    title: String,
    subtitle: String,
    asGrid: Boolean,
    onClick: () -> Unit,
) {
    if (asGrid) {
        Column(Modifier.clickable(onClick = onClick), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Cover(cover, Modifier.fillMaxWidth().aspectRatio(1f), radius = 10.dp)
            TwoLines(title, subtitle)
        }
    } else {
        ListRow(title, subtitle, onClick = onClick) {
            Cover(cover, Modifier.size(56.dp))
        }
    }
}
