package com.dientuki.blaster

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

const val WASH_SIDE = 24
const val COMET_TAIL = 0.4f
const val COMET_TIP_MS = 3_500L
const val COMET_WHOLE_MS = 4_900L

private const val CELL_DP = 10f
private const val OUTSIDE_DP = 60f
private const val REACH_DP = 14f
private const val MOST_MOVE = 3
private const val MOVE_COST = 0.06f
private const val SMOOTHED_OVER = 10

// Spec 037, REQ-3 REQ-4
object CometColors {
    fun at(
        washes: List<IntArray?>,
        weights: FloatArray,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        out: FloatArray,
    ): Float {
        out.fill(0f)
        var present = 0f
        val side = max(width, height)
        val u = ((x - (width - side) / 2) / side * WASH_SIDE - 0.5f).coerceIn(0f, WASH_SIDE - 1.001f)
        val v = ((y - (height - side) / 2) / side * WASH_SIDE - 0.5f).coerceIn(0f, WASH_SIDE - 1.001f)
        val column = floor(u).toInt()
        val row = floor(v).toInt()
        val across = u - column
        val down = v - row
        val from = row * WASH_SIDE + column
        for (layer in 0 until min(washes.size, weights.size)) {
            val wash = washes[layer] ?: continue
            val weight = weights[layer]
            present += weight
            for (part in 0 until 3) {
                val shift = 16 - 8 * part
                fun channel(at: Int) = (wash[at] shr shift and 0xFF).toFloat()
                val upper = channel(from) * (1 - across) + channel(from + 1) * across
                val lower = channel(from + WASH_SIDE) * (1 - across) + channel(from + WASH_SIDE + 1) * across
                out[part] += weight * (upper * (1 - down) + lower * down)
            }
        }
        if (present > 0f) for (part in 0 until 3) out[part] /= present
        return present.coerceIn(0f, 1f)
    }

    fun vivid(rgb: FloatArray, dark: Boolean): Int {
        val brightest = if (dark) 255f else 205f
        val grey = 0.21f * rgb[0] + 0.72f * rgb[1] + 0.07f * rgb[2]
        var most = 0f
        for (part in 0 until 3) most = max(most, grey + (rgb[part] - grey) * 1.8f)
        var color = 0
        for (part in 0 until 3) {
            val strong = max(0f, grey + (rgb[part] - grey) * 1.8f)
            val lit = if (most < 8f) brightest * 0.6f else min(255f, strong * brightest / most)
            color = color shl 8 or lit.toInt()
        }
        return color
    }
}

data class CometRoom(
    val width: Float,
    val height: Float,
    val top: Float,
    val bottom: Float,
    val turns: Float,
    val dp: Float,
)

class CometWay(
    val xs: FloatArray,
    val ys: FloatArray,
    val rows: IntArray,
    val backwards: Boolean,
) {
    private val gone = FloatArray(xs.size).also { gone ->
        for (at in 1 until xs.size) gone[at] = gone[at - 1] + hypot(xs[at] - xs[at - 1], ys[at] - ys[at - 1])
    }

    val length: Float get() = gone.last()

    fun pointAt(share: Float, out: FloatArray) {
        val way = share * length
        var low = 1
        var high = gone.lastIndex
        while (low < high) {
            val middle = (low + high) / 2
            if (gone[middle] >= way) high = middle else low = middle + 1
        }
        val part = (way - gone[low - 1]) / (gone[low] - gone[low - 1])
        out[0] = xs[low - 1] + (xs[low] - xs[low - 1]) * part
        out[1] = ys[low - 1] + (ys[low] - ys[low - 1]) * part
    }
}

