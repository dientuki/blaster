package com.dientuki.blaster

import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.Player
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

@Composable
fun BlasterApp() {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val nowPlaying by app.nowPlaying.collectAsState()
    val miniPlayerVisible by app.miniPlayerVisible.collectAsState()
    val player = rememberController()
    val favorites by app.favorites.paths.collectAsState()
    // Spec 002, REQ-2
    var places by rememberSaveable(stateSaver = Places.Saver) { mutableStateOf(Places()) }
    val screenStates = rememberSaveableStateHolder()
    val screen = places.current
    // Spec 022, REQ-11
    var visit by rememberSaveable { mutableStateOf(0) }

    fun moveTo(next: Places) {
        (places.screens - next.screens.toSet()).forEach { screenStates.removeState(it.id) }
        // Spec 046, REQ-9
        val selected = app.selection.value
        if (selected != null && (next.section != places.section || next.screens.none { it.id == selected.screen })) {
            app.selection.value = null
        }
        places = next
    }
    val activity = LocalActivity.current
    // Spec 029, REQ-4
    val back: () -> Unit = { places.back()?.let(::moveTo) ?: activity?.moveTaskToBack(true) }
    // Spec 042, REQ-17
    val navigate: (Route, String) -> Unit = { route, argument ->
        val from = if (route == Route.SmartRules) places.go(Section.Playlists) else places
        moveTo(from.open(route, argument))
    }
    // Spec 015, REQ-10
    fun playFrom(songs: List<Song>, from: Song, shuffled: Boolean, kind: QueueKind, name: QueueName?) {
        player?.playQueue(songs, from, shuffled, kind, name)
    }
    // Spec 042, REQ-22 NFR-9
    fun playAll(songs: List<Song>, from: Song, kind: QueueKind, name: QueueName?, of: PlaylistRef? = null) {
        if (!from.available) return
        playFrom(songs, from, shuffled = false, kind, name)
        if (player != null) of?.let(app.playlistUses::add)
    }
    fun shuffleAll(songs: List<Song>, kind: QueueKind, name: QueueName?, of: PlaylistRef? = null) {
        val first = songs.filter { it.available }.randomOrNull() ?: return
        playFrom(songs, first, shuffled = true, kind, name)
        if (player != null) of?.let(app.playlistUses::add)
    }
    // Spec 044, REQ-9
    fun nameOf(ref: PlaylistRef): QueueName? = when (ref.kind) {
        PlaylistKind.Favorites -> QueueName.Favorites
        PlaylistKind.Manual -> app.playlists.all.value?.find { it.id == ref.id }?.name?.let(QueueName::Own)
        PlaylistKind.Smart -> app.smartPlaylists.all.value?.find { it.id == ref.id }?.name?.let(QueueName::Own)
    }
    fun albumName(of: Song?): QueueName? =
        of?.let { app.library.value?.album(it.albumId) }?.title?.let(QueueName::Own)
    val playOf: (PlaylistRef, List<Song>, Song) -> Unit = { ref, songs, from ->
        playAll(songs, from, QueueKind.Playlist, nameOf(ref), ref)
    }
    val shuffleOf: (PlaylistRef, List<Song>) -> Unit = { ref, songs ->
        shuffleAll(songs, QueueKind.Playlist, nameOf(ref), ref)
    }
    val play: PlayQueue = { songs, from, name -> playAll(songs, from, QueueKind.Ordinary, name) }
    val shuffle: ShuffleQueue = { songs, name -> shuffleAll(songs, QueueKind.Ordinary, name) }
    // Spec 017, REQ-6
    val playAlbum: (List<Song>, Song) -> Unit = { songs, from ->
        playAll(songs, from, QueueKind.Album, albumName(from))
    }
    val shuffleAlbum: (List<Song>) -> Unit = { songs ->
        shuffleAll(songs, QueueKind.Album, albumName(songs.firstOrNull()))
    }
    val library by app.library.collectAsStateWithLifecycle()
    // Spec 042, REQ-6
    val drawn = rememberSaveable { Random.nextLong() }
    LaunchedEffect(drawn) { app.smartPlaylists.seed.value = drawn }
    // Spec 042, REQ-23
    var playlistOrder by rememberSaveable { mutableStateOf<ArrayList<String>?>(null) }
    var orderSettled by rememberSaveable { mutableStateOf(false) }
    // Spec 019, REQ-8 REQ-9; Spec 039, REQ-5
    var randomRow by rememberSaveable { mutableStateOf(RandomRow()) }
    LaunchedEffect(library) { library?.let { randomRow = it.filled(randomRow) } }
    // Spec 016, REQ-2
    var mixes by rememberSaveable { mutableStateOf<MixSet?>(null) }
    var mixesSettled by rememberSaveable { mutableStateOf(false) }
    // Spec 039, REQ-1 REQ-3 REQ-5 REQ-6 NFR-2
    var mixesAsked by rememberSaveable { mutableStateOf(false) }
    var refreshes by rememberSaveable { mutableStateOf(0) }
    val refresh: () -> Unit = {
        app.scanner.request()
        library?.let { randomRow = it.refreshed(randomRow) }
        mixesAsked = true
        refreshes++
    }
    if (screen.route != Route.Home) {
        SideEffect {
            mixesSettled = false
            orderSettled = false
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (activity?.isChangingConfigurations != true) {
            mixesSettled = false
            orderSettled = false
        }
    }
    // Spec 038, REQ-4 REQ-19
    val importQuestion by app.playlistImport.question.collectAsState()
    LaunchedEffect(importQuestion) {
        if (importQuestion != null) moveTo(places.go(Section.Playlists))
    }
    BackHandler(onBack = back)
    ScanTrigger(app)
    val notices = remember { SnackbarHostState() }
    PlaybackNotices(app, notices)
    UndoNotice(app, notices)

    val radio = rememberRadio(app, player)
    // Spec 028, REQ-2
    val currentSong = nowPlaying?.song?.let { library?.songAt(it.path) ?: it }

    val onPlayer = screen.route == Route.NowPlaying
    // Spec 002, REQ-75
    val comet = if (onPlayer) rememberComet() else null

    CompositionLocalProvider(
        LocalComet provides comet,
        LocalLibrary provides (library ?: noLibrary),
        LocalPlayer provides player,
        LocalCurrentSong provides currentSong,
        LocalRadio provides radio,
        LocalFavorites provides favorites.orEmpty().toSet(),
        LocalScreenId provides screen.id,
    ) {
        val bars = MaterialTheme.colorScheme.surfaceContainer
        // Spec 002, REQ-34
        if (onPlayer) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                Ambilight(nowPlaying?.song?.cover, comet)
            }
        }
        Scaffold(
            containerColor = if (onPlayer) Color.Transparent else MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(notices) },
            bottomBar = {
                Column(
                    Modifier
                        .background(if (onPlayer) Color.Transparent else bars)
                        .navigationBarsPadding(),
                ) {
                    // Spec 002, REQ-4
                    if (screen.route != Route.NowPlaying) {
                        AnimatedVisibility(miniPlayerVisible) {
                            SwipeableMiniPlayer(app, miniPlayerVisible, nowPlaying, player) {
                                navigate(Route.NowPlaying, "")
                            }
                        }
                    }
                    BottomBar(places.highlighted, lined = !onPlayer) {
                        val next = places.go(it)
                        if (next != places) visit++
                        moveTo(next)
                    }
                }
            },
        ) { innerPadding ->
            // Spec 022, NFR-5
            Box(Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding).imePadding()) {
                screenStates.SaveableStateProvider(screen.id) {
                    when (screen.route) {
                        Route.Home -> {
                            RenewMixes(app, { mixes }, { !mixesSettled }, { mixesAsked }) { made, refreshed ->
                                mixes = made
                                mixesSettled = true
                                if (refreshed) mixesAsked = false
                            }
                            val random = randomRow.albums
                            OrderPlaylists(app, refreshes, { !orderSettled }) {
                                playlistOrder = it
                                orderSettled = true
                            }
                            HomeScreen(
                                random,
                                mixes,
                                playlistOrder,
                                refreshes,
                                refresh,
                                navigate,
                                play,
                                playAlbum,
                                shuffleAlbum,
                                playOf,
                                shuffleOf,
                            )
                        }
                        // Spec 016, REQ-17
                        Route.Mix -> library?.let { music ->
                            val resources = LocalResources.current
                            val cards = remember(music, mixes, resources) { music.mixCards(mixes, resources) }
                            Found(cards, { all -> all.find { it.name.kind.name == screen.argument } }, back) {
                                MixScreen(it, music, back, navigate, play, shuffle)
                            }
                        }
                        // Spec 029, NFR-4
                        Route.Library -> library?.let { LibraryScreen(visit, navigate, play, shuffle, playAlbum, shuffleAlbum) }
                        Route.ArtistAlbums -> Found(library, { it.artist(screen.argument) }, back) { artist ->
                            ArtistAlbumsScreen(artist, back, navigate, play, shuffle, playAlbum, shuffleAlbum)
                        }
                        Route.GenreAlbums -> Found(library, { it.genre(screen.argument) }, back) { genre ->
                            GenreScreen(genre, visit, back, navigate, play, shuffle, playAlbum, shuffleAlbum)
                        }
                        // Spec 047, REQ-8 NFR-1
                        Route.DecadeAlbums -> Found(library, { it.decade(screen.argument) }, back) { decade ->
                            DecadeScreen(decade, visit, back, navigate, play, shuffle, playAlbum, shuffleAlbum)
                        }
                        Route.AlbumDetail -> Found(library, { it.album(screen.argument) }, back) { album ->
                            AlbumScreen(album, back, navigate, playAlbum, shuffleAlbum)
                        }
                        Route.SongInfo -> Found(library, { it.song(screen.argument) }, back) { song ->
                            SongInfoScreen(song, back)
                        }
                        Route.AlbumInfo -> Found(library, { it.album(screen.argument) }, back) { album ->
                            AlbumInfoScreen(album, back)
                        }
                        Route.Folders -> FoldersScreen(back)
                        Route.NowPlaying -> NowPlayingScreen(nowPlaying, player, navigate) { navigate(Route.Queue, "") }
                        Route.Queue -> QueueScreen(nowPlaying, player, back)
                        Route.Playlists -> {
                            val playlists by app.playlists.all.collectAsState()
                            val smart by app.smartPlaylists.all.collectAsState()
                            if (playlists != null && smart != null && favorites != null) {
                                PlaylistsScreen(
                                    loaded = library != null,
                                    play = playOf,
                                    shuffle = shuffleOf,
                                    navigate = navigate,
                                )
                            }
                        }
                        Route.Playlist -> library?.let { music ->
                            val playlists by app.playlists.all.collectAsState()
                            Found(playlists, { all -> all.find { it.id == screen.argument.toLong() } }, back) {
                                UserPlaylistScreen(
                                    playlist = it,
                                    library = music,
                                    onBack = back,
                                    navigate = navigate,
                                    play = { songs, from -> playOf(PlaylistRef(PlaylistKind.Manual, it.id), songs, from) },
                                    shuffle = { songs -> shuffleOf(PlaylistRef(PlaylistKind.Manual, it.id), songs) },
                                )
                            }
                        }
                        Route.SmartPlaylist -> library?.let { music ->
                            val smart by app.smartPlaylists.all.collectAsState()
                            Found(smart, { all -> all.find { it.id == screen.argument.toLong() } }, back) {
                                SmartPlaylistScreen(
                                    playlist = it,
                                    library = music,
                                    onBack = back,
                                    navigate = navigate,
                                    play = { songs, from -> playOf(PlaylistRef(PlaylistKind.Smart, it.id), songs, from) },
                                    shuffle = { songs -> shuffleOf(PlaylistRef(PlaylistKind.Smart, it.id), songs) },
                                )
                            }
                        }
                        Route.SmartRules -> SmartRulesScreen(screen.argument, back) {
                            moveTo(places.replaced(screen.id, Route.SmartPlaylist, it.toString()))
                        }
                        Route.Favorites -> library?.let {
                            FavoritesScreen(
                                library = it,
                                onBack = back,
                                navigate = navigate,
                                play = { songs, from -> playOf(PlaylistRef.favorites, songs, from) },
                                shuffle = { songs -> shuffleOf(PlaylistRef.favorites, songs) },
                            )
                        }
                        Route.Settings -> SettingsScreen(navigate)
                        Route.History -> HistoryScreen(back) { songs, from -> play(songs, from, QueueName.History) }
                        Route.Statistics -> StatisticsScreen(back, navigate) { songs, from -> play(songs, from, null) }
                        Route.HomeSettings -> HomeSettingsScreen(back)
                        Route.LockSettings -> LockSettingsScreen(back)
                        Route.CrossfadeSettings -> CrossfadeSettingsScreen(back)
                        Route.FadeSettings -> FadeSettingsScreen(back)
                        Route.MuteSettings -> MuteSettingsScreen(back)
                        Route.EyeCandySettings -> EyeCandyScreen(back)
                        Route.Errors -> ErrorsScreen(back)
                        Route.Export -> ExportScreen(back)
                        Route.About -> AboutScreen(back)
                    }
                }
            }
        }
        importQuestion?.let {
            PlaylistImportDialog(it, onAnswer = app.playlistImport::answer, onCancel = app.playlistImport::cancel)
        }
    }
}

