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
import androidx.media3.common.Player

private const val ROWS_BEFORE_NEXT = 3

private class Row(val key: String, val place: Int, val song: Song)

// Spec 002, REQ-15
@Composable
fun QueueScreen(nowPlaying: NowPlaying?, player: Player?, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.queue_title), onBack)
        if (nowPlaying == null) return@Column
        val library = LocalLibrary.current
        val greyed: (Song) -> Boolean = { library.song(it.id)?.available != true }
        // Spec 034, REQ-6 REQ-10 REQ-11
        val listed = remember(nowPlaying.queue, nowPlaying.order, nowPlaying.index, nowPlaying.repeats) {
            nowPlaying.upNext.map {
                val place = nowPlaying.order[it]
                val song = nowPlaying.queue[it]
                Row("next:$place:${song.id}", place, song)
            }
        }
        var upNext by remember(listed) { mutableStateOf(listed) }
        val list = rememberLazyListState()
        // Spec 002, REQ-15
        val reorder = rememberReorder(
            list = list,
            indexOf = { key -> upNext.indexOfFirst { it.key == key } + ROWS_BEFORE_NEXT },
            onMove = { key, to ->
                val from = upNext.indexOfFirst { it.key == key }
                val place = to - ROWS_BEFORE_NEXT
                if (from >= 0 && place in upNext.indices) {
                    upNext = upNext.toMutableList().apply { add(place, removeAt(from)) }
                }
            },
            onDrop = { key ->
                val moved = listed.find { it.key == key }
                val replaced = listed.getOrNull(upNext.indexOfFirst { it.key == key })
                if (moved != null && replaced != null && moved != replaced) {
                    player?.moveMediaItem(moved.place, replaced.place)
                }
            },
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
            items(upNext, key = { it.key }, contentType = { "song" }) { row ->
                val key = row.key
                val song = row.song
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
                    onClick = { player?.jumpTo(row.place) ?: Unit }.takeUnless { greyed(song) },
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
