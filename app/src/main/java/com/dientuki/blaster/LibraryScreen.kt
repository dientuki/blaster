package com.dientuki.blaster

import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

enum class Tab(
    val title: Int,
    val searchHint: Int,
    val inLibrary: SortPlace,
    val inGenre: SortPlace,
    val inDecade: SortPlace,
) {
    Artists(R.string.tab_artists, R.string.search_artists, SortPlace.Artists, SortPlace.GenreArtists, SortPlace.DecadeArtists),
    Albums(R.string.tab_albums, R.string.search_albums, SortPlace.Albums, SortPlace.GenreAlbums, SortPlace.DecadeAlbums),
    Genres(R.string.tab_genres, R.string.search_genres, SortPlace.Genres, SortPlace.Genres, SortPlace.Genres),
    // Spec 047, REQ-1
    Decades(R.string.tab_decades, R.string.search_decades, SortPlace.Decades, SortPlace.Decades, SortPlace.Decades),
    Tracks(R.string.tab_tracks, R.string.search_tracks, SortPlace.Tracks, SortPlace.GenreTracks, SortPlace.DecadeTracks),
    ;

    fun placeIn(view: GridView): SortPlace = when (view) {
        GridView.Genre -> inGenre
        GridView.Decade -> inDecade
        else -> inLibrary
    }
}

private val WITHIN_TABS = listOf(Tab.Artists, Tab.Albums, Tab.Tracks)

// Spec 002, REQ-27
private fun artistsWithin(library: Library, group: Group): List<Group> {
    val own = group.songs.mapTo(HashSet()) { it.id }
    return library.artists.mapNotNull { artist ->
        val songs = artist.songs.filter { it.id in own }
        if (songs.isEmpty()) return@mapNotNull null
        val albumIds = songs.mapTo(HashSet()) { it.albumId }
        Group(artist.name, artist.albums.filter { it.id in albumIds }, songs, artist.cover)
    }
}

// Spec 002, REQ-64
@Composable
private fun SortButton(place: SortPlace, order: Order, onSort: (SortBy) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val single = place.offers.singleOrNull()
    val icon = when {
        single == null -> R.drawable.ic_sort
        single == SortBy.Year && order.reversed -> R.drawable.ic_sort_year_reversed
        single == SortBy.Year -> R.drawable.ic_sort_year
        order.reversed -> R.drawable.ic_sort_name_reversed
        else -> R.drawable.ic_sort_name
    }
    val spoken = directionOf(order)
    Box {
        IconAction(icon, stringResource(R.string.action_sort), Modifier.semantics { stateDescription = spoken }) {
            if (single == null) open = true else onSort(single)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            place.offers.forEach { by ->
                val selected = by == order.by
                val colors = MaterialTheme.colorScheme
                val color = if (selected) colors.primary else colors.onSurface
                DropdownMenuItem(
                    text = { Text(stringResource(labelOf(by))) },
                    colors = MenuDefaults.itemColors(textColor = color, trailingIconColor = color),
                    modifier = Modifier.width(208.dp).semantics {
                        this.selected = selected
                        if (selected) stateDescription = spoken
                    },
                    trailingIcon = if (!selected) {
                        null
                    } else {
                        {
                            Icon(
                                painterResource(R.drawable.ic_arrow_down),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp).rotate(if (order.reversed) 180f else 0f),
                            )
                        }
                    },
                    onClick = {
                        onSort(by)
                        open = false
                    },
                )
            }
        }
    }
}

private fun labelOf(by: SortBy): Int =
    when (by) {
        SortBy.Name -> R.string.sort_name
        SortBy.Year -> R.string.sort_year
        SortBy.Added -> R.string.sort_added
    }

@Composable
private fun directionOf(order: Order): String =
    stringResource(
        when {
            order.by == SortBy.Name && order.reversed -> R.string.sort_z_to_a
            order.by == SortBy.Name -> R.string.sort_a_to_z
            order.reversed -> R.string.sort_oldest_first
            else -> R.string.sort_newest_first
        },
    )

// Spec 021, REQ-11
@Composable
private fun rememberScroll(order: Order, query: Query? = null): LazyGridState =
    rememberSaveable(order, query, saver = LazyGridState.Saver) { LazyGridState() }

