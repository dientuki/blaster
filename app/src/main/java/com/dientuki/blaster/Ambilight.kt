package com.dientuki.blaster

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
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
@Composable
fun Ambilight(cover: File?) {
    val context = LocalContext.current
    val wash by produceState<ImageBitmap?>(null, cover) {
        value = cover?.let { coverBitmap(context, it, 6).scale(24, 24).scale(96, 96).asImageBitmap() }
    }
    val background = MaterialTheme.colorScheme.background
    val dark = background.luminance() < 0.5f
    wash?.let {
        Image(
            bitmap = it,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = if (dark) 0.75f else 0.6f,
        )
    }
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
    val glow by produceState<ImageBitmap?>(null, cover) {
        value = cover?.let { file ->
            val small = coverBitmap(context, file, GLOW_COVER)
            withContext(Dispatchers.Default) {
                val margin = (GLOW_SIDE - GLOW_COVER) / 2
                val pixels = IntArray(GLOW_SIDE * GLOW_SIDE)
                small.getPixels(pixels, margin * GLOW_SIDE + margin, GLOW_SIDE, 0, 0, GLOW_COVER, GLOW_COVER)
                val blurred = blurred(pixels, GLOW_SIDE, GLOW_BLUR, GLOW_PASSES)
                createBitmap(GLOW_SIDE, GLOW_SIDE).apply {
                    setPixels(blurred, 0, GLOW_SIDE, 0, 0, GLOW_SIDE, GLOW_SIDE)
                }.asImageBitmap()
            }
        }
    }
    val vivid = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.8f) })
    Box(
        modifier.drawBehind {
            val image = glow ?: return@drawBehind
            val side = size.width * GLOW_SIDE / GLOW_COVER
            val start = ((size.width - side) / 2).toInt()
            drawImage(
                image = image,
                dstOffset = IntOffset(start, start),
                dstSize = IntSize(side.toInt(), side.toInt()),
                colorFilter = vivid,
            )
        },
        content = content,
    )
}
