package com.dientuki.blaster

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// Spec 002, REQ-15
@Composable
fun QueueScreen(nowPlaying: NowPlaying?, onBack: () -> Unit) {
    val library = LocalLibrary.current

    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.queue_title), onBack)
        if (nowPlaying == null) return@Column
        val upNext = nowPlaying.queue.drop(nowPlaying.index + 1)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item { QueueHeading(R.string.queue_now_playing) }
            item {
                val song = nowPlaying.song
                ListRow(song.title, joinedArtists(song), highlighted = true) {
                    Cover(library.albumOf(song).cover, Modifier.size(48.dp))
                }
            }
            if (upNext.isNotEmpty()) item { QueueHeading(R.string.queue_up_next) }
            items(upNext) { song ->
                ListRow(song.title, joinedArtists(song), trailing = { Duration(song.seconds) }) {
                    Cover(library.albumOf(song).cover, Modifier.size(48.dp))
                }
            }
        }
    }
}

@Composable
private fun QueueHeading(title: Int) {
    Text(
        text = stringResource(title),
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.primary,
    )
}
