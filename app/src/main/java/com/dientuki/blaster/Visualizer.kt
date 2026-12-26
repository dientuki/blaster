package com.dientuki.blaster

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private const val SLOWEST_STEP = 0.1f
private const val BAR_ALPHA = 0.18f
private const val QUIET_BAR_ALPHA = 0.08f

private val quietCap = Color(0xFFA3A7B1)

// Spec 002, REQ-63
@Composable
fun Visualizer(playing: Boolean, modifier: Modifier = Modifier, behindText: Boolean = false) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val feed by app.spectrum.collectAsState()
    val sounding by rememberUpdatedState(playing)
    val peaks = remember { Peaks() }
    var drawn by remember { mutableLongStateOf(0L) }
    LaunchedEffect(feed) {
        var last = 0L
        var owed = 0f
        var heard: FloatArray? = null
        while (true) {
            val now = withFrameNanos { it }
            val seconds = if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(SLOWEST_STEP)
            last = now
            if (sounding) {
                owed += seconds * SPECTRUM_FRAMES_PER_SECOND
                val steps = owed.toInt()
                owed -= steps
                heard = feed?.next(steps)
            } else {
                heard = null
            }
            peaks.step(heard, seconds)
            drawn = now
        }
    }
    val colors = MaterialTheme.colorScheme
    val quiet = behindText && colors.background.luminance() > 0.5f
    val bar = colors.onSurface.copy(alpha = if (quiet) QUIET_BAR_ALPHA else BAR_ALPHA)
    val cap = if (quiet) quietCap else colors.secondary
    Canvas(modifier) {
        drawn.hashCode()
        val gap = 3.dp.toPx()
        val width = (size.width - gap * (peaks.bands - 1)) / peaks.bands
        val top = 2.dp.toPx()
        for (band in 0 until peaks.bands) {
            val left = band * (width + gap)
            val height = peaks.bars[band] * (size.height - top)
            drawRect(bar, Offset(left, size.height - height), Size(width, height))
            if (peaks.caps[band] > 0f) {
                drawRect(cap, Offset(left, size.height - peaks.caps[band] * (size.height - top) - top), Size(width, top))
            }
        }
    }
}