private val noLibrary = Library(emptyList())

// Spec 009, REQ-1 REQ-2 REQ-6 REQ-11 NFR-1
@Composable
private fun rememberRadio(app: BlasterApplication, player: Player?): RadioActions {
    val scope = rememberCoroutineScope()
    return remember(app, player) {
        suspend fun <T> find(origin: RadioOrigin, choose: Library.(RadioSeed, Set<String>) -> List<T>): List<T> {
            val library = app.library.value ?: return emptyList()
            // Spec 047, REQ-13
            val heard = if (origin is RadioOrigin.OfDecade) app.listens.songs().first().orEmpty() else emptyList()
            val seed = library.seedOf(origin, app.unnamedArtists, heard) ?: return emptyList()
            val folders = app.libraryFolders.connected().mapTo(HashSet()) { it.uri.toString() }
            return withContext(Dispatchers.Default) { library.choose(seed, folders) }
        }
        RadioActions(
            play = { origin ->
                scope.launch {
                    val tapped = SystemClock.elapsedRealtime()
                    val songs = find(origin) { seed, folders -> startRadio(seed, folders, Random.Default) }
                    if (player == null) return@launch
                    if (songs.isEmpty()) {
                        app.notices.trySend(Notice.NothingSimilar)
                        return@launch
                    }
                    player.playRadio(songs, origin, app.library.value?.radioName(origin))
                    val took = SystemClock.elapsedRealtime() - tapped
                    Log.i(PLAYBACK_LOG, "Radio ${origin.text}: started with ${songs.size}, $took ms")
                }
            },
        )
    }
}

