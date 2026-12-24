package com.dientuki.blaster

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.Player

@Composable
fun BlasterApp() {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val nowPlaying by app.nowPlaying.collectAsState()
    val miniPlayerVisible by app.miniPlayerVisible.collectAsState()
    val player = rememberController()
    val backStack = rememberBackStack()
    val screenStates = rememberSaveableStateHolder()
    val screen = backStack.current

    val back: () -> Unit = { screenStates.removeState(backStack.pop().id) }
    val navigate: (Route, String) -> Unit = backStack::push
    val play: (List<Song>, Int) -> Unit = { songs, start ->
        player?.playQueue(songs, start)
        backStack.push(Route.NowPlaying)
    }
    val shuffle: (List<Song>) -> Unit = { songs ->
        player?.playQueue(songs, songs.indices.random(), shuffled = true)
        backStack.push(Route.NowPlaying)
    }
    BackHandler(enabled = backStack.canGoBack, onBack = back)
    ScanTrigger(app)
    val notices = remember { SnackbarHostState() }
    PlaybackNotices(app, notices)

    CompositionLocalProvider(LocalLibrary provides app.library) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(notices) },
            bottomBar = {
                Column(
                    Modifier
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .navigationBarsPadding(),
                ) {
                    // Spec 002, REQ-4
                    if (screen.route != Route.NowPlaying) {
                        AnimatedVisibility(miniPlayerVisible) {
                            MiniPlayer(nowPlaying, player) { backStack.push(Route.NowPlaying) }
                        }
                    }
                    BottomBar(screen.route.section) { backStack.push(it) }
                }
            },
        ) { innerPadding ->
            Box(Modifier.fillMaxSize().padding(innerPadding)) {
                screenStates.SaveableStateProvider(screen.id) {
                    when (screen.route) {
                        Route.Library -> LibraryScreen(navigate, play)
                        Route.ArtistAlbums -> ArtistAlbumsScreen(app.library.artist(screen.argument), back, navigate)
                        Route.GenreAlbums ->
                            GenreScreen(app.library.genre(screen.argument), back, navigate, play)
                        Route.AlbumDetail ->
                            AlbumScreen(app.library.album(screen.argument), nowPlaying?.song, back, play, shuffle)
                        Route.Folders -> FoldersScreen(back)
                        Route.NowPlaying -> NowPlayingScreen(nowPlaying, player) { backStack.push(Route.Queue) }
                        Route.Queue -> QueueScreen(nowPlaying, back)
                        Route.Playlists -> PlaylistsScreen()
                        Route.Settings -> SettingsScreen(navigate)
                        Route.History -> HistoryScreen(back, play)
                    }
                }
            }
        }
    }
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

// Spec 002, REQ-41
@Composable
private fun PlaybackNotices(app: BlasterApplication, notices: SnackbarHostState) {
    val owner = LocalLifecycleOwner.current
    val text = stringResource(R.string.play_song_failed)
    LaunchedEffect(owner, text) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            for (failure in app.songFailures) notices.showSnackbar(text)
        }
    }
}

// Spec 002, REQ-4
@Composable
private fun MiniPlayer(nowPlaying: NowPlaying?, player: Player?, onOpen: () -> Unit) {
    val song = nowPlaying?.song
    val library = LocalLibrary.current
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
                Cover(song?.let { library.albumOf(it).cover }, Modifier.size(48.dp))
                TwoLines(song?.title, song?.let { joinedArtists(it) }, Modifier.weight(1f))
            }
            TransportButtons(player, nowPlaying, large = false)
        }
    }
}

private fun sectionRoute(section: Section): Route = when (section) {
    Section.Player -> Route.NowPlaying
    Section.Library -> Route.Library
    Section.Playlists -> Route.Playlists
    Section.Settings -> Route.Settings
}

@Composable
private fun BottomBar(current: Section, onOpen: (Route) -> Unit) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Section.entries.forEach { section ->
            val (icon, label) = when (section) {
                Section.Player -> R.drawable.ic_player to R.string.nav_player
                Section.Library -> R.drawable.ic_library to R.string.nav_library
                Section.Playlists -> R.drawable.ic_list to R.string.nav_playlists
                Section.Settings -> R.drawable.ic_settings to R.string.nav_settings
            }
            val selected = section == current
            val accent = MaterialTheme.colorScheme.primary
            val content = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
            val shape = RoundedCornerShape(14.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .clip(shape)
                    .background(if (selected) accent.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.04f))
                    .border(1.dp, if (selected) accent.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.14f), shape)
                    .selectable(selected, role = Role.Tab) { onOpen(sectionRoute(section)) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
            ) {
                Icon(painterResource(icon), contentDescription = null, Modifier.size(22.dp), content)
                Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = content, maxLines = 1)
            }
        }
    }
}
