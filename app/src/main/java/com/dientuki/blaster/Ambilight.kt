package com.dientuki.blaster

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val GLOW_SIDE = 64
private const val GLOW_COVER = 44
private const val GLOW_BLUR = 5
private const val GLOW_PASSES = 3

// Spec 002, REQ-34
// Spec 025, REQ-1 REQ-2 REQ-6
@Composable
fun Ambilight(cover: File?) {
    val context = LocalContext.current
    val pile = rememberFadingPile(cover)
    val washes = pile.layers.map { layer ->
        key(layer.key) {
            produceState<ImageBitmap?>(null) {
                value = layer.picture?.let { coverBitmap(context, it, 6).scale(24, 24).scale(96, 96).asImageBitmap() }
                layer.ready = true
            }
        }
    }
    val background = MaterialTheme.colorScheme.background
    val dark = background.luminance() < 0.5f
    val strength = if (dark) 0.75f else 0.6f
    Box(
        Modifier.fillMaxSize().clipToBounds().drawBehind {
            val side = maxOf(size.width, size.height).toInt()
            val at = IntOffset((size.width.toInt() - side) / 2, (size.height.toInt() - side) / 2)
            drawAdded(Rect(Offset.Zero, size), strength, pile, washes) { image, weight ->
                drawImage(image, dstOffset = at, dstSize = IntSize(side, side), alpha = weight, blendMode = BlendMode.Plus)
            }
        },
    )
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                0f to background.copy(alpha = if (dark) 0.2f else 0.15f),
                0.7f to background.copy(alpha = 0.45f),
                1f to background.copy(alpha = 0.8f),
            ),
        ),
    )
}

// Spec 002, REQ-34
@Composable
fun Halo(cover: File?, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val context = LocalContext.current
    val pile = rememberFadingPile(cover)
    val glows = pile.layers.map { layer ->
        key(layer.key) {
            produceState<ImageBitmap?>(null) {
                value = layer.picture?.let { glowOf(context, it) }
                layer.ready = true
            }
        }
    }
    val vivid = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.8f) })
    Box(
        modifier.drawBehind {
            val side = size.width * GLOW_SIDE / GLOW_COVER
            val start = ((size.width - side) / 2).toInt()
            drawAdded(Rect(Offset(start.toFloat(), start.toFloat()), Size(side, side)), 1f, pile, glows) { image, weight ->
                drawImage(
                    image = image,
                    dstOffset = IntOffset(start, start),
                    dstSize = IntSize(side.toInt(), side.toInt()),
                    alpha = weight,
                    colorFilter = vivid,
                    blendMode = BlendMode.Plus,
                )
            }
        },
        content = content,
    )
}

private suspend fun glowOf(context: Context, file: File): ImageBitmap {
    val small = coverBitmap(context, file, GLOW_COVER)
    return withContext(Dispatchers.Default) {
        val margin = (GLOW_SIDE - GLOW_COVER) / 2
        val pixels = IntArray(GLOW_SIDE * GLOW_SIDE)
        small.getPixels(pixels, margin * GLOW_SIDE + margin, GLOW_SIDE, 0, 0, GLOW_COVER, GLOW_COVER)
        val blurred = blurred(pixels, GLOW_SIDE, GLOW_BLUR, GLOW_PASSES)
        createBitmap(GLOW_SIDE, GLOW_SIDE).apply {
            setPixels(blurred, 0, GLOW_SIDE, 0, 0, GLOW_SIDE, GLOW_SIDE)
        }.asImageBitmap()
    }
}

private fun DrawScope.drawAdded(
    bounds: Rect,
    alpha: Float,
    pile: CoverPile<File?>,
    pictures: List<State<ImageBitmap?>>,
    draw: DrawScope.(ImageBitmap, Float) -> Unit,
) {
    val weights = pile.weights()
    drawIntoCanvas { canvas ->
        canvas.saveLayer(bounds, Paint().apply { this.alpha = alpha })
        pictures.forEachIndexed { index, picture ->
            val image = picture.value
            if (image != null && index < weights.size) draw(image, weights[index])
        }
        canvas.restore()
    }
}
