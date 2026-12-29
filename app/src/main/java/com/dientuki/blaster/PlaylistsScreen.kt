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
import kotlinx.coroutines.launch

// Spec 002, REQ-18
// Spec 008, REQ-1 REQ-6
@Composable
fun PlaylistsScreen(
    loaded: Boolean,
    play: (List<Song>, Song) -> Unit,
    shuffle: (List<Song>) -> Unit,
    onOpenFavorites: () -> Unit,
    onOpen: (Long) -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as BlasterApplication
    val favorites by app.favorites.paths.collectAsState()
    val playlists by app.playlists.all.collectAsState()
    val library = LocalLibrary.current
    var creating by rememberSaveable { mutableStateOf(false) }
    var renaming by rememberSaveable { mutableStateOf<Long?>(null) }
    var deleting by rememberSaveable { mutableStateOf<Long?>(null) }
    val scope = rememberCoroutineScope()
    // Spec 038, REQ-1
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) app.playlistImport.open(uri, fromApp = false)
    }
    // Spec 038, REQ-20
    val options = rememberPlaylistOptions(
        play = play,
        shuffle = shuffle,
        loaded = loaded,
        rename = { renaming = it.id },
        export = { playlist ->
            scope.launch {
                if (!sharePlaylist(context, playlist.name, playlist.paths, library, app.unknownArtists)) {
                    app.exportFailed()
                }
            }
        },
        delete = { deleting = it.id },
    )

    val list = rememberLazyListState()
    SavePictures(list, Triple(favorites, playlists, library)) {
        val lists = listOf(favorites.orEmpty()) + playlists.orEmpty().map { it.paths }
        lists.map { paths -> firstCovers(paths.asSequence().map { library.songAt(it) }) }
    }

    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.nav_playlists)) {
            IconAction(R.drawable.ic_import, stringResource(R.string.playlist_import)) { picker.launch(arrayOf("*/*")) }
            IconAction(R.drawable.ic_add, stringResource(R.string.playlist_new)) { creating = true }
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
                val open = { options(ChosenPlaylist(null, name, favorites.orEmpty())) }
                ListRow(
                    title = name,
                    subtitle = pluralStringResource(R.plurals.song_count, count, count),
                    onClick = onOpenFavorites,
                    onLongClick = open,
                    trailing = { PlaylistOptionsButton(name, open) },
                ) {
                    val covers = remember(favorites, library) {
                        firstCovers(favorites.orEmpty().asSequence().map { library.songAt(it) })
                    }
                    PlaylistCover(covers, Modifier.size(48.dp), heart = 24.dp)
                }
            }
            items(playlists.orEmpty(), key = { it.id }) { playlist ->
                val count = playlist.paths.size
                val covers = remember(playlist, library) {
                    firstCovers(playlist.paths.asSequence().map { library.songAt(it) })
                }
                val open = { options(ChosenPlaylist(playlist.id, playlist.name, playlist.paths)) }
                ListRow(
                    title = playlist.name,
                    subtitle = pluralStringResource(R.plurals.song_count, count, count),
                    onClick = { onOpen(playlist.id) },
                    onLongClick = open,
                    trailing = { PlaylistOptionsButton(playlist.name, open) },
                ) {
                    PlaylistCover(covers, Modifier.size(48.dp))
                }
            }
            if (playlists?.isEmpty() == true) {
                item(key = "empty") {
                    EmptyText(R.string.playlists_empty, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp))
                }
            }
        }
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
    playlists?.find { it.id == renaming }?.let { playlist ->
        RenamePlaylistDialog(
            playlist = playlist,
            onRename = {
                renaming = null
                app.playlists.rename(playlist.id, it)
            },
            onDismiss = { renaming = null },
        )
    }

    playlists?.find { it.id == deleting }?.let { playlist ->
        DeleteDialog(
            name = playlist.name,
            onConfirm = {
                deleting = null
                app.playlists.delete(playlist.id)
            },
            onDismiss = { deleting = null },
        )
    }
}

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
