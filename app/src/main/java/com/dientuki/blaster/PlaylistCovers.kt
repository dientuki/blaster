package com.dientuki.blaster

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toOffset
import coil3.compose.AsyncImage
import java.io.File
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val PIECES = 4
private const val FADE = 0.06f
private const val QUARTER = 0.5f + FADE / 2
private val SLOPE = sqrt(3f) / 2
val CARD = 150.dp

// Spec 036, REQ-1 REQ-2 REQ-3 REQ-4
fun firstCovers(songs: Sequence<Song?>): List<File> {
    val albums = mutableSetOf<String>()
    val looks = mutableSetOf<String>()
    return songs.filterNotNull()
        .mapNotNull { song ->
            val cover = song.cover ?: return@mapNotNull null
            val album = song.albumId.takeUnless { it.isEmpty() || it.startsWith(NO_ALBUM_PREFIX) }
            if (album in albums || !looks.add(song.look ?: cover.name)) return@mapNotNull null
            album?.let(albums::add)
            cover
        }
        .take(PIECES)
        .toList()
}

// Spec 002, REQ-73
// Spec 036, REQ-13 NFR-2 NFR-3 NFR-5
@Composable
fun PlaylistCover(
    covers: List<File>,
    modifier: Modifier,
    radius: Dp = 8.dp,
    heart: Dp? = null,
    @DrawableRes missing: Int = R.drawable.cover_missing,
) {
    Box(modifier.clip(RoundedCornerShape(radius)), contentAlignment = Alignment.Center) {
        when {
            covers.size > 1 -> Arranged(covers)
            covers.size == 1 || heart == null -> Piece(covers.firstOrNull(), Modifier.fillMaxSize(), missing)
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
private fun Arranged(covers: List<File>) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val saved by app.savedCovers.saved.collectAsState()
    val name = remember(covers) { app.savedCovers.nameOf(covers) }
    val picture = name?.takeIf { saved?.contains(it) == true }
    val there = remember(name) { picture != null }
    var drawn by remember(picture) { mutableStateOf(false) }
    if (there && picture != null) {
        Cover(app.savedCovers.file(picture), Modifier.fillMaxSize(), radius = 0.dp, onFailed = { app.savedCovers.forget(picture) })
    } else {
        if (!drawn) Pieces(covers)
        if (picture != null) {
            AsyncImage(
                model = app.savedCovers.file(picture),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                onSuccess = { drawn = true },
                onError = { app.savedCovers.forget(picture) },
                contentScale = ContentScale.Crop,
            )
        }
    }
}

@Composable
private fun Pieces(covers: List<File>) {
    Box(Modifier.fillMaxSize()) {
        partsOf(covers.size).forEachIndexed { at, part ->
            Piece(covers[at], Modifier.fillMaxSize(part.fraction).align(part.alignment).masked(part.erasures))
        }
    }
}

private class Part(
    val fraction: Float = 1f,
    val alignment: Alignment = AbsoluteAlignment.TopLeft,
    val erasures: List<DrawScope.() -> Unit> = emptyList(),
)

private fun partsOf(count: Int): List<Part> = when (count) {
    PIECES -> {
        val own = FADE / QUARTER
        val fromLeft: DrawScope.() -> Unit = { erase(Offset.Zero, Offset(size.width * own, 0f)) }
        val fromTop: DrawScope.() -> Unit = { erase(Offset.Zero, Offset(0f, size.height * own)) }
        listOf(
            Part(QUARTER, AbsoluteAlignment.TopLeft),
            Part(QUARTER, AbsoluteAlignment.TopRight, listOf(fromLeft)),
            Part(QUARTER, AbsoluteAlignment.BottomLeft, listOf(fromTop)),
            Part(QUARTER, AbsoluteAlignment.BottomRight, listOf(fromLeft, fromTop)),
        )
    }
    3 -> listOf(
        Part(),
        Part(erasures = listOf({ across(Offset(1f, 0f)) })),
        Part(erasures = listOf({ across(Offset(0.5f, SLOPE)) }, { across(Offset(-0.5f, SLOPE)) })),
    )
    else -> listOf(Part(), Part(erasures = listOf({ across(Offset(1f, 0f)) })))
}

// Spec 036, REQ-11 REQ-13
fun arrangedPicture(covers: List<Bitmap>, side: Int): Bitmap {
    val picture = ImageBitmap(side, side)
    val whole = Canvas(picture)
    partsOf(covers.size).forEachIndexed { at, part ->
        val length = (side * part.fraction).roundToInt()
        val layer = ImageBitmap(length, length)
        val square = Size(length.toFloat(), length.toFloat())
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(layer), square) {
            drawImage(covers[at].asImageBitmap(), dstSize = IntSize(length, length), filterQuality = FilterQuality.Medium)
            part.erasures.forEach { it() }
        }
        val place = part.alignment.align(IntSize(length, length), IntSize(side, side), LayoutDirection.Ltr)
        whole.drawImage(layer, place.toOffset(), Paint())
    }
    return picture.asAndroidBitmap()
}

@Composable
private fun Piece(cover: File?, modifier: Modifier, @DrawableRes missing: Int = R.drawable.cover_missing) {
    Cover(cover, modifier, radius = 0.dp, missing = missing)
}

private fun Modifier.masked(erasures: List<DrawScope.() -> Unit>): Modifier =
    if (erasures.isEmpty()) {
        this
    } else {
        graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen).drawWithContent {
            drawContent()
            erasures.forEach { it() }
        }
    }

private fun DrawScope.across(towards: Offset) {
    val half = towards * (size.width * FADE / 2)
    erase(center - half, center + half)
}

private fun DrawScope.erase(from: Offset, to: Offset) {
    drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.Black), from, to), blendMode = BlendMode.DstIn)
}
