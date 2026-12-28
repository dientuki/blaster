package com.dientuki.blaster

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player

// Spec 002, REQ-13 REQ-22 REQ-40 REQ-72
// Spec 037, REQ-2
@Composable
fun PlayerLayout(
    nowPlaying: NowPlaying?,
    player: Player?,
    title: String,
    barEnd: @Composable RowScope.() -> Unit,
    songEnd: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    coverEdges: Modifier = Modifier,
    buttons: @Composable ColumnScope.() -> Unit,
) {
    val song = nowPlaying?.song
    val comet = LocalComet.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val tip = if (comet == null) {
        Modifier
    } else {
        Modifier.onGloballyPositioned { comet.cover = it.boundsInWindow() }.drawWithContent {
            drawContent()
            val corner = CornerRadius(16.dp.toPx())
            val shape = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, corner)) }
            clipPath(shape) { with(comet) { tipOverCover(dark) } }
        }
    }
    Column(modifier.fillMaxSize()) {
        TitleBar(title, actions = barEnd)
        val cover: @Composable (Modifier) -> Unit = { place ->
            Halo(song?.cover, place) {
                FadingCover(song?.cover, Modifier.fillMaxSize().then(tip).then(coverEdges), radius = 16.dp, empty = song == null)
            }
        }
        val details: @Composable ColumnScope.(Boolean) -> Unit = { rowOfBars ->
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
                if (rowOfBars) Visualizer(Modifier.fillMaxWidth().heightIn(max = 74.dp).fillMaxHeight())
            }
            PositionBar(player, empty = nowPlaying == null, seconds = song?.seconds, onTop = true)
            buttons()
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 6.dp)) {
            val landscape = maxWidth > maxHeight
            SideEffect { comet?.landscape = landscape }
            if (landscape) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    cover(Modifier.fillMaxHeight().aspectRatio(1f, matchHeightConstraintsFirst = true))
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        Visualizer(Modifier.matchParentSize().alpha(BEHIND_TEXT_ALPHA), behindText = true)
                        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                            details(false)
                        }
                    }
                }
            } else {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    cover(Modifier.fillMaxWidth().aspectRatio(1f))
                    details(true)
                }
            }
        }
    }
}