// Spec 007, REQ-8
// Spec 008, REQ-12
@Composable
private fun <S : Any, T : Any> Found(source: S?, find: (S) -> T?, onMissing: () -> Unit, content: @Composable (T) -> Unit) {
    if (source == null) return
    val entry = find(source)
    if (entry == null) LaunchedEffect(Unit) { onMissing() } else content(entry)
}

// Spec 006, REQ-1
@Composable
private fun ScanTrigger(app: BlasterApplication) {
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var known = emptySet<String>()
            app.libraryFolders.folders.collect { folders ->
                val connected = folders.filter { it.state == FolderState.Connected }.map { it.uri.toString() }.toSet()
                if ((connected - known).isNotEmpty()) app.scanner.request(connected)
                known = connected
            }
        }
    }
}

// Spec 042, REQ-20 REQ-23 NFR-7 NFR-8
@Composable
private fun OrderPlaylists(
    app: BlasterApplication,
    refreshes: Int,
    entering: () -> Boolean,
    onOrdered: (ArrayList<String>) -> Unit,
) {
    val manual by app.playlists.all.collectAsState()
    val smart by app.smartPlaylists.all.collectAsState()
    val favoritesName = stringResource(R.string.playlist_favorites)
    var ordered by rememberSaveable { mutableStateOf(refreshes) }
    val made = manual ?: return
    val rules = smart ?: return
    val entered = entering()
    LaunchedEffect(refreshes, entered) {
        if (!entered && ordered == refreshes) return@LaunchedEffect
        ordered = refreshes
        val named = listOf(PlaylistRef.favorites to favoritesName) +
            playlistRows(made, rules, null).map { it.ref to it.name }
        onOrdered(ArrayList(homeOrder(named, app.playlistUses.read()).map { it.saved() }))
    }
}

