package com.dientuki.blaster

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

// Spec 002, REQ-32
@Composable
fun HistoryScreen(onBack: () -> Unit, play: (List<Song>, Song) -> Unit) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val heard by app.history.paths.collectAsState()
    val library = LocalLibrary.current
    val songs = remember(heard, library) { heard?.let(library::heardSongs) }
    val (asGrid, toggleGrid) = rememberGrid(GridView.History)

    // Spec 046, REQ-6
    val shown = remember(songs) { songs.orEmpty() }
    val (picks, chosen) = rememberSelecting(Tab.Tracks, shown, { it.path }, { it.available }, ready = songs != null)

    Column(Modifier.fillMaxSize()) {
        if (picks.active) {
            SelectionBar(Tab.Tracks, shown, chosen, { it.path }, { it.available }, { listOf(it) })
        } else {
            TitleBar(stringResource(R.string.settings_history), onBack) {
                ViewToggle(asGrid, toggleGrid)
            }
        }
        if (songs == null) return@Column
        if (songs.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyText(R.string.history_empty, Modifier.padding(horizontal = 40.dp))
            }
            return@Column
        }
        Catalog(listOf(null to songs), asGrid, rememberLazyGridState(), key = { it.id }) { song ->
            val cover = song.cover
            val greyed = !song.available
            val open = { play(songs, song) }.takeIf { song.available }
            if (asGrid) {
                CoverEntry(
                    cover,
                    song.title,
                    joinedArtists(song),
                    asGrid = true,
                    greyed = greyed,
                    titleLines = SONG_TITLE_LINES,
                    selected = picks.selected(song),
                    onHold = picks.start(song),
                    onClick = if (picks.active) picks.tap(song) else open,
                )
            } else {
                SwipeRow(enabled = !picks.active, onFavorite = favoriteSwipe(song)) { actions ->
                    ListRow(
                        title = song.title,
                        subtitle = joinedArtists(song),
                        onClick = if (picks.active) picks.tap(song) else open,
                        onLongClick = picks.start(song),
                        selected = picks.selected(song),
                        actions = actions,
                        greyed = greyed,
                        titleLines = SONG_TITLE_LINES,
                        trailing = { Duration(song.seconds) },
                    ) {
                        Cover(cover, Modifier.size(48.dp), greyed = greyed)
                    }
                }
            }
        }
    }
}
