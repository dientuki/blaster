// A comet that climbs over its limit, repeats its way, goes straight, takes the colour of another cover or never
// stops asking for frames gives no error anywhere.
package com.dientuki.blaster

import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CometTest {
    private val red = IntArray(WASH_SIDE * WASH_SIDE) { 0xFF0000 }
    private val blue = IntArray(WASH_SIDE * WASH_SIDE) { 0x0000FF }
    private val black = IntArray(WASH_SIDE * WASH_SIDE)
    private val halves = IntArray(WASH_SIDE * WASH_SIDE) { if (it / WASH_SIDE < WASH_SIDE / 2) 0xFF0000 else 0x0000FF }
    private val washes = listOf(red, black, halves)

    private val portrait = CometRoom(width = 390f, height = 844f, top = 339f, bottom = 826f, turns = 0.7f, dp = 1f)
    private val landscape = CometRoom(width = 844f, height = 352f, top = 22f, bottom = 330f, turns = 1.1f, dp = 1f)

    private fun ways(room: CometRoom, wash: IntArray, count: Int = 30): List<CometWay> {
        val random = Random(7)
        val past = mutableListOf<CometWay>()
        return List(count) { cometWay(room, wash, past.takeLast(2), random).also { past.add(it) } }
    }

    private fun CometWay.bend(): Float {
        val first = ys.first()
        val rise = ys.last() - first
        return xs.indices.maxOf { abs(ys[it] - (first + rise * (xs[it] - xs.first()) / (xs.last() - xs.first()))) }
    }

    @Test
    fun itGoesFromOneSideToTheOtherWithinItsLimits() {
        for (room in listOf(portrait, landscape)) for (wash in washes) for (way in ways(room, wash)) {
            assertTrue(minOf(way.xs.first(), way.xs.last()) < 0f)
            assertTrue(maxOf(way.xs.first(), way.xs.last()) > room.width)
            assertTrue(way.ys.all { it >= room.top && it <= room.bottom })
        }
    }

    @Test
    fun inLandscapeItReachesNearTheTopAndTheBottom() {
        for (wash in washes) {
            val all = ways(landscape, wash)
            assertTrue(all.minOf { it.ys.min() } < landscape.top + 60f)
            assertTrue(all.maxOf { it.ys.max() } > landscape.bottom - 60f)
        }
    }

    @Test
    fun itIsNeverStraightAndNeverTwiceTheSame() {
        for (room in listOf(portrait, landscape)) for (wash in washes) {
            val all = ways(room, wash)
            assertTrue(all.all { it.bend() > 30f })
            for ((before, after) in all.zipWithNext()) {
                val apart = before.ys.indices.maxOf { abs(before.ys[it] - after.ys[before.ys.lastIndex - it]) }
                assertTrue(apart > 20f)
            }
        }
    }

    @Test
    fun aPointOfTheWaySitsBetweenItsEnds() {
        val way = ways(portrait, halves, 1).single()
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