// Spec 002, REQ-5 REQ-67
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchBar(
    hint: String,
    text: String,
    onText: (String) -> Unit,
    askForKeyboard: Boolean,
    onAsked: () -> Unit,
    onClose: () -> Unit,
) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val keyboardUp = WindowInsets.isImeVisible
    val focused = LocalFocusManager.current
    // Spec 022, REQ-10
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { focused.clearFocus() }
    LaunchedEffect(Unit) {
        if (askForKeyboard) {
            focus.requestFocus()
            onAsked()
        }
    }
    BackHandler(onBack = onClose)
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconAction(R.drawable.ic_back, stringResource(R.string.action_back)) {
            if (keyboardUp) keyboard?.hide() else onClose()
        }
        BasicTextField(
            value = text,
            onValueChange = onText,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focus)
                .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(24.dp))
                .padding(horizontal = 18.dp, vertical = 12.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            decorationBox = { field ->
                if (text.isEmpty()) {
                    Text(hint, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                field()
            },
        )
        IconAction(R.drawable.ic_close, stringResource(R.string.action_close_search), onClick = onClose)
    }
}

// Spec 002, REQ-5 REQ-9 REQ-26
@Composable
fun LibraryScreen(
    visit: Int,
    navigate: (Route, String) -> Unit,
    play: PlayQueue,
    shuffle: ShuffleQueue,
    playAlbum: (List<Song>, Song) -> Unit,
    shuffleAlbum: (List<Song>) -> Unit,
) {
    val library = LocalLibrary.current
    val app = LocalContext.current.applicationContext as BlasterApplication
    // Spec 049, REQ-5 REQ-6 NFR-1
    val chosen by app.libraryChoice.current.collectAsStateWithLifecycle()
    val tabs = chosen?.shown ?: return
    Browser(
        title = stringResource(R.string.nav_library),
        view = GridView.Library,
        tabs = tabs,
        opensOn = tabs.first(),
        artists = library.artists,
        albums = library.albums,
        tracks = library.tracks,
        navigate = navigate,
        play = play,
        shuffle = shuffle,
        playAlbum = playAlbum,
        shuffleAlbum = shuffleAlbum,
        visit = visit,
    )
}

// Spec 002, REQ-27
@Composable
fun GenreScreen(
    genre: Group,
    visit: Int,
    onBack: () -> Unit,
    navigate: (Route, String) -> Unit,
    play: PlayQueue,
    shuffle: ShuffleQueue,
    playAlbum: (List<Song>, Song) -> Unit,
    shuffleAlbum: (List<Song>) -> Unit,
) {
    val library = LocalLibrary.current
    Browser(
        title = genre.name,
        view = GridView.Genre,
        tabs = WITHIN_TABS,
        opensOn = Tab.Artists,
        artists = remember(genre) { artistsWithin(library, genre) },
        albums = genre.albums,
        tracks = genre.songs,
        navigate = navigate,
        play = play,
        shuffle = shuffle,
        playAlbum = playAlbum,
        shuffleAlbum = shuffleAlbum,
        visit = visit,
        onBack = onBack,
        top = rememberCollectionTop(
            title = genre.name,
            group = genre,
            line = yearsLine(genre.albums),
            toPlay = genreToPlay(genre),
            play = play,
            shuffle = shuffle,
            onOptions = rememberGenreOptions(play, shuffle, navigate).let { show -> { show(genre) } },
        ),
    )
}

// Spec 047, REQ-8 REQ-9 REQ-10 REQ-17
@Composable
fun DecadeScreen(
    decade: Decade,
    visit: Int,
    onBack: () -> Unit,
    navigate: (Route, String) -> Unit,
    play: PlayQueue,
    shuffle: ShuffleQueue,
    playAlbum: (List<Song>, Song) -> Unit,
    shuffleAlbum: (List<Song>) -> Unit,
) {
    val library = LocalLibrary.current
    val resources = LocalResources.current
    val separator = stringResource(R.string.genre_separator)
    val showOptions = rememberDecadeOptions(play, shuffle, navigate)
    Browser(
        top = rememberCollectionTop(
            title = decadeTitle(decade.key, resources),
            group = decade.music,
            line = remember(decade, separator) { decade.mainGenres().joinToString(separator).ifEmpty { null } },
            toPlay = decadeToPlay(decade),
            play = play,
            shuffle = shuffle,
            onOptions = { showOptions(decade) },
        ),
        title = decadeTitle(decade.key, resources),
        view = GridView.Decade,
        tabs = WITHIN_TABS,
        opensOn = Tab.Albums,
        artists = remember(decade) { artistsWithin(library, decade.music) },
        albums = decade.music.albums,
        tracks = decade.music.songs,
        navigate = navigate,
        play = play,
        shuffle = shuffle,
        playAlbum = playAlbum,
        shuffleAlbum = shuffleAlbum,
        visit = visit,
        onBack = onBack,
        decade = decade.key,
    )
}

