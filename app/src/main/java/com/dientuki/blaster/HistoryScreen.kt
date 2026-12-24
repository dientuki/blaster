package com.dientuki.blaster

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

// Spec 002, REQ-32
@Composable
fun HistoryScreen(onBack: () -> Unit, play: (List<Song>, Int) -> Unit) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val songs by app.history.collectAsState()
    var asGrid by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.settings_history), onBack) {
            ViewToggle(asGrid) { asGrid = !asGrid }
        }
        Catalog(mapOf(null to songs), asGrid, rememberLazyGridState()) { song ->
            val cover = app.library.albumOf(song).cover
            val open = { play(songs, songs.indexOf(song)) }
            if (asGrid) {
                CoverEntry(cover, song.title, joinedArtists(song), asGrid = true, onClick = open)
            } else {
                ListRow(song.title, joinedArtists(song), onClick = open, trailing = { Duration(song.seconds) }) {
                    Cover(cover, Modifier.size(48.dp))
                }
            }
        }
    }
}
