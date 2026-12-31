package com.dientuki.blaster

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player

// Spec 002, REQ-13 REQ-40
@Composable
fun NowPlayingScreen(nowPlaying: NowPlaying?, player: Player?, navigate: (Route, String) -> Unit, onShowQueue: () -> Unit) {
    val song = nowPlaying?.song
    // Spec 002, REQ-29
    val canShuffle = nowPlaying?.canShuffle == true

    PlayerLayout(
        nowPlaying = nowPlaying,
        player = player,
        // Spec 002, REQ-13 REQ-70
        title = stringResource(R.string.queue_now_playing),
        barEnd = {
            // Spec 045, REQ-1
            OutputButton(nowPlaying, asks = true)
            // Spec 041, REQ-7
            SleepButton(nowPlaying)
            IconAction(
                icon = R.drawable.ic_queue,
                description = stringResource(R.string.action_show_queue),
                iconSize = 26.dp,
                enabled = nowPlaying != null,
                onClick = onShowQueue,
            )
        },
        songEnd = {
            if (song == null) {
                IconAction(
                    icon = R.drawable.ic_favorite_filled,
                    description = stringResource(R.string.option_add_to_favorites),
                    enabled = false,
                )
                IconAction(R.drawable.ic_options, stringResource(R.string.player_empty), tint = MaterialTheme.colorScheme.onSurfaceVariant, enabled = false)
            } else {
                FavoriteButton(listOf(song), onFailed = {})
                SongOptions(
                    song = song,
                    onPlay = {
                        player?.seekTo(0)
                        player?.play()
                    },
                    navigate = navigate,
                )
            }
        },
    ) {
        // Spec 002, REQ-29 REQ-30
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(contentAlignment = Alignment.BottomCenter) {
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
                if (canShuffle && nowPlaying.shuffled) {
                    Box(Modifier.size(5.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                }
            }
            TransportButtons(player, nowPlaying, large = true, spacing = 12.dp)
            AfterQueueMenu(nowPlaying?.radio == true, player, enabled = nowPlaying != null)
        }
    }
}
