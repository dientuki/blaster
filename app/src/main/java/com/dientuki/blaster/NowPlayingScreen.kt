package com.dientuki.blaster

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player

// Spec 002, REQ-13 REQ-40
@Composable
fun NowPlayingScreen(nowPlaying: NowPlaying?, player: Player?, onShowQueue: () -> Unit) {
    val song = nowPlaying?.song
    // Spec 002, REQ-29
    val canShuffle = nowPlaying?.canShuffle == true

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            IconAction(
                icon = R.drawable.ic_queue,
                description = stringResource(R.string.action_show_queue),
                enabled = nowPlaying != null,
                onClick = onShowQueue,
            )
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(start = 28.dp, end = 28.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Cover(
                song?.cover,
                Modifier.weight(1f, fill = false).aspectRatio(1f),
                radius = 18.dp,
                empty = song == null,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextOrShape(song?.title, 210.dp, MaterialTheme.typography.headlineLarge)
                TextOrShape(song?.let { joinedArtists(it) }, 170.dp, MaterialTheme.typography.bodyLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (song == null) {
                        MissingChip(58.dp)
                        MissingChip(88.dp)
                    } else {
                        song.genres.forEach { GenreChip(it) }
                    }
                }
            }
            PositionBar(player, empty = nowPlaying == null, seconds = song?.seconds)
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
                    tint = if (canShuffle && nowPlaying.shuffled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    enabled = canShuffle,
                ) {
                    player?.shuffleModeEnabled = nowPlaying?.shuffled != true
                }
                TransportButtons(player, nowPlaying, large = true, spacing = 12.dp)
                AfterQueueMenu(canShuffle, nowPlaying?.radio == true, player, enabled = nowPlaying != null)
            }
        }
    }
}

@Composable
private fun MissingChip(width: Dp) {
    Text(
        text = "",
        modifier = Modifier
            .width(width)
            .background(MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .padding(vertical = 5.dp),
        style = MaterialTheme.typography.bodySmall,
    )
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
