package com.dientuki.blaster

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

const val WASH_SIDE = 24
const val COMET_TAIL = 0.4f
const val COMET_TIP_MS = 3_500L
const val COMET_WHOLE_MS = 4_900L

private const val FIELD_SIDE = 48
private const val SMOOTH_REACH = 4
private const val SMOOTH_SIGMA = 1.5f
private const val OUTSIDE_DP = 60f
private const val REACH_DP = 24f
private const val STEP_WAY_DP = 6f
private const val FADE_DP = 70f
private const val SHORTEST_DP = 300f
private const val LONGEST_DP = 1_500f
private const val EDGE_DP = 24f
private const val FRESH_DP = 150f
private const val FLAT_DP = 40f
private const val FLAT_UNDER = 0.12f
private const val PLAIN_UNDER = 4f
private const val LEVEL = 0.95f
private const val ORDERLY_SHARE = 0.7f
private const val PULL = 0.2f
private const val SEEDS = 60
private const val SURE = 0.5f
private const val SEED_STRENGTH = 0.3f
private const val ALIGNED = 0.9f
private const val SEEN_SHARE = 0.7f
private const val TURNS_BACK = 0.55f
private const val SAMPLE = 6
private const val FRESH_MARK = 0.8f
private const val SAME_UNDER = 0.2f
private const val SAME_COST = 10f
private const val STRAIGHT_MARK = 2.5f
private const val WIDE_MARK = 2f
private const val CHANCE_MARK = 0.2f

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

// Spec 037, REQ-2
data class CometRoom(
    val width: Float,
    val height: Float,
    val top: Float,
    val bottom: Float,
    val landscape: Boolean,
    val coverLeft: Float,
    val coverTop: Float,
    val coverWidth: Float,
    val coverHeight: Float,
    val dp: Float,
) {
    val limit: Float get() = if (landscape) Float.NEGATIVE_INFINITY else top
}

enum class CometCover { ORDERLY, PLAIN, MIXED }

class CometChange {
    var x = 0f
    var y = 0f
    var size = 0f
    var sure = 0f
}

class CometField(private val room: CometRoom, wash: IntArray) {
    private val left = -OUTSIDE_DP * room.dp
    private val top = -OUTSIDE_DP * room.dp
    private val stepX = (room.width - 2 * left) / (FIELD_SIDE - 1)
    private val stepY = (room.height - 2 * top) / (FIELD_SIDE - 1)
    private val across = FloatArray(FIELD_SIDE * FIELD_SIDE)
    private val down = FloatArray(FIELD_SIDE * FIELD_SIDE)
    private val both = FloatArray(FIELD_SIDE * FIELD_SIDE)

    val strongest: Float
    val cover: CometCover

    init {
        val smooth = listOf<IntArray?>(smoothed(wash))
        val whole = floatArrayOf(1f)
        val reach = REACH_DP * room.dp
        val before = FloatArray(3)
        val after = FloatArray(3)
        for (row in 0 until FIELD_SIDE) for (column in 0 until FIELD_SIDE) {
            val x = left + column * stepX
            val y = top + row * stepY
            val at = row * FIELD_SIDE + column
            val sideways = FloatArray(3)
            CometColors.at(smooth, whole, x - reach, y, room.width, room.height, before)
            CometColors.at(smooth, whole, x + reach, y, room.width, room.height, after)
            for (part in 0 until 3) sideways[part] = after[part] - before[part]
            CometColors.at(smooth, whole, x, y - reach, room.width, room.height, before)
            CometColors.at(smooth, whole, x, y + reach, room.width, room.height, after)
            for (part in 0 until 3) {
                val lengthways = after[part] - before[part]
                across[at] += sideways[part] * sideways[part]
                down[at] += lengthways * lengthways
                both[at] += sideways[part] * lengthways
            }
        }
        val change = CometChange()
        var most = 0f
        var sum = 0f
        var level = 0f
        for (row in 0 until FIELD_SIDE) for (column in 0 until FIELD_SIDE) {
            val x = left + column * stepX
            val y = top + row * stepY
            if (x < 0f || x > room.width || y < max(0f, room.limit) || y > room.height) continue
            at(x, y, change)
            most = max(most, change.size)
            sum += change.size
            if (max(change.x * change.x, change.y * change.y) > LEVEL) level += change.size
        }
        strongest = max(most, 1f)
        cover = when {
            most < PLAIN_UNDER -> CometCover.PLAIN
            level > ORDERLY_SHARE * sum -> CometCover.ORDERLY
            else -> CometCover.MIXED
        }
    }

