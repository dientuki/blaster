package com.dientuki.blaster

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player

// Spec 002, REQ-13
@Composable
fun NowPlayingScreen(nowPlaying: NowPlaying, player: Player?, onShowQueue: () -> Unit) {
    val song = nowPlaying.song
    val library = LocalLibrary.current
    val album = library.albumOf(song)
    // Spec 002, REQ-29
    val fromAlbum = nowPlaying.queue.size > 1 && nowPlaying.queue.all { library.albumOf(it) == album }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            IconAction(R.drawable.ic_queue, stringResource(R.string.action_show_queue), onClick = onShowQueue)
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(start = 28.dp, end = 28.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Cover(album.cover, Modifier.weight(1f, fill = false).aspectRatio(1f), radius = 18.dp)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(song.title, style = MaterialTheme.typography.headlineLarge)
                Text(joinedArtists(song), style = MaterialTheme.typography.bodyLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    album.genres.forEach { GenreChip(it) }
                }
            }
            PositionBar(player)
            // Spec 002, REQ-29 REQ-30
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconAction(
                    icon = R.drawable.ic_shuffle,
                    description = stringResource(R.string.action_shuffle),
                    size = 44.dp,
                    tint = when {
                        !fromAlbum -> MaterialTheme.colorScheme.outlineVariant
                        nowPlaying.shuffled -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    enabled = fromAlbum,
                ) {
                    player?.shuffleModeEnabled = !nowPlaying.shuffled
                }
                TransportButtons(player, nowPlaying.playing, large = true, spacing = 12.dp)
                AfterQueueMenu(fromAlbum)
            }
        }
    }
}

@Composable
private fun GenreChip(genre: String) {
    Text(
        text = genre,
        modifier = Modifier
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 5.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
