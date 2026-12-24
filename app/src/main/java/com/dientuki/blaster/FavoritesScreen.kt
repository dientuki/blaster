package com.dientuki.blaster

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

// Spec 002, REQ-57
// Spec 015, REQ-7 REQ-8 REQ-9 REQ-12 NFR-6
@Composable
fun FavoritesScreen(
    library: Library,
    onBack: () -> Unit,
    navigate: (Route, String) -> Unit,
    play: (List<Song>, Song) -> Unit,
    shuffle: (List<Song>) -> Unit,
) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val saved by app.favorites.paths.collectAsState()
    val paths = saved ?: return
    val unknownArtist = stringResource(R.string.unknown_artist)
    val songs = remember(paths, library) { favoriteSongs(paths, library, unknownArtist) }

    Column(Modifier.fillMaxSize()) {
        TitleBar("", onBack)
        FavoritesHeader(
            songCount = songs.size,
            playable = songs.any { it.available },
            onPlay = { songs.firstOrNull { it.available }?.let { play(songs, it) } },
            onShuffle = { shuffle(songs) },
        )
        if (songs.isEmpty()) {
            EmptyText(R.string.favorites_empty, Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 24.dp))
        }
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(songs, key = { it.path }, contentType = { "song" }) { song ->
                ListRow(
                    title = song.title,
                    subtitle = joinedArtists(song),
                    onClick = { play(songs, song) }.takeIf { song.available },
                    greyed = !song.available,
                    titleLines = SONG_TITLE_LINES,
                    trailing = {
                        Duration(song.seconds)
                        SongOptions(song, onPlay = { play(songs, song) }, navigate = navigate, openGreyed = true)
                    },
                ) {
                    Cover(song.cover, Modifier.size(48.dp), greyed = !song.available)
                }
            }
        }
    }
}

@Composable
private fun FavoritesHeader(songCount: Int, playable: Boolean, onPlay: () -> Unit, onShuffle: () -> Unit) {
    Row(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Box(
            modifier = Modifier
                .size(132.dp)
                .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_favorite_filled),
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.playlist_favorites), style = MaterialTheme.typography.headlineSmall)
            Text(
                text = pluralStringResource(R.plurals.song_count, songCount, songCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayButtons(playable, onPlay, onShuffle)
            }
        }
    }
}
