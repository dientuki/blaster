// Defends against a time left that says 0, or a count of songs that is one off.
package com.dientuki.blaster

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val NOW = 1_000_000L

class SleepTest {
    private fun songs(count: Int) = List(count) { Song("$it", "$it", emptyList()) }

    private fun playing(count: Int, index: Int, repeats: Boolean = false, order: List<Int> = (0 until count).toList()) =
        NowPlaying(songs(count), index, true, order = order, repeats = repeats)

    private fun minutes(remainingMs: Long) = sleepLeft(Sleep.Until(15, NOW + remainingMs), NOW, null)

    @Test
    fun `the minutes are rounded up and never say zero`() {
        assertEquals(SleepLeft.Minutes(15), minutes(15 * 60_000L))
        assertEquals(SleepLeft.Minutes(15), minutes(14 * 60_000L + 1))
        assertEquals(SleepLeft.Minutes(14), minutes(14 * 60_000L))
        assertEquals(SleepLeft.Minutes(1), minutes(1))
    }

    @Test
    fun `a time that is over leaves nothing`() {
        assertNull(minutes(0))
        assertNull(minutes(-5_000))
        assertNull(sleepLeft(null, NOW, playing(3, 0)))
    }

    @Test
    fun `the next change is when the minutes go down`() {
        val until = sleepFor(15, NOW)
        assertEquals(60_000L, untilNextMinute(until, NOW))
        assertEquals(1L, untilNextMinute(until, NOW + 59_999))
        assertEquals(60_000L, untilNextMinute(until, NOW + 60_000))
    }

    @Test
    fun `the songs left count the one that sounds, and the last is this song`() {
        assertEquals(SleepLeft.Songs(3), sleepLeft(Sleep.QueueEnd, NOW, playing(5, 2)))
        assertEquals(SleepLeft.Songs(2), sleepLeft(Sleep.QueueEnd, NOW, playing(5, 3, order = listOf(4, 2, 0, 1, 3))))
        assertEquals(SleepLeft.ThisSong, sleepLeft(Sleep.QueueEnd, NOW, playing(5, 4, repeats = true)))
        assertEquals(SleepLeft.ThisSong, sleepLeft(Sleep.SongEnd, NOW, playing(5, 0)))
        assertNull(sleepLeft(Sleep.QueueEnd, NOW, null))
    }
}
