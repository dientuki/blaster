package com.dientuki.blaster

import androidx.compose.foundation.background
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

// Spec 002, REQ-11 REQ-12 REQ-28
@Composable
fun AlbumScreen(
    album: Album,
    onBack: () -> Unit,
    navigate: (Route, String) -> Unit,
    play: (List<Song>, Song) -> Unit,
    shuffle: (List<Song>) -> Unit,
) {
    val discs = album.songs.groupBy { it.disc }
    val showOptions = rememberAlbumOptions(navigate)
    // Spec 046, REQ-6
    val shown = remember(album) { discs.values.flatten() }
    val (picks, chosen) = rememberSelecting(Tab.Tracks, shown, { it.path }, { it.available })
    Column(Modifier.fillMaxSize()) {
        if (picks.active) {
            SelectionBar(Tab.Tracks, shown, chosen, { it.path }, { it.available }, { listOf(it) })
        } else {
            TitleBar(album.artists.joinToString(stringResource(R.string.detail_separator)), onBack)
        }
        AlbumHeader(
            album = album,
            onPlay = { album.songs.firstOrNull { it.available }?.let { play(album.songs, it) } },
            onShuffle = { shuffle(album.songs) },
            onOptions = { showOptions(album) },
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            discs.forEach { (disc, songs) ->
                if (discs.size > 1) {
                    stickyHeader(key = "disc:$disc", contentType = "disc") { DiscHeading(disc) }
                }
                itemsIndexed(songs, key = { _, song -> "song:${song.id}" }, contentType = { _, _ -> "song" }) { index, song ->
                    val sounding = song.path == LocalCurrentSong.current?.path
                    SwipeRow(enabled = !picks.active, onFavorite = favoriteSwipe(song)) { actions ->
                        ListRow(
                            title = song.title,
                            subtitle = joinedArtists(song),
                            highlighted = sounding,
                            onClick = if (picks.active) {
                                picks.tap(song)
                            } else {
                                { play(album.songs, song) }.takeIf { song.available }
                            },
                            onLongClick = picks.start(song),
                            selected = picks.selected(song),
                            numbered = true,
                            actions = actions,
                            greyed = !song.available,
                            titleLines = SONG_TITLE_LINES,
                            sounding = sounding,
                            trailing = {
                                FavoriteMark(song)
                                Duration(song.seconds)
                                if (!picks.active) {
                                    SongOptions(song, onPlay = { play(album.songs, song) }, navigate = navigate, fromAlbum = true)
                                }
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
}

@Composable
private fun DiscHeading(disc: Int) {
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(top = 6.dp)) {
        Text(
            text = stringResource(R.string.disc_number, disc),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
        )
        HorizontalDivider(Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun AlbumHeader(album: Album, onPlay: () -> Unit, onShuffle: () -> Unit, onOptions: () -> Unit) {
    CollectionHeader(
        title = album.title,
        cover = {
            FavoriteCover(isFavorite(album.songs)) {
                Cover(
                    album.cover,
                    Modifier.size(132.dp),
                    radius = 10.dp,
                    greyed = !album.available,
                    missing = R.drawable.cover_missing_album,
                )
            }
        },
    ) {
        Text(
            text = album.artists.joinToString(stringResource(R.string.detail_separator)),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.weight(1f))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayButtons(album.available, onPlay, onShuffle)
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
