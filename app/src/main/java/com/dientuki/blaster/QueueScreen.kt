package com.dientuki.blaster

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private const val ROWS_BEFORE_NEXT = 3

// Spec 002, REQ-15
@Composable
fun QueueScreen(nowPlaying: NowPlaying?, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.queue_title), onBack)
        if (nowPlaying == null) return@Column
        val library = LocalLibrary.current
        val greyed: (Song) -> Boolean = { library.song(it.id)?.available != true }
        var upNext by remember(nowPlaying.queue, nowPlaying.index) {
            mutableStateOf(nowPlaying.queue.drop(nowPlaying.index + 1).mapIndexed { at, song -> "next:$at:${song.id}" to song })
        }
        val list = rememberLazyListState()
        // Spec 002, REQ-15
        val reorder = rememberReorder(
            list = list,
            indexOf = { key -> upNext.indexOfFirst { it.first == key } + ROWS_BEFORE_NEXT },
            onMove = { key, to ->
                val from = upNext.indexOfFirst { it.first == key }
                val place = to - ROWS_BEFORE_NEXT
                if (from >= 0 && place in upNext.indices) {
                    upNext = upNext.toMutableList().apply { add(place, removeAt(from)) }
                }
            },
            onDrop = {},
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = list,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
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
            items(upNext, key = { it.first }, contentType = { "song" }) { (key, song) ->
                val spoken = stringResource(R.string.playlist_move_song, song.title)
                ListRow(
                    title = song.title,
                    subtitle = joinedArtists(song),
                    modifier = reorderable(reorder, key).then(
                        if (reorder.dragged == key) {
                            Modifier.background(MaterialTheme.colorScheme.surfaceContainer)
                        } else {
                            Modifier
                        },
                    ),
                    greyed = greyed(song),
                    titleLines = SONG_TITLE_LINES,
                    trailing = {
                        FavoriteMark(song)
                        Duration(song.seconds)
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .reorderHandle(reorder, key)
                                .semantics { contentDescription = spoken },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_drag),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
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