// Spec 002, REQ-31 REQ-78
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RefreshBox(
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    drop: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    var refreshing by remember { mutableStateOf(false) }
    val refresh = rememberPullToRefreshState()
    LaunchedEffect(refreshing) {
        if (refreshing) {
            delay(1_000)
            refreshing = false
        }
    }
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            refreshing = true
            onRefresh()
        },
        modifier = modifier,
        state = refresh,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = refresh,
                isRefreshing = refreshing,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = drop),
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                color = MaterialTheme.colorScheme.secondary,
            )
        },
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Browser(
    title: String,
    view: GridView,
    tabs: List<Tab>,
    opensOn: Tab,
    artists: List<Group>,
    albums: List<Album>,
    tracks: List<Song>,
    navigate: (Route, String) -> Unit,
    play: PlayQueue,
    shuffle: ShuffleQueue,
    playAlbum: (List<Song>, Song) -> Unit,
    shuffleAlbum: (List<Song>) -> Unit,
    visit: Int,
    onBack: (() -> Unit)? = null,
    decade: String? = null,
    top: CollectionTop? = null,
) {
    val library = LocalLibrary.current
    // Spec 044, REQ-9
    val tracksName = when {
        view == GridView.Library -> QueueName.Tracks
        decade != null -> QueueName.OfDecade(decade)
        else -> QueueName.Own(title)
    }
    val inLibrary = view == GridView.Library
    val app = LocalContext.current.applicationContext as BlasterApplication
    val loaded by app.library.collectAsStateWithLifecycle()
    val empty = inLibrary && loaded?.tracks?.isEmpty() == true
    val notices = remember { SnackbarHostState() }
    val pickFolder = rememberFolderPicker(app, notices)
    var kept by rememberSaveable { mutableStateOf(opensOn) }
    // Spec 049, REQ-9
    val tab = if (kept in tabs) kept else tabs.first()
    SideEffect { kept = tab }
    // Spec 022, REQ-10 REQ-11
    var searchedIn by rememberSaveable { mutableStateOf<Int?>(null) }
    var typed by rememberSaveable { mutableStateOf("") }
    var askForKeyboard by remember { mutableStateOf(false) }
    val searching = searchedIn == visit
    val query = remember(searching, typed) { if (searching) queryOf(typed) else null }
    val (asGrid, toggleGrid) = rememberGrid(view)
    val sorts = Tab.entries.associateWith { key(it) { rememberSort(it.placeIn(view)) } }
    val artistsOrder = sorts.getValue(Tab.Artists).first
    val albumsOrder = sorts.getValue(Tab.Albums).first
    val genresOrder = sorts.getValue(Tab.Genres).first
    val decadesOrder = sorts.getValue(Tab.Decades).first
    val tracksOrder = sorts.getValue(Tab.Tracks).first
    val noYear = stringResource(R.string.sort_no_year)
    val artistSections = remember(artists, artistsOrder) { artists.nameSections(artistsOrder) { it.name } }
    // Spec 047, REQ-9
    val albumSections = remember(albums, albumsOrder, noYear) {
        if (decade == NO_DECADE && albumsOrder.by == SortBy.Year) {
            listOf(null to albums.albumsIn(albumsOrder))
        } else {
            albums.albumSections(albumsOrder, noYear)
        }
    }
    val genreSections = remember(library, genresOrder) { library.genres.nameSections(genresOrder) { it.name } }
    val sortedTracks = remember(tracks, tracksOrder) { tracks.songsIn(tracksOrder) }
    val resources = LocalResources.current
    // Spec 047, REQ-16
    val decadeNames = remember(library, resources) {
        library.decades.associate { it.key to decadeTitle(it.key, resources) }
    }
    val sortedDecades = remember(library, decadesOrder) { library.decades.decadesIn(decadesOrder) }
    val context = LocalContext.current
    val monthOf = { millis: Long ->
        DateUtils.formatDateTime(
            context,
            millis,
            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_NO_MONTH_DAY or
                DateUtils.FORMAT_SHOW_YEAR or DateUtils.FORMAT_ABBREV_MONTH,
        )
    }
    val scroll = Tab.entries.map { key(it) { rememberScroll(sorts.getValue(it).first) } }
    val results = if (query == null) {
        null
    } else {
        Tab.entries.map { key(it) { rememberScroll(sorts.getValue(it).first, query) } }
    }
    val state = (results ?: scroll)[tab.ordinal]
    val separator = stringResource(R.string.detail_separator)
    // Spec 022, REQ-3 REQ-8
    val foundArtists = remember(artistSections, query) {
        artistSections.entriesMatching(query, { it.name }, { it.searchName })
    }
    val foundAlbums = remember(albumSections, query) {
        albumSections.entriesMatching(query, { it.title }, { it.searchName })
    }
    val foundGenres = remember(genreSections, query) {
        genreSections.entriesMatching(query, { it.name }, { it.searchName })
    }
    val foundDecades = remember(sortedDecades, decadeNames, query) {
        sortedDecades.matching(query, { decadeNames.getValue(it.key) }, { searchable(decadeNames.getValue(it.key)) })
    }
    val foundTracks = remember(sortedTracks, query) {
        sortedTracks.matching(query, { it.title }, { it.searchName })
    }
    // Spec 046, REQ-6 REQ-8 REQ-12
    val (artistOrder) = rememberSort(SortPlace.ArtistAlbums)
    val (genreOrder) = rememberSort(SortPlace.GenreTracks)
    val shownArtists = remember(foundArtists) { foundArtists.flatMap { it.second } }
    val shownAlbums = remember(foundAlbums) { foundAlbums.flatMap { it.second } }
    val shownGenres = remember(foundGenres) { foundGenres.flatMap { it.second } }
    val (artistPicks, chosenArtists) = rememberSelecting(Tab.Artists, shownArtists, { it.name }, { it.available })
    val (albumPicks, chosenAlbums) = rememberSelecting(Tab.Albums, shownAlbums, { it.id }, { it.available })
    val (genrePicks, chosenGenres) = rememberSelecting(Tab.Genres, shownGenres, { it.name }, { it.available })
    val (decadePicks, chosenDecades) = rememberSelecting(Tab.Decades, foundDecades, { it.key }, { it.music.available })
    val (trackPicks, chosenTracks) = rememberSelecting(Tab.Tracks, foundTracks, { it.path }, { it.available })
    val selecting = when (tab) {
        Tab.Artists -> artistPicks.active
        Tab.Albums -> albumPicks.active
        Tab.Genres -> genrePicks.active
        Tab.Decades -> decadePicks.active
        Tab.Tracks -> trackPicks.active
    }
    val showAlbumOptions = rememberAlbumOptions(navigate, playAlbum, shuffleAlbum)
    val showArtistOptions = rememberArtistOptions(play, shuffle, navigate)
    val showGenreOptions = rememberGenreOptions(play, shuffle, navigate)
    val showDecadeOptions = rememberDecadeOptions(play, shuffle, navigate)
    val (decadeAlbumOrder) = rememberSort(SortPlace.DecadeAlbums)
    val headerState = rememberTopAppBarState()
    val header = TopAppBarDefaults.enterAlwaysScrollBehavior(
        state = headerState,
        canScroll = {
            !selecting && (headerState.heightOffset < 0f || state.canScrollForward || state.canScrollBackward)
        },
    )
    LaunchedEffect(selecting) { if (selecting && top == null) headerState.heightOffset = 0f }
    // Spec 048, REQ-11 REQ-13
    val landscape = isLandscape()
    val headed = top != null && !landscape && !searching
    val places = Tab.entries.map { key(it) { rememberHeaderPlace(scroll[it.ordinal], headed) } }
    val place = places[tab.ordinal]
    val frame = when {
        top == null || searching -> null
        landscape -> StillFrame
        else -> place.frame
    }

    val bar: @Composable () -> Unit = {
                if (selecting) {
                    when (tab) {
                        Tab.Artists -> SelectionBar(tab, shownArtists, chosenArtists, { it.name }, { it.available }, { it.inAlbumOrder(artistOrder) })
                        Tab.Albums -> SelectionBar(tab, shownAlbums, chosenAlbums, { it.id }, { it.available }, { it.songs })
                        Tab.Genres -> SelectionBar(tab, shownGenres, chosenGenres, { it.name }, { it.available }, { it.songs.songsIn(genreOrder) })
                        Tab.Decades -> SelectionBar(tab, foundDecades, chosenDecades, { it.key }, { it.music.available }, { it.music.inAlbumOrder(decadeAlbumOrder) })
                        Tab.Tracks -> SelectionBar(tab, foundTracks, chosenTracks, { it.path }, { it.available }, { listOf(it) })
                    }
                } else if (searching) {
                    SearchBar(
                        hint = stringResource(tab.searchHint),
                        text = typed,
                        onText = { typed = it },
                        askForKeyboard = askForKeyboard,
                        onAsked = { askForKeyboard = false },
                        onClose = {
                            searchedIn = null
                            typed = ""
                        },
                    )
                } else {
                    val beside: (@Composable () -> Unit)? = top?.takeIf { landscape }?.let { { BarHeader(it, dimmed = false) } }
                    TitleBar(title, onBack, beside = beside) {
                        val (order, sort) = sorts.getValue(tab)
                        SortButton(tab.placeIn(view), order, sort)
                        if (tab != Tab.Tracks) {
                            ViewToggle(asGrid, toggleGrid)
                        } else if (inLibrary) {
                            // Spec 034, REQ-1
                            IconAction(
                                icon = R.drawable.ic_shuffle,
                                description = stringResource(R.string.action_shuffle),
                                enabled = sortedTracks.any { it.available },
                                onClick = { shuffle(sortedTracks, tracksName) },
                            )
                        }
                        IconAction(R.drawable.ic_search, stringResource(R.string.action_search)) {
                            typed = ""
                            askForKeyboard = true
                            searchedIn = visit
                        }
                    }
                }
    }
    // Spec 049, REQ-8
    val tabRow: @Composable () -> Unit = {
        if (tabs.size > 1) Tabs(tabs, tab, enabled = !selecting, title = Tab::title) { kept = it }
    }
    val body: @Composable () -> Unit = {
            // Spec 002, REQ-31
            RefreshBox(onRefresh = { app.scanner.request() }, drop = if (headed) place.drop else 0.dp) {
                val nothingFound = query != null && when (tab) {
                    Tab.Artists -> foundArtists.isEmpty()
                    Tab.Albums -> foundAlbums.isEmpty()
                    Tab.Genres -> foundGenres.isEmpty()
                    Tab.Decades -> foundDecades.isEmpty()
                    Tab.Tracks -> foundTracks.isEmpty()
                }
                if (empty) {
                    EmptyLibrary(app, onAdd = { pickFolder(null) })
                } else if (nothingFound) {
                    NothingFound(typed)
                } else when (tab) {
                    Tab.Artists -> Catalog(foundArtists, asGrid, state, key = { it.name }, label = { initialOf(it.name) }, frame = frame) { group ->
                        CoverEntry(
                            cover = group.cover,
                            missing = R.drawable.cover_missing_album,
                            title = group.name,
                            subtitle = albumAndSongCounts(group),
                            asGrid = asGrid,
                            greyed = !group.available,
                            favorite = isFavorite(group.songs),
                            sounding = LocalCurrentSong.current?.artists?.contains(group.name) == true,
                            onOptions = { showArtistOptions(group) },
                            selected = artistPicks.selected(group),
                            onHold = artistPicks.start(group),
                            onClick = if (artistPicks.active) {
                                artistPicks.tap(group)
                            } else {
                                { navigate(Route.ArtistAlbums, group.name) }
                            },
                        )
                    }
                    Tab.Albums -> Catalog(
                        foundAlbums,
                        asGrid,
                        state,
                        frame = frame,
                        key = { it.id },
                        label = {
                            when (albumsOrder.by) {
                                SortBy.Name -> initialOf(it.title)
                                SortBy.Year -> it.year?.toString() ?: noYear
                                SortBy.Added -> monthOf(it.added)
                            }
                        },
                    ) { album ->
                        CoverEntry(
                        cover = album.cover,
                        missing = R.drawable.cover_missing_album,
                        title = album.title,
                        subtitle = album.artists.joinToString(separator),
                        asGrid = asGrid,
                        greyed = !album.available,
                        favorite = isFavorite(album.songs),
                        sounding = album.id == LocalCurrentSong.current?.albumId,
                        onOptions = { showAlbumOptions(album) },
                        selected = albumPicks.selected(album),
                        onHold = albumPicks.start(album),
                        onClick = if (albumPicks.active) {
                            albumPicks.tap(album)
                        } else {
                            { navigate(Route.AlbumDetail, album.id) }
                        },
                    )
                    }
                    Tab.Genres -> Catalog(foundGenres, asGrid, state, key = { it.name }, label = { initialOf(it.name) }, frame = frame) { group ->
                        CoverEntry(
                            cover = group.cover,
                            missing = R.drawable.cover_missing_album,
                            title = group.name,
                            subtitle = albumAndSongCounts(group),
                            asGrid = asGrid,
                            greyed = !group.available,
                            onOptions = { showGenreOptions(group) },
                            selected = genrePicks.selected(group),
                            onHold = genrePicks.start(group),
                            onClick = if (genrePicks.active) {
                                genrePicks.tap(group)
                            } else {
                                { navigate(Route.GenreAlbums, group.name) }
                            },
                        )
                    }
                    Tab.Decades -> Catalog(listOf(null to foundDecades), asGrid, state, key = { it.key }, frame = frame) { entry ->
                        CoverEntry(
                            cover = entry.music.cover,
                            missing = R.drawable.cover_missing_album,
                            title = decadeNames.getValue(entry.key),
                            subtitle = albumAndSongCounts(entry.music),
                            asGrid = asGrid,
                            greyed = !entry.music.available,
                            onOptions = { showDecadeOptions(entry) },
                            selected = decadePicks.selected(entry),
                            onHold = decadePicks.start(entry),
                            onClick = if (decadePicks.active) {
                                decadePicks.tap(entry)
                            } else {
                                { navigate(Route.DecadeAlbums, entry.key) }
                            },
                        )
                    }
                    Tab.Tracks -> Catalog(
                        listOf(null to foundTracks),
                        false,
                        state,
                        frame = frame,
                        key = { it.id },
                        label = { if (tracksOrder.by == SortBy.Added) monthOf(it.added) else initialOf(it.title) },
                    ) { song ->
                        SwipeRow(enabled = !trackPicks.active, onFavorite = favoriteSwipe(song)) { actions ->
                            ListRow(
                                title = song.title,
                                subtitle = joinedArtists(song),
                                onClick = if (trackPicks.active) {
                                    trackPicks.tap(song)
                                } else {
                                    { play(sortedTracks, song, tracksName) }.takeIf { song.available }
                                },
                                onLongClick = trackPicks.start(song),
                                selected = trackPicks.selected(song),
                                actions = actions,
                                greyed = !song.available,
                                titleLines = SONG_TITLE_LINES,
                                sounding = song.path == LocalCurrentSong.current?.path,
                                trailing = {
                                    FavoriteMark(song)
                                    Duration(song.seconds)
                                    if (!trackPicks.active) {
                                        SongOptions(song, onPlay = { play(sortedTracks, song, tracksName) }, navigate = navigate)
                                    }
                                },
                            ) {
                                Cover(song.cover, Modifier.size(48.dp), greyed = !song.available)
                            }
                        }
                    }
                }
            }
    }

    Box(Modifier.fillMaxSize()) {
        val collapses = top == null || landscape
        Column(Modifier.fillMaxSize().then(if (collapses) Modifier.nestedScroll(header.nestedScrollConnection) else Modifier)) {
            if (top == null) {
                Column(Modifier.collapsedBy(headerState)) {
                    bar()
                    tabRow()
                }
            } else {
                bar()
                if (landscape) {
                    Column(Modifier.collapsedBy(headerState)) { tabRow() }
                } else if (searching) {
                    tabRow()
                }
            }
            if (inLibrary) ScanBar(app.scanner)
            if (top != null && headed) {
                UnderHeader(top, place, dimmed = selecting, tabs = tabRow, list = body)
            } else {
                body()
            }
        }
        SnackbarHost(notices, Modifier.align(Alignment.BottomCenter))
    }
}

