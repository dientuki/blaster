package com.dientuki.blaster

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

// Spec 002, REQ-18
// Spec 008, REQ-1 REQ-6
@Composable
fun PlaylistsScreen(onOpenFavorites: () -> Unit, onOpen: (Long) -> Unit) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val favorites by app.favorites.paths.collectAsState()
    val playlists by app.playlists.all.collectAsState()
    val library = LocalLibrary.current
    var creating by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.nav_playlists)) {
            IconAction(R.drawable.ic_add, stringResource(R.string.playlist_new)) { creating = true }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // Spec 002, REQ-18
            item(key = "favorites") {
                val count = favorites.orEmpty().size
                ListRow(
                    title = stringResource(R.string.playlist_favorites),
                    subtitle = pluralStringResource(R.plurals.song_count, count, count),
                    onClick = onOpenFavorites,
                ) {
                    PlaylistIcon(R.drawable.ic_favorite_filled)
                }
            }
            items(playlists.orEmpty(), key = { it.id }) { playlist ->
                val count = playlist.paths.size
                val cover = remember(playlist, library) {
                    playlist.paths.firstNotNullOfOrNull { library.songAt(it)?.cover }
                }
                ListRow(
                    title = playlist.name,
                    subtitle = pluralStringResource(R.plurals.song_count, count, count),
                    onClick = { onOpen(playlist.id) },
                ) {
                    Cover(cover, Modifier.size(48.dp))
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
}

@Composable
private fun PlaylistIcon(@DrawableRes icon: Int) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}