// Spec 044, REQ-2 REQ-4
// Spec 046, REQ-4
@Composable
fun UndoNotice(app: BlasterApplication, notices: SnackbarHostState) {
    val editor by app.queueEditor.collectAsState()
    val resources = LocalResources.current
    val removed = stringResource(R.string.queue_song_removed)
    val cleared = stringResource(R.string.queue_cleared)
    val undo = stringResource(R.string.queue_undo)
    LaunchedEffect(editor) {
        val edits = editor ?: return@LaunchedEffect
        edits.offer.collectLatest { offer ->
            if (offer == null) return@collectLatest
            app.undo.withdraw()
            notices.currentSnackbarData?.dismiss()
            val result = notices.showSnackbar(
                message = if (offer.cleared) cleared else removed,
                actionLabel = undo,
                duration = SnackbarDuration.Indefinite,
            )
            if (result == SnackbarResult.ActionPerformed) edits.undo()
        }
    }
    LaunchedEffect(app, resources) {
        app.undo.offer.collectLatest { offer ->
            if (offer == null) return@collectLatest
            notices.currentSnackbarData?.dismiss()
            val result = notices.showSnackbar(
                message = resources.getString(offer.text),
                actionLabel = undo,
                duration = SnackbarDuration.Indefinite,
            )
            if (result == SnackbarResult.ActionPerformed) app.undo.take()
        }
    }
}

