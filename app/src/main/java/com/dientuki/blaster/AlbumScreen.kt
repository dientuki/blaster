package com.dientuki.blaster

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

// Spec 002, REQ-11 REQ-12 REQ-28
@Composable
fun AlbumScreen(
    album: Album,
    currentSong: Song?,
    onBack: () -> Unit,
    navigate: (Route, String) -> Unit,
    play: (List<Song>, Song) -> Unit,
    shuffle: (List<Song>) -> Unit,
) {
    val discs = album.songs.groupBy { it.disc }
    val showOptions = rememberAlbumOptions(navigate)
    Column(Modifier.fillMaxSize()) {
        TitleBar("", onBack)
        AlbumHeader(
            album = album,
            onPlay = { album.songs.firstOrNull { it.available }?.let { play(album.songs, it) } },
            onShuffle = { shuffle(album.songs) },
            onOptions = { showOptions(album) },
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            discs.forEach { (disc, songs) ->
                if (discs.size > 1) {
                    stickyHeader(key = "disc:$disc", contentType = "disc") { DiscHeading(disc) }
                }
                itemsIndexed(songs, key = { _, song -> "song:${song.id}" }, contentType = { _, _ -> "song" }) { index, song ->
                    ListRow(
                        title = song.title,
                        subtitle = joinedArtists(song),
                        highlighted = song.id == currentSong?.id,
                        onClick = { play(album.songs, song) }.takeIf { song.available },
                        greyed = !song.available,
                        titleLines = SONG_TITLE_LINES,
                        trailing = {
                            Duration(song.seconds)
                            SongOptions(song, onPlay = { play(album.songs, song) }, navigate = navigate, fromAlbum = true)
                        },
                    ) {
                        Text(
                            text = (index + 1).toString(),
                            modifier = Modifier.width(22.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscHeading(disc: Int) {
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(top = 6.dp)) {
        Text(
            text = stringResource(R.string.disc_number, disc),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        HorizontalDivider(Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun AlbumHeader(album: Album, onPlay: () -> Unit, onShuffle: () -> Unit, onOptions: () -> Unit) {
    Row(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Cover(album.cover, Modifier.size(132.dp), radius = 10.dp, greyed = !album.available)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(album.title, style = MaterialTheme.typography.headlineSmall)
            Text(album.artists.joinToString(stringResource(R.string.detail_separator)), style = MaterialTheme.typography.bodyMedium)
            // Spec 002, REQ-45
            val details = listOfNotNull(
                album.year?.toString(),
                album.genres.joinToString(stringResource(R.string.genre_separator)).ifEmpty { null },
            ).joinToString(stringResource(R.string.detail_separator))
            if (details.isNotEmpty()) {
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(onClick = onPlay, enabled = album.available) {
                    Icon(painterResource(R.drawable.ic_play), contentDescription = null, Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_play))
                }
                IconAction(
                    icon = R.drawable.ic_shuffle,
                    description = stringResource(R.string.action_shuffle),
                    modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                    size = 40.dp,
                    iconSize = 20.dp,
                    enabled = album.available,
                    onClick = onShuffle,
                )
                IconAction(
                    icon = R.drawable.ic_options,
                    description = stringResource(R.string.action_collection_options, album.title),
                    size = 40.dp,
                    enabled = album.available,
                    onClick = onOptions,
                )
            }
        }
    }
}
