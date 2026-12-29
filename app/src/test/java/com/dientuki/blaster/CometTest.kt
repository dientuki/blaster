// A comet that keeps to a part of the screen, repeats its way, does not follow the colours, takes the colour of another cover or
// never stops asking for frames gives no error anywhere.
package com.dientuki.blaster

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CometTest {
    private val side = WASH_SIDE
    private val half = WASH_SIDE / 2
    private fun cover(color: (column: Int, row: Int) -> Int) = IntArray(side * side) { color(it % side, it / side) }

    private val red = cover { _, _ -> 0xFF0000 }
    private val blue = cover { _, _ -> 0x0000FF }
    private val black = IntArray(side * side)
    private val noisy = Random(3).let { random -> cover { _, _ -> 0x405060 + random.nextInt(-3, 4) * 0x010101 } }
    private val beside = cover { column, _ -> if (column < half) 0xFF0000 else 0x0000FF }
    private val over = cover { _, row -> if (row < half) 0xFF0000 else 0x0000FF }
    private val four = cover { column, row ->
        if (row < half) if (column < half) 0xE0302A else 0x2A70E0 else if (column < half) 0x2AC060 else 0xE0C02A
    }
    private val many = cover { column, row ->
        fun wave(x: Double, y: Double) = (127 + 120 * sin(x) * cos(y)).toInt()
        val u = column / side.toDouble() * 2 * PI
        val v = row / side.toDouble() * 2 * PI
        wave(u * 1.5, v) shl 16 or (wave(v * 1.5 + 1, u) shl 8) or wave(u + v, u - v + 2)
    }
    private val plain = listOf(red, black, noisy)
    private val all = plain + listOf(beside, over, four, many)

    private val portrait = CometRoom(390f, 844f, 12f, 70f, 366f, 366f, 1f)
    private val landscape = CometRoom(844f, 352f, 12f, 50f, 296f, 296f, 1f)
    private val rooms = listOf(portrait, landscape)

    private fun ways(room: CometRoom, wash: IntArray, count: Int = 30): List<CometWay> {
        val random = Random(7)
        val field = CometField(room, wash)
        val past = mutableListOf<CometWay>()
        return List(count) { cometWay(room, field, past.takeLast(2), random)!!.also { past.add(it) } }
    }

    private fun changeAt(wash: IntArray, x: Float, y: Float) = CometChange().also { CometField(portrait, wash).at(x, y, it) }

    private fun CometWay.bend(): Float {
        val dx = xs.last() - xs.first()
        val dy = ys.last() - ys.first()
        return xs.indices.maxOf { abs((xs[it] - xs.first()) * dy - (ys[it] - ys.first()) * dx) / hypot(dx, dy) }
    }

    private fun CometWay.level() = abs(xs.last() - xs.first()) < 1f || abs(ys.last() - ys.first()) < 1f

    private fun CometRoom.onScreen(x: Float, y: Float) = x in 0f..width && y in 0f..height

    @Test
    fun theChangeOfColourIsAcrossOrDownAsTheCoverIsCut() {
        val across = changeAt(beside, 195f, 600f)
        assertTrue(abs(across.x) > 0.98f && across.size > 20f)
        val down = changeAt(over, 100f, 422f)
        assertTrue(abs(down.y) > 0.98f && down.size > 20f)
    }

    @Test
    fun aCoverIsOrderlyPlainOrNeither() {
        for (room in rooms) {
            assertEquals(CometCover.ORDERLY, CometField(room, four).cover)
            for (wash in plain) assertEquals(CometCover.PLAIN, CometField(room, wash).cover)
            assertEquals(CometCover.MIXED, CometField(room, many).cover)
        }
    }

    @Test
    fun withFourSquaresItGoesStraightAcrossOrDown() {
        for (room in rooms) for (way in ways(room, four)) {
            assertTrue(way.bend() < 1f)
            assertTrue(way.level())
        }
    }

    @Test
    fun withColoursInManyDirectionsItCurves() {
        for (room in rooms) assertTrue(ways(room, many).count { it.bend() > 20f } > 20)
    }

    @Test
    fun withOneColourItCrossesStraightInAnyDirection() {
        for (room in rooms) for (wash in plain) {
            val found = ways(room, wash)
            assertTrue(found.all { it.bend() < 1f })
            assertTrue(found.all { !it.startsInside && !it.endsInside })
            assertTrue(found.any { !it.level() })
        }
    }

    @Test
    fun itStartsOrEndsInsideInTurnAndIsLitFromNothingThere() {
        for (room in rooms) {
            val found = ways(room, four)
            assertTrue(found.any { it.startsInside || it.endsInside })
            for (way in found) {
                assertEquals(if (way.startsInside) 0f else 1f, way.litAt(0f), 0.001f)
                assertEquals(if (way.endsInside) 0f else 1f, way.litAt(1f), 0.001f)
                assertEquals(1f, way.litAt(0.5f), 0.001f)
            }
            assertTrue(found.zipWithNext().all { (before, after) -> before.fromInside != after.fromInside })
            assertTrue(found.filter { it.startsInside != it.endsInside }.all { it.startsInside == it.fromInside })
        }
    }

    @Test
    fun itGoesAllOverTheScreenInBothOrientations() {
        for (room in rooms) for (wash in plain + listOf(many)) {
            val found = ways(room, wash)
            fun reached(rows: ClosedFloatingPointRange<Float>) =
                found.any { way -> way.xs.indices.any { room.onScreen(way.xs[it], way.ys[it]) && way.ys[it] / room.height in rows } }
            assertTrue(reached(0f..0.15f))
            assertTrue(reached(0.85f..1f))
        }
    }

    @Test
    fun inPortraitItAlsoPassesBehindTheUpperPartOfTheCover() {
        val middle = portrait.coverTop + portrait.coverHeight / 2
        for (wash in plain + listOf(many)) {
            val behind = ways(portrait, wash).count { way ->
                way.xs.indices.any {
                    way.xs[it] in portrait.coverLeft..portrait.coverLeft + portrait.coverWidth && way.ys[it] in portrait.coverTop..middle
                }
            }
            assertTrue("$behind", behind > 0)
        }
    }

    @Test
    fun inLandscapeItMostlyCrossesFromSideToSide() {
        for (wash in plain + listOf(beside, four, many)) {
            val wide = ways(landscape, wash).count { abs(it.xs.last() - it.xs.first()) > landscape.width / 2 }
            assertTrue("$wide", wide > 20)
        }
        assertTrue(ways(landscape, over).all { it.level() })
    }

    @Test
    fun itIsSeenOverALongStretchAwayFromTheEdges() {
        for (room in rooms) for (wash in all) for (way in ways(room, wash)) {
            val inner = way.xs.indices.count {
                way.xs[it] in 24f..room.width - 24f && way.ys[it] in 24f..room.height - 24f
            }
            assertTrue(inner * 6f >= 200f)
        }
    }

    @Test
    fun itIsNeverTwiceTheSame() {
        for (room in rooms) for (wash in all) for ((before, after) in ways(room, wash).zipWithNext()) {
            val apart = after.xs.indices.maxOf { at ->
                if (!room.onScreen(after.xs[at], after.ys[at])) return@maxOf 0f
                before.xs.indices.minOf { hypot(before.xs[it] - after.xs[at], before.ys[it] - after.ys[at]) }
            }
            assertTrue(apart > 20f)
        }
    }

    @Test
    fun aPointOfTheWaySitsBetweenItsEnds() {
        val way = ways(portrait, over, 1).single()
        val point = FloatArray(2)
        way.pointAt(0f, point)
        assertArrayEquals(floatArrayOf(way.xs.first(), way.ys.first()), point, 0.01f)
        way.pointAt(1f, point)
        assertArrayEquals(floatArrayOf(way.xs.last(), way.ys.last()), point, 0.01f)
    }

    private fun colorAt(weights: FloatArray, y: Float = 400f): Pair<FloatArray, Float> {
        val out = FloatArray(3)
        val present = CometColors.at(listOf(red, blue), weights, 195f, y, 390f, 844f, out)
        return out to present
    }

    @Test
    fun theColourIsThatOfEachCoverAtTheEndsOfAFadeAndTheMixHalfWay() {
        assertArrayEquals(floatArrayOf(255f, 0f, 0f), colorAt(floatArrayOf(1f, 0f)).first, 0.5f)
        assertArrayEquals(floatArrayOf(0f, 0f, 255f), colorAt(floatArrayOf(0f, 1f)).first, 0.5f)
        assertArrayEquals(floatArrayOf(127.5f, 0f, 127.5f), colorAt(floatArrayOf(0.5f, 0.5f)).first, 0.5f)
    }

    @Test
    fun aFadeToNoCoverDimsTheCometWithoutChangingItsColour() {
        val out = FloatArray(3)
        val present = CometColors.at(listOf(red, null), floatArrayOf(0.25f, 0.75f), 195f, 400f, 390f, 844f, out)
        assertEquals(0.25f, present, 0.001f)
        assertArrayEquals(floatArrayOf(255f, 0f, 0f), out, 0.5f)
    }

    @Test
    fun theColourIsBrighterAndABlackCoverStillGivesOneToSee() {
        assertEquals(0xFF0000, CometColors.vivid(floatArrayOf(100f, 0f, 0f), dark = true))
        assertEquals(0x999999, CometColors.vivid(FloatArray(3), dark = true))
    }

    private fun CometPilot.step(now: Long, playing: Boolean = true, on: Boolean = true, song: String? = "a", rest: Int = 4) =
        at(now, playing, on, song, rest).also { if (it == CometStep.Enter) entered(now) }

    @Test
    fun theNextEntersTheChosenTimeAfterTheLastIsGone() {
        for (rest in listOf(2, 8)) {
            val pilot = CometPilot()
            assertEquals(CometStep.Enter, pilot.step(0, rest = rest))
            assertEquals(CometStep.Crossing(1f), pilot.step(COMET_TIP_MS, rest = rest))
            assertEquals(CometStep.Rest(rest * 1_000L), pilot.step(COMET_WHOLE_MS, rest = rest))
            assertEquals(CometStep.Rest(1L), pilot.step(COMET_WHOLE_MS + rest * 1_000L - 1, rest = rest))
            assertEquals(CometStep.Enter, pilot.step(COMET_WHOLE_MS + rest * 1_000L, rest = rest))
        }
    }

    @Test
    fun pauseAndTurningOffLetItFinishAndNoOtherEnters() {
        for (paused in listOf(true, false)) {
            val pilot = CometPilot()
            pilot.step(0)
            val playing = !paused
            val on = paused
            assertTrue(pilot.step(1_000, playing = playing, on = on) is CometStep.Crossing)
            assertEquals(CometStep.Rest(null), pilot.step(COMET_WHOLE_MS, playing = playing, on = on))
            assertEquals(CometStep.Rest(null), pilot.step(60_000, playing = playing, on = on))
            assertEquals(CometStep.Enter, pilot.step(60_001))
        }
    }

    @Test
    fun goingOnAChangeOfSongAndTurningOnEnterAtOnceButNotOverOneThatCrosses() {
        val pilot = CometPilot()
        pilot.step(0)
        assertTrue(pilot.step(1_000, song = "b") is CometStep.Crossing)
        assertTrue(pilot.step(1_500, playing = false, song = "b") is CometStep.Crossing)
        assertTrue(pilot.step(2_000, song = "b") is CometStep.Crossing)
        assertEquals(CometStep.Rest(4_000L), pilot.step(COMET_WHOLE_MS, song = "b"))
        assertEquals(CometStep.Enter, pilot.step(5_000, song = "c"))
        pilot.step(5_000 + COMET_WHOLE_MS, song = "c")
        pilot.step(10_000, on = false, song = "c")
        assertEquals(CometStep.Enter, pilot.step(10_001, song = "c"))
    }

    @Test
    fun withNoSongThereIsNoneAndNothingToWaitFor() {
        assertEquals(CometStep.Rest(null), CometPilot().step(0, song = null))
    }

    @Test
    fun oneRefusedIsAskedAgainOnlyAfterTheRest() {
        val pilot = CometPilot()
        assertEquals(CometStep.Enter, pilot.at(0, true, true, "a", 4))
        pilot.refused(0)
        assertEquals(CometStep.Rest(4_000L), pilot.at(0, true, true, "a", 4))
    }
}
