package com.dientuki.blaster

import android.content.Context
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.provider.Settings
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.core.graphics.createBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.io.File
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext

private const val COMET_LOG = "BlasterComet"
private const val STAMP_SIDE = 64
private const val STEP_DP = 3f
private const val MOST_STEPS = 120
private const val PORTRAIT_BEHIND_COVER = 0.75f
private const val PORTRAIT_BOTTOM_DP = 18f
private const val LANDSCAPE_EDGE_DP = 22f
private const val TIP_THROUGH_DARK = 0.3f
private const val TIP_THROUGH_LIGHT = 0.75f
private const val WHITE = 0xFFFFFF

data class CoverWash(val cover: File, val pixels: IntArray)

val LocalComet = compositionLocalOf<Comet?> { null }

private val stamp by lazy {
    val middle = STAMP_SIDE / 2f
    val glow = createBitmap(STAMP_SIDE, STAMP_SIDE)
    android.graphics.Canvas(glow).drawCircle(
        middle,
        middle,
        middle,
        Paint().apply {
            shader = RadialGradient(
                middle,
                middle,
                middle,
                intArrayOf(0xFFFFFFFF.toInt(), 0x73FFFFFF, 0x00FFFFFF),
                floatArrayOf(0f, 0.35f, 1f),
                Shader.TileMode.CLAMP,
            )
        },
    )
    glow.extractAlpha()
}

// Spec 002, REQ-75
// Spec 037, REQ-2 REQ-3 REQ-4 NFR-2
class Comet {
    var cover by mutableStateOf<Rect?>(null)
    var landscape by mutableStateOf(false)
    var size by mutableStateOf(IntSize.Zero)
    var origin by mutableStateOf(Offset.Zero)
    var wash by mutableStateOf<CoverWash?>(null)
    var colorsAt by mutableStateOf<((Float, Float, FloatArray) -> Float)?>(null)

    private var way by mutableStateOf<CometWay?>(null)
    private var share by mutableFloatStateOf(0f)
    private val past = mutableListOf<CometWay>()
    private var fieldOf: Triple<CometRoom, IntArray, CometField>? = null

    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val place = RectF()
    private val point = FloatArray(2)
    private val rgb = FloatArray(3)
    private val added = PorterDuffXfermode(PorterDuff.Mode.ADD)

    fun room(dp: Float): CometRoom? {
        val cover = cover ?: return null
        if (size == IntSize.Zero || cover.isEmpty) return null
        val width = size.width.toFloat()
        val height = size.height.toFloat()
        val left = cover.left - origin.x
        val above = cover.top - origin.y
        val top = if (landscape) LANDSCAPE_EDGE_DP * dp else above + cover.height * PORTRAIT_BEHIND_COVER
        val bottom = height - (if (landscape) LANDSCAPE_EDGE_DP else PORTRAIT_BOTTOM_DP) * dp
        return CometRoom(width, height, top, bottom, landscape, left, above, cover.width, cover.height, dp)
    }

    suspend fun prepare(room: CometRoom, pixels: IntArray): Boolean {
        val started = System.nanoTime()
        val next = withContext(Dispatchers.Default) {
            val field = fieldOf?.takeIf { it.first == room && it.second === pixels }?.third ?: CometField(room, pixels)
            fieldOf = Triple(room, pixels, field)
            cometWay(room, field, past.toList(), Random.Default)
        }
        Log.i(COMET_LOG, "Comet: way in ${(System.nanoTime() - started) / 1_000_000} ms")
        if (next == null) return false
        past.add(next)
        if (past.size > 2) past.removeAt(0)
        share = 0f
        way = next
        return true
    }

    fun move(to: Float) {
        share = to
    }

    fun clear() {
        way = null
    }

    fun DrawScope.tail(dark: Boolean) {
        val way = way ?: return
        val colors = colorsAt ?: return
        val steps = min(MOST_STEPS, ceil(COMET_TAIL * way.length / (STEP_DP * density)).toInt())
        drawIntoCanvas { canvas ->
            paint.xfermode = if (dark) added else null
            for (step in steps downTo 0) {
                val back = step / steps.toFloat()
                val at = share - back * COMET_TAIL
                if (at < 0f || at > 1f) continue
                way.pointAt(at, point)
                val present = colors(point[0], point[1], rgb)
                val color = CometColors.vivid(rgb, dark)
                val life = (1 - back).pow(1.8f)
                val lit = way.litAt(at)
                dot(canvas.nativeCanvas, point[0], point[1], 2 + 8 * life, color, lit * life * (if (dark) 0.45f else 0.4f) * present)
                if (step == 0) tip(canvas.nativeCanvas, point[0], point[1], color, lit * present, dark)
            }
            paint.xfermode = null
        }
    }

