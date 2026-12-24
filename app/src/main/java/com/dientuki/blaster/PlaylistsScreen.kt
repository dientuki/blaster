package com.dientuki.blaster

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

// Spec 002, REQ-18
@Composable
fun PlaylistsScreen(onOpenFavorites: () -> Unit) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val favorites by app.favorites.paths.collectAsState()
    val resources = LocalResources.current
    val playlists = remember(resources) { mockPlaylists(resources) }
    val separator = stringResource(R.string.detail_separator)

    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.nav_playlists))
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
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
            items(playlists, key = { it.name }) { playlist ->
                val count = pluralStringResource(R.plurals.song_count, playlist.songCount, playlist.songCount)
                val origin = if (playlist.madeHere) separator + stringResource(R.string.playlist_made_here) else ""
                ListRow(playlist.name, count + origin) {
                    PlaylistIcon(R.drawable.ic_list)
                }
            }
        }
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