// Spec 002, REQ-44
@Composable
fun EmptyLibrary(app: BlasterApplication, onAdd: () -> Unit) {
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

// Spec 022, REQ-1
@Composable
private fun NothingFound(typed: String) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        EmptyText(stringResource(R.string.search_nothing, typed))
    }
}

@Composable
fun EmptyText(message: Int, modifier: Modifier = Modifier) {
    EmptyText(stringResource(message), modifier)
}

@Composable
private fun EmptyText(message: String, modifier: Modifier = Modifier) {
    Text(
        text = message,
        modifier = modifier,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

// Spec 002, REQ-38 REQ-78
@Composable
fun ScanBar(scanner: LibraryScanner, modifier: Modifier = Modifier) {
    val status = scanner.status.collectAsStateWithLifecycle()
    val reading by remember { derivedStateOf { status.value is ScanStatus.Reading } }
    if (!reading) return
    val current = status.value as? ScanStatus.Reading ?: return
    val spoken = stringResource(R.string.scan_progress, current.done, current.total)
    LinearProgressIndicator(
        progress = {
            (status.value as? ScanStatus.Reading)?.let { it.done.toFloat() / it.total } ?: 0f
        },
        modifier = modifier.fillMaxWidth().height(3.dp).semantics { contentDescription = spoken },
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
    play: PlayQueue,
    shuffle: ShuffleQueue,
    playAlbum: (List<Song>, Song) -> Unit,
    shuffleAlbum: (List<Song>) -> Unit,
) {
    val showAlbumOptions = rememberAlbumOptions(navigate, playAlbum, shuffleAlbum)
    val showArtistOptions = rememberArtistOptions(play, shuffle, navigate)
    val top = rememberCollectionTop(
        title = artist.name,
        group = artist,
        line = yearsLine(artist.albums),
        toPlay = artistToPlay(artist),
        play = play,
        shuffle = shuffle,
        onOptions = { showArtistOptions(artist) },
    )
    val landscape = isLandscape()
    val (asGrid, toggleGrid) = rememberGrid(GridView.Artist)
    val separator = stringResource(R.string.detail_separator)
    val (order, sort) = rememberSort(SortPlace.ArtistAlbums)
    val albums = remember(artist, order) { artist.albums.albumsIn(order) }
    val noYear = stringResource(R.string.sort_no_year)
    // Spec 046, REQ-6
    val (picks, chosen) = rememberSelecting(Tab.Albums, albums, { it.id }, { it.available })

    val state = rememberScroll(order)
    val place = rememberHeaderPlace(state, !landscape)
    val list: @Composable (ListFrame) -> Unit = { frame ->
        Catalog(
            listOf(null to albums),
            asGrid,
            state,
            key = { it.id },
            label = { it.year?.toString() ?: noYear },
            frame = frame,
        ) { album ->
            val songs = pluralStringResource(R.plurals.song_count, album.songs.size, album.songs.size)
            val subtitle = listOfNotNull(album.year?.toString(), songs).joinToString(separator)
            CoverEntry(
                cover = album.cover,
                missing = R.drawable.cover_missing_album,
                title = album.title,
                subtitle = subtitle,
                asGrid = asGrid,
                greyed = !album.available,
                favorite = isFavorite(album.songs),
                sounding = album.id == LocalCurrentSong.current?.albumId,
                onOptions = { showAlbumOptions(album) },
                selected = picks.selected(album),
                onHold = picks.start(album),
                onClick = if (picks.active) {
                    picks.tap(album)
                } else {
                    { navigate(Route.AlbumDetail, album.id) }
                },
            )
        }
    }

    Column(Modifier.fillMaxSize()) {
        if (picks.active) {
            SelectionBar(Tab.Albums, albums, chosen, { it.id }, { it.available }, { it.songs })
        } else {
            val beside: (@Composable () -> Unit)? = if (landscape) { { BarHeader(top, dimmed = false) } } else null
            TitleBar(artist.name, onBack, beside = beside) {
                SortButton(SortPlace.ArtistAlbums, order, sort)
                ViewToggle(asGrid, toggleGrid)
            }
        }
        if (landscape) {
            list(StillFrame)
        } else {
            UnderHeader(top, place, dimmed = picks.active) { list(place.frame) }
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
fun <T> Tabs(tabs: List<T>, selected: T, enabled: Boolean = true, title: (T) -> Int, onSelect: (T) -> Unit) {
    // Spec 046, REQ-7
    // Spec 047, NFR-5
    SharedWidths(Modifier.fillMaxWidth().greyedWhen(!enabled)) {
        tabs.forEach { tab ->
            val color = if (tab == selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            val shown = remember { BringIntoViewRequester() }
            if (tab == selected) LaunchedEffect(Unit) { shown.bringIntoView() }
            Column(
                modifier = Modifier
                    .bringIntoViewRequester(shown)
                    .selectable(tab == selected, enabled = enabled, role = Role.Tab) { onSelect(tab) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(title(tab)),
                    modifier = Modifier.padding(start = 8.dp, top = 14.dp, end = 8.dp, bottom = 11.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = color,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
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

@Composable
private fun SharedWidths(modifier: Modifier, content: @Composable () -> Unit) {
    BoxWithConstraints(modifier) {
        val room = constraints.maxWidth
        Layout(content, Modifier.horizontalScroll(rememberScrollState())) { children, limits ->
            val wanted = children.map { it.maxIntrinsicWidth(limits.maxHeight) }
            val spare = (room - wanted.sum()).coerceAtLeast(0)
            val placed = children.mapIndexed { index, child ->
                val share = spare / children.size + if (index < spare % children.size) 1 else 0
                child.measure(Constraints.fixedWidth(wanted[index] + share))
            }
            layout(placed.sumOf { it.width }, placed.maxOfOrNull { it.height } ?: 0) {
                placed.fold(0) { x, child ->
                    child.placeRelative(x, 0)
                    x + child.width
                }
            }
        }
    }
}

// Spec 002, REQ-6 REQ-25
@Composable
fun <T> Catalog(
    sections: Sections<T>,
    asGrid: Boolean,
    state: LazyGridState,
    key: (T) -> String,
    label: ((T) -> String)? = null,
    // Spec 048, REQ-4 REQ-6
    frame: ListFrame? = null,
    entry: @Composable (T) -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (asGrid) 2 else 1),
            modifier = Modifier.fillMaxSize(),
            state = state,
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 8.dp + (frame?.beyond ?: 0.dp)),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(if (asGrid) 14.dp else 4.dp),
        ) {
            if (frame != null) {
                item(key = "top", span = { GridItemSpan(maxLineSpan) }, contentType = "top") {
                    Spacer(Modifier.height(frame.lead))
                }
            }
            sections.forEach { (heading, entries) ->
                if (heading == null && frame != null) {
                    Unit
                } else if (heading == null) {
                    item(key = "top", span = { GridItemSpan(maxLineSpan) }, contentType = "top") { Spacer(Modifier) }
                } else {
                    stickyHeader(key = "heading:$heading", contentType = "heading") { LetterHeading(heading) }
                }
                items(entries, key = { "entry:${key(it)}" }, contentType = { "entry" }) { entry(it) }
            }
        }
        // Spec 002, REQ-50
        if (label != null) {
            val before = if (frame != null && sections.firstOrNull()?.first != null) 1 else 0
            FastScroll(state, below = frame?.beyond ?: 0.dp) { sections.labelAt((it - before).coerceAtLeast(0), label) }
        }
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
    subtitle: String?,
    asGrid: Boolean,
    greyed: Boolean = false,
    titleLines: Int = 1,
    favorite: Boolean = false,
    sounding: Boolean = false,
    onOptions: (() -> Unit)? = null,
    covers: List<File>? = null,
    heart: Dp? = null,
    mark: Mark? = null,
    @DrawableRes missing: Int = R.drawable.cover_missing,
    selected: Boolean? = null,
    onHold: (() -> Unit)? = onOptions,
    onClick: (() -> Unit)?,
) {
    val options: @Composable () -> Unit = {
        if (onOptions != null && selected == null) {
            IconAction(
                icon = R.drawable.ic_options,
                description = stringResource(R.string.action_collection_options, title),
                size = if (asGrid) 36.dp else 44.dp,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = onOptions,
            )
        }
    }
    // Spec 046, REQ-6 REQ-9
    val held = onHold.takeIf { selected == null }
    val select = stringResource(R.string.selection_start)
    if (asGrid) {
        Column(
            modifier = Modifier
                .greyedWhen(greyed)
                .then(
                    if (onClick == null && held == null) {
                        Modifier
                    } else {
                        Modifier.combinedClickable(
                            onClick = onClick ?: {},
                            onLongClickLabel = select.takeIf { held != null },
                            onLongClick = held,
                        )
                    },
                )
                .spokenAsUnavailable(greyed)
                .then(if (selected == null) Modifier else Modifier.semantics { this.selected = selected }),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box {
                FavoriteCover(
                    favorite,
                    if (selected != true) {
                        Modifier
                    } else {
                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                    },
                ) {
                    if (covers != null) {
                        PlaylistCover(covers, Modifier.fillMaxWidth().aspectRatio(1f), radius = 10.dp, heart = heart, missing = missing)
                    } else {
                        Cover(cover, Modifier.fillMaxWidth().aspectRatio(1f), radius = 10.dp, greyed = greyed, missing = missing)
                    }
                    if (selected == true) Box(Modifier.fillMaxWidth().aspectRatio(1f).darkened(10.dp))
                }
                if (selected != null && !greyed) CornerTick(selected)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TwoLines(title, subtitle, Modifier.weight(1f), titleLines = titleLines, mark = mark)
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
            onLongClick = held,
            sounding = sounding,
            selected = selected,
            trailing = { options() },
        ) {
            FavoriteCover(favorite, small = true) { Cover(cover, Modifier.size(56.dp), greyed = greyed, missing = missing) }
        }
    }
}
