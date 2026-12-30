package com.dientuki.blaster

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

// Spec 002, REQ-18
// Spec 008, REQ-1 REQ-6
@Composable
fun PlaylistsScreen(
    loaded: Boolean,
    play: (PlaylistRef, List<Song>, Song) -> Unit,
    shuffle: (PlaylistRef, List<Song>) -> Unit,
    navigate: (Route, String) -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as BlasterApplication
    val favorites by app.favorites.paths.collectAsState()
    val playlists by app.playlists.all.collectAsState()
    val smart by app.smartPlaylists.all.collectAsState()
    val found by app.smartPlaylists.songs.collectAsStateWithLifecycle()
    val library = LocalLibrary.current
    var choosing by rememberSaveable { mutableStateOf(false) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var renaming by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    // Spec 038, REQ-1
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) app.playlistImport.open(uri, fromApp = false)
    }
    // Spec 002, REQ-18
    val rows = remember(playlists, smart, found) { playlistRows(playlists.orEmpty(), smart.orEmpty(), found) }
    // Spec 038, REQ-20
    val options = rememberPlaylistOptions(
        play = play,
        shuffle = shuffle,
        loaded = loaded,
        rename = { renaming = it.ref.saved() },
        editRules = { navigate(Route.SmartRules, RulesFor.edit(it.ref.id)) },
        export = { playlist ->
            val paths = playlist.paths
            if (paths != null) {
                scope.launch {
                    if (!sharePlaylist(context, playlist.name, paths, library, app.unknownArtists)) {
                        app.exportFailed()
                    }
                }
            }
        },
        delete = { deleting = it.ref.saved() },
    )

    val list = rememberLazyListState()
    SavePictures(list, Triple(favorites, rows, library)) {
        val lists = listOf(favorites.orEmpty()) + rows.map { it.paths.orEmpty() }
        lists.map { paths -> firstCovers(paths.asSequence().map { library.songAt(it) }) }
    }

    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.nav_playlists)) {
            IconAction(R.drawable.ic_import, stringResource(R.string.playlist_import)) { picker.launch(arrayOf("*/*")) }
            IconAction(R.drawable.ic_add, stringResource(R.string.playlist_new)) { choosing = true }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = list,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // Spec 002, REQ-18
            item(key = "favorites") {
                val count = favorites.orEmpty().size
                val name = stringResource(R.string.playlist_favorites)
                val open = { options(ChosenPlaylist(PlaylistRef.favorites, name, favorites.orEmpty())) }
                ListRow(
                    title = name,
                    subtitle = pluralStringResource(R.plurals.song_count, count, count),
                    onClick = { navigate(Route.Favorites, "") },
                    onLongClick = open,
                    trailing = { PlaylistOptionsButton(name, open) },
                ) {
                    val covers = remember(favorites, library) {
                        firstCovers(favorites.orEmpty().asSequence().map { library.songAt(it) })
                    }
                    PlaylistCover(covers, Modifier.size(48.dp), heart = 24.dp)
                }
            }
            items(rows, key = { it.ref.saved() }) { playlist ->
                val count = playlist.paths?.size
                val covers = remember(playlist, library) {
                    firstCovers(playlist.paths.orEmpty().asSequence().map { library.songAt(it) })
                }
                val open = { options(ChosenPlaylist(playlist.ref, playlist.name, playlist.paths)) }
                ListRow(
                    title = playlist.name,
                    subtitle = count?.let { pluralStringResource(R.plurals.song_count, it, it) }.orEmpty(),
                    onClick = {
                        val route = if (playlist.ref.kind == PlaylistKind.Smart) Route.SmartPlaylist else Route.Playlist
                        navigate(route, playlist.ref.id.toString())
                    },
                    onLongClick = open,
                    mark = markOf(playlist.ref.kind),
                    trailing = { PlaylistOptionsButton(playlist.name, open) },
                ) {
                    PlaylistCover(covers, Modifier.size(48.dp))
                }
            }
            if (playlists?.isEmpty() == true && smart?.isEmpty() == true) {
                item(key = "empty") {
                    EmptyText(R.string.playlists_empty, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp))
                }
            }
        }
    }

    // Spec 042, REQ-17
    if (choosing) {
        NewPlaylistSheet(
            onManual = {
                choosing = false
                creating = true
            },
            onSmart = {
                choosing = false
                navigate(Route.SmartRules, it?.let(RulesFor::example) ?: RulesFor.new)
            },
            onDismiss = { choosing = false },
        )
    }

    if (creating) {
        NewPlaylistDialog(
            onCreate = {
                creating = false
                app.playlists.send(emptyList(), emptyList(), it)
            },
            onDismiss = { creating = false },
        )
    }

    // Spec 008, REQ-16
    rows.find { it.ref.saved() == renaming }?.let { playlist ->
        RenamePlaylistDialog(
            ref = playlist.ref,
            name = playlist.name,
            onRename = {
                renaming = null
                if (playlist.ref.kind == PlaylistKind.Smart) {
                    app.smartPlaylists.rename(playlist.ref.id, it)
                } else {
                    app.playlists.rename(playlist.ref.id, it)
                }
            },
            onDismiss = { renaming = null },
        )
    }

    rows.find { it.ref.saved() == deleting }?.let { playlist ->
        DeleteDialog(
            name = playlist.name,
            onConfirm = {
                deleting = null
                if (playlist.ref.kind == PlaylistKind.Smart) {
                    app.smartPlaylists.delete(playlist.ref.id)
                } else {
                    app.playlists.delete(playlist.ref.id)
                }
            },
            onDismiss = { deleting = null },
        )
    }
}

class PlaylistRow(val ref: PlaylistRef, val name: String, val paths: List<String>?)

// Spec 042, REQ-10
fun playlistRows(
    manual: List<Playlist>,
    smart: List<SmartPlaylist>,
    found: Map<Long, List<Song>?>?,
): List<PlaylistRow> = (
    manual.map { PlaylistRow(PlaylistRef(PlaylistKind.Manual, it.id), it.name, it.paths) } +
        smart.map { one ->
            PlaylistRow(PlaylistRef(PlaylistKind.Smart, one.id), one.name, found?.get(one.id)?.map { it.path })
        }
    ).sortedByName { it.name }

@Composable
private fun PlaylistOptionsButton(name: String, onClick: () -> Unit) {
    IconAction(
        icon = R.drawable.ic_options,
        description = stringResource(R.string.action_collection_options, name),
        size = 44.dp,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        onClick = onClick,
    )
}
