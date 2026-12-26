package com.dientuki.blaster

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player

// Spec 002, REQ-13 REQ-22 REQ-40
@Composable
fun PlayerLayout(
    nowPlaying: NowPlaying?,
    player: Player?,
    barEnd: @Composable RowScope.() -> Unit,
    songEnd: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    coverEdges: Modifier = Modifier,
    buttons: @Composable ColumnScope.() -> Unit,
) {
    val song = nowPlaying?.song
    Column(modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.app_name), actions = barEnd)
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Halo(song?.cover, Modifier.fillMaxWidth().aspectRatio(1f)) {
                Cover(song?.cover, Modifier.fillMaxSize().then(coverEdges), radius = 16.dp, empty = song == null)
            }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    TextOrShape(song?.title, 220.dp, MaterialTheme.typography.headlineMedium, maxLines = 1)
                    TextOrShape(song?.let { joinedArtists(it) }, 170.dp, MaterialTheme.typography.bodyLarge, maxLines = 1)
                }
                songEnd()
            }
            AlbumAndGenres(
                album = song?.let { LocalLibrary.current.album(it.albumId)?.title.orEmpty() },
                genres = song?.genres,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            )
            Box(Modifier.weight(1f).fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.BottomCenter) {
                Visualizer(nowPlaying?.playing == true, Modifier.fillMaxWidth().heightIn(max = 74.dp).fillMaxHeight())
            }
            PositionBar(player, empty = nowPlaying == null, seconds = song?.seconds, onTop = true)
            buttons()
        }
    }
}
