package com.dientuki.blaster

import android.os.SystemClock
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import java.io.File

private const val FADE_MS = 400L
private const val MOST_LAYERS = 4

class Crossfading(val startedAt: Long, val ms: Long)

// Spec 025, REQ-3 REQ-7
// Spec 032, REQ-2
fun fadeMs(crossfading: Crossfading?, now: Long, batterySaver: Boolean): Long {
    if (batterySaver) return 0L
    val left = crossfading?.let { it.startedAt + it.ms - now } ?: 0L
    return if (left > 0) left else FADE_MS
}

class CoverLayer<T>(val key: Int, val picture: T, share: Float) {
    var share by mutableFloatStateOf(share)
    var ready by mutableStateOf(picture == null)
}

// Spec 025, REQ-1 REQ-5 NFR-1
class CoverPile<T>(first: T) {
    private var made = 0
    val layers = mutableStateListOf(CoverLayer(made++, first, 1f))

    fun show(picture: T) {
        val top = layers.last()
        if (top.picture == picture) return
        if (top.share == 0f && layers.size > 1) {
            layers.removeAt(layers.lastIndex)
            if (layers.last().picture == picture) return
        }
        layers.add(CoverLayer(made++, picture, 0f))
        while (layers.size > MOST_LAYERS) layers.removeAt(0)
        layers.first().share = 1f
    }

    fun arrive() {
        while (layers.size > 1) layers.removeAt(0)
        layers.first().share = 1f
    }

    fun weights(): FloatArray {
        val weights = FloatArray(layers.size)
        var left = 1f
        for (index in layers.lastIndex downTo 1) {
            weights[index] = left * layers[index].share
            left -= weights[index]
        }
        weights[0] = left
        return weights
    }
}

// Spec 025, REQ-3 REQ-7 REQ-8 NFR-3 NFR-4 NFR-5
@Composable
fun <T> rememberFadingPile(picture: T): CoverPile<T> {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val crossfading by app.crossfading.collectAsState()
    val pile = remember { CoverPile(picture) }
    LaunchedEffect(picture) { pile.show(picture) }
    val top = pile.layers.last()
    LaunchedEffect(top, top.ready, crossfading) {
        if (!top.ready || pile.layers.size == 1) return@LaunchedEffect
        val ms = fadeMs(crossfading, SystemClock.elapsedRealtime(), app.batterySaver.value).toInt()
        animate(top.share, 1f, animationSpec = tween(ms, easing = LinearEasing)) { share, _ -> top.share = share }
        pile.arrive()
    }
    return pile
}

// Spec 025, REQ-1 REQ-2 REQ-6
@Composable
fun FadingCover(cover: File?, modifier: Modifier, radius: Dp, empty: Boolean = false) {
    if (empty) {
        Cover(cover, modifier, radius, empty = true)
        return
    }
    val pile = rememberFadingPile(cover)
    Box(modifier) {
        pile.layers.forEach { layer ->
            key(layer.key) {
                Cover(
                    cover = layer.picture,
                    modifier = Modifier.fillMaxSize().graphicsLayer { alpha = layer.share },
                    radius = radius,
                    onReady = { layer.ready = true },
                )
            }
        }
    }
}
