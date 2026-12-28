package com.dientuki.blaster

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.math.sqrt

private const val PIECES = 4
private const val FADE = 0.06f
private const val QUARTER = 0.5f + FADE / 2
private val SLOPE = sqrt(3f) / 2

// Spec 036, REQ-1 REQ-2 REQ-3 REQ-4
fun firstCovers(songs: Sequence<Song?>): List<File> =
    songs.mapNotNull { it?.cover }.distinct().take(PIECES).toList()

// Spec 002, REQ-73
// Spec 036, NFR-2 NFR-3
@Composable
fun PlaylistCover(covers: List<File>, modifier: Modifier, radius: Dp = 8.dp, heart: Dp? = null) {
    Box(modifier.clip(RoundedCornerShape(radius)), contentAlignment = Alignment.Center) {
        when {
            covers.size == PIECES -> Quarters(covers)
            covers.size > 1 -> Slices(covers)
            covers.size == 1 || heart == null -> Piece(covers.firstOrNull(), Modifier.fillMaxSize())
            else -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer))
        }
        if (heart != null) {
            Icon(
                painterResource(R.drawable.ic_favorite_filled),
                contentDescription = null,
                modifier = Modifier.size(heart),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun BoxScope.Quarters(covers: List<File>) {
    val part = Modifier.fillMaxSize(QUARTER)
    val own = FADE / QUARTER
    val fromLeft: DrawScope.() -> Unit = { erase(Offset.Zero, Offset(size.width * own, 0f)) }
    val fromTop: DrawScope.() -> Unit = { erase(Offset.Zero, Offset(0f, size.height * own)) }
    Piece(covers[0], part.align(Alignment.TopStart))
    Piece(covers[1], part.align(Alignment.TopEnd).masked(fromLeft))
    Piece(covers[2], part.align(Alignment.BottomStart).masked(fromTop))
    Piece(covers[3], part.align(Alignment.BottomEnd).masked(fromLeft, fromTop))
}

@Composable
private fun Slices(covers: List<File>) {
    Piece(covers[0], Modifier.fillMaxSize())
    Piece(
        covers[1],
        Modifier.fillMaxSize().masked({ across(Offset(1f, 0f)) }),
    )
    if (covers.size > 2) {
        Piece(
            covers[2],
            Modifier.fillMaxSize().masked({ across(Offset(0.5f, SLOPE)) }, { across(Offset(-0.5f, SLOPE)) }),
        )
    }
}

@Composable
private fun Piece(cover: File?, modifier: Modifier) {
    Cover(cover, modifier, radius = 0.dp)
}

private fun Modifier.masked(vararg erasures: DrawScope.() -> Unit): Modifier =
    graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen).drawWithContent {
        drawContent()
        erasures.forEach { it() }
    }

private fun DrawScope.across(towards: Offset) {
    val half = towards * (size.width * FADE / 2)
    erase(center - half, center + half)
}

private fun DrawScope.erase(from: Offset, to: Offset) {
    drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.Black), from, to), blendMode = BlendMode.DstIn)
}