    fun DrawScope.tipOverCover(dark: Boolean) {
        val way = way ?: return
        val colors = colorsAt ?: return
        val cover = cover ?: return
        val at = share
        if (at > 1f) return
        way.pointAt(at, point)
        val through = if (dark) TIP_THROUGH_DARK else TIP_THROUGH_LIGHT
        val present = colors(point[0], point[1], rgb) * through * way.litAt(at)
        drawIntoCanvas { canvas ->
            val x = point[0] + origin.x - cover.left
            val y = point[1] + origin.y - cover.top
            tip(canvas.nativeCanvas, x, y, CometColors.vivid(rgb, dark), present, dark)
        }
    }

    private fun DrawScope.tip(canvas: android.graphics.Canvas, x: Float, y: Float, color: Int, present: Float, dark: Boolean) {
        dot(canvas, x, y, 30f, color, 0.7f * present)
        dot(canvas, x, y, 6f, if (dark) WHITE else dimmed(color), present)
    }

    private fun DrawScope.dot(canvas: android.graphics.Canvas, x: Float, y: Float, radius: Float, color: Int, alpha: Float) {
        val reach = radius * density
        place.set(x - reach, y - reach, x + reach, y + reach)
        paint.color = color or ((alpha * 255).toInt().coerceIn(0, 255) shl 24)
        canvas.drawBitmap(stamp, null, place, paint)
    }

    private fun dimmed(color: Int): Int {
        var dim = 0
        for (shift in intArrayOf(16, 8, 0)) dim = dim or (((color shr shift and 0xFF) * 4 / 5) shl shift)
        return dim
    }
}

private data class Told(
    val playing: Boolean,
    val on: Boolean,
    val song: String?,
    val restSeconds: Int,
    val room: CometRoom?,
    val wash: CoverWash?,
)

// Spec 037, REQ-1 REQ-6 NFR-1 NFR-4
@Composable
fun rememberComet(): Comet {
    val context = LocalContext.current
    val app = context.applicationContext as BlasterApplication
    val nowPlaying by rememberUpdatedState(app.nowPlaying.collectAsState().value)
    val effects by app.effects.collectAsState()
    val choices by app.eyeCandy.current.collectAsState()
    val dp = LocalDensity.current.density
    val lifecycle = LocalLifecycleOwner.current
    val comet = remember { Comet() }
    LaunchedEffect(comet, lifecycle, dp) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val pilot = CometPilot()
            comet.clear()
            try {
                snapshotFlow {
                    val song = nowPlaying?.song
                    val room = comet.room(dp)
                    val wash = comet.wash?.takeIf { it.cover == song?.cover }
                    Told(
                        playing = nowPlaying?.playing == true,
                        on = effects.comet && room != null && wash != null,
                        song = song?.path,
                        restSeconds = choices?.restSeconds ?: EyeCandyChoices().restSeconds,
                        room = room,
                        wash = wash,
                    )
                }.collectLatest { fly(context, comet, pilot, it) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: RuntimeException) {
                Log.w(COMET_LOG, "Comet: failed", error)
                comet.clear()
            }
        }
    }
    return comet
}

private suspend fun fly(context: Context, comet: Comet, pilot: CometPilot, told: Told) {
    var now = System.nanoTime() / 1_000_000
    while (true) {
        when (val step = pilot.at(now, told.playing, told.on, told.song, told.restSeconds)) {
            CometStep.Enter -> {
                val still = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
                val room = told.room
                val wash = told.wash
                if (still || room == null || wash == null) {
                    pilot.refused(now)
                } else {
                    val found = comet.prepare(room, wash.pixels)
                    now = System.nanoTime() / 1_000_000
                    if (found) pilot.entered(now) else pilot.refused(now)
                }
            }
            is CometStep.Crossing -> {
                comet.move(step.share)
                now = withFrameNanos { it } / 1_000_000
            }
            is CometStep.Rest -> {
                comet.clear()
                delay(step.ms ?: awaitCancellation())
                now = System.nanoTime() / 1_000_000
            }
        }
    }
}