// Spec 002, REQ-41
@Composable
private fun PlaybackNotices(app: BlasterApplication, notices: SnackbarHostState) {
    val owner = LocalLifecycleOwner.current
    val context = LocalContext.current
    LaunchedEffect(owner, context) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            for (notice in app.notices) notices.showSnackbar(textOf(context, notice))
        }
    }
}

private fun textOf(context: Context, notice: Notice): String = when (notice) {
    Notice.SongFailed -> context.getString(R.string.play_song_failed)
    Notice.NoSound -> context.getString(R.string.no_sound_waiting)
    is Notice.FolderUnavailable -> context.getString(
        R.string.play_folder_unavailable,
        notice.folder.path.ifEmpty { context.getString(locationName(notice.folder)) },
    )
    Notice.FavoritesSaveFailed -> context.getString(R.string.favorites_save_failed)
    Notice.NothingSimilar -> context.getString(R.string.radio_nothing_similar)
    is Notice.SongsAdded -> notice.playlists.singleOrNull()
        ?.let { context.getString(R.string.playlist_added, it) }
        ?: context.resources.getQuantityString(
            R.plurals.playlist_added_several,
            notice.playlists.size,
            notice.playlists.size,
        )
    Notice.PlaylistSaveFailed -> context.getString(R.string.playlist_save_failed)
    Notice.ExportFailed -> context.getString(R.string.export_failed)
    Notice.OutputFailed -> context.getString(R.string.output_failed)
    is Notice.CopyImported -> if (notice.notFound == 0) {
        context.getString(R.string.import_done)
    } else {
        context.resources.getQuantityString(R.plurals.import_done_missing, notice.notFound, notice.notFound)
    }
    is Notice.ImportFailed -> context.getString(notice.text)
    Notice.PlaylistExportFailed -> context.getString(R.string.playlist_export_failed)
    Notice.RulesSaveFailed -> context.getString(R.string.smart_save_failed)
    Notice.HeardFailed -> context.getString(R.string.smart_heard_failed)
    is Notice.QueueSaved -> context.getString(R.string.queue_saved, notice.name)
    is Notice.PlaylistImported -> if (notice.notFound == 0) {
        context.getString(R.string.playlist_imported, notice.name)
    } else {
        context.resources.getQuantityString(
            R.plurals.playlist_imported_missing,
            notice.notFound,
            notice.name,
            notice.notFound,
        )
    }
}