// Spec 037, REQ-2
fun cometWay(room: CometRoom, wash: IntArray, past: List<CometWay>, random: Random): CometWay {
    val cell = CELL_DP * room.dp
    val outside = OUTSIDE_DP * room.dp
    val reach = REACH_DP * room.dp
    val columns = ceil((room.width + 2 * outside) / cell).toInt() + 1
    val rows = max(1, ((room.bottom - room.top) / cell).toInt() + 1)
    val washes = listOf(wash)
    val whole = floatArrayOf(1f)
    val one = FloatArray(3)
    val other = FloatArray(3)

    fun far(x: Float, y: Float, x2: Float, y2: Float): Float {
        CometColors.at(washes, whole, x, y, room.width, room.height, one)
        CometColors.at(washes, whole, x2, y2, room.width, room.height, other)
        var sum = 0f
        for (part in 0 until 3) sum += (one[part] - other[part]).pow(2)
        return sum
    }

    val turns = room.turns + random.nextFloat() * 0.4f
    val phase = -PI.toFloat() / 2 - turns * 2 * PI.toFloat() * (0.3f + random.nextFloat() * 0.4f)
    val origins = Array(columns) { IntArray(rows) }
    var costs = FloatArray(rows)
    for (column in 0 until columns) {
        val x = column * cell - outside
        val changes = FloatArray(rows) { row ->
            val y = room.top + row * cell
            kotlin.math.sqrt(far(x - reach, y, x + reach, y) + far(x, y - reach, x, y + reach))
        }
        val most = max(changes.max(), 1f)
        val least = changes.min()
        val wave = rows * (0.5f + 0.5f * sin(phase + turns * 2 * PI.toFloat() * column / columns))
        val next = FloatArray(rows) { row ->
            var own = 1 - (changes[row] - least) / (most - least + 1) + 4 * ((row - wave) / rows * 2).pow(2)
            for (way in past) if (way.rows.size == columns) own += 1.2f * exp(-((way.rows[column] - row) / 5f).pow(2))
            if (column > 0) {
                var best = Float.MAX_VALUE
                for (move in -MOST_MOVE..MOST_MOVE) {
                    val from = row + move
                    if (from !in 0 until rows) continue
                    val total = costs[from] + MOVE_COST * move * move
                    if (total < best) {
                        best = total
                        origins[column][row] = from
                    }
                }
                own += best
            }
            own
        }
        costs = next
    }
    val path = IntArray(columns)
    path[columns - 1] = costs.indices.minBy { costs[it] }
    for (column in columns - 1 downTo 1) path[column - 1] = origins[column][path[column]]

    val backwards = past.lastOrNull()?.let { !it.backwards } ?: false
    val xs = FloatArray(columns)
    val ys = FloatArray(columns)
    for (column in 0 until columns) {
        var sum = 0f
        var total = 0f
        for (near in max(0, column - SMOOTHED_OVER)..min(columns - 1, column + SMOOTHED_OVER)) {
            val weight = exp(-((near - column) * (near - column)) / 12f)
            sum += weight * path[near]
            total += weight
        }
        val at = if (backwards) columns - 1 - column else column
        xs[at] = column * cell - outside
        ys[at] = (room.top + sum / total * cell).coerceIn(room.top, max(room.top, room.bottom))
    }
    return CometWay(xs, ys, path, backwards)
}

sealed interface CometStep {
    data object Enter : CometStep
    data class Crossing(val share: Float) : CometStep
    data class Rest(val ms: Long?) : CometStep
}

// Spec 037, REQ-1 REQ-4 REQ-5 REQ-6 REQ-10 NFR-1
class CometPilot {
    private var startedAt: Long? = null
    private var goneAt: Long? = null
    private var wasWanted = false
    private var song: Any? = null

    fun at(now: Long, playing: Boolean, on: Boolean, song: Any?, restSeconds: Int): CometStep {
        val wanted = playing && on && song != null
        val fresh = wanted && (!wasWanted || song != this.song)
        wasWanted = wanted
        this.song = song
        startedAt?.let { start ->
            if (now - start < COMET_WHOLE_MS) return CometStep.Crossing((now - start).coerceAtLeast(0) / COMET_TIP_MS.toFloat())
            startedAt = null
            goneAt = start + COMET_WHOLE_MS
        }
        if (!wanted) return CometStep.Rest(null)
        val gone = goneAt
        val left = if (fresh || gone == null) 0 else gone + restSeconds * 1_000L - now
        return if (left > 0) CometStep.Rest(left) else CometStep.Enter
    }

    fun entered(now: Long) {
        startedAt = now
    }

    fun refused(now: Long) {
        goneAt = now
    }
}
