package com.dientuki.blaster

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// Spec 002, REQ-15
@Composable
fun QueueScreen(nowPlaying: NowPlaying?, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.queue_title), onBack)
        if (nowPlaying == null) return@Column
        val library = LocalLibrary.current
        val greyed: (Song) -> Boolean = { library.song(it.id)?.available != true }
        val upNext = remember(nowPlaying.queue, nowPlaying.index) { nowPlaying.queue.drop(nowPlaying.index + 1) }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item(key = "current-heading", contentType = "heading") { QueueHeading(R.string.queue_now_playing) }
            item(key = "current", contentType = "song") {
                val song = nowPlaying.song
                ListRow(song.title, joinedArtists(song), highlighted = true, greyed = greyed(song), titleLines = SONG_TITLE_LINES) {
                    Cover(song.cover, Modifier.size(48.dp), greyed = greyed(song))
                }
            }
            if (upNext.isNotEmpty()) {
                item(key = "next-heading", contentType = "heading") { QueueHeading(R.string.queue_up_next) }
            }
            itemsIndexed(upNext, key = { index, song -> "next:$index:${song.id}" }, contentType = { _, _ -> "song" }) { _, song ->
                ListRow(
                    title = song.title,
                    subtitle = joinedArtists(song),
                    greyed = greyed(song),
                    titleLines = SONG_TITLE_LINES,
                    trailing = { Duration(song.seconds) },
                ) {
                    Cover(song.cover, Modifier.size(48.dp), greyed = greyed(song))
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
        color = MaterialTheme.colorScheme.secondary,
    )
}