    fun at(x: Float, y: Float, out: CometChange) {
        val u = ((x - left) / stepX).coerceIn(0f, FIELD_SIDE - 1.001f)
        val v = ((y - top) / stepY).coerceIn(0f, FIELD_SIDE - 1.001f)
        val column = u.toInt()
        val row = v.toInt()
        val from = row * FIELD_SIDE + column
        val alongX = u - column
        val alongY = v - row
        fun read(grid: FloatArray): Float {
            val upper = grid[from] * (1 - alongX) + grid[from + 1] * alongX
            val lower = grid[from + FIELD_SIDE] * (1 - alongX) + grid[from + FIELD_SIDE + 1] * alongX
            return upper * (1 - alongY) + lower * alongY
        }
        val xx = read(across)
        val yy = read(down)
        val xy = read(both)
        val angle = atan2(2 * xy, xx - yy) / 2
        out.x = cos(angle)
        out.y = sin(angle)
        out.size = sqrt(xx + yy)
        out.sure = hypot(xx - yy, 2 * xy) / (xx + yy + 1)
    }

    private fun smoothed(wash: IntArray): IntArray {
        var from = wash
        val weights = FloatArray(2 * SMOOTH_REACH + 1) {
            val step = it - SMOOTH_REACH
            exp(-step * step / (2 * SMOOTH_SIGMA * SMOOTH_SIGMA))
        }
        val total = weights.sum()
        for (stride in intArrayOf(1, WASH_SIDE)) {
            val source = from
            from = IntArray(source.size) { index ->
                val place = if (stride == 1) index % WASH_SIDE else index / WASH_SIDE
                var color = 0
                for (shift in intArrayOf(16, 8, 0)) {
                    var sum = 0f
                    for (step in -SMOOTH_REACH..SMOOTH_REACH) {
                        val there = (place + step).coerceIn(0, WASH_SIDE - 1) - place
                        sum += weights[step + SMOOTH_REACH] * (source[index + there * stride] shr shift and 0xFF)
                    }
                    color = color or ((sum / total).roundToInt() shl shift)
                }
                color
            }
        }
        return from
    }
}

class CometWay(
    val xs: FloatArray,
    val ys: FloatArray,
    val startsInside: Boolean,
    val endsInside: Boolean,
    val fromInside: Boolean,
    val straight: Boolean,
    val fade: Float,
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

    fun litAt(share: Float): Float {
        val way = share * length
        val fromStart = if (startsInside) way / fade else 1f
        val toEnd = if (endsInside) (length - way) / fade else 1f
        return min(fromStart, toEnd).coerceIn(0f, 1f)
    }
}

private class Walk(val xs: ArrayList<Float>, val ys: ArrayList<Float>, val inside: Boolean)

private fun walk(
    room: CometRoom,
    field: CometField,
    fromX: Float,
    fromY: Float,
    headingX: Float,
    headingY: Float,
    stopsInColour: Boolean,
    bends: Boolean,
): Walk {
    val step = STEP_WAY_DP * room.dp
    val outside = OUTSIDE_DP * room.dp
    val change = CometChange()
    val xs = ArrayList<Float>()
    val ys = ArrayList<Float>()
    var x = fromX
    var y = fromY
    var hx = headingX
    var hy = headingY
    var flat = 0f
    var gone = 0f
    while (gone < LONGEST_DP * room.dp) {
        x += hx * step
        y += hy * step
        if (y < room.limit) return Walk(xs, ys, true)
        xs.add(x)
        ys.add(y)
        if (x < -outside || x > room.width + outside || y > room.height + outside || y < -outside) return Walk(xs, ys, false)
        field.at(x, y, change)
        flat = if (change.size < field.strongest * FLAT_UNDER) flat + step else 0f
        if (stopsInColour && flat > FLAT_DP * room.dp && gone > SHORTEST_DP * room.dp / 2) return Walk(xs, ys, true)
        if (bends) {
            val side = if (change.x * hx + change.y * hy < 0) -1 else 1
            val pull = PULL * change.sure * (change.size / field.strongest).pow(1.5f)
            hx += pull * side * change.x
            hy += pull * side * change.y
            val size = hypot(hx, hy)
            hx /= size
            hy /= size
        }
        gone += step
    }
    return Walk(xs, ys, true)
}

private fun traced(
    room: CometRoom,
    field: CometField,
    x: Float,
    y: Float,
    hx: Float,
    hy: Float,
    straight: Boolean,
): CometWay {
    val ahead = walk(room, field, x, y, hx, hy, stopsInColour = false, bends = !straight)
    val behind = walk(room, field, x, y, -hx, -hy, stopsInColour = field.cover != CometCover.PLAIN, bends = !straight)
    val count = behind.xs.size + 1 + ahead.xs.size
    val xs = FloatArray(count)
    val ys = FloatArray(count)
    var at = 0
    for (index in behind.xs.indices.reversed()) {
        xs[at] = behind.xs[index]
        ys[at] = behind.ys[index]
        at++
    }
    xs[at] = x
    ys[at] = y
    at++
    for (index in ahead.xs.indices) {
        xs[at] = ahead.xs[index]
        ys[at] = ahead.ys[index]
        at++
    }
    return CometWay(xs, ys, behind.inside, ahead.inside, false, straight, FADE_DP * room.dp)
}