// Spec 029, REQ-6
@Composable
private fun SwipeableMiniPlayer(
    app: BlasterApplication,
    shown: Boolean,
    nowPlaying: NowPlaying?,
    player: Player?,
    onOpen: () -> Unit,
) {
    val swipe = rememberSwipeToDismissBoxState()
    val scope = rememberCoroutineScope()
    val playing = nowPlaying?.playing == true
    LaunchedEffect(shown, playing) {
        if (shown) swipe.snapTo(SwipeToDismissBoxValue.Settled)
    }
    SwipeToDismissBox(
        state = swipe,
        backgroundContent = {},
        enableDismissFromStartToEnd = !playing,
        enableDismissFromEndToStart = !playing,
        // Spec 040, REQ-7
        onDismiss = {
            if (app.dismissMiniPlayer()) {
                player?.pause()
            } else {
                scope.launch { swipe.snapTo(SwipeToDismissBoxValue.Settled) }
            }
        },
    ) {
        MiniPlayer(nowPlaying, player, onOpen)
    }
}

// Spec 002, REQ-4
@Composable
private fun MiniPlayer(nowPlaying: NowPlaying?, player: Player?, onOpen: () -> Unit) {
    val song = nowPlaying?.song
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 10.dp, end = 8.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f).clickable(onClick = onOpen),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FadingCover(song?.cover, Modifier.size(48.dp), radius = 8.dp, empty = song == null)
                TwoLines(song?.title, song?.let { joinedArtists(it) }, Modifier.weight(1f))
            }
            TransportButtons(player, nowPlaying, large = false)
        }
    }
}

@Composable
private fun BottomBar(current: Section?, lined: Boolean, onOpen: (Section) -> Unit) {
    HorizontalDivider(color = if (lined) MaterialTheme.colorScheme.outlineVariant else Color.Transparent)
    Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Section.entries.forEach { section ->
            val (icon, label) = when (section) {
                Section.Home -> R.drawable.ic_home to R.string.nav_home
                Section.Library -> R.drawable.ic_library to R.string.nav_library
                Section.Playlists -> R.drawable.ic_list to R.string.nav_playlists
                Section.Settings -> R.drawable.ic_settings to R.string.nav_settings
            }
            val selected = section == current
            val accent = MaterialTheme.colorScheme.primary
            val neutral = MaterialTheme.colorScheme.onSurface
            val content = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
            val shape = RoundedCornerShape(14.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .clip(shape)
                    .background(if (selected) accent.copy(alpha = 0.12f) else neutral.copy(alpha = 0.04f))
                    .border(1.dp, if (selected) accent.copy(alpha = 0.6f) else neutral.copy(alpha = 0.14f), shape)
                    .selectable(selected, role = Role.Tab) { onOpen(section) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
            ) {
                Icon(painterResource(icon), contentDescription = null, Modifier.size(22.dp), content)
                Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = content, maxLines = 1)
            }
        }
    }
}