private fun CometRoom.seen(x: Float, y: Float): Boolean {
    val edge = EDGE_DP * dp
    if (x < edge || x > width - edge || y < edge || y > height - edge) return false
    return x <= coverLeft || x >= coverLeft + coverWidth || y <= coverTop || y >= coverTop + coverHeight
}

private fun CometWay.apartFrom(past: CometWay, room: CometRoom): Float {
    var sum = 0f
    var count = 0
    for (at in xs.indices step SAMPLE) {
        if (xs[at] !in 0f..room.width || ys[at] !in 0f..room.height) continue
        var least = Float.MAX_VALUE
        for (other in past.xs.indices step SAMPLE) {
            val x = xs[at] - past.xs[other]
            val y = ys[at] - past.ys[other]
            least = min(least, x * x + y * y)
        }
        sum += sqrt(least)
        count++
    }
    val most = FRESH_DP * room.dp
    return if (count == 0) 0f else min(sum / count, most) / most
}

private fun CometWay.scored(room: CometRoom, field: CometField, past: List<CometWay>): Float? {
    val change = CometChange()
    var seen = 0
    var crossed = 0f
    for (at in xs.indices) {
        if (!room.seen(xs[at], ys[at])) continue
        seen++
        field.at(xs[at], ys[at], change)
        crossed += change.size
    }
    val step = STEP_WAY_DP * room.dp
    if (seen * step < SHORTEST_DP * room.dp * SEEN_SHARE) return null
    if (hypot(xs.last() - xs.first(), ys.last() - ys.first()) < TURNS_BACK * xs.size * step) return null
    val wide = if (room.width > room.height) min(1f, abs(xs.last() - xs.first()) / room.width) else 0f
    var fresh = 1f
    for (way in past) fresh = min(fresh, apartFrom(way, room))
    val again = if (fresh < SAME_UNDER) SAME_COST else 0f
    return crossed / seen / field.strongest + FRESH_MARK * fresh - again + (if (straight) STRAIGHT_MARK else 0f) + WIDE_MARK * wide
}

private fun CometWay.turned(fromInside: Boolean): CometWay {
    val reversed = if (startsInside != endsInside) startsInside != fromInside else !fromInside
    return CometWay(
        FloatArray(xs.size) { xs[if (reversed) xs.lastIndex - it else it] },
        FloatArray(ys.size) { ys[if (reversed) ys.lastIndex - it else it] },
        if (reversed) endsInside else startsInside,
        if (reversed) startsInside else endsInside,
        fromInside,
        straight,
        fade,
    )
}

// Spec 037, REQ-2
fun cometWay(room: CometRoom, field: CometField, past: List<CometWay>, random: Random): CometWay? {
    val change = CometChange()
    val along = CometChange()
    val plain = field.cover == CometCover.PLAIN
    var best: CometWay? = null
    var bestScore = 0f
    repeat(SEEDS) {
        val x = random.nextFloat() * room.width
        val y = room.top + random.nextFloat() * max(0f, room.bottom - room.top)
        val turn = random.nextFloat() * 2 * PI.toFloat()
        field.at(x, y, change)
        if (!plain && (change.sure < SURE || change.size < SEED_STRENGTH * field.strongest)) return@repeat
        var hx = if (plain) cos(turn) else change.x
        var hy = if (plain) sin(turn) else change.y
        val outwards = hx * (x - room.width / 2) + hy * (y - room.height / 2)
        if (outwards < 0) {
            hx = -hx
            hy = -hy
        }
        var lineX = hx
        var lineY = hy
        if (field.cover == CometCover.ORDERLY) {
            lineX = if (abs(hx) >= abs(hy)) sign(hx) else 0f
            lineY = if (abs(hx) >= abs(hy)) 0f else sign(hy)
        }
        var way = traced(room, field, x, y, lineX, lineY, straight = true)
        var straight = plain
        if (!plain && field.cover == CometCover.ORDERLY) {
            var whole = 0f
            var aligned = 0f
            for (at in way.xs.indices) {
                field.at(way.xs[at], way.ys[at], along)
                val power = along.size * along.size
                val dot = along.x * lineX + along.y * lineY
                whole += power
                aligned += power * dot * dot
            }
            straight = aligned > ALIGNED * whole
        }
        if (!straight) way = traced(room, field, x, y, hx, hy, straight = false)
        val score = way.scored(room, field, past)?.plus(CHANCE_MARK * random.nextFloat()) ?: return@repeat
        if (best == null || score > bestScore) {
            best = way
            bestScore = score
        }
    }
    return best?.turned(past.lastOrNull()?.let { !it.fromInside } ?: true)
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
